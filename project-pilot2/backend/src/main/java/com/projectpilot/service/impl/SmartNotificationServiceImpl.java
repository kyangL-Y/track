package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Notification;
import com.projectpilot.mapper.NotificationMapper;
import com.projectpilot.service.SmartNotificationService;
import com.projectpilot.service.WebSocketNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmartNotificationServiceImpl implements SmartNotificationService {

    @Autowired(required = false)
    private WebSocketNotificationService wsService;

    @Autowired
    private NotificationMapper notificationMapper;

    // 存储SSE连接
    private final Map<Long, List<SseEmitter>> userEmitters = new ConcurrentHashMap<>();

    // 通知规则
    private final Map<String, List<Map<String, Object>>> notificationRules = new ConcurrentHashMap<>();

    // 用户偏好设置
    private final Map<Long, Map<String, Object>> userPreferences = new ConcurrentHashMap<>();

    @Override
    public void sendNotification(Long userId, String type, String title, String content, Map<String, Object> data) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setData(data);
        notification.setIsRead(false);
        notification.setCreatedAt(LocalDateTime.now());

        notificationMapper.insert(notification);

        Map<String, Object> payload = toPayload(notification);

        // 通过SSE推送
        pushToUser(userId, payload);

        // 检查通知规则
        checkNotificationRules(userId, payload);

        log.info("通知已发送: 用户={}, 类型={}, 标题={}", userId, type, title);
    }

    @Override
    public void batchSendNotifications(List<Long> userIds, String type, String title, String content, Map<String, Object> data) {
        for (Long userId : userIds) {
            sendNotification(userId, type, title, content, data);
        }
    }

    @Override
    public void markAsRead(Long notificationId) {
        UpdateWrapper<Notification> update = new UpdateWrapper<>();
        update.set("is_read", 1)
                .eq("id", notificationId)
                .eq("deleted", 0);
        int updated = notificationMapper.update(null, update);
        if (updated > 0) {
            log.info("通知已标记已读: notificationId={}", notificationId);
            return;
        }
        log.warn("未找到通知: notificationId={}", notificationId);
    }

    @Override
    public void markAsRead(Long notificationId, Long userId) {
        UpdateWrapper<Notification> update = new UpdateWrapper<>();
        update.set("is_read", 1)
                .eq("id", notificationId)
                .eq("user_id", userId)
                .eq("deleted", 0);
        int updated = notificationMapper.update(null, update);
        if (updated > 0) {
            log.info("通知已标记已读: notificationId={}, userId={}", notificationId, userId);
            return;
        }
        log.warn("通知不存在或不属于当前用户: notificationId={}, userId={}", notificationId, userId);
    }

    @Override
    public void markAllAsRead(Long userId) {
        UpdateWrapper<Notification> update = new UpdateWrapper<>();
        update.set("is_read", 1)
                .eq("user_id", userId)
                .eq("is_read", 0)
                .eq("deleted", 0);
        notificationMapper.update(null, update);
    }

    @Override
    public List<Map<String, Object>> getUserNotifications(Long userId, int page, int size) {
        Page<Notification> mpPage = new Page<>(Math.max(1L, (long) page + 1L), Math.max(1L, (long) size));
        QueryWrapper<Notification> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("deleted", 0)
                .orderByDesc("created_at")
                .orderByDesc("id");

        Page<Notification> result = notificationMapper.selectPage(mpPage, wrapper);
        List<Notification> records = result.getRecords();
        if (records == null || records.isEmpty()) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> list = new ArrayList<>(records.size());
        for (Notification n : records) {
            list.add(toPayload(n));
        }
        return list;
    }

    @Override
    public int getUnreadCount(Long userId) {
        return notificationMapper.countUnread(userId);
    }

    @Override
    public void createNotificationRule(Long userId, String entityType, String event, Map<String, Object> config) {
        Map<String, Object> rule = new HashMap<>();
        rule.put("userId", userId);
        rule.put("entityType", entityType);
        rule.put("event", event);
        rule.put("config", config);
        rule.put("enabled", true);

        String key = entityType + ":" + event;
        notificationRules.computeIfAbsent(key, k -> new ArrayList<>()).add(rule);
    }

    @Override
    public void handleEvent(String entityType, Long entityId, String event, Map<String, Object> eventData) {
        String key = entityType + ":" + event;
        List<Map<String, Object>> rules = notificationRules.get(key);

        if (rules == null) return;

        for (Map<String, Object> rule : rules) {
            if (!(Boolean) rule.get("enabled")) continue;

            Long userId = (Long) rule.get("userId");
            @SuppressWarnings("unchecked")
            Map<String, Object> config = (Map<String, Object>) rule.get("config");

            // 根据规则生成通知
            String title = generateNotificationTitle(entityType, event, eventData);
            String content = generateNotificationContent(entityType, event, eventData, config);

            sendNotification(userId, event, title, content, eventData);
        }
    }

    @Override
    public void subscribe(Long userId, String channel, Map<String, Object> config) {
        Map<String, Object> preferences = userPreferences.computeIfAbsent(userId, k -> getDefaultPreferences());

        // Store subscription under a subscriptions map within preferences
        @SuppressWarnings("unchecked")
        Map<String, Object> subscriptions = (Map<String, Object>) preferences.computeIfAbsent(
                "subscriptions", k -> new ConcurrentHashMap<>());
        Map<String, Object> channelConfig = new HashMap<>();
        channelConfig.put("enabled", true);
        channelConfig.put("subscribedAt", LocalDateTime.now());
        if (config != null) {
            channelConfig.putAll(config);
        }
        subscriptions.put(channel, channelConfig);

        log.info("用户已订阅通知频道: userId={}, channel={}", userId, channel);
    }

    @Override
    public void unsubscribe(Long userId, String channel) {
        Map<String, Object> preferences = userPreferences.get(userId);
        if (preferences != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> subscriptions = (Map<String, Object>) preferences.get("subscriptions");
            if (subscriptions != null) {
                subscriptions.remove(channel);
                log.info("用户已取消订阅通知频道: userId={}, channel={}", userId, channel);
                return;
            }
        }
        log.warn("取消订阅失败，未找到订阅记录: userId={}, channel={}", userId, channel);
    }

    @Override
    public Map<String, Object> getNotificationPreferences(Long userId) {
        return userPreferences.getOrDefault(userId, getDefaultPreferences());
    }

    @Override
    public void updateNotificationPreferences(Long userId, Map<String, Object> preferences) {
        userPreferences.put(userId, preferences);
    }

    /**
     * 创建SSE连接
     */
    public SseEmitter createConnection(Long userId) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L); // 30分钟超时

        emitter.onCompletion(() -> {
            removeEmitter(userId, emitter);
        });

        emitter.onTimeout(() -> {
            removeEmitter(userId, emitter);
        });

        userEmitters.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        // 发送未读通知数
        Map<String, Object> initialData = new HashMap<>();
        initialData.put("unreadCount", getUnreadCount(userId));

        try {
            emitter.send(SseEmitter.event()
                    .name("initial")
                    .data(initialData));
        } catch (IOException e) {
            log.error("发送初始数据失败", e);
        }

        return emitter;
    }

    private void pushToUser(Long userId, Map<String, Object> notification) {
        // 优先 WebSocket 推送
        if (wsService != null) {
            try {
                wsService.pushNotification(userId, notification);
            } catch (Exception e) {
                log.warn("WebSocket推送失败，降级SSE: userId={}", userId);
            }
        }

        // SSE 降级推送
        List<SseEmitter> emitters = userEmitters.get(userId);
        if (emitters == null) return;

        Iterator<SseEmitter> iterator = emitters.iterator();
        while (iterator.hasNext()) {
            SseEmitter emitter = iterator.next();
            try {
                emitter.send(SseEmitter.event()
                        .name("notification")
                        .data(notification));
            } catch (IOException e) {
                iterator.remove();
                log.warn("移除失效的SSE连接: 用户={}", userId);
            }
        }
    }

    private void removeEmitter(Long userId, SseEmitter emitter) {
        List<SseEmitter> emitters = userEmitters.get(userId);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) {
                userEmitters.remove(userId);
            }
        }
    }

    private void checkNotificationRules(Long userId, Map<String, Object> notification) {
        String type = (String) notification.get("type");
        if (type == null) return;

        // 检查用户偏好：是否静默该类型通知
        Map<String, Object> prefs = userPreferences.get(userId);
        if (prefs != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> muted = (Map<String, Object>) prefs.get("mutedTypes");
            if (muted != null && Boolean.TRUE.equals(muted.get(type))) {
                notification.put("muted", true);
                log.debug("通知已静默: userId={}, type={}", userId, type);
                return;
            }
        }

        // 聚合检查：同类型通知在1分钟内超过5条则标记为聚合
        LocalDateTime oneMinuteAgo = LocalDateTime.now().minusMinutes(1);
        Long recentSameType = notificationMapper.selectCount(new QueryWrapper<Notification>()
                .eq("user_id", userId)
                .eq("type", type)
                .eq("deleted", 0)
                .ge("created_at", oneMinuteAgo));
        if (recentSameType != null && recentSameType > 5) {
            notification.put("aggregated", true);
            log.debug("通知已聚合: userId={}, type={}, recentCount={}", userId, type, recentSameType);
        }
    }

    private Map<String, Object> toPayload(Notification notification) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", notification.getId());
        payload.put("userId", notification.getUserId());
        payload.put("type", notification.getType());
        payload.put("title", notification.getTitle());
        payload.put("content", notification.getContent());
        payload.put("data", notification.getData());
        payload.put("read", Boolean.TRUE.equals(notification.getIsRead()));
        payload.put("createdAt", notification.getCreatedAt());
        return payload;
    }

    private String generateNotificationTitle(String entityType, String event, Map<String, Object> eventData) {
        switch (entityType) {
            case "project":
                if ("created".equals(event)) {
                    return "新项目创建";
                } else if ("updated".equals(event)) {
                    return "项目更新";
                } else if ("completed".equals(event)) {
                    return "项目完成";
                }
                break;
            case "task":
                if ("assigned".equals(event)) {
                    return "新任务分配";
                } else if ("completed".equals(event)) {
                    return "任务完成";
                }
                break;
            case "client":
                if ("created".equals(event)) {
                    return "新客户创建";
                }
                break;
        }
        return "系统通知";
    }

    private String generateNotificationContent(String entityType, String event, Map<String, Object> eventData, Map<String, Object> config) {
        String title = generateNotificationTitle(entityType, event, eventData);
        String entityName = eventData != null ? (String) eventData.getOrDefault("name", "") : "";

        // 根据配置中的模板生成内容
        if (config != null && config.containsKey("template")) {
            String template = (String) config.get("template");
            return template.replace("{title}", title)
                           .replace("{entityType}", entityType)
                           .replace("{event}", event)
                           .replace("{name}", entityName);
        }

        // 默认内容：基于实体类型和事件生成
        if (!entityName.isEmpty()) {
            return title + "：" + entityName;
        }
        return "您有新的" + title;
    }

    private Map<String, Object> getDefaultPreferences() {
        Map<String, Object> preferences = new HashMap<>();
        preferences.put("email", true);
        preferences.put("push", true);
        preferences.put("sound", true);
        preferences.put("desktop", true);
        preferences.put("frequency", "realtime"); // realtime, hourly, daily
        return preferences;
    }
}
