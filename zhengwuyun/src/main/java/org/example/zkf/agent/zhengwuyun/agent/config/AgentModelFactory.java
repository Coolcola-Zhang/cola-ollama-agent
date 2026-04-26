package org.example.zkf.agent.zhengwuyun.agent.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型工厂 — 按 model name 缓存 ChatClient，避免重复创建
 */
@Configuration
public class AgentModelFactory {

    @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
    private String baseUrl;

    private final Map<String, ChatClient> cache = new ConcurrentHashMap<>();

    /**
     * 获取指定模型的 ChatClient（懒创建 + 缓存）
     */
    public ChatClient getClient(String model, double temperature) {
        return cache.computeIfAbsent(model, m -> {
            var ollamaModel = OllamaChatModel.builder()
                    .ollamaApi(OllamaApi.builder().baseUrl(baseUrl).build())
                    .defaultOptions(
                            OllamaChatOptions.builder()
                                    .model(m)
                                    .temperature(temperature)
                                    .build()
                    )
                    .build();
            return ChatClient.builder(ollamaModel).build();
        });
    }
}
