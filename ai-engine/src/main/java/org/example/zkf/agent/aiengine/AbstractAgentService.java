package org.example.zkf.agent.aiengine;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.aiengine.rag.RagKnowledgeService;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;

/**
 * 通用 Agent 工作流抽象基类
 * 
 * 封装了 AI 引擎层的核心能力：
 * 1. ReactAgent 创建与执行
 * 2. ChatModel 工厂方法
 * 3. RAG 知识检索与上下文构建
 * 
 * 子类只需关注：
 * - 意图分类策略（可选）
 * - Prompt 模板选择
 * - 工作流编排顺序
 * 
 * 使用方式：
 * <pre>
 * public class MyAgentServiceImpl extends AbstractAgentService {
 *     // 注入额外依赖，实现 executeWorkflow()
 * }
 * </pre>
 */
@Slf4j
public abstract class AbstractAgentService implements AgentService {

    @Value("${spring.ai.openai.base-url:https://api.deepseek.com}")
    protected String baseUrl;

    @Value("${spring.ai.openai.api-key:}")
    protected String apiKey;

    protected final RagKnowledgeService ragKnowledgeService;

    protected AbstractAgentService(RagKnowledgeService ragKnowledgeService) {
        this.ragKnowledgeService = ragKnowledgeService;
    }

    /**
     * 使用 ReactAgent 执行一次 LLM 调用
     *
     * @param agentName   Agent 名称（用于日志）
     * @param instruction 系统指令
     * @param userMessage 用户消息
     * @param modelName   模型名称
     * @param temperature 温度参数
     * @return 模型输出文本
     */
    protected String executeAgent(String agentName, String instruction,
                                  String userMessage, String modelName,
                                  double temperature) throws GraphRunnerException {
        ChatModel model = createChatModel(modelName, temperature);

        ReactAgent agent = ReactAgent.builder()
                .name(agentName)
                .model(model)
                .instruction(instruction)
                .saver(new MemorySaver())
                .build();

        AssistantMessage result = agent.call(userMessage);
        return result.getText();
    }

    /**
     * 创建指定配置的 ChatModel
     */
    protected ChatModel createChatModel(String modelName, double temperature) {
        return OpenAiChatModel.builder()
                .openAiApi(OpenAiApi.builder()
                        .baseUrl(baseUrl)
                        .apiKey(apiKey)
                        .build())
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(modelName)
                        .temperature(temperature)
                        .build())
                .build();
    }

    /**
     * 使用 RAG 检索知识并构建上下文
     *
     * @param query 检索查询
     * @param topK  返回条数
     * @return 检索到的知识片段列表
     */
    protected List<String> retrieveKnowledge(String query, int topK) {
        return ragKnowledgeService.retrieveKnowledge(query, topK);
    }

    /** 截断字符串用于日志输出 */
    protected String truncate(String s, int maxLen) {
        if (s == null) return "null";
        return s.length() > maxLen ? s.substring(0, maxLen) + "..." : s;
    }
}
