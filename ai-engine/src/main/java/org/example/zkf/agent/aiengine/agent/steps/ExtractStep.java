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
 * Step 1: 信息提炼
 *
 * 分析用户输入，输出结构化摘要。
 * 系统提示词从外部文件加载（ai.engine.extract.prompt）。
 */
@Component
public class ExtractStep implements AgentStep {

    private final ChatClient client;
    private final String systemPrompt;

    public ExtractStep(AgentModelFactory factory, PipelineProperties props, AiEngineProperties aiProps) {
        var cfg = props.getPipeline().stream()
                .filter(s -> s.id().equals("extract"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("缺少 agent.pipeline[extract] 配置"));
        this.client = factory.getClient(cfg.model(), cfg.temperature());
        this.systemPrompt = loadPrompt(aiProps.getExtract().getPrompt(), "extract prompt");
    }

    @Override
    public String id() { return "extract"; }

    @Override
    public String execute(String input, PipelineContext ctx) {
        return client.prompt()
                .system(systemPrompt)
                .user(input)
                .call()
                .content();
    }

    private String loadPrompt(org.springframework.core.io.Resource resource, String name) {
        if (resource == null || !resource.exists()) {
            return "Please analyze the following input.";
        }
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("加载 " + name + " 文件失败", e);
        }
    }
}
