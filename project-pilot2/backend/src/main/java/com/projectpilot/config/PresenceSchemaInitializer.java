package com.projectpilot.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.SQLException;

@Slf4j
@Component
@RequiredArgsConstructor
public class PresenceSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void initialize() {
        try {
            createPresenceSessionsTable();
            createCrdtOperationsTable();
            log.info("实时协作核心表初始化完成");
        } catch (Exception exception) {
            if (isDatabaseConnectionFailure(exception)) {
                log.warn("实时协作核心表初始化跳过：数据库连接不可用（{}）", getRootCauseMessage(exception));
                return;
            }
            log.warn("实时协作核心表初始化跳过: {}", getRootCauseMessage(exception));
        }
    }

    private void createPresenceSessionsTable() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS presence_sessions (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    user_id BIGINT NOT NULL,
                    session_id VARCHAR(128) NOT NULL COMMENT 'WebSocket会话ID',
                    entity_type VARCHAR(50) NOT NULL COMMENT '实体类型: document/table',
                    entity_id BIGINT NOT NULL COMMENT '实体ID',
                    cursor_position JSON COMMENT '光标位置信息',
                    selection JSON COMMENT '选择范围',
                    last_seen DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    INDEX idx_presence_entity (entity_type, entity_id),
                    INDEX idx_presence_user (user_id),
                    INDEX idx_presence_last_seen (last_seen)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线会话'
                """);
    }

    private void createCrdtOperationsTable() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS crdt_operations (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    entity_type VARCHAR(50) NOT NULL,
                    entity_id BIGINT NOT NULL,
                    operation_id VARCHAR(100) NOT NULL COMMENT 'CRDT操作ID',
                    operation_type VARCHAR(50) NOT NULL COMMENT '操作类型',
                    operation_data JSON NOT NULL COMMENT '操作数据',
                    timestamp BIGINT NOT NULL COMMENT '逻辑时间戳',
                    author_id BIGINT NOT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_crdt_entity (entity_type, entity_id),
                    INDEX idx_crdt_timestamp (timestamp),
                    UNIQUE KEY uk_crdt_operation (operation_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CRDT操作日志'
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
