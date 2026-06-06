package org.example.zkf.agent.zhengwuyun.service.impl;

import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.aiengine.AbstractAgentService;
import org.example.zkf.agent.aiengine.AgentResponse;
import org.example.zkf.agent.aiengine.prompt.IntentClassifier;
import org.example.zkf.agent.aiengine.prompt.IntentType;
import org.example.zkf.agent.aiengine.prompt.PromptStrategyService;
import org.example.zkf.agent.aiengine.rag.RagKnowledgeService;
import org.example.zkf.agent.zhengwuyun.config.ZhengwuProperties;
import org.example.zkf.agent.zhengwuyun.service.ZhengwuAgentService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 政务智能体服务 V2 - 提示词工程增强版
 * 
 * 相比 V1 的改进：
 * 1. 引入意图分类：不同类型的用户问题走不同的 Prompt 策略
 * 2. 模板化管理：Prompt 从代码中硬编码改为 resources/prompts/ 目录下的模板文件
 * 3. 场景化优化：政策咨询、办事指南、投诉建议各有专属的分析和回答模板
 * 4. 输出约束强化：引用溯源、幻觉约束、格式化输出
 * 5. RAG 上下文结构化：知识库内容以编号引用方式注入，便于模型准确引用
 * 6. 动态 temperature：不同意图类型使用不同的 temperature 参数
 * 
 * 领域配置（标签、温度）由 ZhengwuProperties 提供，
 * 通用 AI 能力由 ai-engine 的 AbstractAgentService 提供。
 */
@Slf4j
@Service("agentServiceV2")
@Primary
public class ZhengwuAgentServiceV2Impl extends AbstractAgentService implements ZhengwuAgentService {

    private final IntentClassifier intentClassifier;
    private final PromptStrategyService promptStrategyService;
    private final ZhengwuProperties zhengwuProperties;

    public ZhengwuAgentServiceV2Impl(
            RagKnowledgeService ragKnowledgeService,
            IntentClassifier intentClassifier,
            PromptStrategyService promptStrategyService,
            ZhengwuProperties zhengwuProperties) {
        super(ragKnowledgeService);
        this.intentClassifier = intentClassifier;
        this.promptStrategyService = promptStrategyService;
        this.zhengwuProperties = zhengwuProperties;
    }

    @Override
    public AgentResponse executeWorkflow(String userQuestion, String systemPrompt) {
        Map<String, Object> logMap = new HashMap<>();

        try {
            // ========== 第零步：意图分类 ==========
            IntentType intent = intentClassifier.classify(userQuestion);
            String intentLabel = zhengwuProperties.getLabel(intent);
            double analysisTemp = zhengwuProperties.getAnalysisTemperature(intent);
            double answerTemp = zhengwuProperties.getAnswerTemperature(intent);

            logMap.put("intent", intent.name());
            logMap.put("intentLabel", intentLabel);

            // ========== 第一步：基于意图的分析 Prompt 进行分析 ==========
            String analysisInstruction = promptStrategyService.getAnalysisPrompt(intent);
            String summary = executeAgent("分析Agent-" + intentLabel,
                    analysisInstruction, userQuestion,
                    "deepseek-chat", analysisTemp);

            // ========== 第二步：RAG 检索（用分析摘要做 query）==========
            List<String> knowledgeSnippets = retrieveKnowledge(summary, 3);
            logMap.put("ragHitCount", knowledgeSnippets.size());

            // ========== 第三步：基于意图的回答 Prompt + RAG 上下文生成回答 ==========
            String answerInstruction = promptStrategyService.getAnswerPrompt(intent, null);
            String finalUserPrompt = promptStrategyService.buildFinalUserPrompt(summary, knowledgeSnippets);

            String answer = executeAgent("回答Agent-" + intentLabel,
                    answerInstruction, finalUserPrompt,
                    "deepseek-chat", answerTemp);

            // ========== 构建响应 ==========
            logMap.put("questionLength", userQuestion != null ? userQuestion.length() : 0);
            logMap.put("summaryLength", summary != null ? summary.length() : 0);
            logMap.put("answerLength", answer != null ? answer.length() : 0);

            String workflowDesc = String.format(
                    "意图分类(%s) -> 分析Agent(%.1f) -> RAG检索(%d条) -> 回答Agent(%.1f)",
                    intentLabel, analysisTemp, knowledgeSnippets.size(), answerTemp);

            return new AgentResponse(
                    summary,
                    answer,
                    workflowDesc,
                    new String[]{"分析Agent-" + intentLabel, "回答Agent-" + intentLabel}
            );

        } catch (GraphRunnerException e) {
            log.error("Agent V2 执行失败: question={}", truncate(userQuestion, 50), e);
            throw new RuntimeException("智能体执行失败: " + e.getMessage(), e);
        } finally {
            if (!logMap.isEmpty()) {
                log.info("Agent V2 工作流完成: {}", logMap);
            }
        }
    }
}
