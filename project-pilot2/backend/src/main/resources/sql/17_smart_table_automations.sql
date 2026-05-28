-- Smart Table Automations
CREATE TABLE IF NOT EXISTS smart_table_automations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL DEFAULT '',
    description TEXT,
    trigger_type VARCHAR(50) NOT NULL COMMENT 'record_created, record_updated, field_changed, scheduled, button',
    trigger_config JSON,
    condition_config JSON,
    action_type VARCHAR(50) NOT NULL COMMENT 'update_record, create_record, send_notification, call_ai, webhook',
    action_config JSON,
    enabled TINYINT(1) DEFAULT 1,
    execution_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT(1) DEFAULT 0,
    INDEX idx_table_id (table_id),
    FOREIGN KEY (table_id) REFERENCES smart_tables(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
