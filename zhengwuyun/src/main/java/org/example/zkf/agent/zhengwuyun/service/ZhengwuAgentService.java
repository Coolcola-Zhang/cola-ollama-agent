package org.example.zkf.agent.zhengwuyun.service;

import org.springframework.ai.chat.messages.AssistantMessage;

/**
 * 政务智能体服务接口
 */
public interface ZhengwuAgentService {

    /**
     * 执行双模型协作的政务问答流程
     * 
     * @param userQuestion 用户问题
     * @param systemPrompt 自定义系统提示词（可选）
     * @return 包含分析总结和最终回答的结果
     */
    AgentResponse executeWorkflow(String userQuestion, String systemPrompt);

    /**
     * 智能体执行结果
     */
    record AgentResponse(
            String summary,      // DeepSeek-R1 的分析总结
            String answer,       // Qwen3.5 的最终回答
            String workflow,     // 工作流描述
            String[] agents      // 参与的 Agent 列表
    ) {}
}
