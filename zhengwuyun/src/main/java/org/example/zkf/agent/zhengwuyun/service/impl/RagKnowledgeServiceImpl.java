package org.example.zkf.agent.zhengwuyun.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.zhengwuyun.service.RagKnowledgeService;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * RAG 知识检索服务实现
 * 基于 Milvus 向量数据库实现语义搜索
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagKnowledgeServiceImpl implements RagKnowledgeService {

    private final VectorStore vectorStore;

    private static final int DEFAULT_TOP_K = 3;
    private static final double SIMILARITY_THRESHOLD = 0.7;
    // 每个文档块的最大字符数（保守估计：1 字符 ≈ 1.5 tokens）
    // Embedding 模型通常限制 8192 tokens，我们设置为 4000 字符以确保安全
    private static final int MAX_CHUNK_SIZE = 4000;
    // 分块重叠字符数，保持上下文连贯性
    private static final int CHUNK_OVERLAP = 200;
    // Embedding API 单次请求最大文档数（硅基流动限制 64）
    private static final int EMBEDDING_BATCH_SIZE = 50;

    @Override
    public List<String> retrieveKnowledge(String query, int topK) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 构建搜索请求
            SearchRequest searchRequest = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .similarityThreshold(SIMILARITY_THRESHOLD)  // 相似度阈值
                    .build();

            // 执行向量搜索
            List<Document> documents = vectorStore.similaritySearch(searchRequest);

            if (documents.isEmpty()) {
                logMap.put("query", query);
                logMap.put("topK", topK);
                logMap.put("resultCount", 0);
                return Collections.emptyList();
            }

            // 提取文档内容
            List<String> knowledgeSnippets = documents.stream()
                    .map(doc -> {
                        String content = doc.getText();
                        Map<String, Object> metadata = doc.getMetadata();
                        log.debug("检索到知识: score={}, source={}", 
                                metadata.get("score"), 
                                metadata.get("source"));
                        return content;
                    })
                    .collect(Collectors.toList());

            logMap.put("query", query);
            logMap.put("topK", topK);
            logMap.put("resultCount", knowledgeSnippets.size());
            
            return knowledgeSnippets;

        } catch (Exception e) {
            log.error("向量检索失败: query={}", query, e);
            return Collections.emptyList();
        } finally {
            if (!logMap.isEmpty()) {
                log.info("向量检索完成: {}", logMap);
            }
        }
    }

    @Override
    public void addKnowledge(String documentId, String content, Map<String, Object> metadata) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 如果内容超过限制，进行分块处理
            if (content.length() > MAX_CHUNK_SIZE) {
                List<String> chunks = splitDocumentIntoChunks(content);
                log.info("文档过大，分割为 {} 个块进行处理: documentId={}", chunks.size(), documentId);
                
                // 批量添加分块文档
                List<KnowledgeDocument> knowledgeDocuments = new ArrayList<>();
                for (int i = 0; i < chunks.size(); i++) {
                    String chunkId = documentId + "_chunk_" + i;
                    Map<String, Object> chunkMetadata = new HashMap<>(metadata);
                    chunkMetadata.put("chunkIndex", i);
                    chunkMetadata.put("totalChunks", chunks.size());
                    chunkMetadata.put("chunkId", chunkId);
                    
                    knowledgeDocuments.add(new KnowledgeDocument(chunkId, chunks.get(i), chunkMetadata));
                }
                
                batchAddKnowledge(knowledgeDocuments);
                logMap.put("documentId", documentId);
                logMap.put("chunkCount", chunks.size());
                logMap.put("contentLength", content.length());
            } else {
                // 创建文档对象
                Document document = new Document(
                        documentId,
                        content,
                        metadata != null ? metadata : new HashMap<>()
                );

                // 添加到向量数据库（自动进行 embedding）
                vectorStore.add(List.of(document));
                
                logMap.put("documentId", documentId);
                logMap.put("contentLength", content.length());
            }
        } catch (Exception e) {
            log.error("添加知识文档失败: documentId={}", documentId, e);
            throw new RuntimeException("添加知识文档失败: " + e.getMessage(), e);
        } finally {
            if (!logMap.isEmpty()) {
                log.info("知识文档添加完成: {}", logMap);
            }
        }
    }

    /**
     * 将长文档分割成多个小块
     * 
     * @param content 原始文档内容
     * @return 分块后的文档列表
     */
    private List<String> splitDocumentIntoChunks(String content) {
        List<String> chunks = new ArrayList<>();
        
        if (content == null || content.isEmpty()) {
            return chunks;
        }
        
        int start = 0;
        int contentLength = content.length();
        
        while (start < contentLength) {
            // 计算当前块的结束位置
            int end = Math.min(start + MAX_CHUNK_SIZE, contentLength);
            
            // 如果不是最后一块，尝试在自然边界处分割（段落、句子）
            if (end < contentLength) {
                // 优先在段落边界分割
                int paragraphBreak = findParagraphBreak(content, end);
                if (paragraphBreak > start) {
                    end = paragraphBreak;
                } else {
                    // 其次在句子边界分割
                    int sentenceBreak = findSentenceBreak(content, end);
                    if (sentenceBreak > start) {
                        end = sentenceBreak;
                    }
                }
            }
            
            // 提取当前块
            String chunk = content.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }
            
            // 移动到下一个块的开始位置（减去重叠部分以保持上下文）
            start = Math.max(end - CHUNK_OVERLAP, start + 1);
        }
        
        return chunks;
    }

    /**
     * 查找段落边界（双换行符）
     */
    private int findParagraphBreak(String content, int position) {
        // 向前查找最近的段落边界
        int searchStart = Math.max(0, position - MAX_CHUNK_SIZE / 2);
        int lastParagraphBreak = -1;
        
        for (int i = position; i >= searchStart; i--) {
            if (i < content.length() - 1 && 
                content.charAt(i) == '\n' && content.charAt(i + 1) == '\n') {
                lastParagraphBreak = i + 2;
                break;
            }
        }
        
        return lastParagraphBreak;
    }

    /**
     * 查找句子边界（句号、问号、感叹号）
     */
    private int findSentenceBreak(String content, int position) {
        // 向前查找最近的句子边界
        int searchStart = Math.max(0, position - MAX_CHUNK_SIZE / 4);
        int lastSentenceBreak = -1;
        
        for (int i = position; i >= searchStart; i--) {
            char c = content.charAt(i);
            if (c == '。' || c == '！' || c == '？' || c == '.' || c == '!' || c == '?') {
                if (i + 1 < content.length()) {
                    lastSentenceBreak = i + 1;
                    break;
                }
            }
        }
        
        return lastSentenceBreak;
    }

    @Override
    public void batchAddKnowledge(List<KnowledgeDocument> documents) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            List<Document> docs = documents.stream()
                    .map(kd -> new Document(
                            kd.id(),
                            kd.content(),
                            kd.metadata() != null ? kd.metadata() : new HashMap<>()
                    ))
                    .collect(Collectors.toList());

            // 分批提交，避免超过 Embedding API 单次请求上限（硅基流动限制 64）
            for (int i = 0; i < docs.size(); i += EMBEDDING_BATCH_SIZE) {
                int end = Math.min(i + EMBEDDING_BATCH_SIZE, docs.size());
                List<Document> batch = docs.subList(i, end);
                vectorStore.add(batch);
                log.debug("批量添加进度: {}/{}", end, docs.size());
            }

            logMap.put("count", documents.size());
        } catch (Exception e) {
            log.error("批量添加知识文档失败: count={}", documents.size(), e);
            throw new RuntimeException("批量添加知识文档失败: " + e.getMessage(), e);
        } finally {
            if (!logMap.isEmpty()) {
                log.info("批量添加知识文档完成: {}", logMap);
            }
        }
    }
}
