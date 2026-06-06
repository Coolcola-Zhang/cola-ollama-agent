package org.example.zkf.agent.aiengine;

/**
 * Agent 执行结果
 * 
 * 通用的智能体响应记录，可被不同业务场景复用。
 */
public record AgentResponse(
        String summary,      // 分析总结
        String answer,       // 最终回答
        String workflow,     // 工作流描述
        String[] agents      // 参与的 Agent 列表
) {}
