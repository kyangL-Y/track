-- ============================================
-- ProjectPilot 完整数据库初始化脚本
-- 版本: 2.0 (统一整合版)
-- 说明: 整合所有模块的数据库表定义
-- ============================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS project_pilot CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE project_pilot;

-- ============================================
-- 第一部分: 系统基础表
-- ============================================

-- 1. 角色表
CREATE TABLE IF NOT EXISTS `roles` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '角色ID',
    `name` VARCHAR(100) NOT NULL COMMENT '角色名称',
    `description` TEXT COMMENT '角色描述',
    `permission_type` VARCHAR(50) DEFAULT 'custom' COMMENT '权限类型：all=全部权限，custom=自定义权限',
    `permissions` JSON COMMENT '权限列表（JSON格式）',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

-- 2. 用户表
CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
    `username` VARCHAR(100) NOT NULL UNIQUE COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码（BCrypt加密）',
    `nickname` VARCHAR(100) COMMENT '昵称',
    `email` VARCHAR(100) UNIQUE COMMENT '邮箱',
    `avatar` VARCHAR(255) COMMENT '头像URL',
    `role_id` BIGINT COMMENT '角色ID',
    `is_super_admin` TINYINT DEFAULT 0 COMMENT '是否超级管理员：0=否，1=是',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0=禁用，1=启用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_username` (`username`),
    INDEX `idx_email` (`email`),
    INDEX `idx_role_id` (`role_id`),
    INDEX `idx_is_super_admin` (`is_super_admin`),
    FOREIGN KEY (`role_id`) REFERENCES `roles`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 3. 标签表
CREATE TABLE IF NOT EXISTS `tags` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '标签ID',
    `name` VARCHAR(100) NOT NULL COMMENT '标签名称',
    `color` VARCHAR(50) DEFAULT '#3B82F6' COMMENT '标签颜色',
    `user_id` BIGINT COMMENT '创建人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_name` (`name`),
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签管理表';

-- ============================================
-- 第二部分: 客户/组织管理
-- ============================================

-- 4. 组织表
CREATE TABLE IF NOT EXISTS `organizations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '组织ID',
    `name` VARCHAR(255) NOT NULL COMMENT '组织名称',
    `address` JSON COMMENT '地址信息（JSON格式）',
    `user_id` BIGINT COMMENT '负责人用户ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_name` (`name`),
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织/公司表';

