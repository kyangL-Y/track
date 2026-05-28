package com.projectpilot.service;

import com.projectpilot.entity.Notification;
import com.projectpilot.mapper.NotificationMapper;
import com.projectpilot.service.impl.SmartNotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SmartNotificationServiceImplTest {

    private SmartNotificationServiceImpl notificationService;

    @Mock
    private NotificationMapper notificationMapper;

    private final ConcurrentHashMap<Long, List<Notification>> store = new ConcurrentHashMap<>();
    private final AtomicLong idSeq = new AtomicLong(1);

    @BeforeEach
    void setUp() {
        notificationService = new SmartNotificationServiceImpl();
        setField(notificationService, "notificationMapper", notificationMapper);

        doAnswer(invocation -> {
            Notification n = invocation.getArgument(0);
            if (n.getId() == null) {
                n.setId(idSeq.getAndIncrement());
            }
            if (n.getCreatedAt() == null) {
                n.setCreatedAt(LocalDateTime.now());
            }
            store.computeIfAbsent(n.getUserId(), k -> new ArrayList<>()).add(0, n);
            return 1;
        }).when(notificationMapper).insert(any(Notification.class));

        when(notificationMapper.countUnread(anyLong())).thenAnswer(invocation -> {
            Long userId = invocation.getArgument(0);
            List<Notification> list = store.getOrDefault(userId, List.of());
            return (int) list.stream()
                    .filter(n -> !Boolean.TRUE.equals(n.getIsRead()))
                    .count();
        });

        when(notificationMapper.selectPage(any(), any())).thenAnswer(invocation -> {
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<Notification> page = invocation.getArgument(0);
            long current = page.getCurrent(); // 1-based
            long size = page.getSize();

            Long userId = store.keySet().stream().findFirst().orElse(null);
            List<Notification> list = userId == null ? List.of() : store.getOrDefault(userId, List.of());
            int from = (int) ((current - 1) * size);
            int to = (int) Math.min(from + size, list.size());
            List<Notification> records = from >= list.size() ? List.of() : list.subList(from, to);

            com.baomidou.mybatisplus.extension.plugins.pagination.Page<Notification> result =
                    new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size);
            result.setRecords(new ArrayList<>(records));
            return result;
        });

        when(notificationMapper.update(any(), any())).thenAnswer(invocation -> {
            store.values().forEach(list -> list.forEach(n -> n.setIsRead(true)));
            return 1;
        });
    }

    @Test
    void sendNotification_success() {
        notificationService.sendNotification(1L, "task", "新任务", "内容", Map.of());
        assertEquals(1, notificationService.getUnreadCount(1L));
    }

    @Test
    void markAsRead_success() {
        notificationService.sendNotification(1L, "task", "标题", "内容", Map.of());
        List<Map<String, Object>> list = notificationService.getUserNotifications(1L, 0, 10);
        assertFalse(list.isEmpty());
        notificationService.markAsRead(Long.valueOf(String.valueOf(list.get(0).get("id"))));
        assertEquals(0, notificationService.getUnreadCount(1L));
    }

    @Test
    void batchSendNotifications() {
        notificationService.batchSendNotifications(List.of(1L, 2L, 3L), "info", "批量", "内容", Map.of());
        assertEquals(1, notificationService.getUnreadCount(1L));
        assertEquals(1, notificationService.getUnreadCount(2L));
        assertEquals(1, notificationService.getUnreadCount(3L));
    }

    @Test
    void getUserNotifications_pagination() {
        for (int i = 0; i < 5; i++) {
            notificationService.sendNotification(1L, "info", "标题" + i, "内容", Map.of());
        }
        List<Map<String, Object>> page1 = notificationService.getUserNotifications(1L, 0, 3);
        List<Map<String, Object>> page2 = notificationService.getUserNotifications(1L, 1, 3);
        assertEquals(3, page1.size());
        assertEquals(2, page2.size());
    }

    @Test
    void getUserNotifications_emptyUser() {
        List<Map<String, Object>> list = notificationService.getUserNotifications(999L, 0, 10);
        assertTrue(list.isEmpty());
    }

    @Test
    void getUserNotifications_outOfRange() {
        notificationService.sendNotification(1L, "info", "标题", "内容", Map.of());
        List<Map<String, Object>> list = notificationService.getUserNotifications(1L, 10, 10);
        assertTrue(list.isEmpty());
    }

    @Test
    void getUnreadCount_noNotifications() {
        assertEquals(0, notificationService.getUnreadCount(999L));
    }

    @Test
    void createNotificationRule_andHandleEvent() {
        notificationService.createNotificationRule(1L, "project", "created", Map.of());
        notificationService.handleEvent("project", 100L, "created", Map.of("name", "TestProject"));
        assertEquals(1, notificationService.getUnreadCount(1L));
    }

    @Test
    void handleEvent_noMatchingRules() {
        notificationService.handleEvent("task", 1L, "deleted", Map.of());
        assertEquals(0, notificationService.getUnreadCount(1L));
    }

    @Test
    void subscribe_and_unsubscribe() {
        notificationService.subscribe(1L, "project_updates", Map.of("priority", "high"));
        Map<String, Object> prefs = notificationService.getNotificationPreferences(1L);
        assertNotNull(prefs.get("subscriptions"));

        notificationService.unsubscribe(1L, "project_updates");
    }

    @Test
    void getNotificationPreferences_defaults() {
        Map<String, Object> prefs = notificationService.getNotificationPreferences(999L);
        assertEquals(true, prefs.get("email"));
        assertEquals(true, prefs.get("push"));
        assertEquals("realtime", prefs.get("frequency"));
    }

    @Test
    void updateNotificationPreferences() {
        Map<String, Object> newPrefs = Map.of("email", false, "push", true, "frequency", "daily");
        notificationService.updateNotificationPreferences(1L, newPrefs);
        Map<String, Object> result = notificationService.getNotificationPreferences(1L);
        assertEquals(false, result.get("email"));
        assertEquals("daily", result.get("frequency"));
    }

    private static void setField(Object target, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
