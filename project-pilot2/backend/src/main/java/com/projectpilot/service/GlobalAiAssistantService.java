package com.projectpilot.service;

import java.util.List;
import java.util.Map;

public interface GlobalAiAssistantService {

    /**
     * 全局AI对话
     */
    Map<String, Object> chat(Long userId, String message, String sessionId, String context);

    /**
     * 构建聊天 prompt（供流式接口复用）
     */
    String buildChatPrompt(Long userId, String message, String sessionId, String context);

    /**
     * 获取 QwenService 实例（供流式接口调用）
     */
    com.projectpilot.service.ai.QwenService getQwenService();

    /**
     * 执行全局AI命令
     */
    Object executeGlobalCommand(Long userId, String command, Map<String, Object> params);

    /**
     * 智能问答
     */
    String answerQuestion(Long userId, String question, Map<String, Object> context);

    /**
     * 生成报告
     */
    Map<String, Object> generateReport(Long userId, String reportType, Map<String, Object> parameters);

    /**
     * 数据分析
     */
    Map<String, Object> analyzeData(Long userId, String dataType, Map<String, Object> filters);

    /**
     * 智能推荐
     */
    List<Map<String, Object>> getRecommendations(Long userId, String scenario);

    /**
     * 任务自动化建议
     */
    List<Map<String, Object>> suggestAutomation(Long userId, String entityType);

    /**
     * 预测分析
     */
    Map<String, Object> predictiveAnalysis(Long userId, String target, Map<String, Object> data);

    /**
     * 自然语言查询
     */
    Map<String, Object> naturalLanguageQuery(Long userId, String query);

    /**
     * 获取对话历史
     */
    List<Map<String, Object>> getConversationHistory(Long userId, String sessionId, int limit);

    /**
     * 清除对话历史
     */
    void clearConversationHistory(Long userId, String sessionId);

    /**
     * 获取AI能力列表
     */
    List<Map<String, Object>> getAiCapabilities();
}