CREATE TABLE IF NOT EXISTS `risks` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `project_id` BIGINT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `description` TEXT,
  `severity` VARCHAR(20) DEFAULT 'medium',
  `status` VARCHAR(20) DEFAULT 'active',
  `mitigation` TEXT,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  INDEX `idx_risks_project_id` (`project_id`),
  INDEX `idx_risks_severity` (`severity`),
  INDEX `idx_risks_status` (`status`),
  FOREIGN KEY (`project_id`) REFERENCES `projects`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

