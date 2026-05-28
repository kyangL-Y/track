-- ============================================
-- 客户管理模块数据库表
-- 借鉴 Krayin CRM 的数据结构
-- ============================================

-- 客户表 (对应 Krayin 的 persons 表)
CREATE TABLE IF NOT EXISTS `clients` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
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
  `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
  `remark` TEXT COMMENT '备注',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT DEFAULT 0 COMMENT '软删除标记 (0=正常, 1=已删除)',
  INDEX `idx_name` (`name`),
  INDEX `idx_organization` (`organization`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_creator_id` (`creator_id`),
  INDEX `idx_strategic_level` (`strategic_level`),
  INDEX `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户表';

-- 客户标签表 (对应 Krayin 的 person_tags 表)
CREATE TABLE IF NOT EXISTS `client_tags` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `client_id` BIGINT NOT NULL COMMENT '客户ID',
  `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE CASCADE,
  INDEX `idx_client_id` (`client_id`),
  INDEX `idx_tag_name` (`tag_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户标签关联表';

-- 客户活动记录表 (对应 Krayin 的 person_activities 表)
CREATE TABLE IF NOT EXISTS `client_activities` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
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
  INDEX `idx_client_id` (`client_id`),
  INDEX `idx_activity_type` (`activity_type`),
  INDEX `idx_status` (`status`),
  INDEX `idx_scheduled_at` (`scheduled_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户活动记录表';

-- 客户洞察表 (商业化差异功能)
CREATE TABLE IF NOT EXISTS `client_insights` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `client_id` BIGINT NOT NULL COMMENT '客户ID',
  `insight_type` VARCHAR(50) NOT NULL COMMENT '洞察类型 (preference/risk/opportunity)',
  `content` TEXT NOT NULL COMMENT '洞察内容',
  `confidence` DECIMAL(3,2) DEFAULT 0.80 COMMENT '置信度 (0-1)',
  `source` VARCHAR(100) COMMENT '来源 (project_id/activity_id)',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  FOREIGN KEY (`client_id`) REFERENCES `clients`(`id`) ON DELETE CASCADE,
  INDEX `idx_client_id` (`client_id`),
  INDEX `idx_insight_type` (`insight_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户洞察表';

-- 插入示例数据
INSERT INTO `clients` (`name`, `emails`, `contact_numbers`, `job_title`, `organization`, `industry`, `strategic_level`, `health_score`, `creator_id`) VALUES
('张三', '["zhangsan@example.com"]', '["13800138000"]', 'CEO', '腾讯科技', '互联网', 'S', 95, 1),
('李四', '["lisi@example.com", "lisi@company.com"]', '["13900139000"]', 'CTO', '阿里巴巴', '互联网', 'A', 88, 1),
('王五', '["wangwu@example.com"]', '["13700137000"]', '采购经理', '华为技术', '通信', 'B', 75, 1);

INSERT INTO `client_tags` (`client_id`, `tag_name`) VALUES
(1, 'VIP客户'),
(1, '长期合作'),
(2, '技术导向'),
(3, '价格敏感');
