package org.example.zkf.agent.aiengine.prompt;

/**
 * 用户意图类型枚举
 * 
 * 通用的意图分类标识，不包含特定领域的标签和参数。
 * 具体的标签（中文名）、温度等参数由业务模块通过 ai.engine 配置注入。
 */
public enum IntentType {
    POLICY_CONSULT,
    SERVICE_GUIDE,
    COMPLAINT,
    GENERAL
}
