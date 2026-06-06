package org.example.zkf.agent.zhengwuyun.config;

import org.example.zkf.agent.aiengine.prompt.IntentType;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.EnumMap;
import java.util.Map;

/**
 * 政务云领域配置
 * 
 * 定义政务业务领域的意图标签、温度参数等领域特定配置。
 * AI 引擎的通用配置在 ai.engine.* 中，政务专属配置在此处。
 */
@Configuration
@ConfigurationProperties(prefix = "zhengwu")
public class ZhengwuProperties {

    private final Map<IntentType, IntentConfig> intents = new EnumMap<>(IntentType.class);

    public Map<IntentType, IntentConfig> getIntents() { return intents; }

    /**
     * 获取指定意图的中文标签
     */
    public String getLabel(IntentType type) {
        IntentConfig cfg = intents.get(type);
        return cfg != null ? cfg.getLabel() : type.name();
    }

    /**
     * 获取指定意图的分析温度
     */
    public double getAnalysisTemperature(IntentType type) {
        IntentConfig cfg = intents.get(type);
        return cfg != null ? cfg.getAnalysisTemperature() : 0.3;
    }

    /**
     * 获取指定意图的回答温度
     */
    public double getAnswerTemperature(IntentType type) {
        IntentConfig cfg = intents.get(type);
        return cfg != null ? cfg.getAnswerTemperature() : 0.7;
    }

    /**
     * 单个意图的领域配置
     */
    public static class IntentConfig {
        private String label;
        private double analysisTemperature = 0.3;
        private double answerTemperature = 0.7;

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public double getAnalysisTemperature() { return analysisTemperature; }
        public void setAnalysisTemperature(double analysisTemperature) { this.analysisTemperature = analysisTemperature; }
        public double getAnswerTemperature() { return answerTemperature; }
        public void setAnswerTemperature(double answerTemperature) { this.answerTemperature = answerTemperature; }
    }
}