-- 5. 客户/联系人表 (CRM核心)
CREATE TABLE IF NOT EXISTS `persons` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '客户ID',
    `name` VARCHAR(255) NOT NULL COMMENT '客户姓名',
    `emails` JSON COMMENT '邮箱列表（JSON数组）',
    `contact_numbers` JSON COMMENT '联系电话列表（JSON数组）',
    `job_title` VARCHAR(255) COMMENT '职位',
    `organization_id` BIGINT COMMENT '所属组织ID',
    `user_id` BIGINT COMMENT '负责人用户ID',
    `unique_id` VARCHAR(100) UNIQUE COMMENT '唯一标识符',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_name` (`name`),
    INDEX `idx_organization_id` (`organization_id`),
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`organization_id`) REFERENCES `organizations`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户联系人表(CRM)';

-- 6. 大客户表 (项目管理核心)
CREATE TABLE IF NOT EXISTS `clients` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `name` VARCHAR(100) NOT NULL COMMENT '客户名称',
    `emails` JSON COMMENT '邮箱列表 (JSON数组)',
    `contact_numbers` JSON COMMENT '联系电话列表 (JSON数组)',
    `job_title` VARCHAR(100) COMMENT '职位',
    `organization` VARCHAR(200) COMMENT '所属组织/公司',
    `industry` VARCHAR(50) COMMENT '行业',
    `strategic_level` ENUM('S','A','B','C') DEFAULT 'B' COMMENT '战略等级',
    `health_score` TINYINT DEFAULT 80 COMMENT '客户健康分 (0-100)',
    `preferences` JSON COMMENT '客户偏好 (JSON对象)',
    `tags` JSON COMMENT '客户标签 (JSON数组)',
    `user_id` BIGINT COMMENT '负责人ID',
    `creator_id` BIGINT COMMENT '创建人ID',
    `remark` TEXT COMMENT '备注',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_name` (`name`),
    INDEX `idx_organization` (`organization`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_creator_id` (`creator_id`),
    INDEX `idx_strategic_level` (`strategic_level`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`creator_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大客户表(项目管理)';

-- 7. 客户标签关联表
CREATE TABLE IF NOT EXISTS `client_tags` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `client_id` BIGINT NOT NULL COMMENT '客户ID',
    `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE CASCADE,
    INDEX `idx_client_id` (`client_id`),
    INDEX `idx_tag_name` (`tag_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户标签关联表';

-- 8. 客户活动记录表
CREATE TABLE IF NOT EXISTS `client_activities` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `client_id` BIGINT NOT NULL COMMENT '客户ID',
    `activity_type` VARCHAR(50) NOT NULL COMMENT '活动类型 (call/meeting/email/note)',
    `title` VARCHAR(200) NOT NULL COMMENT '活动标题',
    `description` TEXT COMMENT '活动描述',
    `scheduled_at` DATETIME COMMENT '计划时间',
    `completed_at` DATETIME COMMENT '完成时间',
    `status` VARCHAR(20) DEFAULT 'pending' COMMENT '状态 (pending/completed/cancelled)',
    `user_id` BIGINT NOT NULL COMMENT '负责人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
    INDEX `idx_client_id` (`client_id`),
    INDEX `idx_activity_type` (`activity_type`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户活动记录表';

-- 9. 客户洞察表 (商业化差异功能)
CREATE TABLE IF NOT EXISTS `client_insights` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    `client_id` BIGINT NOT NULL COMMENT '客户ID',
    `insight_type` VARCHAR(50) NOT NULL COMMENT '洞察类型 (preference/risk/opportunity)',
    `content` TEXT NOT NULL COMMENT '洞察内容',
    `confidence` DECIMAL(3,2) DEFAULT 0.80 COMMENT '置信度 (0-1)',
    `source` VARCHAR(100) COMMENT '来源说明',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE CASCADE,
    INDEX `idx_client_id` (`client_id`),
    INDEX `idx_insight_type` (`insight_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户洞察表';

-- ============================================
-- 第三部分: 线索/销售管理
-- ============================================

-- 10. 线索来源表
CREATE TABLE IF NOT EXISTS `lead_sources` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '线索来源ID',
    `name` VARCHAR(100) NOT NULL COMMENT '来源名称',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='线索来源字典表';

-- 11. 线索类型表
CREATE TABLE IF NOT EXISTS `lead_types` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '线索类型ID',
    `name` VARCHAR(100) NOT NULL COMMENT '类型名称',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='线索类型字典表';

-- 12. 销售管道表
CREATE TABLE IF NOT EXISTS `lead_pipelines` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '管道ID',
    `name` VARCHAR(100) NOT NULL COMMENT '管道名称',
    `is_default` TINYINT DEFAULT 0 COMMENT '是否默认管道',
    `rotten_days` INT DEFAULT 30 COMMENT '线索腐烂天数',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售管道配置表';

-- 13. 销售阶段表
CREATE TABLE IF NOT EXISTS `lead_stages` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '阶段ID',
    `name` VARCHAR(100) NOT NULL COMMENT '阶段名称',
    `pipeline_id` BIGINT COMMENT '所属管道ID',
    `probability` INT DEFAULT 50 COMMENT '赢单概率(%)',
    `sort_order` INT DEFAULT 0 COMMENT '排序顺序',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_pipeline_id` (`pipeline_id`),
    FOREIGN KEY (`pipeline_id`) REFERENCES `lead_pipelines`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售阶段配置表';

-- 14. 线索表
CREATE TABLE IF NOT EXISTS `leads` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '线索ID',
    `title` VARCHAR(255) NOT NULL COMMENT '线索标题',
    `description` TEXT COMMENT '线索描述',
    `lead_value` DECIMAL(12,2) COMMENT '线索价值（预估金额）',
    `status` TINYINT DEFAULT 0 COMMENT '线索状态：0=进行中，1=已赢单，2=已输单',
    `lost_reason` TEXT COMMENT '输单原因',
    `closed_at` DATETIME NULL COMMENT '关闭时间',
    `expected_close_date` DATE COMMENT '预计成交日期',
    `user_id` BIGINT COMMENT '负责人用户ID',
    `person_id` BIGINT COMMENT '关联客户ID',
    `lead_source_id` BIGINT COMMENT '线索来源ID',
    `lead_type_id` BIGINT COMMENT '线索类型ID',
    `lead_pipeline_id` BIGINT COMMENT '所属销售管道ID',
    `lead_stage_id` BIGINT COMMENT '当前销售阶段ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_person_id` (`person_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_pipeline_id` (`lead_pipeline_id`),
    INDEX `idx_stage_id` (`lead_stage_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`person_id`) REFERENCES `persons`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`lead_source_id`) REFERENCES `lead_sources`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`lead_type_id`) REFERENCES `lead_types`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`lead_pipeline_id`) REFERENCES `lead_pipelines`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`lead_stage_id`) REFERENCES `lead_stages`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售线索表';

-- ============================================
-- 第四部分: 产品/报价管理
-- ============================================

-- 15. 产品表
CREATE TABLE IF NOT EXISTS `products` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '产品ID',
    `sku` VARCHAR(100) UNIQUE COMMENT '产品SKU编码',
    `name` VARCHAR(255) NOT NULL COMMENT '产品名称',
    `description` TEXT COMMENT '产品描述',
    `quantity` INT DEFAULT 0 COMMENT '库存数量',
    `price` DECIMAL(12,2) COMMENT '产品单价',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_sku` (`sku`),
    INDEX `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品信息表';

-- 16. 报价表
CREATE TABLE IF NOT EXISTS `quotes` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '报价ID',
    `subject` VARCHAR(255) NOT NULL COMMENT '报价主题',
    `description` TEXT COMMENT '报价描述',
    `billing_address` JSON COMMENT '账单地址',
    `shipping_address` JSON COMMENT '收货地址',
    `discount_percent` DECIMAL(5,2) DEFAULT 0 COMMENT '折扣百分比',
    `discount_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '折扣金额',
    `tax_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '税额',
    `adjustment_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '调整金额',
    `sub_total` DECIMAL(12,2) COMMENT '小计金额',
    `grand_total` DECIMAL(12,2) COMMENT '总计金额',
    `expired_at` DATETIME NULL COMMENT '报价过期时间',
    `person_id` BIGINT COMMENT '客户ID',
    `user_id` BIGINT COMMENT '创建人用户ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_person_id` (`person_id`),
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`person_id`) REFERENCES `persons`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报价单表';

-- 17. 报价项表
CREATE TABLE IF NOT EXISTS `quote_items` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '报价项ID',
    `quote_id` BIGINT NOT NULL COMMENT '所属报价单ID',
    `product_id` BIGINT COMMENT '产品ID',
    `sku` VARCHAR(100) COMMENT '产品SKU编码',
    `name` VARCHAR(255) COMMENT '产品名称',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `price` DECIMAL(12,2) NOT NULL COMMENT '单价',
    `total` DECIMAL(12,2) NOT NULL COMMENT '小计金额',
    `discount_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '折扣金额',
    `tax_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '税额',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_quote_id` (`quote_id`),
    INDEX `idx_product_id` (`product_id`),
    FOREIGN KEY (`quote_id`) REFERENCES `quotes`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`product_id`) REFERENCES `products`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报价单明细表';

-- ============================================
-- 第五部分: 活动/邮件管理
-- ============================================

-- 18. 活动表
CREATE TABLE IF NOT EXISTS `activities` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '活动ID',
    `title` VARCHAR(255) COMMENT '活动标题',
    `type` VARCHAR(50) COMMENT '活动类型：call/meeting/lunch/task/deadline',
    `comment` TEXT COMMENT '活动备注',
    `additional` JSON COMMENT '附加信息（JSON格式）',
    `schedule_from` DATETIME NULL COMMENT '活动开始时间',
    `schedule_to` DATETIME NULL COMMENT '活动结束时间',
    `is_done` TINYINT DEFAULT 0 COMMENT '是否完成',
    `location` VARCHAR(255) COMMENT '活动地点',
    `user_id` BIGINT COMMENT '负责人用户ID',
    `lead_id` BIGINT COMMENT '关联线索ID',
    `person_id` BIGINT COMMENT '关联客户ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_type` (`type`),
    INDEX `idx_is_done` (`is_done`),
    INDEX `idx_lead_id` (`lead_id`),
    INDEX `idx_person_id` (`person_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`lead_id`) REFERENCES `leads`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`person_id`) REFERENCES `persons`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动记录表';

-- 19. 邮件表
CREATE TABLE IF NOT EXISTS `emails` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '邮件ID',
    `subject` VARCHAR(500) COMMENT '邮件主题',
    `source` VARCHAR(50) COMMENT '邮件来源：inbox/sent/draft/trash',
    `user_id` BIGINT COMMENT '用户ID',
    `name` VARCHAR(255) COMMENT '邮件名称',
    `reply` TEXT COMMENT '回复内容',
    `is_read` TINYINT DEFAULT 0 COMMENT '是否已读',
    `folders` JSON COMMENT '文件夹列表',
    `from_address` VARCHAR(255) COMMENT '发件人邮箱',
    `sender` VARCHAR(255) COMMENT '发件人姓名',
    `reply_to` JSON COMMENT '回复地址列表',
    `cc` JSON COMMENT '抄送地址列表',
    `bcc` JSON COMMENT '密送地址列表',
    `unique_id` VARCHAR(255) COMMENT '邮件唯一标识',
    `message_id` VARCHAR(255) COMMENT '邮件消息ID',
    `reference_ids` JSON COMMENT '引用邮件ID列表',
    `person_id` BIGINT COMMENT '关联客户ID',
    `lead_id` BIGINT COMMENT '关联线索ID',
    `parent_id` BIGINT COMMENT '父邮件ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_source` (`source`),
    INDEX `idx_person_id` (`person_id`),
    INDEX `idx_lead_id` (`lead_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`person_id`) REFERENCES `persons`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`lead_id`) REFERENCES `leads`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`parent_id`) REFERENCES `emails`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='邮件管理表';

-- ============================================
-- 第六部分: 项目管理
-- ============================================

-- 20. 项目表
CREATE TABLE IF NOT EXISTS `projects` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '项目ID',
    `name` VARCHAR(200) NOT NULL COMMENT '项目名称',
    `type` ENUM('大客户合作','内部活动','供应商对接','市场推广','其他') NOT NULL COMMENT '项目类型',
    `client_id` BIGINT NULL COMMENT '关联客户ID',
    `creator_user_id` BIGINT NOT NULL COMMENT '创建人ID',
    `status` VARCHAR(20) DEFAULT '进行中' COMMENT '项目状态',
    `start_date` DATE COMMENT '开始日期',
    `end_date` DATE COMMENT '结束日期',
    `budget` DECIMAL(12,2) COMMENT '预算',
    `actual_cost` DECIMAL(12,2) DEFAULT 0 COMMENT '实际成本',
    `description` LONGTEXT COMMENT '项目描述',
    `cos_keys` JSON COMMENT '附件COS密钥列表',
    `health_score` TINYINT DEFAULT 80 COMMENT '项目健康分',
    `risk_count` INT DEFAULT 0 COMMENT '风险数量',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_creator` (`creator_user_id`),
    INDEX `idx_type` (`type`),
    INDEX `idx_status` (`status`),
    INDEX `idx_client_id` (`client_id`),
    FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`creator_user_id`) REFERENCES `users`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目表';

-- 21. AI 建议表
CREATE TABLE IF NOT EXISTS `ai_suggestions` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '建议ID',
    `project_id` BIGINT NOT NULL COMMENT '项目ID',
    `insights` TEXT COMMENT '洞察',
    `risks` TEXT COMMENT '风险',
    `recommendations` TEXT COMMENT '建议',
    `source_cases` JSON COMMENT '来源案例',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_project` (`project_id`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI建议表';

-- 21A. AI 会议表
CREATE TABLE IF NOT EXISTS `ai_meetings` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(200) NOT NULL,
    `description` TEXT,
    `project_id` BIGINT,
    `scheduled_start` DATETIME,
    `scheduled_end` DATETIME,
    `actual_start` DATETIME,
    `actual_end` DATETIME,
    `status` VARCHAR(50) DEFAULT 'scheduled' COMMENT 'scheduled/ongoing/completed/cancelled',
    `meeting_url` VARCHAR(1000),
    `recording_url` VARCHAR(1000),
    `transcript` LONGTEXT,
    `summary` LONGTEXT,
    `action_items` LONGTEXT,
    `participants` LONGTEXT COMMENT 'JSON',
    `created_by` BIGINT,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_ai_meetings_project_id` (`project_id`),
    INDEX `idx_ai_meetings_status` (`status`),
    INDEX `idx_ai_meetings_created_by` (`created_by`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`created_by`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI会议';

-- 22. 项目草稿表
CREATE TABLE IF NOT EXISTS `project_drafts` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '草稿ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `name` VARCHAR(200) COMMENT '项目名称',
    `type` VARCHAR(50) COMMENT '项目类型',
    `client_id` BIGINT NULL COMMENT '客户ID',
    `start_date` DATE COMMENT '开始日期',
    `end_date` DATE COMMENT '结束日期',
    `budget` DECIMAL(12,2) COMMENT '预算',
    `description` LONGTEXT COMMENT '描述',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX `idx_user` (`user_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目草稿表';

-- 23. 项目风险表
-- 23A. 客户沟通记录表
CREATE TABLE IF NOT EXISTS `client_communications` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '沟通ID',
    `client_id` BIGINT NOT NULL COMMENT '客户ID',
    `comm_time` DATETIME NOT NULL COMMENT '沟通时间',
    `comm_method` VARCHAR(50) COMMENT '沟通方式: call/meeting/email/wechat/other',
    `summary` VARCHAR(500) COMMENT '摘要',
    `content` LONGTEXT COMMENT '详细内容',
    `follow_up_user_id` BIGINT COMMENT '跟进人ID',
    `project_id` BIGINT COMMENT '关联项目ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_client_communications_client_id` (`client_id`),
    INDEX `idx_client_communications_comm_time` (`comm_time`),
    INDEX `idx_client_communications_follow_up_user_id` (`follow_up_user_id`),
    INDEX `idx_client_communications_project_id` (`project_id`),
    FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`follow_up_user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户沟通记录表';

-- 23B. 风险表
CREATE TABLE IF NOT EXISTS `risks` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `project_id` BIGINT NOT NULL,
    `title` VARCHAR(200) NOT NULL,
    `description` TEXT,
    `severity` VARCHAR(20) DEFAULT 'medium' COMMENT 'low/medium/high/critical',
    `status` VARCHAR(20) DEFAULT 'active' COMMENT 'active/closed',
    `mitigation` TEXT,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    INDEX `idx_risks_project_id` (`project_id`),
    INDEX `idx_risks_severity` (`severity`),
    INDEX `idx_risks_status` (`status`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风险';

-- 23C. 任务/工单系统
CREATE TABLE IF NOT EXISTS `task_labels` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(50) NOT NULL COMMENT '标签名称',
    `color` VARCHAR(20) DEFAULT '#409EFF' COMMENT '标签颜色',
    `project_id` BIGINT DEFAULT NULL COMMENT '所属项目ID（NULL表示全局标签）',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    INDEX `idx_task_labels_project_id` (`project_id`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务标签';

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
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    INDEX `idx_tasks_project_id` (`project_id`),
    INDEX `idx_tasks_assignee_id` (`assignee_id`),
    INDEX `idx_tasks_reporter_id` (`reporter_id`),
    INDEX `idx_tasks_parent_task_id` (`parent_task_id`),
    INDEX `idx_tasks_status` (`status`),
    INDEX `idx_tasks_priority` (`priority`),
    INDEX `idx_tasks_type` (`type`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`assignee_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`reporter_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    FOREIGN KEY (`parent_task_id`) REFERENCES `tasks`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务';

CREATE TABLE IF NOT EXISTS `task_label_relations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `label_id` BIGINT NOT NULL COMMENT '标签ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_task_label_relations_task_id` (`task_id`),
    INDEX `idx_task_label_relations_label_id` (`label_id`),
    UNIQUE KEY `uk_task_label` (`task_id`, `label_id`),
    FOREIGN KEY (`task_id`) REFERENCES `tasks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`label_id`) REFERENCES `task_labels`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务-标签关联';

CREATE TABLE IF NOT EXISTS `task_comments` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `user_id` BIGINT DEFAULT NULL COMMENT '评论用户ID',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    INDEX `idx_task_comments_task_id` (`task_id`),
    INDEX `idx_task_comments_user_id` (`user_id`),
    FOREIGN KEY (`task_id`) REFERENCES `tasks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务评论';

CREATE TABLE IF NOT EXISTS `task_logs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `user_id` BIGINT DEFAULT NULL COMMENT '操作用户ID',
    `action` VARCHAR(50) NOT NULL COMMENT '操作类型: created/updated/deleted/commented',
    `field` VARCHAR(50) DEFAULT NULL COMMENT '变更字段',
    `old_value` TEXT DEFAULT NULL COMMENT '旧值',
    `new_value` TEXT DEFAULT NULL COMMENT '新值',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_task_logs_task_id` (`task_id`),
    INDEX `idx_task_logs_user_id` (`user_id`),
    FOREIGN KEY (`task_id`) REFERENCES `tasks`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务变更日志';

-- ============================================
-- 第七部分: 知识库
-- ============================================

-- 24. 知识库空间表
CREATE TABLE IF NOT EXISTS `kb_spaces` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '空间ID',
    `name` VARCHAR(100) NOT NULL COMMENT '空间名称',
    `icon` VARCHAR(50) DEFAULT 'folder' COMMENT '图标',
    `description` TEXT COMMENT '描述',
    `access_level` ENUM('public','private','team') DEFAULT 'team' COMMENT '访问级别',
    `allow_share` TINYINT DEFAULT 1 COMMENT '是否允许分享',
    `allow_download` TINYINT DEFAULT 1 COMMENT '是否允许下载',
    `tags` JSON COMMENT '标签',
    `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_name` (`name`),
    INDEX `idx_creator_id` (`creator_id`),
    INDEX `idx_access_level` (`access_level`),
    FOREIGN KEY (`creator_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库空间表';

-- 25. 知识库文档表
CREATE TABLE IF NOT EXISTS `kb_documents` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '文档ID',
    `space_id` BIGINT NOT NULL COMMENT '所属空间ID',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父文档ID',
    `title` VARCHAR(200) NOT NULL COMMENT '文档标题',
    `content` LONGTEXT COMMENT 'Markdown内容',
    `content_html` LONGTEXT COMMENT 'HTML内容缓存',
    `type` TINYINT DEFAULT 1 COMMENT '文档类型 (1=页面, 2=目录)',
    `path` VARCHAR(500) COMMENT '文档路径',
    `sort_order` INT DEFAULT 0 COMMENT '排序序号',
    `view_count` INT DEFAULT 0 COMMENT '浏览次数',
    `version` INT DEFAULT 1 COMMENT '当前版本号',
    `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
    `last_editor_id` BIGINT COMMENT '最后编辑人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_space_id` (`space_id`),
    INDEX `idx_parent_id` (`parent_id`),
    INDEX `idx_type` (`type`),
    INDEX `idx_creator_id` (`creator_id`),
    FULLTEXT INDEX `ft_content` (`title`, `content`) WITH PARSER ngram,
    FOREIGN KEY (`space_id`) REFERENCES `kb_spaces`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`creator_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`last_editor_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文档表';

-- 26. 文档版本历史表
CREATE TABLE IF NOT EXISTS `kb_document_versions` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '版本ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `version` INT NOT NULL COMMENT '版本号',
    `title` VARCHAR(200) NOT NULL COMMENT '文档标题',
    `content` LONGTEXT COMMENT '历史内容',
    `change_log` VARCHAR(500) COMMENT '变更说明',
    `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_document_id` (`document_id`),
    INDEX `idx_version` (`document_id`, `version`),
    FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`creator_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档版本历史表';

-- 27. 文档-项目关联表
CREATE TABLE IF NOT EXISTS `kb_document_projects` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '关联ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `project_id` BIGINT NOT NULL COMMENT '项目ID',
    `relation_type` ENUM('reference','template','case_study','lesson_learned') DEFAULT 'reference' COMMENT '关联类型',
    `description` VARCHAR(500) COMMENT '关联说明',
    `created_by` BIGINT NOT NULL COMMENT '创建人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY `uk_doc_project` (`document_id`, `project_id`),
    INDEX `idx_project_id` (`project_id`),
    INDEX `idx_relation_type` (`relation_type`),
    FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`created_by`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档项目关联表';

-- 28. 文档收藏表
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

-- 29. 文档标签表
CREATE TABLE IF NOT EXISTS `kb_document_tags` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '标签ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX `idx_document_id` (`document_id`),
    INDEX `idx_tag_name` (`tag_name`),
    FOREIGN KEY (`document_id`) REFERENCES `kb_documents`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档标签表';

-- 30. 空间成员表 (从 MM-Wiki 集成)
CREATE TABLE IF NOT EXISTS `kb_space_members` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '空间成员ID',
    `space_id` BIGINT NOT NULL COMMENT '空间ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `privilege` ENUM('viewer','editor','admin') DEFAULT 'viewer' COMMENT '权限：viewer=浏览者，editor=编辑者，admin=管理员',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_space_user` (`space_id`, `user_id`),
    INDEX `idx_space_id` (`space_id`),
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`space_id`) REFERENCES `kb_spaces`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库空间成员表';

-- 31. 文档关注表 (从 MM-Wiki 集成)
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

-- 32. 文档操作日志表 (从 MM-Wiki 集成)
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

-- 33. 文档评论表 (协作编辑核心功能)
CREATE TABLE IF NOT EXISTS `kb_document_comments` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '评论ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父评论ID（用于回复）',
    `user_id` BIGINT NOT NULL COMMENT '评论人ID',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `quote_text` TEXT COMMENT '引用的文档内容',
    `position` VARCHAR(100) COMMENT '评论位置标记（行号、段落ID等）',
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

-- 34. 文档模板表 (快速创建标准文档)
CREATE TABLE IF NOT EXISTS `kb_document_templates` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '模板ID',
    `name` VARCHAR(200) NOT NULL COMMENT '模板名称',
    `description` TEXT COMMENT '模板描述',
    `category` VARCHAR(50) COMMENT '模板分类（需求文档、技术方案、会议纪要等）',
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

-- ============================================
-- 第八部分: 智能表格
-- ============================================

-- 30. 智能表格定义
CREATE TABLE IF NOT EXISTS `smart_tables` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '表格ID',
    `name` VARCHAR(100) NOT NULL COMMENT '表格名称',
    `icon` VARCHAR(50) DEFAULT 'icon-table' COMMENT '图标',
    `description` TEXT COMMENT '描述',
    `space_id` BIGINT COMMENT '关联空间ID',
    `ai_enabled` TINYINT DEFAULT 0 COMMENT '是否启用AI增强',
    `realtime_enabled` TINYINT DEFAULT 0 COMMENT '是否启用实时协作',
    `offline_enabled` TINYINT DEFAULT 1 COMMENT '是否支持离线编辑',
    `created_by` BIGINT NOT NULL COMMENT '创建人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_space` (`space_id`),
    INDEX `idx_creator` (`created_by`),
    FOREIGN KEY (`created_by`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格定义表';

-- 31. 字段定义
CREATE TABLE IF NOT EXISTS `smart_table_fields` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字段ID',
    `table_id` BIGINT NOT NULL COMMENT '表格ID',
    `name` VARCHAR(100) NOT NULL COMMENT '字段名称',
    `field_key` VARCHAR(50) NOT NULL COMMENT '字段标识',
    `field_type` VARCHAR(30) NOT NULL COMMENT '字段类型',
    `options` JSON COMMENT '字段配置',
    `width` INT DEFAULT 150 COMMENT '列宽',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `required` TINYINT DEFAULT 0 COMMENT '是否必填',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_table` (`table_id`),
    UNIQUE KEY `uk_table_field_key` (`table_id`, `field_key`),
    FOREIGN KEY (`table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格字段定义表';

-- 32. 视图定义
CREATE TABLE IF NOT EXISTS `smart_table_views` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '视图ID',
    `table_id` BIGINT NOT NULL COMMENT '表格ID',
    `name` VARCHAR(100) NOT NULL COMMENT '视图名称',
    `view_type` VARCHAR(20) DEFAULT 'grid' COMMENT '视图类型',
    `config` JSON COMMENT '视图配置',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `is_default` TINYINT DEFAULT 0 COMMENT '是否默认',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_table` (`table_id`),
    FOREIGN KEY (`table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格视图定义表';

-- 33. 数据记录
CREATE TABLE IF NOT EXISTS `smart_table_records` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    `table_id` BIGINT NOT NULL COMMENT '表格ID',
    `data` JSON NOT NULL COMMENT '动态字段数据',
    `created_by` BIGINT COMMENT '创建人ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记',
    INDEX `idx_table` (`table_id`),
    INDEX `idx_creator` (`created_by`),
    FOREIGN KEY (`table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`created_by`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格数据记录表';

CREATE TABLE IF NOT EXISTS `smart_table_members` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `table_id` BIGINT NOT NULL,
    `user_id` BIGINT NOT NULL,
    `permission` VARCHAR(20) NOT NULL DEFAULT 'view',
    `invited_by` BIGINT NOT NULL,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    UNIQUE KEY `uk_smart_table_members_table_user` (`table_id`, `user_id`),
    INDEX `idx_smart_table_members_table_id` (`table_id`),
    INDEX `idx_smart_table_members_user_id` (`user_id`),
    INDEX `idx_smart_table_members_invited_by` (`invited_by`),
    FOREIGN KEY (`table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`invited_by`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格查看成员';

-- 34. 智能表格模板
CREATE TABLE IF NOT EXISTS `smart_table_templates` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(100) NOT NULL COMMENT '模板名称',
    `icon` VARCHAR(50) DEFAULT 'icon-table' COMMENT '图标',
    `description` VARCHAR(500) COMMENT '模板描述',
    `category` VARCHAR(50) NOT NULL COMMENT '分类',
    `fields` JSON NOT NULL COMMENT '字段定义',
    `views` JSON COMMENT '视图定义',
    `sample_records` JSON COMMENT '示例数据',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_smart_table_templates_name_category` (`name`, `category`),
    INDEX `idx_smart_table_templates_category` (`category`),
    INDEX `idx_smart_table_templates_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格模板';

-- 35. 智能表格收集表单
CREATE TABLE IF NOT EXISTS `smart_table_forms` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `table_id` BIGINT NOT NULL COMMENT '关联表格ID',
    `name` VARCHAR(200) NOT NULL COMMENT '表单名称',
    `token` VARCHAR(64) NOT NULL COMMENT '公开访问令牌',
    `fields` JSON COMMENT '表单字段白名单',
    `settings` JSON COMMENT '表单设置',
    `enabled` TINYINT DEFAULT 1 COMMENT '是否启用',
    `expires_at` DATETIME COMMENT '过期时间',
    `max_responses` INT COMMENT '最大回复数',
    `response_count` INT DEFAULT 0 COMMENT '已回复数',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    UNIQUE KEY `uk_smart_table_forms_token` (`token`),
    INDEX `idx_smart_table_forms_table_id` (`table_id`),
    INDEX `idx_smart_table_forms_enabled` (`enabled`),
    INDEX `idx_smart_table_forms_table_enabled` (`table_id`, `enabled`),
    INDEX `idx_smart_table_forms_expires_at` (`expires_at`),
    INDEX `idx_smart_table_forms_deleted` (`deleted`),
    FOREIGN KEY (`table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格收集表';

-- 35.1 智能表格业务数据汇总配置
CREATE TABLE IF NOT EXISTS `smart_table_data_sync_configs` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `table_id` BIGINT NOT NULL COMMENT '智能表格ID',
    `enabled_sources` JSON COMMENT '已启用的数据来源，如 activities/projects/leads/clients/products/quotes',
    `auto_update` TINYINT DEFAULT 1 COMMENT '是否开启自动更新',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT DEFAULT 0,
    UNIQUE KEY `uk_smart_table_data_sync_table` (`table_id`),
    INDEX `idx_smart_table_data_sync_auto_update` (`auto_update`),
    FOREIGN KEY (`table_id`) REFERENCES `smart_tables`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格业务数据汇总配置表';

-- 36. 智能表格字段关系(关联字段)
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格字段关系';

-- 37. 公式字段缓存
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能表格公式缓存';

-- 38. 工作流/自动化
CREATE TABLE IF NOT EXISTS `workflows` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(200) NOT NULL,
    `description` TEXT,
    `entity_type` VARCHAR(50),
    `event` VARCHAR(100),
    `condition_type` VARCHAR(50),
    `conditions` JSON,
    `actions` JSON,
    `status` INT DEFAULT 1 COMMENT '1=启用 0=禁用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流';

CREATE TABLE IF NOT EXISTS `webhooks` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(200) NOT NULL,
    `description` TEXT,
    `entity_type` VARCHAR(50),
    `method` VARCHAR(10) DEFAULT 'POST',
    `end_point` VARCHAR(500),
    `headers` JSON,
    `query_params` JSON,
    `payload_type` VARCHAR(20) DEFAULT 'default',
    `raw_payload_type` VARCHAR(20),
    `payload` TEXT,
    `status` INT DEFAULT 1 COMMENT '1=启用 0=禁用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Webhooks';

CREATE TABLE IF NOT EXISTS `marketing_events` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(200) NOT NULL,
    `description` TEXT,
    `date` DATE,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='营销事件';

CREATE TABLE IF NOT EXISTS `marketing_campaigns` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(200) NOT NULL,
    `subject` VARCHAR(500),
    `marketing_event_id` BIGINT,
    `status` INT DEFAULT 1 COMMENT '1=启用 0=禁用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    FOREIGN KEY (`marketing_event_id`) REFERENCES `marketing_events`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='营销活动';

-- 39. 工作流执行记录
CREATE TABLE IF NOT EXISTS `workflow_executions` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `workflow_id` BIGINT NOT NULL,
    `trigger_data` JSON,
    `execution_status` VARCHAR(50) DEFAULT 'running',
    `steps_executed` INT DEFAULT 0,
    `total_steps` INT DEFAULT 0,
    `result` JSON,
    `error_message` TEXT,
    `started_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `completed_at` DATETIME,
    INDEX `idx_workflow_executions_workflow_id` (`workflow_id`),
    FOREIGN KEY (`workflow_id`) REFERENCES `workflows`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作流执行记录';

-- 40. 块级文档系统
CREATE TABLE IF NOT EXISTS `document_blocks` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `document_id` BIGINT NOT NULL COMMENT '所属文档ID',
    `type` VARCHAR(50) NOT NULL COMMENT '块类型',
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档块';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档块引用';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档块评论';

-- 41. AI 会话/命令
CREATE TABLE IF NOT EXISTS `ai_conversations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `session_id` VARCHAR(128) NOT NULL,
    `message_type` VARCHAR(50) NOT NULL COMMENT 'user/assistant/system',
    `content` LONGTEXT,
    `context` JSON,
    `tokens_used` INT DEFAULT 0,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_ai_conversations_user_session` (`user_id`, `session_id`),
    INDEX `idx_ai_conversations_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI会话消息';

CREATE TABLE IF NOT EXISTS `ai_commands` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `command` VARCHAR(100) NOT NULL COMMENT '命令如 /expand /summarize',
    `description` TEXT COMMENT '命令描述',
    `prompt_template` TEXT NOT NULL COMMENT '提示词模板',
    `enabled` BOOLEAN DEFAULT TRUE,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_ai_commands` (`command`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI命令配置';

-- 42. 实时协作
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线会话';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CRDT操作日志';

-- 43. 项目健康度历史
CREATE TABLE IF NOT EXISTS `project_health_metrics` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `project_id` BIGINT NOT NULL,
    `health_score` DECIMAL(5,2) NOT NULL COMMENT '健康分 0-100',
    `schedule_adherence` DECIMAL(5,2),
    `budget_utilization` DECIMAL(5,2),
    `team_velocity` DECIMAL(10,2),
    `risk_count` INT DEFAULT 0 COMMENT '风险数量',
    `ai_prediction` JSON COMMENT 'AI预测结果',
    `calculated_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_health_metrics_project` (`project_id`),
    INDEX `idx_health_metrics_calculated_at` (`calculated_at`),
    FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目健康度';

-- 44. 客户门户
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户门户Token';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户门户访问日志';

-- ============================================
-- 第八部分(续): 公告与横幅
-- ============================================

-- 公告表
CREATE TABLE IF NOT EXISTS `announcements` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(200) NOT NULL COMMENT '公告标题',
    `content` TEXT COMMENT '公告内容',
    `status` TINYINT DEFAULT 0 COMMENT '0-草稿 1-已发布 2-已下线',
    `audience_type` VARCHAR(50) DEFAULT 'ALL' COMMENT '受众类型: ALL / USER_IDS',
    `audience_config` JSON COMMENT '受众配置(JSON)',
    `start_at` DATETIME COMMENT '生效开始时间',
    `end_at` DATETIME COMMENT '生效结束时间',
    `priority` INT DEFAULT 0 COMMENT '优先级(数值越大越优先)',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX `idx_announcements_status` (`status`),
    INDEX `idx_announcements_priority` (`priority`),
    INDEX `idx_announcements_time` (`start_at`, `end_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告';

-- 公告阅读回执表
CREATE TABLE IF NOT EXISTS `announcement_reads` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `announcement_id` BIGINT NOT NULL COMMENT '公告ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `read_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '阅读时间',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_announcement_user` (`announcement_id`, `user_id`),
    INDEX `idx_announcement_reads_user` (`user_id`),
    INDEX `idx_announcement_reads_announcement` (`announcement_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告阅读回执';

-- 横幅表
CREATE TABLE IF NOT EXISTS `banners` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(200) COMMENT '横幅标题',
    `message` TEXT COMMENT '横幅内容',
    `level` VARCHAR(20) DEFAULT 'INFO' COMMENT '级别: INFO / WARNING / ERROR / SUCCESS',
    `position` VARCHAR(20) DEFAULT 'TOP' COMMENT '展示位置: TOP',
    `status` TINYINT DEFAULT 0 COMMENT '0-草稿 1-已发布 2-已下线',
    `audience_type` VARCHAR(50) DEFAULT 'ALL' COMMENT '受众类型: ALL / USER_IDS',
    `audience_config` JSON COMMENT '受众配置(JSON)',
    `start_at` DATETIME COMMENT '生效开始时间',
    `end_at` DATETIME COMMENT '生效结束时间',
    `priority` INT DEFAULT 0 COMMENT '优先级(数值越大越优先)',
    `closable` TINYINT DEFAULT 1 COMMENT '是否可关闭 0-否 1-是',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0,
    INDEX `idx_banners_status` (`status`),
    INDEX `idx_banners_position` (`position`),
    INDEX `idx_banners_priority` (`priority`),
    INDEX `idx_banners_time` (`start_at`, `end_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='横幅';

-- 横幅关闭记录表
CREATE TABLE IF NOT EXISTS `banner_dismissals` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `banner_id` BIGINT NOT NULL COMMENT '横幅ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `dismissed_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '关闭时间',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_banner_user` (`banner_id`, `user_id`),
    INDEX `idx_banner_dismissals_user` (`user_id`),
    INDEX `idx_banner_dismissals_banner` (`banner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='横幅关闭记录';

-- ============================================
-- 第九部分: 初始数据
-- ============================================

-- 插入默认角色
INSERT INTO `roles` (`name`, `description`, `permission_type`, `permissions`) VALUES
('管理员', '系统管理员，拥有所有权限', 'all', '["*"]'),
('销售经理', '销售团队管理者', 'custom', '["leads.*", "persons.*", "quotes.*", "activities.*", "clients.*"]'),
('销售员', '普通销售人员', 'custom', '["leads.view", "leads.create", "leads.edit", "persons.view", "quotes.view", "quotes.create"]'),
('项目经理', '项目管理人员', 'custom', '["projects.*", "clients.*", "knowledge.*"]');

-- 插入默认AI命令（幂等更新）
INSERT INTO `ai_commands` (`command`, `description`, `prompt_template`, `enabled`) VALUES
('/expand', '扩展当前段落', '请扩展以下内容，保持原意并添加更多细节：\n\n{content}', 1),
('/summarize', '总结选中文本', '请总结以下内容，保持简洁明了：\n\n{content}', 1),
('/translate', '翻译到指定语言', '请将以下内容翻译成{language}：\n\n{content}', 1),
('/rewrite', '改写语气', '请将以下内容改写成{tone}语气：\n\n{content}', 1),
('/generate', '基于上下文生成内容', '基于以下上下文生成关于{topic}的内容：\n\n{context}', 1),
('/extract-tasks', '提取任务项', '从以下内容中提取所有任务项，以列表形式输出：\n\n{content}', 1)
ON DUPLICATE KEY UPDATE
  `description` = VALUES(`description`),
  `prompt_template` = VALUES(`prompt_template`),
  `enabled` = VALUES(`enabled`);

-- 插入默认标签
INSERT INTO `tags` (`name`, `color`, `user_id`) VALUES
('重要', '#EF4444', 1),
('紧急', '#F97316', 1),
('VIP客户', '#8B5CF6', 1),
('长期合作', '#10B981', 1),
('潜在客户', '#3B82F6', 1),
('已成交', '#22C55E', 1),
('跟进中', '#F59E0B', 1),
('待确认', '#6B7280', 1);

-- 插入线索来源
INSERT INTO `lead_sources` (`name`) VALUES
('网站'),
('电话'),
('邮件'),
('推荐'),
('展会'),
('广告'),
('社交媒体'),
('其他');

-- 插入线索类型
INSERT INTO `lead_types` (`name`) VALUES
('新业务'),
('现有客户扩展'),
('合作伙伴'),
('渠道代理');

-- 插入默认销售管道
INSERT INTO `lead_pipelines` (`name`, `is_default`, `rotten_days`) VALUES
('标准销售流程', 1, 30),
('大客户流程', 0, 45),
('快速成交流程', 0, 14);

-- 插入默认销售阶段
INSERT INTO `lead_stages` (`name`, `pipeline_id`, `probability`, `sort_order`) VALUES
('初步接触', 1, 10, 1),
('需求确认', 1, 25, 2),
('方案演示', 1, 50, 3),
('商务谈判', 1, 75, 4),
('合同签订', 1, 90, 5),
('赢单', 1, 100, 6);

-- 插入示例大客户
INSERT INTO `clients` (`name`, `emails`, `contact_numbers`, `job_title`, `organization`, `industry`, `strategic_level`, `health_score`, `creator_id`) VALUES
('张三', '["zhangsan@tencent.com"]', '["13800138000"]', 'CEO', '腾讯科技', '互联网', 'S', 95, 1),
('李四', '["lisi@alibaba.com"]', '["13900139000"]', 'CTO', '阿里巴巴', '互联网', 'S', 88, 1),
('王五', '["wangwu@huawei.com"]', '["13700137000"]', '采购总监', '华为技术', '通信', 'A', 82, 1),
('赵六', '["zhaoliu@bytedance.com"]', '["13600136000"]', '产品经理', '字节跳动', '互联网', 'A', 78, 1);

-- 插入知识库空间
INSERT INTO `kb_spaces` (`name`, `icon`, `description`, `access_level`, `creator_id`) VALUES
('项目管理最佳实践', 'management', '收录各类项目管理经验和模板', 'team', 1),
('客户对接指南', 'user', '大客户对接流程和注意事项', 'team', 1),
('技术文档', 'document', '系统使用说明和技术文档', 'public', 1),
('内部培训资料', 'education', '员工培训和学习资料', 'private', 1);

-- 插入知识库文档
INSERT INTO `kb_documents` (`space_id`, `parent_id`, `title`, `content`, `type`, `sort_order`, `creator_id`) VALUES
(1, 0, '项目启动检查清单', '# 项目启动检查清单\n\n## 前期准备\n- [ ] 明确项目目标\n- [ ] 确定项目范围\n- [ ] 识别关键干系人\n\n## 资源配置\n- [ ] 组建项目团队\n- [ ] 确认预算\n- [ ] 准备必要工具', 1, 1, 1),
(1, 0, '项目复盘模板', '# 项目复盘模板\n\n## 项目概况\n- 项目名称：\n- 项目周期：\n- 项目成员：\n\n## 成功经验\n\n## 遇到的问题\n\n## 改进建议', 1, 2, 1),
(2, 0, '大客户首次对接流程', '# 大客户首次对接流程\n\n## 准备阶段\n1. 了解客户背景\n2. 准备公司介绍材料\n3. 制定沟通策略\n\n## 对接阶段\n1. 自我介绍\n2. 了解客户需求\n3. 展示解决方案', 1, 1, 1);

-- 完成提示
SELECT '数据库初始化完成!' AS message;
