-- =============================================
-- 任务/工单系统表结构
-- =============================================

-- 1. 任务标签表
CREATE TABLE IF NOT EXISTS `task_labels` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(50) NOT NULL COMMENT '标签名称',
    `color` VARCHAR(20) DEFAULT '#409EFF' COMMENT '标签颜色',
    `project_id` BIGINT DEFAULT NULL COMMENT '所属项目ID（NULL表示全局标签）',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    INDEX `idx_project_id` (`project_id`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务标签';

-- 2. 任务主表
CREATE TABLE IF NOT EXISTS `tasks` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(200) NOT NULL COMMENT '任务标题',
    `description` TEXT COMMENT '任务描述',
    `status` VARCHAR(20) DEFAULT 'todo' COMMENT '状态: todo/in_progress/in_review/done',
    `priority` VARCHAR(10) DEFAULT 'P2' COMMENT '优先级: P0/P1/P2/P3',
    `type` VARCHAR(20) DEFAULT 'task' COMMENT '类型: task/bug/feature/improvement',
    `project_id` BIGINT DEFAULT NULL COMMENT '所属项目ID',
    `assignee_id` BIGINT DEFAULT NULL COMMENT '负责人ID',
    `reporter_id` BIGINT DEFAULT NULL COMMENT '报告人ID',
    `parent_task_id` BIGINT DEFAULT NULL COMMENT '父任务ID',
    `milestone_id` BIGINT DEFAULT NULL COMMENT '里程碑ID（预留）',
    `due_date` DATE DEFAULT NULL COMMENT '截止日期',
    `estimated_hours` DECIMAL(6,1) DEFAULT NULL COMMENT '预估工时',
    `tags` JSON DEFAULT NULL COMMENT '标签JSON数组',
    `sort_order` INT DEFAULT 0 COMMENT '排序值',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    INDEX `idx_project_id` (`project_id`),
    INDEX `idx_assignee_id` (`assignee_id`),
    INDEX `idx_reporter_id` (`reporter_id`),
    INDEX `idx_parent_task_id` (`parent_task_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_priority` (`priority`),
    INDEX `idx_type` (`type`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`assignee_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`reporter_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`parent_task_id`) REFERENCES `tasks`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务';

-- 3. 任务-标签关联表
CREATE TABLE IF NOT EXISTS `task_label_relations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `label_id` BIGINT NOT NULL COMMENT '标签ID',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_task_id` (`task_id`),
    INDEX `idx_label_id` (`label_id`),
    UNIQUE KEY `uk_task_label` (`task_id`, `label_id`),
    FOREIGN KEY (`task_id`) REFERENCES `tasks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`label_id`) REFERENCES `task_labels`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务-标签关联';

-- 4. 任务评论表
CREATE TABLE IF NOT EXISTS `task_comments` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `user_id` BIGINT DEFAULT NULL COMMENT '评论用户ID',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    INDEX `idx_task_id` (`task_id`),
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`task_id`) REFERENCES `tasks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务评论';

-- 5. 任务变更日志表
CREATE TABLE IF NOT EXISTS `task_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `user_id` BIGINT DEFAULT NULL COMMENT '操作用户ID',
    `action` VARCHAR(50) NOT NULL COMMENT '操作类型: created/updated/deleted/commented',
    `field` VARCHAR(50) DEFAULT NULL COMMENT '变更字段',
    `old_value` TEXT DEFAULT NULL COMMENT '旧值',
    `new_value` TEXT DEFAULT NULL COMMENT '新值',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_task_id` (`task_id`),
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`task_id`) REFERENCES `tasks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务变更日志';
