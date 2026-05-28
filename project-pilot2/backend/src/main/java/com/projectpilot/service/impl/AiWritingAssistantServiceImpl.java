package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.AiCommand;
import com.projectpilot.entity.AiConversation;
import com.projectpilot.mapper.AiCommandMapper;
import com.projectpilot.mapper.AiConversationMapper;
import com.projectpilot.service.ai.QwenService;
import com.projectpilot.service.AiWritingAssistantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiWritingAssistantServiceImpl extends ServiceImpl<AiConversationMapper, AiConversation> implements AiWritingAssistantService {

    private final AiConversationMapper conversationMapper;
    private final AiCommandMapper commandMapper;
    private final QwenService qwenService;

    @Override
    public String executeCommand(Long userId, String command, String content, Map<String, Object> params) {
        // 查找命令
        LambdaQueryWrapper<AiCommand> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiCommand::getCommand, command)
               .eq(AiCommand::getEnabled, true);

        AiCommand cmd = commandMapper.selectOne(wrapper);
        if (cmd == null) {
            return "未知的AI命令: " + command;
        }

        // 构建提示词
        String prompt = cmd.getPromptTemplate();
        prompt = prompt.replace("{content}", content != null ? content : "");

        if (params != null) {
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                prompt = prompt.replace("{" + entry.getKey() + "}", entry.getValue().toString());
            }
        }

        // 保存用户消息
        saveMessage(userId, getOrCreateSession(userId), "user", content, null);

        // 调用AI
        String response = qwenService.chat(prompt);

        // 保存AI回复
        saveMessage(userId, getOrCreateSession(userId), "assistant", response, null);

        return response;
    }

    @Override
    public List<AiConversation> getSessionHistory(Long userId, String sessionId) {
        return conversationMapper.selectBySession(userId, sessionId, 100);
    }

    @Override
    public String createNewSession(Long userId) {
        String sessionId = UUID.randomUUID().toString();

        // 保存系统消息
        AiConversation systemMsg = new AiConversation();
        systemMsg.setUserId(userId);
        systemMsg.setSessionId(sessionId);
        systemMsg.setMessageType("system");
        systemMsg.setContent("我是您的AI写作助手，可以帮助您扩展、总结、翻译、改写内容。输入 /help 查看可用命令。");
        systemMsg.setCreatedAt(LocalDateTime.now());

        conversationMapper.insert(systemMsg);

        return sessionId;
    }

    @Override
    public String expandContent(String content) {
        String prompt = "你是一个专业的写作助手。请扩展以下内容，要求：\n" +
                "1. 保持原文核心观点不变\n" +
                "2. 补充具体细节、数据或例证\n" +
                "3. 丰富论述层次，使内容更加充实\n" +
                "4. 输出约为原文2-3倍篇幅\n" +
                "5. 只输出扩展后的结果，不要解释\n\n" +
                "原文：\n" + content;
        return qwenService.chat(prompt);
    }

    @Override
    public String summarizeContent(String content) {
        String prompt = "你是一个专业的写作助手。请总结以下内容，要求：\n" +
                "1. 提炼核心要点，删除冗余信息\n" +
                "2. 保持逻辑清晰，语言简洁\n" +
                "3. 输出约为原文1/3篇幅\n" +
                "4. 只输出总结结果，不要解释\n\n" +
                "原文：\n" + content;
        return qwenService.chat(prompt);
    }

    @Override
    public String translateContent(String content, String language) {
        Map<String, String> langMap = Map.of(
                "en", "英文", "zh", "简体中文", "ja", "日文",
                "ko", "韩文", "fr", "法文", "de", "德文"
        );
        String langName = langMap.getOrDefault(language, language);
        String prompt = "你是一个专业翻译。请将以下内容翻译成" + langName + "，要求：\n" +
                "1. 准确传达原文含义，不遗漏信息\n" +
                "2. 使用地道自然的目标语言表达\n" +
                "3. 保持原文的格式和段落结构\n" +
                "4. 只输出翻译结果，不要解释\n\n" +
                "原文：\n" + content;
        return qwenService.chat(prompt);
    }

    @Override
    public String rewriteContent(String content, String tone) {
        Map<String, String> toneMap = Map.ofEntries(
                Map.entry("general", "更流畅、更专业"),
                Map.entry("professional", "正式商务"),
                Map.entry("casual", "轻松日常"),
                Map.entry("formal", "严谨正式"),
                Map.entry("friendly", "亲切友好"),
                Map.entry("confident", "自信有力"),
                Map.entry("empathetic", "富有同理心"),
                Map.entry("humorous", "幽默风趣"),
                Map.entry("academic", "学术严谨")
        );
        String toneDesc = toneMap.getOrDefault(tone, tone + "风格");
        String prompt;
        if ("general".equals(tone)) {
            prompt = "你是一个专业的写作助手。请优化以下文本，要求：\n" +
                    "1. 提升表达清晰度和可读性\n" +
                    "2. 修正不通顺或冗余的表述\n" +
                    "3. 保持原文的核心含义\n" +
                    "4. 只输出优化后的结果，不要解释\n\n" +
                    "原文：\n" + content;
        } else {
            prompt = "你是一个专业的写作助手。请将以下内容改写成" + toneDesc + "的风格，要求：\n" +
                    "1. 调整用词、句式和表达方式以匹配目标风格\n" +
                    "2. 保持原文的核心信息不变\n" +
                    "3. 只输出改写后的结果，不要解释\n\n" +
                    "原文：\n" + content;
        }
        return qwenService.chat(prompt);
    }

    @Override
    public String generateContent(String context, String topic) {
        String prompt;
        if (context != null && !context.isBlank() && !context.equals("{}") && !context.equals("\"\"")) {
            prompt = "你是一个专业的写作助手。请基于以下信息生成内容，要求：\n" +
                    "1. 内容围绕主题展开，逻辑清晰\n" +
                    "2. 结合上下文信息，保持连贯\n" +
                    "3. 使用专业但易懂的语言\n" +
                    "4. 只输出生成的内容，不要解释\n\n" +
                    "主题：" + topic + "\n上下文：" + context;
        } else {
            prompt = "你是一个专业的写作助手。请根据以下主题生成内容，要求：\n" +
                    "1. 内容结构清晰，逻辑通顺\n" +
                    "2. 使用专业但易懂的语言\n" +
                    "3. 篇幅适中（200-500字）\n" +
                    "4. 只输出生成的内容，不要解释\n\n" +
                    "主题：" + topic;
        }
        return qwenService.chat(prompt);
    }

    @Override
    public List<String> extractTasks(String content) {
        String prompt = "从以下内容中提取所有任务项，以列表形式输出：\n\n" + content;
        String response = qwenService.chat(prompt);

        // 解析任务列表
        List<String> tasks = new ArrayList<>();
        String[] lines = response.split("\n");

        for (String line : lines) {
            line = line.trim();
            if (line.startsWith("- ") || line.startsWith("• ") || line.startsWith("* ")) {
                tasks.add(line.substring(2));
            } else if (line.matches("\\d+\\..*")) {
                tasks.add(line.replaceFirst("\\d+\\.", "").trim());
            }
        }

        return tasks;
    }

    @Override
    public String autoComplete(String prefix, String context) {
        String prompt = "你是一个写作补全助手。请根据前文内容自然续写，要求：\n" +
                "1. 保持与前文风格一致\n" +
                "2. 续写内容自然流畅\n" +
                "3. 只输出续写部分，不要重复前文\n\n" +
                (context != null && !context.isBlank() ? "上下文：" + context + "\n" : "") +
                "前文：" + prefix;
        return qwenService.chat(prompt);
    }

    @Override
    public Map<String, Object> checkGrammar(String content) {
        String prompt = "你是一个专业的语法校对助手。请检查以下内容的语法、拼写和标点错误，要求：\n" +
                "1. 找出所有错误并逐一列出\n" +
                "2. 对每个错误给出修改建议\n" +
                "3. 最后给出修正后的完整文本\n" +
                "4. 如果没有错误，直接说\"未发现语法错误\"\n\n" +
                "原文：\n" + content;

        String response = qwenService.chat(prompt);

        Map<String, Object> result = new HashMap<>();
        result.put("content", response);
        boolean hasErrors = !response.contains("未发现语法错误") && !response.contains("没有发现") && !response.contains("无语法错误");
        result.put("hasErrors", hasErrors);
        return result;
    }

    @Override
    public String customInstruction(String content, String instruction) {
        String prompt = "你是一个专业的写作助手。请按照用户的指令修改以下文本，要求：\n" +
                "1. 严格按照用户指令进行修改\n" +
                "2. 保持原文的核心信息\n" +
                "3. 只输出修改后的结果，不要解释\n\n" +
                "用户指令：" + instruction + "\n\n" +
                "原文：\n" + content;
        return qwenService.chat(prompt);
    }

    private String getOrCreateSession(Long userId) {
        List<String> recentSessions = conversationMapper.selectRecentSessions(userId);

        if (recentSessions.isEmpty()) {
            return createNewSession(userId);
        }

        return recentSessions.get(0);
    }

    private void saveMessage(Long userId, String sessionId, String messageType, String content, Object context) {
        AiConversation conversation = new AiConversation();
        conversation.setUserId(userId);
        conversation.setSessionId(sessionId);
        conversation.setMessageType(messageType);
        conversation.setContent(content);
        conversation.setContext(context);
        conversation.setCreatedAt(LocalDateTime.now());

        conversationMapper.insert(conversation);
    }
}
