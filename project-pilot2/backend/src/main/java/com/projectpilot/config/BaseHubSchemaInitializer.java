package com.projectpilot.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * BaseHub 模块基础表初始化。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BaseHubSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void initialize() {
        try {
            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_bases (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        name VARCHAR(120) NOT NULL,
                        description VARCHAR(500) NULL,
                        icon VARCHAR(80) NULL,
                        visibility VARCHAR(20) NOT NULL DEFAULT 'private',
                        owner_id BIGINT NOT NULL,
                        archived TINYINT NOT NULL DEFAULT 0,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        INDEX idx_bh_bases_owner_id (owner_id),
                        CONSTRAINT fk_bh_bases_owner FOREIGN KEY (owner_id) REFERENCES users(id)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 工作区';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_base_members (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        base_id BIGINT NOT NULL,
                        user_id BIGINT NOT NULL,
                        role VARCHAR(20) NOT NULL DEFAULT 'viewer',
                        invited_by BIGINT NOT NULL,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        UNIQUE KEY uk_bh_base_members_base_user (base_id, user_id),
                        INDEX idx_bh_base_members_base_id (base_id),
                        INDEX idx_bh_base_members_user_id (user_id),
                        CONSTRAINT fk_bh_base_members_base FOREIGN KEY (base_id) REFERENCES bh_bases(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_base_members_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_base_members_invited_by FOREIGN KEY (invited_by) REFERENCES users(id)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub Base 成员';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_tables (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        base_id BIGINT NOT NULL,
                        name VARCHAR(120) NOT NULL,
                        kind VARCHAR(30) NOT NULL DEFAULT 'grid',
                        order_index INT NOT NULL DEFAULT 1,
                        default_view_id BIGINT NULL,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        INDEX idx_bh_tables_base_id (base_id),
                        CONSTRAINT fk_bh_tables_base FOREIGN KEY (base_id) REFERENCES bh_bases(id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 数据表';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_views (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        base_id BIGINT NOT NULL,
                        table_id BIGINT NOT NULL,
                        name VARCHAR(120) NOT NULL,
                        view_type VARCHAR(30) NOT NULL DEFAULT 'grid',
                        is_default_view TINYINT NOT NULL DEFAULT 0,
                        config_json JSON NULL,
                        order_index INT NOT NULL DEFAULT 1,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        INDEX idx_bh_views_table_id (table_id),
                        CONSTRAINT fk_bh_views_base FOREIGN KEY (base_id) REFERENCES bh_bases(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_views_table FOREIGN KEY (table_id) REFERENCES bh_tables(id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 视图';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_fields (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        base_id BIGINT NOT NULL,
                        table_id BIGINT NOT NULL,
                        name VARCHAR(120) NOT NULL,
                        field_key VARCHAR(120) NOT NULL,
                        field_type VARCHAR(40) NOT NULL DEFAULT 'text',
                        config_json JSON NULL,
                        required TINYINT NOT NULL DEFAULT 0,
                        is_primary_field TINYINT NOT NULL DEFAULT 0,
                        description VARCHAR(500) NULL,
                        order_index INT NOT NULL DEFAULT 1,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        UNIQUE KEY uk_bh_fields_table_key (table_id, field_key),
                        INDEX idx_bh_fields_table_id (table_id),
                        CONSTRAINT fk_bh_fields_base FOREIGN KEY (base_id) REFERENCES bh_bases(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_fields_table FOREIGN KEY (table_id) REFERENCES bh_tables(id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 字段';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_records (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        base_id BIGINT NOT NULL,
                        table_id BIGINT NOT NULL,
                        display_value VARCHAR(255) NULL,
                        sort_order INT NOT NULL DEFAULT 1,
                        created_by BIGINT NOT NULL,
                        updated_by BIGINT NOT NULL,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        INDEX idx_bh_records_table_id (table_id),
                        INDEX idx_bh_records_created_by (created_by),
                        CONSTRAINT fk_bh_records_base FOREIGN KEY (base_id) REFERENCES bh_bases(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_records_table FOREIGN KEY (table_id) REFERENCES bh_tables(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_records_created_by FOREIGN KEY (created_by) REFERENCES users(id),
                        CONSTRAINT fk_bh_records_updated_by FOREIGN KEY (updated_by) REFERENCES users(id)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 记录';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_record_cells (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        base_id BIGINT NOT NULL,
                        table_id BIGINT NOT NULL,
                        record_id BIGINT NOT NULL,
                        field_id BIGINT NOT NULL,
                        value_text TEXT NULL,
                        value_json JSON NULL,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        UNIQUE KEY uk_bh_record_cells_record_field (record_id, field_id),
                        INDEX idx_bh_record_cells_table_id (table_id),
                        INDEX idx_bh_record_cells_field_id (field_id),
                        CONSTRAINT fk_bh_record_cells_base FOREIGN KEY (base_id) REFERENCES bh_bases(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_cells_table FOREIGN KEY (table_id) REFERENCES bh_tables(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_cells_record FOREIGN KEY (record_id) REFERENCES bh_records(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_cells_field FOREIGN KEY (field_id) REFERENCES bh_fields(id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 单元格值';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_record_comments (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        base_id BIGINT NOT NULL,
                        table_id BIGINT NOT NULL,
                        record_id BIGINT NOT NULL,
                        parent_id BIGINT NULL,
                        user_id BIGINT NOT NULL,
                        content TEXT NOT NULL,
                        mentions JSON NULL,
                        created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        deleted TINYINT DEFAULT 0,
                        INDEX idx_bh_record_comments_record_id (record_id),
                        INDEX idx_bh_record_comments_parent_id (parent_id),
                        INDEX idx_bh_record_comments_user_id (user_id),
                        CONSTRAINT fk_bh_record_comments_base FOREIGN KEY (base_id) REFERENCES bh_bases(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_comments_table FOREIGN KEY (table_id) REFERENCES bh_tables(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_comments_record FOREIGN KEY (record_id) REFERENCES bh_records(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_comments_parent FOREIGN KEY (parent_id) REFERENCES bh_record_comments(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_comments_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 记录评论';
                    """);

            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS bh_record_comment_reads (
                        id BIGINT PRIMARY KEY AUTO_INCREMENT,
                        comment_id BIGINT NOT NULL,
                        user_id BIGINT NOT NULL,
                        read_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE KEY uk_bh_record_comment_reads_comment_user (comment_id, user_id),
                        INDEX idx_bh_record_comment_reads_user_id (user_id),
                        CONSTRAINT fk_bh_record_comment_reads_comment FOREIGN KEY (comment_id) REFERENCES bh_record_comments(id) ON DELETE CASCADE,
                        CONSTRAINT fk_bh_record_comment_reads_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BaseHub 评论已读关系';
                    """);

            log.info("BaseHub 基础表初始化完成");
        } catch (Exception e) {
            if (isDatabaseConnectionFailure(e)) {
                log.warn("BaseHub 基础表初始化跳过：数据库连接不可用（{}）", getRootCauseMessage(e));
                return;
            }
            log.warn("BaseHub 基础表初始化跳过: {}", getRootCauseMessage(e));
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
