package org.example.zkf.agent.zhengwuyun.dto;

import lombok.Data;

/**
 * Agent 请求 DTO
 */
@Data
public class AgentRequest {
    private String model;
    private String systemPrompt;
    private String task;
}
