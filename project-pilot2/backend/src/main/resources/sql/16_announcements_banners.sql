-- ============================================
-- 16. 公告与横幅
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
