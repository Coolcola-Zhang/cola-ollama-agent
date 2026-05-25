package org.example.zkf.agent.zhengwuyun.agent.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型工厂 — 按 model name 缓存 ChatClient，避免重复创建
 */
@Configuration
public class AgentModelFactory {

    @Value("${spring.ai.openai.base-url:https://api.deepseek.com/v1}")
    private String baseUrl;

    @Value("${spring.ai.openai.api-key:}")
    private String apiKey;

    private final Map<String, ChatClient> cache = new ConcurrentHashMap<>();

    /**
     * 获取指定模型的 ChatClient（懒创建 + 缓存）
     */
    public ChatClient getClient(String model, double temperature) {
        return cache.computeIfAbsent(model, m -> {
            var openAiModel = OpenAiChatModel.builder()
                    .openAiApi(OpenAiApi.builder()
                            .baseUrl(baseUrl)
                            .apiKey(apiKey)
                            .build())
                    .defaultOptions(
                            OpenAiChatOptions.builder()
                                    .model(m)
                                    .temperature(temperature)
                                    .build()
                    )
                    .build();
            return ChatClient.builder(openAiModel).build();
        });
    }
}
