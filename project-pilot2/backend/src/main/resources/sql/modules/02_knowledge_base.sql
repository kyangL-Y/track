-- ============================================
-- 知识库模块数据库表
-- 借鉴 MM-Wiki 的数据结构
-- ============================================

-- 知识库空间表 (对应 MM-Wiki 的 space 表)
CREATE TABLE IF NOT EXISTS `kb_spaces` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `name` VARCHAR(100) NOT NULL COMMENT '空间名称',
  `icon` VARCHAR(50) DEFAULT 'folder' COMMENT '图标',
  `description` TEXT COMMENT '描述',
  `access_level` ENUM('public','private','team') DEFAULT 'team' COMMENT '访问级别',
  `allow_share` TINYINT DEFAULT 1 COMMENT '是否允许分享 (0=否, 1=是)',
  `allow_download` TINYINT DEFAULT 1 COMMENT '是否允许下载 (0=否, 1=是)',
  `tags` JSON COMMENT '标签 (JSON数组)',
  `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记 (0=正常, 1=已删除)',
  INDEX `idx_name` (`name`),
  INDEX `idx_creator_id` (`creator_id`),
  INDEX `idx_access_level` (`access_level`),
  INDEX `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库空间表';

-- 知识库文档表 (对应 MM-Wiki 的 document 表)
CREATE TABLE IF NOT EXISTS `kb_documents` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `space_id` BIGINT NOT NULL COMMENT '所属空间ID',
  `parent_id` BIGINT DEFAULT 0 COMMENT '父文档ID (0=根文档)',
  `title` VARCHAR(200) NOT NULL COMMENT '文档标题',
  `content` LONGTEXT COMMENT 'Markdown内容',
  `content_html` LONGTEXT COMMENT 'HTML内容缓存',
  `type` TINYINT DEFAULT 1 COMMENT '文档类型 (1=页面, 2=目录)',
  `path` VARCHAR(500) COMMENT '文档路径 (父文档ID链，逗号分隔)',
  `sort_order` INT DEFAULT 0 COMMENT '排序序号',
  `view_count` INT DEFAULT 0 COMMENT '浏览次数',
  `version` INT DEFAULT 1 COMMENT '当前版本号',
  `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
  `last_editor_id` BIGINT COMMENT '最后编辑人ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记 (0=正常, 1=已删除)',
  FOREIGN KEY (`space_id`) REFERENCES `kb_spaces`(`id`) ON DELETE CASCADE,
  INDEX `idx_space_id` (`space_id`),
  INDEX `idx_parent_id` (`parent_id`),
  INDEX `idx_type` (`type`),
  INDEX `idx_sort_order` (`sort_order`),
  INDEX `idx_deleted` (`deleted`),
  FULLTEXT INDEX `ft_content` (`title`, `content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文档表';

-- 文档版本历史表 (对应 MM-Wiki 的 document_version 表)
CREATE TABLE IF NOT EXISTS `kb_document_versions` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `version` INT NOT NULL COMMENT '版本号',
  `title` VARCHAR(200) NOT NULL COMMENT '文档标题',
  `content` LONGTEXT COMMENT '历史内容',
  `change_log` VARCHAR(500) COMMENT '变更说明',
  `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
  INDEX `idx_document_id` (`document_id`),
  INDEX `idx_version` (`document_id`, `version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档版本历史表';

-- 文档-项目关联表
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

-- 文档收藏表 (对应 MM-Wiki 的 collection 表)
CREATE TABLE IF NOT EXISTS `kb_document_favorites` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
  UNIQUE KEY `uk_user_doc` (`user_id`, `document_id`),
  INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档收藏表';

-- 文档标签表
CREATE TABLE IF NOT EXISTS `kb_document_tags` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `document_id` BIGINT NOT NULL COMMENT '文档ID',
  `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
  INDEX `idx_document_id` (`document_id`),
  INDEX `idx_tag_name` (`tag_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档标签表';

-- 插入示例数据
INSERT INTO `kb_spaces` (`name`, `icon`, `description`, `access_level`, `creator_id`) VALUES
('项目管理最佳实践', 'management', '收录各类项目管理经验和模板', 'team', 1),
('客户对接指南', 'user', '大客户对接流程和注意事项', 'team', 1),
('技术文档', 'document', '系统使用说明和技术文档', 'public', 1),
('内部培训资料', 'education', '员工培训和学习资料', 'private', 1);

INSERT INTO `kb_documents` (`space_id`, `parent_id`, `title`, `content`, `type`, `sort_order`, `creator_id`) VALUES
(1, 0, '项目启动检查清单', '# 项目启动检查清单\n\n## 前期准备\n- [ ] 明确项目目标\n- [ ] 确定项目范围\n- [ ] 识别关键干系人\n\n## 资源配置\n- [ ] 组建项目团队\n- [ ] 确认预算\n- [ ] 准备必要工具', 1, 1, 1),
(1, 0, '项目复盘模板', '# 项目复盘模板\n\n## 项目概况\n- 项目名称：\n- 项目周期：\n- 项目成员：\n\n## 成功经验\n\n## 遇到的问题\n\n## 改进建议', 1, 2, 1),
(2, 0, '大客户首次对接流程', '# 大客户首次对接流程\n\n## 准备阶段\n1. 了解客户背景\n2. 准备公司介绍材料\n3. 制定沟通策略\n\n## 对接阶段\n1. 自我介绍\n2. 了解客户需求\n3. 展示解决方案\n\n## 跟进阶段\n1. 发送会议纪要\n2. 定期跟进\n3. 建立长期联系', 1, 1, 1),
(2, 0, '客户需求变更管理', '# 客户需求变更管理\n\n## 变更流程\n1. 接收变更请求\n2. 评估影响范围\n3. 与客户沟通成本\n4. 签订变更确认单\n5. 调整项目计划', 1, 2, 1);
