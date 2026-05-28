package com.projectpilot.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 认证基础表初始化（roles/users）。
 * 兼容未执行完整 SQL 初始化脚本的环境，避免登录接口因缺表报 500。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthSchemaInitializer {

    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_PASSWORD = "Admin@123456";
    private static final String DEFAULT_ADMIN_EMAIL = "admin@projectpilot.local";

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    @Value("${auth.bootstrap.dev-force-admin-password:false}")
    private boolean forceAdminPasswordOnStartup;

    @PostConstruct
    public void initialize() {
        try {
            createRolesTableIfMissing();
            createUsersTableIfMissing();
            seedDefaultRolesIfEmpty();
            seedDefaultAdminIfMissing();
            resetDefaultAdminPasswordIfEnabled();
            log.info("认证基础表初始化完成");
        } catch (Exception exception) {
            if (isDatabaseConnectionFailure(exception)) {
                log.warn("认证基础表初始化跳过：数据库连接不可用（{}）", getRootCauseMessage(exception));
                return;
            }
            log.warn("认证基础表初始化跳过: {}", getRootCauseMessage(exception));
        }
    }

    private void createRolesTableIfMissing() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS roles (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '角色ID',
                    name VARCHAR(100) NOT NULL COMMENT '角色名称',
                    description TEXT COMMENT '角色描述',
                    permission_type VARCHAR(50) DEFAULT 'custom' COMMENT '权限类型：all=全部权限，custom=自定义权限',
                    permissions JSON COMMENT '权限列表（JSON格式）',
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                    deleted TINYINT DEFAULT 0 COMMENT '软删除标记'
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表'
                """);
    }

    private void createUsersTableIfMissing() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
                    username VARCHAR(100) NOT NULL UNIQUE COMMENT '用户名',
                    password VARCHAR(255) NOT NULL COMMENT '密码（BCrypt加密）',
                    nickname VARCHAR(100) COMMENT '昵称',
                    email VARCHAR(100) UNIQUE COMMENT '邮箱',
                    avatar VARCHAR(255) COMMENT '头像URL',
                    role_id BIGINT COMMENT '角色ID',
                    is_super_admin TINYINT DEFAULT 0 COMMENT '是否超级管理员：0=否，1=是',
                    status TINYINT DEFAULT 1 COMMENT '状态：0=禁用，1=启用',
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                    deleted TINYINT DEFAULT 0 COMMENT '软删除标记',
                    INDEX idx_username (username),
                    INDEX idx_email (email),
                    INDEX idx_role_id (role_id),
                    INDEX idx_is_super_admin (is_super_admin),
                    CONSTRAINT fk_users_role_id FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE SET NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表'
                """);
    }

    private void seedDefaultRolesIfEmpty() {
        Integer roleCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roles WHERE deleted = 0",
                Integer.class
        );
        if (roleCount != null && roleCount > 0) {
            return;
        }

        jdbcTemplate.update(
                "INSERT INTO roles (name, description, permission_type, permissions) VALUES (?, ?, ?, CAST(? AS JSON))",
                "管理员",
                "系统管理员，拥有所有权限",
                "all",
                "[\"*\"]"
        );
        jdbcTemplate.update(
                "INSERT INTO roles (name, description, permission_type, permissions) VALUES (?, ?, ?, CAST(? AS JSON))",
                "销售经理",
                "销售团队管理者",
                "custom",
                "[\"leads.*\",\"persons.*\",\"quotes.*\",\"activities.*\",\"clients.*\"]"
        );
        jdbcTemplate.update(
                "INSERT INTO roles (name, description, permission_type, permissions) VALUES (?, ?, ?, CAST(? AS JSON))",
                "销售员",
                "普通销售人员",
                "custom",
                "[\"leads.view\",\"leads.create\",\"leads.edit\",\"persons.view\",\"quotes.view\",\"quotes.create\"]"
        );
        jdbcTemplate.update(
                "INSERT INTO roles (name, description, permission_type, permissions) VALUES (?, ?, ?, CAST(? AS JSON))",
                "项目经理",
                "项目管理人员",
                "custom",
                "[\"projects.*\",\"clients.*\",\"knowledge.*\"]"
        );
    }

    private void seedDefaultAdminIfMissing() {
        Integer adminCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ? AND deleted = 0",
                Integer.class,
                DEFAULT_ADMIN_USERNAME
        );
        if (adminCount != null && adminCount > 0) {
            return;
        }

        Long adminRoleId = jdbcTemplate.query(
                "SELECT id FROM roles WHERE name = ? AND deleted = 0 ORDER BY id ASC LIMIT 1",
                rs -> rs.next() ? rs.getLong(1) : null,
                "管理员"
        );
        if (adminRoleId == null) {
            adminRoleId = jdbcTemplate.query(
                    "SELECT id FROM roles WHERE deleted = 0 ORDER BY id ASC LIMIT 1",
                    rs -> rs.next() ? rs.getLong(1) : null
            );
        }

        String encodedPassword = passwordEncoder.encode(DEFAULT_ADMIN_PASSWORD);
        jdbcTemplate.update(
                """
                INSERT INTO users (username, password, nickname, email, role_id, is_super_admin, status, deleted)
                VALUES (?, ?, ?, ?, ?, 1, 1, 0)
                """,
                DEFAULT_ADMIN_USERNAME,
                encodedPassword,
                "系统管理员",
                DEFAULT_ADMIN_EMAIL,
                adminRoleId
        );
        log.warn("检测到 admin 账号缺失，已创建默认管理员账号: {} / {}", DEFAULT_ADMIN_USERNAME, DEFAULT_ADMIN_PASSWORD);
    }

    private void resetDefaultAdminPasswordIfEnabled() {
        if (!forceAdminPasswordOnStartup) {
            return;
        }

        String currentPasswordHash = jdbcTemplate.query(
                "SELECT password FROM users WHERE username = ? AND deleted = 0 ORDER BY id ASC LIMIT 1",
                rs -> rs.next() ? rs.getString(1) : null,
                DEFAULT_ADMIN_USERNAME
        );
        if (currentPasswordHash == null || passwordEncoder.matches(DEFAULT_ADMIN_PASSWORD, currentPasswordHash)) {
            return;
        }

        jdbcTemplate.update(
                """
                UPDATE users
                SET password = ?, updated_at = CURRENT_TIMESTAMP
                WHERE username = ? AND deleted = 0
                """,
                passwordEncoder.encode(DEFAULT_ADMIN_PASSWORD),
                DEFAULT_ADMIN_USERNAME
        );
        log.warn(
                "开发环境已重置管理员密码: {} / {}（可通过 auth.bootstrap.dev-force-admin-password=false 关闭）",
                DEFAULT_ADMIN_USERNAME,
                DEFAULT_ADMIN_PASSWORD
        );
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
