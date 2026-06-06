package org.example.zkf.agent.aiengine.rag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private static final int MAX_CHUNK_SIZE = 4000;
    // 分块重叠字符数，保持上下文连贯性
    private static final int CHUNK_OVERLAP = 200;
    // Embedding API 单次请求最大文档数
    private static final int EMBEDDING_BATCH_SIZE = 50;

    @Override
    public List<String> retrieveKnowledge(String query, int topK) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            SearchRequest searchRequest = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .similarityThreshold(SIMILARITY_THRESHOLD)
                    .build();

            List<Document> documents = vectorStore.similaritySearch(searchRequest);

            if (documents.isEmpty()) {
                logMap.put("query", query);
                logMap.put("topK", topK);
                logMap.put("resultCount", 0);
                return Collections.emptyList();
            }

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
            if (content.length() > MAX_CHUNK_SIZE) {
                List<String> chunks = splitDocumentIntoChunks(content);
                log.info("文档过大，分割为 {} 个块: documentId={}", chunks.size(), documentId);
                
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
                Document document = new Document(
                        documentId,
                        content,
                        metadata != null ? metadata : new HashMap<>()
                );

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

    private List<String> splitDocumentIntoChunks(String content) {
        List<String> chunks = new ArrayList<>();
        
        if (content == null || content.isEmpty()) {
            return chunks;
        }
        
        int start = 0;
        int contentLength = content.length();
        
        while (start < contentLength) {
            int end = Math.min(start + MAX_CHUNK_SIZE, contentLength);
            
            if (end < contentLength) {
                int paragraphBreak = findParagraphBreak(content, end);
                if (paragraphBreak > start) {
                    end = paragraphBreak;
                } else {
                    int sentenceBreak = findSentenceBreak(content, end);
                    if (sentenceBreak > start) {
                        end = sentenceBreak;
                    }
                }
            }
            
            String chunk = content.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }
            
            start = Math.max(end - CHUNK_OVERLAP, start + 1);
        }
        
        return chunks;
    }

    private int findParagraphBreak(String content, int position) {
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

    private int findSentenceBreak(String content, int position) {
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
