-- Smart Table Forms (Collection Forms)
CREATE TABLE IF NOT EXISTS smart_table_forms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id BIGINT NOT NULL COMMENT '关联表格ID',
    name VARCHAR(200) NOT NULL COMMENT '表单名称',
    token VARCHAR(64) NOT NULL COMMENT '公开访问令牌',
    fields JSON COMMENT '表单字段白名单',
    settings JSON COMMENT '表单设置',
    enabled TINYINT DEFAULT 1 COMMENT '是否启用',
    expires_at DATETIME COMMENT '过期时间',
    max_responses INT COMMENT '最大回复数',
    response_count INT DEFAULT 0 COMMENT '已回复数',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_token (token),
    INDEX idx_table_id (table_id),
    INDEX idx_enabled (enabled),
    INDEX idx_table_enabled (table_id, enabled),
    INDEX idx_expires_at (expires_at),
    INDEX idx_deleted (deleted),
    FOREIGN KEY (table_id) REFERENCES smart_tables(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='智能表格收集表';
