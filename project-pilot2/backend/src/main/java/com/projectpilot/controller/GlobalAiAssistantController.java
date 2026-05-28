package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.service.GlobalAiAssistantService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.service.ai.AiActionExecutionService;
import com.projectpilot.vo.AiExecutionResult;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai/global")
@RequiredArgsConstructor
@Tag(name = "AI-全局助手", description = "全局 AI 对话")
public class GlobalAiAssistantController {

    private final GlobalAiAssistantService aiAssistantService;
    private final AiActionExecutionService aiActionExecutionService;

    /**
     * 确认执行 AI 操作（MEDIUM 风险级别）
     */
    @PostMapping("/confirm")
    public Result<Map<String, Object>> confirmAction(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String sessionId = (String) request.getOrDefault("sessionId", "");

        @SuppressWarnings("unchecked")
        Map<String, Object> pendingAction = (Map<String, Object>) request.get("pendingAction");
        if (pendingAction == null) {
            return Result.error(400, "缺少 pendingAction 参数");
        }
        String action = (String) pendingAction.get("action");
        if (action == null || action.isBlank()) {
            return Result.error(400, "缺少 action 参数");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> args = (Map<String, Object>) pendingAction.getOrDefault("args", Map.of());

        AiActionContext ctx = new AiActionContext(userId, sessionId);
        AiExecutionResult result = aiActionExecutionService.executeConfirmed(action, ctx, args);

        Map<String, Object> response = new java.util.HashMap<>();
        response.put("status", result.getStatus().name());
        response.put("message", result.getMessage());
        if (result.getUiHints() != null) response.put("uiHints", result.getUiHints());
        if (result.getEntityId() != null) response.put("entityId", result.getEntityId());
        return Result.success(response);
    }

    /**
     * 全局AI对话
     */
    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(
            @Valid @RequestBody com.projectpilot.dto.AiChatRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String sessionId = request.getSessionId() != null ? request.getSessionId() : java.util.UUID.randomUUID().toString();

        Map<String, Object> response = aiAssistantService.chat(userId, request.getMessage(), sessionId, request.getContext());
        return Result.success(response);
    }

    /**
     * 流式 AI 对话 (SSE)
     */
    @PostMapping(value = "/chat-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletResponse response) {
        Long userId = getUserId(userDetails);
        String message = (String) request.get("message");
        String sessionId = (String) request.getOrDefault("sessionId", java.util.UUID.randomUUID().toString());
        String context = (String) request.get("context");

        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");

        SseEmitter emitter = new SseEmitter(120_000L); // 2 min timeout
        emitter.onTimeout(emitter::complete);
        emitter.onCompletion(() -> { });
        final com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();

        new Thread(() -> {
            try {
                // Build the full prompt same as non-streaming chat
                String fullPrompt = aiAssistantService.buildChatPrompt(userId, message, sessionId, context);

                aiAssistantService.getQwenService().chatStream(fullPrompt, null,
                    token -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .data("{\"type\":\"token\",\"content\":" + objectMapper.writeValueAsString(token) + "}")
                                    .name("message"));
                        } catch (Exception e) {
                            // client disconnected
                        }
                    },
                    () -> {
                        try {
                            emitter.send(SseEmitter.event()
                                    .data("{\"type\":\"done\"}")
                                    .name("message"));
                            emitter.complete();
                        } catch (Exception e) {
                            // client disconnected
                        }
                    }
                );
            } catch (Exception e) {
                try {
                    emitter.send(SseEmitter.event()
                            .data("{\"type\":\"error\",\"content\":\"AI 服务暂时不可用\"}")
                            .name("message"));
                    emitter.complete();
                } catch (Exception ignored) {}
            }
        }, "ai-chat-stream-" + sessionId).start();

        return emitter;
    }

    /**
     * 执行全局AI命令
     */
    @PostMapping("/command")
    public Result<Object> executeGlobalCommand(
            @Valid @RequestBody com.projectpilot.dto.AiCommandRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Object result = aiAssistantService.executeGlobalCommand(userId, request.getCommand(), request.getParams());
        return Result.success(result);
    }

    /**
     * 智能问答
     */
    @PostMapping("/question")
    public Result<String> answerQuestion(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String question = (String) request.get("question");
        @SuppressWarnings("unchecked")
        Map<String, Object> context = (Map<String, Object>) request.get("context");

        String answer = aiAssistantService.answerQuestion(userId, question, context);
        return Result.success(answer);
    }

    /**
     * 生成报告
     */
    @PostMapping("/report")
    public Result<Map<String, Object>> generateReport(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String reportType = (String) request.get("reportType");
        @SuppressWarnings("unchecked")
        Map<String, Object> parameters = (Map<String, Object>) request.get("parameters");

        Map<String, Object> report = aiAssistantService.generateReport(userId, reportType, parameters);
        return Result.success(report);
    }

    /**
     * 数据分析
     */
    @PostMapping("/analyze")
    public Result<Map<String, Object>> analyzeData(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String dataType = (String) request.get("dataType");
        @SuppressWarnings("unchecked")
        Map<String, Object> filters = (Map<String, Object>) request.get("filters");

        Map<String, Object> analysis = aiAssistantService.analyzeData(userId, dataType, filters);
        return Result.success(analysis);
    }

    /**
     * 智能推荐
     */
    @GetMapping("/recommendations/{userId}")
    public Result<List<Map<String, Object>>> getRecommendations(
            @PathVariable Long userId,
            @RequestParam String scenario,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权访问其他用户数据");
        }
        List<Map<String, Object>> recommendations = aiAssistantService.getRecommendations(currentUserId, scenario);
        return Result.success(recommendations);
    }

    /**
     * 任务自动化建议
     */
    @GetMapping("/automation/{userId}")
    public Result<List<Map<String, Object>>> suggestAutomation(
            @PathVariable Long userId,
            @RequestParam String entityType,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权访问其他用户数据");
        }
        List<Map<String, Object>> suggestions = aiAssistantService.suggestAutomation(currentUserId, entityType);
        return Result.success(suggestions);
    }

    /**
     * 预测分析
     */
    @PostMapping("/predict")
    public Result<Map<String, Object>> predictiveAnalysis(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String target = (String) request.get("target");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) request.get("data");

        Map<String, Object> prediction = aiAssistantService.predictiveAnalysis(userId, target, data);
        return Result.success(prediction);
    }

    /**
     * 自然语言查询
     */
    @PostMapping("/query")
    public Result<Map<String, Object>> naturalLanguageQuery(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String query = (String) request.get("query");

        Map<String, Object> result = aiAssistantService.naturalLanguageQuery(userId, query);
        return Result.success(result);
    }

    /**
     * 获取对话历史
     */
    @GetMapping("/history/{userId}/{sessionId}")
    public Result<List<Map<String, Object>>> getConversationHistory(
            @PathVariable Long userId,
            @PathVariable String sessionId,
            @RequestParam(defaultValue = "50") int limit,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权访问其他用户会话");
        }
        List<Map<String, Object>> history = aiAssistantService.getConversationHistory(currentUserId, sessionId, limit);
        return Result.success(history);
    }

    /**
     * 清除对话历史
     */
    @DeleteMapping("/history/{userId}/{sessionId}")
    public Result<?> clearConversationHistory(
            @PathVariable Long userId,
            @PathVariable String sessionId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户会话");
        }
        aiAssistantService.clearConversationHistory(currentUserId, sessionId);
        return Result.success();
    }

    /**
     * 获取AI能力列表
     */
    @GetMapping("/capabilities")
    public Result<List<Map<String, Object>>> getAiCapabilities() {
        List<Map<String, Object>> capabilities = aiAssistantService.getAiCapabilities();
        return Result.success(capabilities);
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


