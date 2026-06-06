package org.example.zkf.agent.aiengine.prompt;

import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.aiengine.config.AiEngineProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 通用意图分类器
 * 
 * 分类提示词从外部文件加载（ai.engine.classification.prompt），
 * 不包含任何特定业务领域的硬编码内容。
 */
@Slf4j
@Service
public class IntentClassifier {

    private final ChatClient chatClient;
    private final String classificationPrompt;

    public IntentClassifier(
            @Value("${spring.ai.openai.base-url:https://api.deepseek.com}") String baseUrl,
            @Value("${spring.ai.openai.api-key:}") String apiKey,
            AiEngineProperties properties) {

        this.classificationPrompt = loadResourceContent(properties.getClassification().getPrompt(),
                "classification prompt");

        ChatModel model = OpenAiChatModel.builder()
                .openAiApi(OpenAiApi.builder()
                        .baseUrl(baseUrl)
                        .apiKey(apiKey)
                        .build())
                .defaultOptions(OpenAiChatOptions.builder()
                        .model("deepseek-chat")
                        .temperature(properties.getClassification().getTemperature())
                        .build())
                .build();
        this.chatClient = ChatClient.builder(model).build();
    }

    /**
     * 对用户问题进行意图分类
     */
    public IntentType classify(String userQuestion) {
        try {
            PromptTemplate template = new PromptTemplate(classificationPrompt);
            String rendered = template.render(Map.of("userQuestion", userQuestion));

            String result = chatClient.prompt()
                    .user(rendered)
                    .call()
                    .content();

            if (result == null || result.isBlank()) {
                log.warn("意图分类返回为空，降级为 GENERAL");
                return IntentType.GENERAL;
            }

            String normalized = result.trim().toUpperCase();

            for (IntentType type : IntentType.values()) {
                if (normalized.contains(type.name())) {
                    log.info("意图分类结果: {} -> {}", userQuestion, type);
                    return type;
                }
            }

            log.warn("无法识别意图类型 '{}'，降级为 GENERAL", normalized);
            return IntentType.GENERAL;

        } catch (Exception e) {
            log.error("意图分类异常，降级为 GENERAL: {}", e.getMessage());
            return IntentType.GENERAL;
        }
    }

    /**
     * 从 Resource 加载文件内容
     */
    static String loadResourceContent(Resource resource, String description) {
        if (resource == null || !resource.exists()) {
            log.warn("{} 文件未配置或不存在，使用空字符串", description);
            return "";
        }
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("加载 {} 文件失败: {}", description, resource.getDescription(), e);
            throw new RuntimeException("加载 " + description + " 失败", e);
        }
    }
}
