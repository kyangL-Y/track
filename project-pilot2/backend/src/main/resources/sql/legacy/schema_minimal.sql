-- ProjectPilot 数据库初始化脚本
-- 创建数据库
CREATE DATABASE IF NOT EXISTS project_pilot DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE project_pilot;

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    email VARCHAR(100),
    avatar VARCHAR(255),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 客户表（仅大客户项目使用）
CREATE TABLE IF NOT EXISTS clients (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    industry VARCHAR(50),
    strategic_level ENUM('S','A','B') DEFAULT 'B',
    health_score TINYINT DEFAULT 80,
    preferences JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 项目表（核心实体）
CREATE TABLE IF NOT EXISTS projects (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    type ENUM('大客户合作','内部活动','供应商对接','市场推广','其他') NOT NULL,
    client_id BIGINT NULL,
    creator_user_id BIGINT NOT NULL,
    status VARCHAR(20) DEFAULT '进行中',
    start_date DATE,
    end_date DATE,
    budget DECIMAL(12,2),
    description LONGTEXT,
    cos_keys JSON,
    health_score TINYINT DEFAULT 80,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (client_id) REFERENCES clients(id),
    FOREIGN KEY (creator_user_id) REFERENCES users(id),
    INDEX idx_creator (creator_user_id),
    INDEX idx_type (type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- AI 建议表
CREATE TABLE IF NOT EXISTS ai_suggestions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    insights TEXT,
    risks TEXT,
    recommendations TEXT,
    source_cases JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (project_id) REFERENCES projects(id),
    INDEX idx_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 项目草稿表
CREATE TABLE IF NOT EXISTS project_drafts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(200),
    type VARCHAR(50),
    client_id BIGINT NULL,
    start_date DATE,
    end_date DATE,
    budget DECIMAL(12,2),
    description LONGTEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 安全提示：不再写入默认测试账号，避免弱口令风险
-- 请通过 /api/auth/register 创建初始用户

-- 插入测试客户
INSERT INTO clients (name, industry, strategic_level, health_score) VALUES
('腾讯科技', '互联网', 'S', 90),
('阿里巴巴', '电商', 'S', 85),
('华为技术', '通信', 'A', 88),
('字节跳动', '互联网', 'A', 82);

-- =====================================================
-- 智能表格模块
-- =====================================================

-- 智能表格定义
CREATE TABLE IF NOT EXISTS smart_tables (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    icon VARCHAR(50) DEFAULT 'icon-table',
    description TEXT,
    space_id BIGINT,                    -- 可关联知识库空间
    created_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_space (space_id),
    INDEX idx_creator (created_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 字段定义
CREATE TABLE IF NOT EXISTS smart_table_fields (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    table_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    field_key VARCHAR(50) NOT NULL,     -- 字段标识，如 field_1, field_2
    field_type VARCHAR(30) NOT NULL,    -- text, number, select, multi_select, date, person, checkbox, url, email, phone, currency, percent, rating, progress
    options JSON,                       -- 字段配置：选项列表、默认值、格式等
    width INT DEFAULT 150,
    sort_order INT DEFAULT 0,
    required TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (table_id) REFERENCES smart_tables(id),
    INDEX idx_table (table_id),
    UNIQUE KEY uk_table_field_key (table_id, field_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 视图定义
CREATE TABLE IF NOT EXISTS smart_table_views (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    table_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    view_type VARCHAR(20) DEFAULT 'grid', -- grid, kanban, form, gallery, calendar
    config JSON,                        -- 筛选、排序、分组、隐藏列、看板分组字段等
    sort_order INT DEFAULT 0,
    is_default TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (table_id) REFERENCES smart_tables(id),
    INDEX idx_table (table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 数据记录
CREATE TABLE IF NOT EXISTS smart_table_records (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    table_id BIGINT NOT NULL,
    data JSON NOT NULL,                 -- 动态字段数据 {"field_1": "value1", "field_2": 123}
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (table_id) REFERENCES smart_tables(id),
    FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_table (table_id),
    INDEX idx_creator (created_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS smart_table_members (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    table_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    permission VARCHAR(20) NOT NULL DEFAULT 'view',
    invited_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_smart_table_members_table_user (table_id, user_id),
    INDEX idx_smart_table_members_table_id (table_id),
    INDEX idx_smart_table_members_user_id (user_id),
    INDEX idx_smart_table_members_invited_by (invited_by),
    FOREIGN KEY (table_id) REFERENCES smart_tables(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (invited_by) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 客户沟通记录表
CREATE TABLE IF NOT EXISTS client_communications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    client_id BIGINT NOT NULL,
    comm_time DATETIME NOT NULL COMMENT '沟通时间',
    comm_method VARCHAR(20) NOT NULL COMMENT '沟通方式: phone/wechat/email/meeting',
    summary VARCHAR(500) NOT NULL COMMENT '沟通摘要',
    content LONGTEXT COMMENT '详细内容',
    follow_up_user_id BIGINT COMMENT '跟进人ID',
    project_id BIGINT COMMENT '关联项目ID',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    FOREIGN KEY (client_id) REFERENCES clients(id),
    FOREIGN KEY (follow_up_user_id) REFERENCES users(id),
    FOREIGN KEY (project_id) REFERENCES projects(id),
    INDEX idx_client (client_id),
    INDEX idx_comm_time (comm_time),
    INDEX idx_follow_up_user (follow_up_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
