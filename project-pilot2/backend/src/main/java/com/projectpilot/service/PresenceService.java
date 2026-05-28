package com.projectpilot.service;

import com.projectpilot.entity.PresenceSession;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface PresenceService extends IService<PresenceSession> {

    /**
     * 更新用户在线状态
     */
    void updatePresence(Long userId, String sessionId, String entityType, Long entityId, Map<String, Object> cursor);

    /**
     * 获取实体的在线用户
     */
    List<Map<String, Object>> getEntityPresence(String entityType, Long entityId);

    /**
     * 用户离开
     */
    void userLeave(String sessionId);

    /**
     * 清理过期会话
     */
    void cleanupExpiredSessions();

    /**
     * 获取用户的所有在线状态
     */
    List<PresenceSession> getUserPresence(Long userId);
}