package org.example.zkf.agent.aiengine.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.util.HashMap;
import java.util.Map;

/**
 * AI 引擎通用配置
 * 
 * 所有领域相关的提示词均通过 Resource 引用外部文件，
 * 使 ai-engine 模块保持通用，不包含任何特定业务领域的硬编码内容。
 * 
 * 业务模块在自己的 application.properties 中配置文件路径：
 *   ai.engine.classification.prompt=classpath:prompts/config/classification-prompt.txt
 * 
 * 后续接入 Nacos 配置中心时，只需迁移文件并修改路径指向即可。
 */
@Configuration
@ConfigurationProperties(prefix = "ai.engine")
public class AiEngineProperties {

    private String defaultModel = "deepseek-chat";

    private final Classification classification = new Classification();
    private final Step extract = new Step();
    private final Step answer = new Step();
    private final Prompt prompt = new Prompt();

    public String getDefaultModel() { return defaultModel; }
    public void setDefaultModel(String defaultModel) { this.defaultModel = defaultModel; }

    public Classification getClassification() { return classification; }
    public Step getExtract() { return extract; }
    public Step getAnswer() { return answer; }
    public Prompt getPrompt() { return prompt; }

    /**
     * 意图分类器配置
     */
    public static class Classification {
        private double temperature = 0.1;
        private Resource prompt;

        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }
        public Resource getPrompt() { return prompt; }
        public void setPrompt(Resource prompt) { this.prompt = prompt; }
    }

    /**
     * Pipeline 步骤通用配置
     */
    public static class Step {
        private Resource prompt;
        private String model = "deepseek-chat";
        private double temperature = 0.5;

        public Resource getPrompt() { return prompt; }
        public void setPrompt(Resource prompt) { this.prompt = prompt; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }
    }

    /**
     * Prompt 模板路径配置
     */
    public static class Prompt {
        private Map<String, String> analysisTemplates = new HashMap<>();
        private Map<String, String> answerTemplates = new HashMap<>();

        public Map<String, String> getAnalysisTemplates() { return analysisTemplates; }
        public void setAnalysisTemplates(Map<String, String> analysisTemplates) { this.analysisTemplates = analysisTemplates; }
        public Map<String, String> getAnswerTemplates() { return answerTemplates; }
        public void setAnswerTemplates(Map<String, String> answerTemplates) { this.answerTemplates = answerTemplates; }
    }
}
