package org.example.zkf.agent.zhengwuyun.agent.steps;

import org.example.zkf.agent.zhengwuyun.agent.config.AgentModelFactory;
import org.example.zkf.agent.zhengwuyun.agent.config.PipelineProperties;
import org.example.zkf.agent.zhengwuyun.agent.pipeline.AgentStep;
import org.example.zkf.agent.zhengwuyun.agent.pipeline.PipelineContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Step 1: 信息提炼（deepseek-r1）
 *
 * 分析用户输入，输出结构化摘要。
 */
@Component
public class ExtractStep implements AgentStep {

    private final ChatClient client;

    private static final String SYSTEM_PROMPT = """
            "你是一名专业的政务信息分析师，擅长政策解读和政务服务事项分析。请对以下用户问题进行深度分析和提炼总结：\\n" +
                                        "\\n" +
                                        "用户问题：%s\\n" +
                                        "\\n" +
                                        "请完成以下任务：\\n" +
                                        "1. 提取问题的核心政务诉求和关键信息点\\n" +
                                        "2. 识别问题涉及的政务服务事项、政策法规或办事流程\\n" +
                                        "3. 分析问题的业务场景和用户需求背景\\n" +
                                        "4. 给出结构化的政务信息总结，便于后续模型提供精准解答\\n" +
                                        "\\n" +
                                        "请以简洁、专业的方式输出总结结果，突出政务服务相关要素。"
            """;

    public ExtractStep(AgentModelFactory factory, PipelineProperties props) {
        var cfg = props.getPipeline().stream()
                .filter(s -> s.id().equals("extract"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("缺少 agent.pipeline[extract] 配置"));
        this.client = factory.getClient(cfg.model(), cfg.temperature());
    }

    @Override
    public String id() { return "extract"; }

    @Override
    public String execute(String input, PipelineContext ctx) {
        return client.prompt()
                .system(SYSTEM_PROMPT)
                .user(input)
                .call()
                .content();
    }
}