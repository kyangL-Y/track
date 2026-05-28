-- =============================================
-- 知识库缺失表（补充建表）
-- =============================================

-- 1. 文档-项目关联表
CREATE TABLE IF NOT EXISTS `kb_document_projects` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `project_id` BIGINT NOT NULL COMMENT '项目ID',
  `relation_type` ENUM('reference','template','case_study','lesson_learned') DEFAULT 'reference' COMMENT '关联类型',
  `description` VARCHAR(500) COMMENT '关联说明',
  `created_by` BIGINT NOT NULL COMMENT '创建人ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE CASCADE,
  UNIQUE KEY `uk_doc_project` (`document_id`, `project_id`),
  INDEX `idx_project_id` (`project_id`),
  INDEX `idx_relation_type` (`relation_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档项目关联表';

-- 2. 文档收藏表
CREATE TABLE IF NOT EXISTS `kb_document_favorites` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '收藏ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY `uk_user_doc` (`user_id`, `document_id`),
  INDEX `idx_user_id` (`user_id`),
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档收藏表';

-- 3. 文档标签表
CREATE TABLE IF NOT EXISTS `kb_document_tags` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '标签ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX `idx_document_id` (`document_id`),
  INDEX `idx_tag_name` (`tag_name`),
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档标签表';

-- 4. 空间成员表
CREATE TABLE IF NOT EXISTS `kb_space_members` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '空间成员ID',
  `space_id` BIGINT NOT NULL COMMENT '空间ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `privilege` ENUM('viewer','editor','admin') DEFAULT 'viewer' COMMENT '权限',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY `uk_space_user` (`space_id`, `user_id`),
  INDEX `idx_space_id` (`space_id`),
  INDEX `idx_user_id` (`user_id`),
  FOREIGN KEY (`space_id`) REFERENCES `kb_spaces`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库空间成员表';

-- 5. 文档关注表
CREATE TABLE IF NOT EXISTS `kb_document_follows` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '关注ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY `uk_user_document` (`user_id`, `document_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_document_id` (`document_id`),
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档关注表';

-- 6. 文档操作日志表
CREATE TABLE IF NOT EXISTS `kb_document_logs` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '日志ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `space_id` BIGINT NOT NULL COMMENT '空间ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `action` ENUM('create','update','delete','restore') NOT NULL COMMENT '操作类型',
  `comment` VARCHAR(255) COMMENT '备注信息',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX `idx_document_id` (`document_id`),
  INDEX `idx_space_id` (`space_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_created_at` (`created_at`),
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`space_id`) REFERENCES `kb_spaces`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档操作日志表';

-- 7. 文档评论表
CREATE TABLE IF NOT EXISTS `kb_document_comments` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '评论ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `parent_id` BIGINT DEFAULT NULL COMMENT '父评论ID（用于回复）',
  `user_id` BIGINT NOT NULL COMMENT '评论人ID',
  `content` TEXT NOT NULL COMMENT '评论内容',
  `quote_text` TEXT COMMENT '引用的文档内容',
  `position` VARCHAR(100) COMMENT '评论位置标记',
  `status` ENUM('open','resolved') DEFAULT 'open' COMMENT '评论状态',
  `mentions` JSON COMMENT '@提及的用户ID列表',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
  INDEX `idx_document_id` (`document_id`),
  INDEX `idx_parent_id` (`parent_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_status` (`status`),
  INDEX `idx_created_at` (`created_at`),
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`parent_id`) REFERENCES `kb_document_comments`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档评论表';

-- 8. 文档模板表
CREATE TABLE IF NOT EXISTS `kb_document_templates` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '模板ID',
  `name` VARCHAR(200) NOT NULL COMMENT '模板名称',
  `description` TEXT COMMENT '模板描述',
  `category` VARCHAR(50) COMMENT '模板分类',
  `content` LONGTEXT NOT NULL COMMENT '模板内容',
  `icon` VARCHAR(50) DEFAULT 'file-text' COMMENT '图标',
  `is_public` TINYINT DEFAULT 1 COMMENT '是否公开',
  `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
  `usage_count` INT DEFAULT 0 COMMENT '使用次数',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
  INDEX `idx_category` (`category`),
  INDEX `idx_creator_id` (`creator_id`),
  INDEX `idx_is_public` (`is_public`),
  FOREIGN KEY (`creator_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档模板表';
