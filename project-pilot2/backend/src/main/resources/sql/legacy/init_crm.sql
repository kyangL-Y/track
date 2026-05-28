-- ProjectPilot CRM 数据库初始化脚本
-- 基于 Krayin CRM 数据库结构

-- 创建数据库
CREATE DATABASE IF NOT EXISTS project_pilot CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE project_pilot;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
    username VARCHAR(100) NOT NULL COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码（加密）',
    nickname VARCHAR(100) COMMENT '昵称',
    email VARCHAR(100) UNIQUE NOT NULL COMMENT '邮箱',
    avatar VARCHAR(255) COMMENT '头像URL',
    role_id BIGINT COMMENT '角色ID',
    status TINYINT DEFAULT 0 COMMENT '状态：0=禁用，1=启用',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_email (email),
    INDEX idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 2. 角色表
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '角色ID',
    name VARCHAR(100) NOT NULL COMMENT '角色名称',
    description TEXT COMMENT '角色描述',
    permission_type VARCHAR(50) COMMENT '权限类型：all=全部权限，custom=自定义权限',
    permissions JSON COMMENT '权限列表（JSON格式）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';

-- 3. 组织表
CREATE TABLE IF NOT EXISTS organizations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '组织ID',
    name VARCHAR(255) NOT NULL UNIQUE COMMENT '组织名称',
    address JSON COMMENT '地址信息（JSON格式）',
    user_id BIGINT COMMENT '负责人用户ID',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_user_id (user_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='客户组织表';

-- 4. 客户/联系人表
CREATE TABLE IF NOT EXISTS persons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '客户ID',
    name VARCHAR(255) NOT NULL COMMENT '客户姓名',
    emails JSON COMMENT '邮箱列表（JSON数组）',
    contact_numbers JSON COMMENT '联系电话列表（JSON数组）',
    job_title VARCHAR(255) COMMENT '职位',
    organization_id BIGINT COMMENT '所属组织ID',
    user_id BIGINT COMMENT '负责人用户ID',
    unique_id VARCHAR(100) UNIQUE COMMENT '唯一标识符',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_organization_id (organization_id),
    INDEX idx_user_id (user_id),
    INDEX idx_unique_id (unique_id),
    FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE SET NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='客户联系人表';

-- 5. 线索来源表
CREATE TABLE IF NOT EXISTS lead_sources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '线索来源ID',
    name VARCHAR(100) NOT NULL COMMENT '来源名称（如：网站、电话、邮件等）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='线索来源字典表';

-- 6. 线索类型表
CREATE TABLE IF NOT EXISTS lead_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '线索类型ID',
    name VARCHAR(100) NOT NULL COMMENT '类型名称（如：新业务、现有客户等）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='线索类型字典表';

-- 7. 销售管道表
CREATE TABLE IF NOT EXISTS lead_pipelines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '管道ID',
    name VARCHAR(100) NOT NULL COMMENT '管道名称',
    is_default TINYINT DEFAULT 0 COMMENT '是否默认管道：0=否，1=是',
    rotten_days INT COMMENT '线索腐烂天数（超过此天数未跟进视为腐烂）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='销售管道配置表';

-- 8. 销售阶段表
CREATE TABLE IF NOT EXISTS lead_stages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '阶段ID',
    name VARCHAR(100) NOT NULL COMMENT '阶段名称（如：初步接触、需求确认等）',
    sort_order INT DEFAULT 0 COMMENT '排序顺序',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='销售阶段配置表';

-- 9. 线索表
CREATE TABLE IF NOT EXISTS leads (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '线索ID',
    title VARCHAR(255) NOT NULL COMMENT '线索标题',
    description TEXT COMMENT '线索描述',
    lead_value DECIMAL(12,4) COMMENT '线索价值（预估金额）',
    status TINYINT DEFAULT 0 COMMENT '线索状态：0=进行中，1=已赢单，2=已输单',
    lost_reason TEXT COMMENT '输单原因',
    closed_at TIMESTAMP NULL COMMENT '关闭时间（赢单或输单时间）',
    expected_close_date DATE COMMENT '预计成交日期',
    user_id BIGINT COMMENT '负责人用户ID',
    person_id BIGINT COMMENT '关联客户ID',
    lead_source_id BIGINT COMMENT '线索来源ID',
    lead_type_id BIGINT COMMENT '线索类型ID',
    lead_pipeline_id BIGINT COMMENT '所属销售管道ID',
    lead_stage_id BIGINT COMMENT '当前销售阶段ID',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_person_id (person_id),
    INDEX idx_status (status),
    INDEX idx_pipeline_id (lead_pipeline_id),
    INDEX idx_stage_id (lead_stage_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (person_id) REFERENCES persons(id) ON DELETE SET NULL,
    FOREIGN KEY (lead_source_id) REFERENCES lead_sources(id) ON DELETE SET NULL,
    FOREIGN KEY (lead_type_id) REFERENCES lead_types(id) ON DELETE SET NULL,
    FOREIGN KEY (lead_pipeline_id) REFERENCES lead_pipelines(id) ON DELETE SET NULL,
    FOREIGN KEY (lead_stage_id) REFERENCES lead_stages(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='销售线索表';

-- 10. 产品表
CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '产品ID',
    sku VARCHAR(100) UNIQUE NOT NULL COMMENT '产品SKU编码（唯一）',
    name VARCHAR(255) COMMENT '产品名称',
    description TEXT COMMENT '产品描述',
    quantity INT DEFAULT 0 COMMENT '库存数量',
    price DECIMAL(12,4) COMMENT '产品单价',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_sku (sku)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='产品信息表';

-- 11. 报价表
CREATE TABLE IF NOT EXISTS quotes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '报价ID',
    subject VARCHAR(255) NOT NULL COMMENT '报价主题',
    description TEXT COMMENT '报价描述',
    billing_address JSON COMMENT '账单地址（JSON格式）',
    shipping_address JSON COMMENT '收货地址（JSON格式）',
    discount_percent DECIMAL(12,4) DEFAULT 0 COMMENT '折扣百分比',
    discount_amount DECIMAL(12,4) COMMENT '折扣金额',
    tax_amount DECIMAL(12,4) COMMENT '税额',
    adjustment_amount DECIMAL(12,4) COMMENT '调整金额',
    sub_total DECIMAL(12,4) COMMENT '小计金额',
    grand_total DECIMAL(12,4) COMMENT '总计金额',
    expired_at TIMESTAMP NULL COMMENT '报价过期时间',
    person_id BIGINT COMMENT '客户ID',
    user_id BIGINT COMMENT '创建人用户ID',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_person_id (person_id),
    INDEX idx_user_id (user_id),
    FOREIGN KEY (person_id) REFERENCES persons(id) ON DELETE SET NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报价单表';

-- 12. 报价项表
CREATE TABLE IF NOT EXISTS quote_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '报价项ID',
    quote_id BIGINT NOT NULL COMMENT '所属报价单ID',
    product_id BIGINT COMMENT '产品ID',
    sku VARCHAR(100) COMMENT '产品SKU编码',
    name VARCHAR(255) COMMENT '产品名称',
    quantity INT NOT NULL COMMENT '数量',
    price DECIMAL(12,4) NOT NULL COMMENT '单价',
    total DECIMAL(12,4) NOT NULL COMMENT '小计金额',
    discount_amount DECIMAL(12,4) COMMENT '折扣金额',
    tax_amount DECIMAL(12,4) COMMENT '税额',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_quote_id (quote_id),
    INDEX idx_product_id (product_id),
    FOREIGN KEY (quote_id) REFERENCES quotes(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报价单明细表';

-- 13. 活动表
CREATE TABLE IF NOT EXISTS activities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '活动ID',
    title VARCHAR(255) COMMENT '活动标题',
    type VARCHAR(50) COMMENT '活动类型：call=电话，meeting=会议，lunch=午餐，task=任务，deadline=截止日期',
    comment TEXT COMMENT '活动备注',
    additional JSON COMMENT '附加信息（JSON格式）',
    schedule_from TIMESTAMP NULL COMMENT '活动开始时间',
    schedule_to TIMESTAMP NULL COMMENT '活动结束时间',
    is_done TINYINT DEFAULT 0 COMMENT '是否完成：0=未完成，1=已完成',
    location VARCHAR(255) COMMENT '活动地点',
    user_id BIGINT COMMENT '负责人用户ID',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_type (type),
    INDEX idx_is_done (is_done),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='客户活动记录表';

-- 14. 邮件表
CREATE TABLE IF NOT EXISTS emails (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '邮件ID',
    subject VARCHAR(500) COMMENT '邮件主题',
    source VARCHAR(50) COMMENT '邮件来源：inbox=收件箱，sent=已发送，draft=草稿，trash=垃圾箱，spam=垃圾邮件',
    user_id BIGINT COMMENT '用户ID',
    name VARCHAR(255) COMMENT '邮件名称',
    reply TEXT COMMENT '回复内容',
    is_read TINYINT DEFAULT 0 COMMENT '是否已读：0=未读，1=已读',
    folders JSON COMMENT '文件夹列表（JSON数组）',
    `from` VARCHAR(255) COMMENT '发件人邮箱',
    sender VARCHAR(255) COMMENT '发件人姓名',
    reply_to JSON COMMENT '回复地址列表（JSON数组）',
    cc JSON COMMENT '抄送地址列表（JSON数组）',
    bcc JSON COMMENT '密送地址列表（JSON数组）',
    unique_id VARCHAR(255) COMMENT '邮件唯一标识',
    message_id VARCHAR(255) COMMENT '邮件消息ID',
    reference_ids JSON COMMENT '引用邮件ID列表（JSON数组）',
    person_id BIGINT COMMENT '关联客户ID',
    lead_id BIGINT COMMENT '关联线索ID',
    parent_id BIGINT COMMENT '父邮件ID（用于邮件线程）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_source (source),
    INDEX idx_person_id (person_id),
    INDEX idx_lead_id (lead_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (person_id) REFERENCES persons(id) ON DELETE SET NULL,
    FOREIGN KEY (lead_id) REFERENCES leads(id) ON DELETE SET NULL,
    FOREIGN KEY (parent_id) REFERENCES emails(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='邮件管理表';

-- 15. 标签表
CREATE TABLE IF NOT EXISTS tags (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '标签ID',
    name VARCHAR(100) NOT NULL COMMENT '标签名称',
    color VARCHAR(50) COMMENT '标签颜色（十六进制颜色值）',
    user_id BIGINT COMMENT '创建人用户ID',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '软删除标记：0=未删除，1=已删除',
    INDEX idx_user_id (user_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签管理表';

-- 插入初始数据

-- 插入默认角色
INSERT INTO roles (name, description, permission_type, permissions) VALUES
('管理员', '系统管理员，拥有所有权限', 'all', '["*"]'),
('销售经理', '销售团队管理者', 'custom', '["leads.*", "persons.*", "quotes.*", "activities.*"]'),
('销售员', '普通销售人员', 'custom', '["leads.view", "leads.create", "persons.view", "quotes.create"]');

-- 安全提示：不再预置默认管理员口令账号
-- 请通过 /api/auth/register 创建初始管理员用户，并在创建后设置 role_id=1

-- 插入默认线索来源
INSERT INTO lead_sources (name) VALUES
('网站'),
('电话'),
('邮件'),
('推荐'),
('展会'),
('广告'),
('其他');

-- 插入默认线索类型
INSERT INTO lead_types (name) VALUES
('新业务'),
('现有客户'),
('合作伙伴'),
('渠道');

-- 插入默认销售管道
INSERT INTO lead_pipelines (name, is_default, rotten_days) VALUES
('标准销售流程', 1, 30);

-- 插入默认销售阶段
INSERT INTO lead_stages (name, sort_order) VALUES
('初步接触', 1),
('需求确认', 2),
('方案演示', 3),
('商务谈判', 4),
('合同签订', 5);

-- 完成
SELECT 'Database initialization completed successfully!' AS message;
