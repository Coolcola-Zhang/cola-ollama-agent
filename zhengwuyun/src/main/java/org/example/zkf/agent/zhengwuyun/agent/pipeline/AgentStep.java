package org.example.zkf.agent.zhengwuyun.agent.pipeline;



/**
 * 流水线步骤接口
 *
 * 实现这个接口就能成为流水线中的一个环节。
 * Spring 会自动收集所有 Bean，按 application.yml 中的顺序执行。
 */
public interface AgentStep {

    /** 步骤 ID，与 yml 中 agent.pipeline[].id 对应 */
    String id();

    /** 执行步骤，input 是上一步的输出 */
    String execute(String input, PipelineContext ctx);
}
