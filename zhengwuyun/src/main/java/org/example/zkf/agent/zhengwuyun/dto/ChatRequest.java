package org.example.zkf.agent.zhengwuyun.dto;

import lombok.Data;

/**
 * LLM 对话请求 DTO
 */
@Data
public class ChatRequest {
    private String model;
    private String systemPrompt;
    private String message;
}
