package com.projectpilot.service;

public interface AuditLogService {
    void log(Long userId, String username, String action, String entityType, Long entityId, String detail, String ip, String userAgent);
}
