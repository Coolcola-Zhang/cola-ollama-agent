package org.example.zkf.agent.zhengwuyun.agent.steps;


import org.example.zkf.agent.zhengwuyun.agent.config.AgentModelFactory;
import org.example.zkf.agent.zhengwuyun.agent.config.PipelineProperties;
import org.example.zkf.agent.zhengwuyun.agent.pipeline.AgentStep;
import org.example.zkf.agent.zhengwuyun.agent.pipeline.PipelineContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Step 2: 回答生成（qwen3.5）
 *
 * 根据上一步的提炼结果生成最终回答。
 */
@Component
public class AnswerStep implements AgentStep {

    private final ChatClient client;

    private static final String SYSTEM_PROMPT = """
            你是智能助手。你会收到一份「用户信息分析报告」。
            
            根据报告：
            1. 理解核心意图，给出针对性回答
            2. 结合关键信息补充细节
            3. 根据情感倾向调整语气（焦虑时安抚，兴奋时共情）
            
            回答要自然流畅，像靠谱的朋友在帮忙。
            """;

    public AnswerStep(AgentModelFactory factory, PipelineProperties props) {
        var cfg = props.getPipeline().stream()
                .filter(s -> s.id().equals("answer"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("缺少 agent.pipeline[answer] 配置"));
        this.client = factory.getClient(cfg.model(), cfg.temperature());
    }

    @Override
    public String id() { return "answer"; }

    @Override
    public String execute(String input, PipelineContext ctx) {
        String extractResult = ctx.get("extract");
        String prompt = "【分析报告】\n" + extractResult + "\n\n【用户原话】\n" + ctx.getUserMessage();

        return client.prompt()
                .system(SYSTEM_PROMPT)
                .user(prompt)
                .call()
                .content();
    }
}
