package org.example.zkf.agent.zhengwuyun.controller;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.zhengwuyun.dto.ApiDataResponse;
import org.example.zkf.agent.zhengwuyun.dto.ApiResponse;
import org.example.zkf.agent.zhengwuyun.service.ZhengwuAgentService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 大语言模型工具控制器（包含 ChatClient 与 ReactAgent）
 */
@Slf4j
@RestController
@RequestMapping("/api/llm")
@RequiredArgsConstructor
public class LLMToolsController {

    private final ChatClient.Builder chatClientBuilder;
    private final ChatModel chatModel;
    private final ZhengwuAgentService zhengwuAgentService;

    /**
     * 简单对话接口（使用 ChatClient）
     */
    @PostMapping("/chat")
    public ResponseEntity<?> chat(@RequestBody ChatRequest request) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            ChatClient chatClient = chatClientBuilder.build();
            
            var promptSpec = chatClient.prompt()
                    .user(request.getMessage())
                    .system(request.getSystemPrompt() != null ? request.getSystemPrompt() : "你是一个有用的 AI 助手。");

            if (request.getModel() != null && !request.getModel().isEmpty()) {
                promptSpec.options(OllamaChatOptions.builder().model(request.getModel()).build());
            }

            String response = promptSpec.call().content();

            Map<String, Object> data = new HashMap<>();
            data.put("model", request.getModel());
            data.put("reply", response);
            
            logMap.put("model", request.getModel());
            logMap.put("messageLength", request.getMessage() != null ? request.getMessage().length() : 0);
            
            return ResponseEntity.ok(ApiDataResponse.of("对话成功", data));
        } catch (Exception e) {
            log.error("对话失败: model={}", request.getModel(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error("对话失败: " + e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("对话完成: {}", logMap);
            }
        }
    }

    /**
     * 智能体对话接口（使用 ReactAgent 双模型工作流）
     * 工作流程：
     * 1. DeepSeek-R1 Agent 对用户输入进行信息提炼和总结
     * 2. Qwen3.5 Agent 基于总结结果生成最终回答
     */
    @PostMapping("/agent")
    public ResponseEntity<?> agentChat(@RequestBody AgentRequest request) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 调用领域服务执行业务逻辑
            ZhengwuAgentService.AgentResponse response = 
                    zhengwuAgentService.executeWorkflow(request.getTask(), request.getSystemPrompt());

            // 构建 HTTP 响应
            Map<String, Object> data = new HashMap<>();
            data.put("summary", response.summary());
            data.put("answer", response.answer());
            data.put("workflow", response.workflow());
            data.put("agents", response.agents());
            
            logMap.put("taskLength", request.getTask() != null ? request.getTask().length() : 0);
            logMap.put("workflow", response.workflow());
            
            return ResponseEntity.ok(ApiDataResponse.of("智能体执行成功", data));
        } catch (Exception e) {
            log.error("智能体调用失败: taskLength={}", request.getTask() != null ? request.getTask().length() : 0, e);
            return ResponseEntity.badRequest().body(ApiResponse.error("智能体调用失败: " + e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("智能体执行完成: {}", logMap);
            }
        }
    }

    /**
     * 流式对话接口
     */
    @PostMapping(value = "/chat-stream", produces = "text/event-stream")
    public SseEmitter chatStream(@RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(60_000L);
        ChatClient chatClient = chatClientBuilder.build();

        var promptSpec = chatClient.prompt().user(request.getMessage());
        if (request.getModel() != null && !request.getModel().isEmpty()) {
            promptSpec.options(OllamaChatOptions.builder().model(request.getModel()).build());
        }

        promptSpec.stream().content().doOnNext(chunk -> {
            try {
                emitter.send(SseEmitter.event().data(chunk));
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
        }).doOnComplete(emitter::complete)
          .doOnError(emitter::completeWithError)
          .subscribe();

        return emitter;
    }

    // DTO 定义
    public static class ChatRequest {
        private String model;
        private String systemPrompt;
        private String message;
        // Getters & Setters
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public String getSystemPrompt() { return systemPrompt; }
        public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class AgentRequest {
        private String model;
        private String systemPrompt;
        private String task;
        // Getters & Setters
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public String getSystemPrompt() { return systemPrompt; }
        public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
        public String getTask() { return task; }
        public void setTask(String task) { this.task = task; }
    }
}
