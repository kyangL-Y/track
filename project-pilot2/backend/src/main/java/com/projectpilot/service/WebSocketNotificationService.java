package com.projectpilot.service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class WebSocketNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public void pushNotification(Long userId, Map<String, Object> notification) {
        messagingTemplate.convertAndSend("/topic/notifications/" + userId, notification);
    }

    public void pushPresenceUpdate(String entityType, Long entityId, Object data) {
        messagingTemplate.convertAndSend("/topic/presence/" + entityType + "/" + entityId, data);
    }

    public void pushEntityUpdate(String entityType, Long entityId, Object data) {
        messagingTemplate.convertAndSend("/topic/entity/" + entityType + "/" + entityId, data);
    }
}
