package com.projectpilot.service.impl;

import com.projectpilot.entity.AuditLog;
import com.projectpilot.mapper.AuditLogMapper;
import com.projectpilot.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogMapper auditLogMapper;

    @Async
    @Override
    public void log(Long userId, String username, String action, String entityType, Long entityId, String detail, String ip, String userAgent) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setUserId(userId);
            auditLog.setUsername(username);
            auditLog.setAction(action);
            auditLog.setEntityType(entityType);
            auditLog.setEntityId(entityId);
            auditLog.setDetail(detail);
            auditLog.setIpAddress(ip);
            auditLog.setUserAgent(userAgent);
            auditLogMapper.insert(auditLog);
        } catch (Exception e) {
            log.error("审计日志写入失败: action={}, entity={}/{}", action, entityType, entityId, e);
        }
    }
}
