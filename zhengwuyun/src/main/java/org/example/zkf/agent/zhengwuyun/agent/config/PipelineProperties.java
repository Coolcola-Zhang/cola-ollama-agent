package org.example.zkf.agent.zhengwuyun.agent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * 读取 agent.pipeline 配置
 */
@Configuration
@ConfigurationProperties(prefix = "agent")
public class PipelineProperties {

    private List<StepConfig> pipeline = new ArrayList<>();

    public List<StepConfig> getPipeline() { return pipeline; }
    public void setPipeline(List<StepConfig> pipeline) { this.pipeline = pipeline; }

    /** 按顺序返回步骤 id 列表 */
    public List<String> getStepIds() {
        return pipeline.stream().map(StepConfig::id).toList();
    }

    public record StepConfig(String id, String model, double temperature) {}
}
