package org.example.zkf.agent.zhengwuyun.dto;

import lombok.Data;

import java.util.Map;

/**
 * RAG 知识请求 DTO
 */
@Data
public class KnowledgeRequest {
    private String documentId;
    private String content;
    private Map<String, Object> metadata;
}
