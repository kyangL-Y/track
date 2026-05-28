-- 10: Document Blocks (块级文档系统)
-- 支持块级编辑、嵌套、引用等高级功能

CREATE TABLE IF NOT EXISTS `document_blocks` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `document_id` BIGINT NOT NULL COMMENT '所属文档ID',
    `type` VARCHAR(50) NOT NULL COMMENT '块类型: paragraph/heading/todo/code/callout/toggle/table/image/embed/database/formula',
    `content` JSON COMMENT '块内容(JSON格式)',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父块ID(支持嵌套)',
    `position` INT DEFAULT 0 COMMENT '同级块中的位置',
    `attributes` JSON COMMENT '块属性(JSON格式)',
    `created_by` BIGINT,
    `updated_by` BIGINT,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX `idx_document_blocks_doc_id` (`document_id`),
    INDEX `idx_document_blocks_parent_id` (`parent_id`),
    INDEX `idx_document_blocks_position` (`document_id`, `parent_id`, `position`),
    FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`parent_id`) REFERENCES `document_blocks`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 块引用表(支持块的跨文档引用)
CREATE TABLE IF NOT EXISTS `document_block_references` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `source_block_id` BIGINT NOT NULL COMMENT '源块ID',
    `target_block_id` BIGINT NOT NULL COMMENT '目标块ID',
    `created_by` BIGINT,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_block_refs_source` (`source_block_id`),
    INDEX `idx_block_refs_target` (`target_block_id`),
    FOREIGN KEY (`source_block_id`) REFERENCES `document_blocks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`target_block_id`) REFERENCES `document_blocks`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 块评论表(支持块级评论和@提及)
