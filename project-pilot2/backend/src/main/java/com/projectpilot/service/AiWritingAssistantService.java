package com.projectpilot.service;

import com.projectpilot.entity.AiConversation;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface AiWritingAssistantService extends IService<AiConversation> {

    /**
     * 执行AI命令
     */
    String executeCommand(Long userId, String command, String content, Map<String, Object> params);

    /**
     * 获取会话历史
     */
    List<AiConversation> getSessionHistory(Long userId, String sessionId);

    /**
     * 创建新会话
     */
    String createNewSession(Long userId);

    /**
     * 扩展内容
     */
    String expandContent(String content);

    /**
     * 总结内容
     */
    String summarizeContent(String content);

    /**
     * 翻译内容
     */
    String translateContent(String content, String language);

    /**
     * 改写语气
     */
    String rewriteContent(String content, String tone);

    /**
     * 生成内容
     */
    String generateContent(String context, String topic);

    /**
     * 提取任务
     */
    List<String> extractTasks(String content);

    /**
     * 智能补全
     */
    String autoComplete(String prefix, String context);

    /**
     * 语法检查
     */
    Map<String, Object> checkGrammar(String content);

    /**
     * 按自定义指令修改文本
     */
    String customInstruction(String content, String instruction);
}