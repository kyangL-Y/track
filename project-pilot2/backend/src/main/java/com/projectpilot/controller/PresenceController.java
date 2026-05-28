package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.PresenceSession;
import com.projectpilot.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/collaboration/presence")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService presenceService;

    /**
     * 更新用户在线状态
     */
    @PostMapping("/update")
    public Result<?> updatePresence(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String sessionId = (String) request.get("sessionId");
        String entityType = (String) request.get("entityType");
        Long entityId = Long.valueOf(request.get("entityId").toString());
        @SuppressWarnings("unchecked")
        Map<String, Object> cursor = (Map<String, Object>) request.get("cursor");

        presenceService.updatePresence(userId, sessionId, entityType, entityId, cursor);
        return Result.success();
    }

    /**
     * 获取实体的在线用户
     */
    @GetMapping("/entity/{entityType}/{entityId}")
    public Result<List<Map<String, Object>>> getEntityPresence(
            @PathVariable String entityType,
            @PathVariable Long entityId) {
        List<Map<String, Object>> presence = presenceService.getEntityPresence(entityType, entityId);
        return Result.success(presence);
    }

    /**
     * 用户离开
     */
    @PostMapping("/leave")
    public Result<?> userLeave(@RequestBody Map<String, String> request) {
        String sessionId = request.get("sessionId");
        presenceService.userLeave(sessionId);
        return Result.success();
    }

    /**
     * 获取用户的所有在线状态
     */
    @GetMapping("/user/{userId}")
    public Result<List<PresenceSession>> getUserPresence(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (!currentUserId.equals(userId)) {
            return Result.error(403, "无权查看其他用户在线状态");
        }
        List<PresenceSession> presence = presenceService.getUserPresence(currentUserId);
        return Result.success(presence);
    }

    /**
     * 手动清理过期会话
     */
    @PostMapping("/cleanup")
    public Result<?> cleanupExpiredSessions() {
        presenceService.cleanupExpiredSessions();
        return Result.success();
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
