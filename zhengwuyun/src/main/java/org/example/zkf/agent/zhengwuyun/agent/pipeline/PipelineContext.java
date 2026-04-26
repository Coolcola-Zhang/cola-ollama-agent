package org.example.zkf.agent.zhengwuyun.agent.pipeline;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 流水线上下文 — 每个步骤往里写结果，后续步骤读取
 */
public class PipelineContext {

    private final String userMessage;
    private final Map<String, String> stepResults = new ConcurrentHashMap<>();

    public PipelineContext(String userMessage) {
        this.userMessage = userMessage;
    }

    public String getUserMessage() {
        return userMessage;
    }

    /** 步骤写入自己的输出 */
    public void put(String stepId, String result) {
        stepResults.put(stepId, result);
    }

    /** 读取某个步骤的输出（第一个步骤没有上游，返回 userMessage） */
    public String get(String stepId) {
        return stepResults.getOrDefault(stepId, userMessage);
    }

    /** 读取上一个步骤的输出（自动推断） */
    public String getLastResult() {
        return stepResults.values().stream().reduce((a, b) -> b).orElse(userMessage);
    }
}
