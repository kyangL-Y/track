package com.projectpilot.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmartTablePermissionSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void initialize() {
        try {
            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS smart_table_members (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        table_id BIGINT NOT NULL,
                        user_id BIGINT NOT NULL,
                        permission VARCHAR(20) NOT NULL DEFAULT 'view',
                        invited_by BIGINT NOT NULL,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        UNIQUE KEY uk_smart_table_members_table_user (table_id, user_id),
                        INDEX idx_smart_table_members_table_id (table_id),
                        INDEX idx_smart_table_members_user_id (user_id),
                        INDEX idx_smart_table_members_invited_by (invited_by),
                        FOREIGN KEY (table_id) REFERENCES smart_tables(id) ON DELETE CASCADE,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                        FOREIGN KEY (invited_by) REFERENCES users(id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格查看成员';
                    """);
            log.info("智能表格权限表初始化完成");
        } catch (Exception e) {
            if (isDatabaseConnectionFailure(e)) {
                log.warn("智能表格权限表初始化跳过：数据库连接不可用（{}）", getRootCauseMessage(e));
                return;
            }
            log.warn("智能表格权限表初始化跳过（依赖表可能尚未创建）: {}", getRootCauseMessage(e));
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

    private String getRootCauseMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }
}
