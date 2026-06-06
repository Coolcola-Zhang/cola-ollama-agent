package org.example.zkf.agent.aiengine.prompt;

import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.aiengine.config.AiEngineProperties;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通用 Prompt 策略服务
 * 
 * 根据意图类型选择对应的 Prompt 模板，并注入上下文变量。
 * 模板路径由外部配置注入（ai.engine.prompt.analysis-templates / answer-templates），
 * 不包含任何特定业务领域的硬编码内容。
 * 
 * 业务模块在 application.properties 中配置模板路径映射：
 * <pre>
 * ai.engine.prompt.analysis-templates.POLICY_CONSULT=prompts/analysis/policy-consult.st
 * ai.engine.prompt.analysis-templates.GENERAL=prompts/analysis/general.st
 * </pre>
 * 
 * 模板使用 Spring AI 的 PromptTemplate 语法（{variable} 占位符）。
 */
@Slf4j
@Service
public class PromptStrategyService {

    /** 模板缓存，避免每次从磁盘读取 */
    private final Map<String, String> templateCache = new ConcurrentHashMap<>();

    /** 意图类型 -> 分析模板路径的映射（由配置注入） */
    private final Map<IntentType, String> analysisTemplateMap;

    /** 意图类型 -> 回答模板路径的映射（由配置注入） */
    private final Map<IntentType, String> answerTemplateMap;

    public PromptStrategyService(AiEngineProperties properties) {
        this.analysisTemplateMap = buildTemplateMap(properties.getPrompt().getAnalysisTemplates());
        this.answerTemplateMap = buildTemplateMap(properties.getPrompt().getAnswerTemplates());
    }

    /**
     * 获取分析阶段的 Prompt 模板内容
     */
    public String getAnalysisPrompt(IntentType intentType) {
        String templatePath = analysisTemplateMap.getOrDefault(intentType,
                analysisTemplateMap.get(IntentType.GENERAL));

        if (templatePath == null) {
            log.warn("未找到意图类型 {} 的分析模板，也没有 GENERAL 兜底模板", intentType);
            return "请分析以下用户问题。";
        }

        String template = loadTemplate(templatePath);

        Map<String, Object> variables = new HashMap<>();
        variables.put("intentLabel", intentType.name());
        variables.put("currentTime", LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));

        return renderTemplate(template, variables);
    }

    /**
     * 获取回答阶段的 Prompt 模板内容
     */
    public String getAnswerPrompt(IntentType intentType, Map<String, Object> extraVars) {
        String templatePath = answerTemplateMap.getOrDefault(intentType,
                answerTemplateMap.get(IntentType.GENERAL));

        if (templatePath == null) {
            log.warn("未找到意图类型 {} 的回答模板，也没有 GENERAL 兜底模板", intentType);
            return "请回答以下用户问题。";
        }

        String template = loadTemplate(templatePath);

        Map<String, Object> variables = new HashMap<>();
        variables.put("intentLabel", intentType.name());
        variables.put("currentTime", LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));

        if (extraVars != null) {
            variables.putAll(extraVars);
        }

        return renderTemplate(template, variables);
    }

    /**
     * 构建包含 RAG 知识的最终用户提示词
     */
    public String buildFinalUserPrompt(String summary, List<String> knowledgeSnippets) {
        StringBuilder sb = new StringBuilder();

        sb.append("以下是经过专业分析的用户问题总结：\n\n");
        sb.append("=== 问题分析 ===\n");
        sb.append(summary).append("\n");
        sb.append("================\n");

        if (knowledgeSnippets != null && !knowledgeSnippets.isEmpty()) {
            sb.append("\n=== 相关知识参考 ===\n");
            for (int i = 0; i < knowledgeSnippets.size(); i++) {
                sb.append(String.format("[%d] %s\n", i + 1, knowledgeSnippets.get(i)));
            }
            sb.append("==================\n");
            sb.append("\n请优先基于以上相关知识回答问题，引用时标注来源编号如 [1]。");
            sb.append("如果知识与问题无关，请基于你的通用知识回答，并明确告知用户。");
        } else {
            sb.append("\n【注意】当前知识库中未检索到与问题相关的参考资料，");
            sb.append("请基于你的通用知识回答，并提醒用户通过官方渠道核实关键信息。");
        }

        return sb.toString();
    }

    // ========== 内部方法 ==========

    /**
     * 将配置中的字符串模板路径转为 IntentType -> path 映射
     */
    private Map<IntentType, String> buildTemplateMap(Map<String, String> rawMap) {
        Map<IntentType, String> result = new HashMap<>();
        if (rawMap != null) {
            rawMap.forEach((key, value) -> {
                try {
                    result.put(IntentType.valueOf(key), value);
                } catch (IllegalArgumentException e) {
                    log.warn("未知的意图类型配置: {}, 已忽略", key);
                }
            });
        }
        return result;
    }

    /**
     * 从 classpath 加载模板文件（带缓存）
     */
    private String loadTemplate(String resourcePath) {
        return templateCache.computeIfAbsent(resourcePath, path -> {
            try {
                ClassPathResource resource = new ClassPathResource(path);
                return resource.getContentAsString(StandardCharsets.UTF_8);
            } catch (IOException e) {
                log.error("加载 Prompt 模板失败: {}", path, e);
                throw new RuntimeException("加载 Prompt 模板失败: " + path, e);
            }
        });
    }

    /**
     * 渲染模板，替换变量占位符
     */
    private String renderTemplate(String template, Map<String, Object> variables) {
        PromptTemplate promptTemplate = new PromptTemplate(template);
        return promptTemplate.render(variables);
    }
}
