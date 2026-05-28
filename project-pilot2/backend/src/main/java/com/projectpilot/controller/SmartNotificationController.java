package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.service.SmartNotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "通知", description = "智能通知管理")
public class SmartNotificationController {

    private final SmartNotificationService notificationService;

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }

    /**
     * 创建SSE连接
     */
    @GetMapping("/subscribe")
    public SseEmitter subscribe(
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        return ((com.projectpilot.service.impl.SmartNotificationServiceImpl) notificationService)
                .createConnection(currentUserId);
    }

    /**
     * 获取当前用户通知列表（兼容前端旧接口：GET /api/notifications?page=1&limit=20）
     */
    @GetMapping
    public Result<List<Map<String, Object>>> getMyNotifications(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        int backendPage = Math.max(0, page - 1);
        int size = Math.max(1, limit);
        return Result.success(notificationService.getUserNotifications(userId, backendPage, size));
    }

    /**
     * 发送通知
     */
    @PostMapping("/send")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<?> sendNotification(@RequestBody Map<String, Object> request) {
        Long userId = Long.valueOf(request.get("userId").toString());
        String type = (String) request.get("type");
        String title = (String) request.get("title");
        String content = (String) request.get("content");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) request.get("data");

        notificationService.sendNotification(userId, type, title, content, data);
        return Result.success();
    }

    /**
     * 批量发送通知
     */
    @PostMapping("/batch-send")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<?> batchSendNotifications(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<Long> userIds = (List<Long>) request.get("userIds");
        String type = (String) request.get("type");
        String title = (String) request.get("title");
        String content = (String) request.get("content");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) request.get("data");

        notificationService.batchSendNotifications(userIds, type, title, content, data);
        return Result.success();
    }

    /**
     * 获取用户通知列表
     */
    @GetMapping("/list/{userId}")
    public Result<List<Map<String, Object>>> getUserNotifications(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权查看其他用户通知");
        }
        List<Map<String, Object>> notifications = notificationService.getUserNotifications(currentUserId, page, size);
        return Result.success(notifications);
    }

    /**
     * 获取未读通知数
     */
    @GetMapping("/unread/{userId}")
    public Result<Integer> getUnreadCount(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权查看其他用户未读数");
        }
        int count = notificationService.getUnreadCount(currentUserId);
        return Result.success(count);
    }

    /**
     * 标记通知已读（兼容前端旧接口：POST /api/notifications/read {ids: id|[id...] }）
     */
    @PostMapping("/read")
    public Result<?> markAsReadCompat(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        Object ids = request.get("ids");
        if (ids instanceof Number n) {
            notificationService.markAsRead(n.longValue(), currentUserId);
            return Result.success();
        }
        if (ids instanceof List<?> list) {
            for (Object id : list) {
                if (id instanceof Number n) {
                    notificationService.markAsRead(n.longValue(), currentUserId);
                }
            }
            return Result.success();
        }
        return Result.error(400, "参数错误");
    }

    /**
     * 标记通知已读
     */
    @PostMapping("/read/{notificationId}")
    public Result<?> markAsRead(
            @PathVariable Long notificationId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        notificationService.markAsRead(notificationId, currentUserId);
        return Result.success();
    }

    /**
     * 标记当前用户所有通知已读（兼容前端旧接口：POST /api/notifications/read-all）
     */
    @PostMapping("/read-all")
    public Result<?> markMyAllAsRead(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        notificationService.markAllAsRead(userId);
        return Result.success();
    }

    /**
     * 标记所有通知已读
     */
    @PostMapping("/read-all/{userId}")
    public Result<?> markAllAsRead(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户通知");
        }
        notificationService.markAllAsRead(currentUserId);
        return Result.success();
    }

    /**
     * 创建通知规则
     */
    @PostMapping("/rules")
    public Result<?> createNotificationRule(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        String entityType = (String) request.get("entityType");
        String event = (String) request.get("event");
        @SuppressWarnings("unchecked")
        Map<String, Object> config = (Map<String, Object>) request.get("config");

        notificationService.createNotificationRule(currentUserId, entityType, event, config);
        return Result.success();
    }

    /**
     * 处理事件触发
     */
    @PostMapping("/events")
    public Result<?> handleEvent(@RequestBody Map<String, Object> request) {
        String entityType = (String) request.get("entityType");
        Long entityId = Long.valueOf(request.get("entityId").toString());
        String event = (String) request.get("event");
        @SuppressWarnings("unchecked")
        Map<String, Object> eventData = (Map<String, Object>) request.get("eventData");

        notificationService.handleEvent(entityType, entityId, event, eventData);
        return Result.success();
    }

    /**
     * 获取通知偏好设置
     */
    @GetMapping("/preferences/{userId}")
    public Result<Map<String, Object>> getNotificationPreferences(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权查看其他用户偏好");
        }
        Map<String, Object> preferences = notificationService.getNotificationPreferences(currentUserId);
        return Result.success(preferences);
    }

    /**
     * 获取当前用户通知偏好设置（兼容前端旧接口：GET /api/notifications/preferences）
     */
    @GetMapping("/preferences")
    public Result<Map<String, Object>> getMyNotificationPreferences(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Map<String, Object> preferences = notificationService.getNotificationPreferences(userId);
        return Result.success(preferences);
    }

    /**
     * 更新通知偏好设置
     */
    @PutMapping("/preferences/{userId}")
    public Result<?> updateNotificationPreferences(
            @PathVariable Long userId,
            @RequestBody Map<String, Object> preferences,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权更新其他用户偏好");
        }
        notificationService.updateNotificationPreferences(currentUserId, preferences);
        return Result.success();
    }

    /**
     * 更新当前用户通知偏好设置（兼容前端旧接口：PUT /api/notifications/preferences）
     */
    @PutMapping("/preferences")
    public Result<?> updateMyNotificationPreferences(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, Object> preferences) {
        Long userId = getUserId(userDetails);
        notificationService.updateNotificationPreferences(userId, preferences);
        return Result.success();
    }

    private boolean isUserMismatch(Long requestedUserId, Long currentUserId) {
        return requestedUserId != null && !currentUserId.equals(requestedUserId);
    }
}
