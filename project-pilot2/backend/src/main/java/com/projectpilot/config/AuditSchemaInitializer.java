package com.projectpilot.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.SQLException;

/**
 * 审计日志表初始化（audit_log）。
 * 兼容未执行完整 SQL 初始化脚本的环境，避免审计异步线程因缺表持续报错。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void initialize() {
        try {
            createAuditLogTableIfMissing();
            log.info("审计日志表初始化完成");
        } catch (Exception exception) {
            if (isDatabaseConnectionFailure(exception)) {
                log.warn("审计日志表初始化跳过：数据库连接不可用（{}）", getRootCauseMessage(exception));
                return;
            }
            log.warn("审计日志表初始化跳过: {}", getRootCauseMessage(exception));
        }
    }

    private void createAuditLogTableIfMissing() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS audit_log (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    user_id BIGINT DEFAULT NULL,
                    username VARCHAR(100) DEFAULT NULL,
                    action VARCHAR(100) NOT NULL,
                    entity_type VARCHAR(50) DEFAULT NULL,
                    entity_id BIGINT DEFAULT NULL,
                    detail TEXT DEFAULT NULL,
                    ip_address VARCHAR(50) DEFAULT NULL,
                    user_agent VARCHAR(500) DEFAULT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_audit_user (user_id),
                    INDEX idx_audit_action (action),
                    INDEX idx_audit_entity (entity_type, entity_id),
                    INDEX idx_audit_time (created_at)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审计日志'
                """);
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

    private String getRootCauseMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        if (current instanceof SQLException sqlException) {
            return sqlException.getMessage();
        }
        return current.getMessage();
    }
}
