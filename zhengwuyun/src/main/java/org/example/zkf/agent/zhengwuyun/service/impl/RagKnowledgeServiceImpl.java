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
        } catch (Exception e) {
            log.error("添加知识文档失败: documentId={}", documentId, e);
            throw new RuntimeException("添加知识文档失败: " + e.getMessage(), e);
        } finally {
            if (!logMap.isEmpty()) {
                log.info("知识文档添加完成: {}", logMap);
            }
        }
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

            vectorStore.add(docs);
            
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
