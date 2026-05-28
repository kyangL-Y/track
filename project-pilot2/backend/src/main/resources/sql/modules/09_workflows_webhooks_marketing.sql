-- =============================================
-- 09: Workflows, Webhooks, Marketing 模块
-- =============================================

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `marketing_events` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name` VARCHAR(200) NOT NULL,
    `description` TEXT,
    `date` DATE,
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
