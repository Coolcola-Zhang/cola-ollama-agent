package org.example.zkf.agent.aiengine.agent.steps;

import org.example.zkf.agent.aiengine.agent.config.AgentModelFactory;
import org.example.zkf.agent.aiengine.agent.config.PipelineProperties;
import org.example.zkf.agent.aiengine.agent.pipeline.AgentStep;
import org.example.zkf.agent.aiengine.agent.pipeline.PipelineContext;
import org.example.zkf.agent.aiengine.config.AiEngineProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Step 2: 回答生成
 *
 * 根据上一步的提炼结果生成最终回答。
 * 系统提示词从外部文件加载（ai.engine.answer.prompt）。
 */
@Component
public class AnswerStep implements AgentStep {

    private final ChatClient client;
    private final String systemPrompt;

    public AnswerStep(AgentModelFactory factory, PipelineProperties props, AiEngineProperties aiProps) {
        var cfg = props.getPipeline().stream()
                .filter(s -> s.id().equals("answer"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("缺少 agent.pipeline[answer] 配置"));
        this.client = factory.getClient(cfg.model(), cfg.temperature());
        this.systemPrompt = loadPrompt(aiProps.getAnswer().getPrompt(), "answer prompt");
    }

    @Override
    public String id() { return "answer"; }

    @Override
    public String execute(String input, PipelineContext ctx) {
        String extractResult = ctx.get("extract");
        String prompt = "【分析报告】\n" + extractResult + "\n\n【用户原话】\n" + ctx.getUserMessage();

        return client.prompt()
                .system(systemPrompt)
                .user(prompt)
                .call()
                .content();
    }

    private String loadPrompt(org.springframework.core.io.Resource resource, String name) {
        if (resource == null || !resource.exists()) {
            return "You are a helpful assistant.";
        }
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("加载 " + name + " 文件失败", e);
        }
    }
}
