package com.projectpilot.service;

import java.util.List;
import java.util.Map;

public interface SmartNotificationService {

    /**
     * 发送通知
     */
    void sendNotification(Long userId, String type, String title, String content, Map<String, Object> data);

    /**
     * 批量发送通知
     */
    void batchSendNotifications(List<Long> userIds, String type, String title, String content, Map<String, Object> data);

    /**
     * 标记通知已读
     */
    void markAsRead(Long notificationId);

    /**
     * 标记通知已读（仅允许通知所属用户）
     */
    void markAsRead(Long notificationId, Long userId);

    /**
     * 标记所有通知已读
     */
    void markAllAsRead(Long userId);

    /**
     * 获取用户通知列表
     */
    List<Map<String, Object>> getUserNotifications(Long userId, int page, int size);

    /**
     * 获取未读通知数
     */
    int getUnreadCount(Long userId);

    /**
     * 创建通知规则
     */
    void createNotificationRule(Long userId, String entityType, String event, Map<String, Object> config);

    /**
     * 处理事件触发
     */
    void handleEvent(String entityType, Long entityId, String event, Map<String, Object> eventData);

    /**
     * 订阅通知
     */
    void subscribe(Long userId, String channel, Map<String, Object> config);

    /**
     * 取消订阅
     */
    void unsubscribe(Long userId, String channel);

    /**
     * 获取通知偏好设置
     */
    Map<String, Object> getNotificationPreferences(Long userId);

    /**
     * 更新通知偏好设置
     */
    void updateNotificationPreferences(Long userId, Map<String, Object> preferences);
}
