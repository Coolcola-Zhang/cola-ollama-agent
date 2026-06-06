package org.example.zkf.agent.zhengwuyun.service.impl;

import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.aiengine.AbstractAgentService;
import org.example.zkf.agent.aiengine.AgentResponse;
import org.example.zkf.agent.aiengine.rag.RagKnowledgeService;
import org.example.zkf.agent.zhengwuyun.service.ZhengwuAgentService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 政务智能体服务实现
 * 使用 ReactAgent 双模型工作流：DeepSeek 分析 + DeepSeek 回答
 */
@Slf4j
@Service
public class ZhengwuAgentServiceImpl extends AbstractAgentService implements ZhengwuAgentService {

    // 默认系统提示词
    private static final String DEFAULT_SYSTEM_PROMPT = 
            "你是一个专业的政务助手，具备强大的分析和推理能力。";

    // DeepSeek-R1 分析 Agent 指令
    private static final String ANALYSIS_INSTRUCTION = 
            "你是一名专业的政务信息分析师，擅长政策解读和政务服务事项分析。\n" +
            "\n" +
            "你的任务是对用户问题进行深度分析和提炼总结，具体包括：\n" +
            "1. 提取问题的核心政务诉求和关键信息点\n" +
            "2. 识别问题涉及的政务服务事项、政策法规或办事流程\n" +
            "3. 分析问题的业务场景和用户需求背景\n" +
            "4. 给出结构化的政务信息总结，便于后续模型提供精准解答\n" +
            "\n" +
            "请以简洁、专业的方式输出总结结果，突出政务服务相关要素。\n" +
            "只输出分析总结内容，不要添加额外的解释说明。";

    // Qwen3.5 回答 Agent 指令模板
    private static final String ANSWER_INSTRUCTION_TEMPLATE = 
            "%s\n\n" +
            "你将收到一份经过专业分析的用户问题总结。请基于这份总结，为用户提供详细、准确的回答。\n" +
            "\n" +
            "回答要求：\n" +
            "1. 紧扣用户的核心需求\n" +
            "2. 提供实用且有价值的信息\n" +
            "3. 语言清晰易懂，符合政务服务规范\n" +
            "4. 如有必要，给出具体的建议或操作步骤\n" +
            "5. 如涉及政策法规，请确保信息准确可靠";

    public ZhengwuAgentServiceImpl(RagKnowledgeService ragKnowledgeService) {
        super(ragKnowledgeService);
    }

    @Override
    public AgentResponse executeWorkflow(String userQuestion, String systemPrompt) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 第一步：DeepSeek-R1 分析
            String summary = executeAnalysis(userQuestion);

            // 第二步：Qwen3.5 回答
            String answer = executeAnswer(summary, systemPrompt);

            // 构建响应
            AgentResponse response = new AgentResponse(
                    summary,
                    answer,
                    "deepseek-Agent(分析) -> deepseek-Agent(回答)",
                    new String[]{"政务信息分析助手", "政务回答助手"}
            );
            
            logMap.put("questionLength", userQuestion != null ? userQuestion.length() : 0);
            logMap.put("summaryLength", summary != null ? summary.length() : 0);
            logMap.put("answerLength", answer != null ? answer.length() : 0);
            
            return response;
        } catch (GraphRunnerException e) {
            log.error("ReactAgent 执行失败: questionLength={}", userQuestion != null ? userQuestion.length() : 0, e);
            throw new RuntimeException("智能体执行失败: " + e.getMessage(), e);
        } finally {
            if (!logMap.isEmpty()) {
                log.info("政务智能体工作流完成: {}", logMap);
            }
        }
    }

    /**
     * 执行 DeepSeek 分析步骤
     */
    private String executeAnalysis(String userQuestion) throws GraphRunnerException {
        Map<String, Object> logMap = new HashMap<>();
        try {
            String result = executeAgent("政务信息分析助手", ANALYSIS_INSTRUCTION,
                    userQuestion, "deepseek-chat", 0.3);
            
            logMap.put("questionLength", userQuestion != null ? userQuestion.length() : 0);
            logMap.put("resultLength", result != null ? result.length() : 0);
            
            return result;
        } catch (GraphRunnerException e) {
            log.error("DeepSeek 分析 Agent 执行失败", e);
            throw e;
        } finally {
            if (!logMap.isEmpty()) {
                log.info("DeepSeek 分析完成: {}", logMap);
            }
        }
    }

    /**
     * 执行 DeepSeek 回答步骤
     */
    private String executeAnswer(String summary, String customSystemPrompt) throws GraphRunnerException {
        Map<String, Object> logMap = new HashMap<>();
        try {
            String systemPrompt = (customSystemPrompt != null && !customSystemPrompt.isEmpty()) 
                    ? customSystemPrompt 
                    : DEFAULT_SYSTEM_PROMPT;

            // 构建包含 RAG 知识的最终提示词
            String ragContext = retrieveAndBuildRagContext(summary);
            String finalPrompt = buildFinalPromptWithRag(summary, ragContext);

            String result = executeAgent("政务回答助手",
                    String.format(ANSWER_INSTRUCTION_TEMPLATE, systemPrompt),
                    finalPrompt, "deepseek-chat", 0.7);
            
            logMap.put("summaryLength", summary != null ? summary.length() : 0);
            logMap.put("ragContextLength", ragContext != null ? ragContext.length() : 0);
            logMap.put("resultLength", result != null ? result.length() : 0);
            
            return result;
        } catch (GraphRunnerException e) {
            log.error("DeepSeek 回答 Agent 执行失败", e);
            throw e;
        } finally {
            if (!logMap.isEmpty()) {
                log.info("DeepSeek 回答完成: {}", logMap);
            }
        }
    }

    /**
     * 检索并构建 RAG 上下文
     */
    private String retrieveAndBuildRagContext(String query) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            java.util.List<String> knowledgeSnippets = retrieveKnowledge(query, 3);
            
            if (knowledgeSnippets.isEmpty()) {
                logMap.put("query", query);
                logMap.put("foundCount", 0);
                return "";
            }
            
            StringBuilder context = new StringBuilder();
            context.append("\n\n=== 相关知识参考 ===\n");
            for (int i = 0; i < knowledgeSnippets.size(); i++) {
                context.append(String.format("[%d] %s\n", i + 1, knowledgeSnippets.get(i)));
            }
            context.append("==================\n");
            context.append("\n请优先基于以上相关知识回答问题。如果知识与问题无关，请忽略并基于你的通用知识回答。\n");
            
            logMap.put("query", query);
            logMap.put("foundCount", knowledgeSnippets.size());
            
            return context.toString();
            
        } catch (Exception e) {
            log.error("RAG 检索失败，继续无知识上下文: query={}", query, e);
            return "";
        } finally {
            if (!logMap.isEmpty()) {
                log.info("RAG 检索完成: {}", logMap);
            }
        }
    }

    /**
     * 构建包含 RAG 知识的最终提示词
     */
    private String buildFinalPromptWithRag(String summary, String ragContext) {
        return String.format(
                "以下是经过专业分析的用户问题总结：\n\n" +
                "=== 信息总结 ===\n" +
                "%s\n" +
                "================\n" +
                "%s" +
                "\n请基于以上总结和相关知识，为用户提供详细、准确的回答。",
                summary,
                ragContext
        );
    }
}
