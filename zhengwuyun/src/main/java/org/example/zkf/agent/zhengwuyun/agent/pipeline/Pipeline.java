package org.example.zkf.agent.zhengwuyun.agent.pipeline;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 流水线引擎 — 按顺序执行所有注册的 Step
 */
@Component
public class Pipeline {

    private static final Logger log = LoggerFactory.getLogger(Pipeline.class);

    private final Map<String, AgentStep> stepMap;

    public Pipeline(List<AgentStep> steps) {
        // 按 id 建索引，方便按顺序查找
        this.stepMap = steps.stream()
                .collect(Collectors.toMap(AgentStep::id, Function.identity()));
        log.info("已注册步骤: {}", stepMap.keySet());
    }

    /**
     * 按给定顺序执行流水线
     *
     * @param orderedStepIds yml 中配置的步骤 id 顺序
     * @param userMessage    用户原始输入
     * @return 最后一个步骤的输出
     */
    public PipelineResult execute(List<String> orderedStepIds, String userMessage) {
        PipelineContext ctx = new PipelineContext(userMessage);
        String current = userMessage;

        for (String stepId : orderedStepIds) {
            AgentStep step = stepMap.get(stepId);
            if (step == null) {
                throw new IllegalArgumentException("未知步骤: " + stepId + "，可用步骤: " + stepMap.keySet());
            }

            log.info("▶ 执行步骤 [{}]", stepId);
            current = step.execute(current, ctx);
            ctx.put(stepId, current);
            log.info("  ✅ [{}] 输出: {}", stepId, truncate(current, 100));
        }

        return new PipelineResult(ctx);
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    public record PipelineResult(PipelineContext context) {
        /** 获取指定步骤的输出 */
        public String get(String stepId) { return context.get(stepId); }
        /** 获取最终输出（最后一步） */
        public String getFinal() { return context.getLastResult(); }
    }
}