CREATE TABLE IF NOT EXISTS `document_block_comments` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `block_id` BIGINT NOT NULL COMMENT '所属块ID',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父评论ID(支持回复)',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `mentions` JSON COMMENT '@提及的用户ID列表',
    `created_by` BIGINT NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX `idx_block_comments_block_id` (`block_id`),
    INDEX `idx_block_comments_parent_id` (`parent_id`),
    INDEX `idx_block_comments_created_by` (`created_by`),
    FOREIGN KEY (`block_id`) REFERENCES `document_blocks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`parent_id`) REFERENCES `document_block_comments`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 11: Advanced SmartTable Fields (高级表格字段)
-- 扩展现有 smart_table_fields 表，添加高级字段类型

-- 为 smart_table_fields 添加新字段类型
ALTER TABLE `smart_tables`
ADD COLUMN `ai_enabled` BOOLEAN DEFAULT FALSE COMMENT '是否启用AI增强',
ADD COLUMN `realtime_enabled` BOOLEAN DEFAULT FALSE COMMENT '是否启用实时协作',
ADD COLUMN `offline_enabled` BOOLEAN DEFAULT TRUE COMMENT '是否支持离线编辑';

-- 创建字段关系表(支持 Relation 字段)
CREATE TABLE IF NOT EXISTS `smart_table_field_relations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `source_table_id` BIGINT NOT NULL COMMENT '源表ID',
    `source_field_id` BIGINT NOT NULL COMMENT '源字段ID',
    `target_table_id` BIGINT NOT NULL COMMENT '目标表ID',
    `target_field_id` BIGINT NOT NULL COMMENT '目标字段ID',
    `relation_type` ENUM('one_to_one', 'one_to_many', 'many_to_many') DEFAULT 'one_to_many',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_field_relations_source` (`source_table_id`, `source_field_id`),
    INDEX `idx_field_relations_target` (`target_table_id`, `target_field_id`),
    FOREIGN KEY (`source_table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`target_table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 创建公式字段缓存表
CREATE TABLE IF NOT EXISTS `smart_table_formula_cache` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `table_id` BIGINT NOT NULL,
    `record_id` BIGINT NOT NULL,
    `field_id` BIGINT NOT NULL,
    `formula` TEXT NOT NULL COMMENT '公式表达式',
    `result` JSON COMMENT '计算结果',
    `error_message` TEXT COMMENT '错误信息',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_formula_cache` (`table_id`, `record_id`, `field_id`),
    INDEX `idx_formula_cache_table` (`table_id`),
    FOREIGN KEY (`table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 12: Workflow Automation (工作流自动化)
-- 为 workflows 表添加执行日志

CREATE TABLE IF NOT EXISTS `workflow_executions` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `workflow_id` BIGINT NOT NULL,
    `trigger_data` JSON COMMENT '触发数据',
    `execution_status` ENUM('running', 'completed', 'failed', 'cancelled') DEFAULT 'running',
    `steps_executed` INT DEFAULT 0 COMMENT '已执行步数',
    `total_steps` INT DEFAULT 0 COMMENT '总步数',
    `result` JSON COMMENT '执行结果',
    `error_message` TEXT COMMENT '错误信息',
    `started_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `completed_at` DATETIME NULL,
    INDEX `idx_workflow_executions_workflow_id` (`workflow_id`),
    INDEX `idx_workflow_executions_status` (`execution_status`),
    FOREIGN KEY (`workflow_id`) REFERENCES `workflows`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 13: AI Assistant (AI助手)
-- AI 对话历史和配置

CREATE TABLE IF NOT EXISTS `ai_conversations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `session_id` VARCHAR(64) NOT NULL COMMENT '会话ID',
    `message_type` ENUM('user', 'assistant', 'system') NOT NULL,
    `content` TEXT NOT NULL COMMENT '消息内容',
    `context` JSON COMMENT '上下文信息(引用的文档、任务等)',
    `tokens_used` INT DEFAULT 0 COMMENT '使用的token数',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_ai_conversations_user_session` (`user_id`, `session_id`),
    INDEX `idx_ai_conversations_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- AI 指令配置
CREATE TABLE IF NOT EXISTS `ai_commands` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `command` VARCHAR(100) NOT NULL COMMENT '命令如 /expand /summarize',
    `description` TEXT COMMENT '命令描述',
    `prompt_template` TEXT NOT NULL COMMENT '提示词模板',
    `enabled` BOOLEAN DEFAULT TRUE,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_ai_commands` (`command`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认AI命令
INSERT INTO `ai_commands` (`command`, `description`, `prompt_template`) VALUES
('/expand', '扩展当前段落', '请扩展以下内容，保持原意并添加更多细节：\n\n{content}'),
('/summarize', '总结选中文本', '请总结以下内容，保持简洁明了：\n\n{content}'),
('/translate', '翻译到指定语言', '请将以下内容翻译成{language}：\n\n{content}'),
('/rewrite', '改写语气', '请将以下内容改写成{tone}语气：\n\n{content}'),
('/generate', '基于上下文生成内容', '基于以下上下文生成关于{topic}的内容：\n\n{context}'),
('/extract-tasks', '提取任务项', '从以下内容中提取所有任务项，以列表形式输出：\n\n{content}');

-- 14: Real-time Collaboration (实时协作)
-- WebSocket 连接和 Presence

CREATE TABLE IF NOT EXISTS `presence_sessions` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `session_id` VARCHAR(128) NOT NULL COMMENT 'WebSocket会话ID',
    `entity_type` VARCHAR(50) NOT NULL COMMENT '实体类型: document/table',
    `entity_id` BIGINT NOT NULL COMMENT '实体ID',
    `cursor_position` JSON COMMENT '光标位置信息',
    `selection` JSON COMMENT '选择范围',
    `last_seen` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_presence_entity` (`entity_type`, `entity_id`),
    INDEX `idx_presence_user` (`user_id`),
    INDEX `idx_presence_last_seen` (`last_seen`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 实时变更日志(CRDT支持)
CREATE TABLE IF NOT EXISTS `crdt_operations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `entity_type` VARCHAR(50) NOT NULL,
    `entity_id` BIGINT NOT NULL,
    `operation_id` VARCHAR(100) NOT NULL COMMENT 'CRDT操作ID',
    `operation_type` VARCHAR(50) NOT NULL COMMENT '操作类型',
    `operation_data` JSON NOT NULL COMMENT '操作数据',
    `timestamp` BIGINT NOT NULL COMMENT '逻辑时间戳',
    `author_id` BIGINT NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_crdt_entity` (`entity_type`, `entity_id`),
    INDEX `idx_crdt_timestamp` (`timestamp`),
    UNIQUE KEY `uk_crdt_operation` (`operation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 15: Project Health Metrics (项目健康度指标)
-- 项目健康度历史记录

CREATE TABLE IF NOT EXISTS `project_health_metrics` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `project_id` BIGINT NOT NULL,
    `health_score` DECIMAL(5,2) NOT NULL COMMENT '健康分 0-100',
    `schedule_adherence` DECIMAL(5,2) COMMENT '进度符合度',
    `budget_utilization` DECIMAL(5,2) COMMENT '预算使用率',
    `team_velocity` DECIMAL(10,2) COMMENT '团队速率',
    `risk_count` INT DEFAULT 0 COMMENT '风险数量',
    `ai_prediction` JSON COMMENT 'AI预测结果',
    `calculated_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_health_metrics_project` (`project_id`),
    INDEX `idx_health_metrics_calculated_at` (`calculated_at`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 16: Client Portal (客户门户)
-- 客户门户访问和权限

CREATE TABLE IF NOT EXISTS `client_portal_tokens` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `client_id` BIGINT NOT NULL,
    `token` VARCHAR(128) NOT NULL UNIQUE COMMENT '访问令牌',
    `permissions` JSON COMMENT '权限配置',
    `expires_at` DATETIME COMMENT '过期时间',
    `last_used` DATETIME,
    `created_by` BIGINT,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_portal_tokens_client` (`client_id`),
    INDEX `idx_portal_tokens_token` (`token`),
    FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 客户访问日志
CREATE TABLE IF NOT EXISTS `client_portal_access_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `token_id` BIGINT NOT NULL,
    `client_id` BIGINT NOT NULL,
    `action` VARCHAR(100) NOT NULL COMMENT '访问动作',
    `entity_type` VARCHAR(50) COMMENT '访问的实体类型',
    `entity_id` BIGINT COMMENT '访问的实体ID',
    `ip_address` VARCHAR(45),
    `user_agent` TEXT,
    `accessed_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_portal_logs_client` (`client_id`),
    INDEX `idx_portal_logs_accessed_at` (`accessed_at`),
    FOREIGN KEY (`token_id`) REFERENCES `client_portal_tokens`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;