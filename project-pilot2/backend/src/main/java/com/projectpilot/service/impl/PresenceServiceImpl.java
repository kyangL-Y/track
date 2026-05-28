package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.PresenceSession;
import com.projectpilot.mapper.PresenceSessionMapper;
import com.projectpilot.service.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PresenceServiceImpl extends ServiceImpl<PresenceSessionMapper, PresenceSession> implements PresenceService {

    private final PresenceSessionMapper presenceMapper;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    // 活跃会话缓存
    private final Map<String, PresenceSession> activeSessions = new ConcurrentHashMap<>();
    private final AtomicBoolean cleanupDatabaseUnavailableLogged = new AtomicBoolean(false);

    @Override
    public void updatePresence(Long userId, String sessionId, String entityType, Long entityId, Map<String, Object> cursor) {
        PresenceSession session = activeSessions.get(sessionId);

        if (session == null) {
            // 查找现有会话
            LambdaQueryWrapper<PresenceSession> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(PresenceSession::getSessionId, sessionId);
            session = presenceMapper.selectOne(wrapper);
        }

        if (session == null) {
            // 创建新会话
            session = new PresenceSession();
            session.setUserId(userId);
            session.setSessionId(sessionId);
            session.setEntityType(entityType);
            session.setEntityId(entityId);
            session.setCursorPosition(cursor);
            session.setLastSeen(LocalDateTime.now());

            presenceMapper.insert(session);
        } else {
            // 更新现有会话
            LambdaUpdateWrapper<PresenceSession> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(PresenceSession::getSessionId, sessionId)
                   .set(PresenceSession::getEntityType, entityType)
                   .set(PresenceSession::getEntityId, entityId)
                   .set(PresenceSession::getCursorPosition, cursor)
                   .set(PresenceSession::getLastSeen, LocalDateTime.now());

            presenceMapper.update(null, wrapper);
        }

        activeSessions.put(sessionId, session);

        // 广播更新
        broadcastPresenceUpdate(entityType, entityId);
    }

    @Override
    public List<Map<String, Object>> getEntityPresence(String entityType, Long entityId) {
        List<PresenceSession> sessions = presenceMapper.selectActiveSessions(entityType, entityId);

        return sessions.stream().map(session -> {
            Map<String, Object> user = new HashMap<>();
            user.put("userId", session.getUserId());
            user.put("sessionId", session.getSessionId());
            user.put("cursor", session.getCursorPosition());
            user.put("selection", session.getSelection());
            user.put("lastSeen", session.getLastSeen());
            return user;
        }).collect(Collectors.toList());
    }

    @Override
    public void userLeave(String sessionId) {
        PresenceSession session = activeSessions.remove(sessionId);
        if (session != null) {
            presenceMapper.deleteById(session.getId());
            broadcastPresenceUpdate(session.getEntityType(), session.getEntityId());
        }
    }

    @Scheduled(fixedRate = 30000) // 每30秒执行一次
    @Override
    public void cleanupExpiredSessions() {
        try {
            LocalDateTime cutoff = LocalDateTime.now().minusSeconds(30);

            LambdaQueryWrapper<PresenceSession> wrapper = new LambdaQueryWrapper<>();
            wrapper.lt(PresenceSession::getLastSeen, cutoff);

            List<PresenceSession> expiredSessions = presenceMapper.selectList(wrapper);

            if (cleanupDatabaseUnavailableLogged.compareAndSet(true, false)) {
                log.info("Presence 会话清理已在数据库恢复后重新开始执行");
            }

            for (PresenceSession session : expiredSessions) {
                activeSessions.remove(session.getSessionId());
                presenceMapper.deleteById(session.getId());
                broadcastPresenceUpdate(session.getEntityType(), session.getEntityId());
            }
        } catch (RuntimeException e) {
            if (isDatabaseConnectionFailure(e) || isPresenceTableMissing(e)) {
                if (cleanupDatabaseUnavailableLogged.compareAndSet(false, true)) {
                    log.warn("Presence 会话清理已跳过：依赖表暂不可用（{}）", getRootCauseMessage(e));
                } else {
                    log.debug("Presence 会话清理继续跳过：依赖表仍不可用（{}）", getRootCauseMessage(e));
                }
                return;
            }
            throw e;
        }
    }

    @Override
    public List<PresenceSession> getUserPresence(Long userId) {
        return presenceMapper.selectByUserId(userId);
    }

    private void broadcastPresenceUpdate(String entityType, Long entityId) {
        try {
            List<Map<String, Object>> onlineUsers = getEntityPresence(entityType, entityId);
            messagingTemplate.convertAndSend(
                    "/topic/presence/" + entityType + "/" + entityId,
                    onlineUsers);
        } catch (Exception e) {
            log.warn("WebSocket presence broadcast failed: {}/{}", entityType, entityId, e);
        }
    }

    private boolean isDatabaseConnectionFailure(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof CannotGetJdbcConnectionException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private boolean isPresenceTableMissing(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof BadSqlGrammarException && messageContainsMissingPresenceTable(current.getMessage())) {
                return true;
            }
            if (messageContainsMissingPresenceTable(current.getMessage())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private boolean messageContainsMissingPresenceTable(String message) {
        if (message == null) {
            return false;
        }
        String normalized = message.toLowerCase(Locale.ROOT);
        return normalized.contains("presence_sessions")
                && (normalized.contains("doesn't exist")
                || normalized.contains("does not exist")
                || normalized.contains("unknown table")
                || normalized.contains("table"));
    }

    private String getRootCauseMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }
}
