package com.projectpilot.config;

import jakarta.annotation.PostConstruct;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KnowledgeSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void initialize() {
        try {
            createCoreTables();
            createOptionalTables();
            seedStarterKnowledgeIfNeeded();
            log.info("知识库核心表初始化完成");
        } catch (Exception exception) {
            if (isDatabaseConnectionFailure(exception)) {
                log.warn("知识库表初始化跳过：数据库连接不可用（{}）", getRootCauseMessage(exception));
                return;
            }
            log.warn("知识库表初始化跳过: {}", getRootCauseMessage(exception));
        }
    }

    private void createCoreTables() {
        executeStatements(List.of(
            """
            CREATE TABLE IF NOT EXISTS kb_spaces (
                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                name VARCHAR(100) NOT NULL,
                icon VARCHAR(50) DEFAULT 'folder',
                description TEXT,
                access_level ENUM('public','private','team') DEFAULT 'team',
                allow_share TINYINT DEFAULT 1,
                allow_download TINYINT DEFAULT 1,
                tags JSON,
                creator_id BIGINT NOT NULL,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                deleted TINYINT DEFAULT 0,
                INDEX idx_kb_spaces_name (name),
                INDEX idx_kb_spaces_creator_id (creator_id),
                INDEX idx_kb_spaces_access_level (access_level),
                INDEX idx_kb_spaces_deleted (deleted)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库空间表'
            """,
            """
            CREATE TABLE IF NOT EXISTS kb_documents (
                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                space_id BIGINT NOT NULL,
                parent_id BIGINT DEFAULT 0,
                title VARCHAR(200) NOT NULL,
                content LONGTEXT,
                content_html LONGTEXT,
                type TINYINT DEFAULT 1,
                path VARCHAR(500),
                sort_order INT DEFAULT 0,
                view_count INT DEFAULT 0,
                version INT DEFAULT 1,
                creator_id BIGINT NOT NULL,
                last_editor_id BIGINT,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                deleted TINYINT DEFAULT 0,
                INDEX idx_kb_documents_space_id (space_id),
                INDEX idx_kb_documents_parent_id (parent_id),
                INDEX idx_kb_documents_type (type),
                INDEX idx_kb_documents_sort_order (sort_order),
                INDEX idx_kb_documents_deleted (deleted),
                FULLTEXT INDEX ft_kb_documents_content (title, content)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文档表'
            """,
            """
            CREATE TABLE IF NOT EXISTS kb_document_versions (
                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                document_id BIGINT NOT NULL,
                version INT NOT NULL,
                title VARCHAR(200) NOT NULL,
                content LONGTEXT,
                change_log VARCHAR(500),
                creator_id BIGINT NOT NULL,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_kb_document_versions_document_id (document_id),
                INDEX idx_kb_document_versions_version (document_id, version)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档版本历史表'
            """,
            """
            CREATE TABLE IF NOT EXISTS kb_document_tags (
                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                document_id BIGINT NOT NULL,
                tag_name VARCHAR(50) NOT NULL,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_kb_document_tags_document_id (document_id),
                INDEX idx_kb_document_tags_tag_name (tag_name)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档标签表'
            """
        ));
    }

    private void createOptionalTables() {
        if (tableExists("users")) {
            executeStatements(List.of(
                """
                CREATE TABLE IF NOT EXISTS kb_space_members (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    space_id BIGINT NOT NULL,
                    user_id BIGINT NOT NULL,
                    privilege ENUM('viewer','editor','admin') DEFAULT 'viewer',
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_kb_space_members_space_user (space_id, user_id),
                    INDEX idx_kb_space_members_space_id (space_id),
                    INDEX idx_kb_space_members_user_id (user_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库空间成员表'
                """,
                """
                CREATE TABLE IF NOT EXISTS kb_document_favorites (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    document_id BIGINT NOT NULL,
                    user_id BIGINT NOT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_kb_document_favorites_user_doc (user_id, document_id),
                    INDEX idx_kb_document_favorites_user_id (user_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档收藏表'
                """,
                """
                CREATE TABLE IF NOT EXISTS kb_document_follows (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    user_id BIGINT NOT NULL,
                    document_id BIGINT NOT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_kb_document_follows_user_document (user_id, document_id),
                    INDEX idx_kb_document_follows_user_id (user_id),
                    INDEX idx_kb_document_follows_document_id (document_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档关注表'
                """,
                """
                CREATE TABLE IF NOT EXISTS kb_document_logs (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    document_id BIGINT NOT NULL,
                    space_id BIGINT NOT NULL,
                    user_id BIGINT NOT NULL,
                    action ENUM('create','update','delete','restore') NOT NULL,
                    comment VARCHAR(255),
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_kb_document_logs_document_id (document_id),
                    INDEX idx_kb_document_logs_space_id (space_id),
                    INDEX idx_kb_document_logs_user_id (user_id),
                    INDEX idx_kb_document_logs_created_at (created_at)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档操作日志表'
                """,
                """
                CREATE TABLE IF NOT EXISTS kb_document_comments (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    document_id BIGINT NOT NULL,
                    parent_id BIGINT DEFAULT NULL,
                    user_id BIGINT NOT NULL,
                    content TEXT NOT NULL,
                    quote_text TEXT,
                    position VARCHAR(100),
                    status ENUM('open','resolved') DEFAULT 'open',
                    mentions JSON,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    deleted TINYINT DEFAULT 0,
                    INDEX idx_kb_document_comments_document_id (document_id),
                    INDEX idx_kb_document_comments_parent_id (parent_id),
                    INDEX idx_kb_document_comments_user_id (user_id),
                    INDEX idx_kb_document_comments_status (status)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档评论表'
                """,
                """
                CREATE TABLE IF NOT EXISTS kb_document_templates (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    name VARCHAR(200) NOT NULL,
                    description TEXT,
                    category VARCHAR(50),
                    content LONGTEXT NOT NULL,
                    icon VARCHAR(50) DEFAULT 'file-text',
                    is_public TINYINT DEFAULT 1,
                    creator_id BIGINT NOT NULL,
                    usage_count INT DEFAULT 0,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    deleted TINYINT DEFAULT 0,
                    INDEX idx_kb_document_templates_category (category),
                    INDEX idx_kb_document_templates_creator_id (creator_id),
                    INDEX idx_kb_document_templates_is_public (is_public)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档模板表'
                """
            ));
        } else {
            log.warn("检测不到 users 表，跳过知识库用户相关表初始化");
        }

        if (tableExists("projects")) {
            executeStatements(List.of(
                """
                CREATE TABLE IF NOT EXISTS kb_document_projects (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    document_id BIGINT NOT NULL,
                    project_id BIGINT NOT NULL,
                    relation_type ENUM('reference','template','case_study','lesson_learned') DEFAULT 'reference',
                    description VARCHAR(500),
                    created_by BIGINT NOT NULL,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY uk_kb_document_projects_doc_project (document_id, project_id),
                    INDEX idx_kb_document_projects_project_id (project_id),
                    INDEX idx_kb_document_projects_relation_type (relation_type)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档项目关联表'
                """
            ));
        } else {
            log.warn("检测不到 projects 表，跳过知识库项目关联表初始化");
        }
    }

    private void seedStarterKnowledgeIfNeeded() {
        Integer spaceCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kb_spaces", Integer.class);
        Integer documentCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM kb_documents", Integer.class);
        if (spaceCount == null || documentCount == null || spaceCount > 0 || documentCount > 0) {
            return;
        }

        jdbcTemplate.batchUpdate(
            """
            INSERT INTO kb_spaces (name, icon, description, access_level, creator_id, allow_share, allow_download)
            VALUES (?, ?, ?, ?, ?, 1, 1)
            """,
            List.of(
                new Object[] {"项目管理最佳实践", "management", "收录各类项目管理经验和模板", "team", 1L},
                new Object[] {"客户对接指南", "user", "大客户对接流程和注意事项", "team", 1L},
                new Object[] {"技术文档", "document", "系统使用说明和技术文档", "public", 1L},
                new Object[] {"内部培训资料", "education", "员工培训和学习资料", "private", 1L}
            )
        );

        jdbcTemplate.batchUpdate(
            """
            INSERT INTO kb_documents (space_id, parent_id, title, content, type, sort_order, version, view_count, creator_id)
            VALUES (?, 0, ?, ?, 1, ?, 1, 0, ?)
            """,
            List.of(
                new Object[] {1L, "项目启动检查清单", "# 项目启动检查清单\n\n## 前期准备\n- [ ] 明确项目目标\n- [ ] 确定项目范围\n- [ ] 识别关键干系人\n\n## 资源配置\n- [ ] 组建项目团队\n- [ ] 确认预算\n- [ ] 准备必要工具", 1, 1L},
                new Object[] {1L, "项目复盘模板", "# 项目复盘模板\n\n## 项目概况\n- 项目名称：\n- 项目周期：\n- 项目成员：\n\n## 成功经验\n\n## 遇到的问题\n\n## 改进建议", 2, 1L},
                new Object[] {2L, "大客户首次对接流程", "# 大客户首次对接流程\n\n## 准备阶段\n1. 了解客户背景\n2. 准备公司介绍材料\n3. 制定沟通策略\n\n## 对接阶段\n1. 自我介绍\n2. 了解客户需求\n3. 展示解决方案\n\n## 跟进阶段\n1. 发送会议纪要\n2. 定期跟进\n3. 建立长期联系", 1, 1L},
                new Object[] {2L, "客户需求变更管理", "# 客户需求变更管理\n\n## 变更流程\n1. 接收变更请求\n2. 评估影响范围\n3. 与客户沟通成本\n4. 签订变更确认单\n5. 调整项目计划", 2, 1L}
            )
        );
        log.info("知识库初始示例数据已写入");
    }

    private void executeStatements(List<String> statements) {
        for (String statement : statements) {
            jdbcTemplate.execute(statement);
        }
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
            Integer.class,
            tableName
        );
        return count != null && count > 0;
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
