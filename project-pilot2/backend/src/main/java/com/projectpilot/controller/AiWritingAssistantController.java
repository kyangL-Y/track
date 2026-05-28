package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.dto.AiWritingCommandRequest;
import com.projectpilot.entity.AiConversation;
import com.projectpilot.service.AiWritingAssistantService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai/writing")
@RequiredArgsConstructor
@Tag(name = "AI-写作助手", description = "AI 写作辅助")
public class AiWritingAssistantController {

    private final AiWritingAssistantService writingService;

    /**
     * 执行AI命令
     */
    @PostMapping("/command")
    public Result<String> executeCommand(
            @Valid @RequestBody AiWritingCommandRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String response = writingService.executeCommand(userId, request.getCommand(), request.getContent(), request.getParams());
        return Result.success(response);
    }

    /**
     * 获取会话历史
     */
    @GetMapping("/session/{userId}/{sessionId}")
    public Result<List<AiConversation>> getSessionHistory(
            @PathVariable Long userId,
            @PathVariable String sessionId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权访问其他用户会话");
        }
        List<AiConversation> history = writingService.getSessionHistory(currentUserId, sessionId);
        return Result.success(history);
    }

    /**
     * 创建新会话
     */
    @PostMapping("/session/{userId}")
    public Result<String> createNewSession(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权创建其他用户会话");
        }
        String sessionId = writingService.createNewSession(currentUserId);
        return Result.success(sessionId);
    }

    /**
     * 扩展内容
     */
    @PostMapping("/expand")
    public Result<String> expandContent(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        String expanded = writingService.expandContent(content);
        return Result.success(expanded);
    }

    /**
     * 总结内容
     */
    @PostMapping("/summarize")
    public Result<String> summarizeContent(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        String summary = writingService.summarizeContent(content);
        return Result.success(summary);
    }

    /**
     * 翻译内容
     */
    @PostMapping("/translate")
    public Result<String> translateContent(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        String language = request.get("language");
        String translation = writingService.translateContent(content, language);
        return Result.success(translation);
    }

    /**
     * 改写语气
     */
    @PostMapping("/rewrite")
    public Result<String> rewriteContent(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        String tone = request.get("tone");
        String rewritten = writingService.rewriteContent(content, tone);
        return Result.success(rewritten);
    }

    /**
     * 生成内容
     */
    @PostMapping("/generate")
    public Result<String> generateContent(@RequestBody Map<String, String> request) {
        String context = request.get("context");
        String topic = request.get("topic");
        String generated = writingService.generateContent(context, topic);
        return Result.success(generated);
    }

    /**
     * 提取任务
     */
    @PostMapping("/extract-tasks")
    public Result<List<String>> extractTasks(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        List<String> tasks = writingService.extractTasks(content);
        return Result.success(tasks);
    }

    /**
     * 智能补全
     */
    @PostMapping("/autocomplete")
    public Result<String> autoComplete(@RequestBody Map<String, String> request) {
        String prefix = request.get("prefix");
        String context = request.get("context");
        String completion = writingService.autoComplete(prefix, context);
        return Result.success(completion);
    }

    /**
     * 语法检查
     */
    @PostMapping("/grammar-check")
    public Result<Map<String, Object>> checkGrammar(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        Map<String, Object> result = writingService.checkGrammar(content);
        return Result.success(result);
    }

    /**
     * 按自定义指令修改文本
     */
    @PostMapping("/custom-instruction")
    public Result<String> customInstruction(@RequestBody Map<String, String> request) {
        String content = request.get("content");
        String instruction = request.get("instruction");
        String rewritten = writingService.customInstruction(content, instruction);
        return Result.success(rewritten);
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }

    private boolean isUserMismatch(Long requestedUserId, Long currentUserId) {
        return requestedUserId != null && !currentUserId.equals(requestedUserId);
    }
}
