package org.example.zkf.agent.zhengwuyun.service;

import java.util.List;

/**
 * RAG 知识检索服务接口
 */
public interface RagKnowledgeService {

    /**
     * 根据用户问题检索相关知识
     * 
     * @param query 用户问题
     * @param topK 返回最相关的 K 条知识
     * @return 相关知识片段列表
     */
    List<String> retrieveKnowledge(String query, int topK);

    /**
     * 添加知识文档到向量数据库
     * 
     * @param documentId 文档ID
     * @param content 文档内容
     * @param metadata 元数据（如分类、来源等）
     */
    void addKnowledge(String documentId, String content, java.util.Map<String, Object> metadata);

    /**
     * 批量添加知识文档
     * 
     * @param documents 文档列表，每个文档包含 id、content 和 metadata
     */
    void batchAddKnowledge(List<KnowledgeDocument> documents);

    /**
     * 知识文档 DTO
     */
    record KnowledgeDocument(
            String id,
            String content,
            java.util.Map<String, Object> metadata
    ) {}
}
