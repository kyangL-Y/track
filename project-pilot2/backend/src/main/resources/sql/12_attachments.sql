CREATE TABLE IF NOT EXISTS `attachments` (
  `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
  `file_name` VARCHAR(500) NOT NULL COMMENT '原始文件名',
  `cos_key` VARCHAR(500) NOT NULL COMMENT 'COS对象键',
  `file_size` BIGINT DEFAULT 0 COMMENT '文件大小(字节)',
  `content_type` VARCHAR(200) DEFAULT '' COMMENT 'MIME类型',
  `entity_type` VARCHAR(50) NOT NULL COMMENT '关联实体类型',
  `entity_id` BIGINT NOT NULL COMMENT '关联实体ID',
  `upload_user_id` BIGINT NOT NULL COMMENT '上传用户ID',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `deleted` TINYINT DEFAULT 0,
  INDEX `idx_entity` (`entity_type`, `entity_id`),
  INDEX `idx_user` (`upload_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件表';
