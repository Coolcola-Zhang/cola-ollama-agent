package org.example.zkf.agent.aiengine;

/**
 * 通用 Agent 服务接口
 * 
 * 定义智能体工作流的标准执行契约。
 * 不同业务场景（政务、电商、客服等）通过实现此接口来定制自己的工作流。
 */
public interface AgentService {

    /**
     * 执行智能体工作流
     *
     * @param userQuestion 用户问题
     * @param systemPrompt 自定义系统提示词（可选）
     * @return 包含分析总结和最终回答的结果
     */
    AgentResponse executeWorkflow(String userQuestion, String systemPrompt);
}
