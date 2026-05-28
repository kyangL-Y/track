-- Smart Table Templates
CREATE TABLE IF NOT EXISTS smart_table_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT '模板名称',
    icon VARCHAR(50) DEFAULT 'icon-table' COMMENT '图标',
    description VARCHAR(500) COMMENT '模板描述',
    category VARCHAR(50) NOT NULL COMMENT '分类',
    fields JSON NOT NULL COMMENT '字段定义',
    views JSON COMMENT '视图定义',
    sample_records JSON COMMENT '示例数据',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category (category),
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='智能表格模板';

-- Preset templates
INSERT INTO smart_table_templates (name, icon, description, category, fields, views, sample_records) VALUES

-- 1. 销售报表
('销售报表', 'icon-chart', '跟踪销售数据和业绩指标', '业务管理',
 '[{"name":"产品名称","fieldKey":"field_1","fieldType":"text","width":200,"required":1},{"name":"销售金额","fieldKey":"field_2","fieldType":"currency","width":120},{"name":"销售日期","fieldKey":"field_3","fieldType":"date","width":120},{"name":"销售状态","fieldKey":"field_4","fieldType":"select","width":120,"options":{"options":[{"id":"pending","name":"待确认","color":"#E6A23C"},{"id":"confirmed","name":"已确认","color":"#409EFF"},{"id":"completed","name":"已完成","color":"#67C23A"},{"id":"cancelled","name":"已取消","color":"#F56C6C"}]}},{"name":"负责人","fieldKey":"field_5","fieldType":"person","width":100},{"name":"备注","fieldKey":"field_6","fieldType":"textarea","width":200}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按状态看板","viewType":"kanban","config":{"groupBy":"field_4"}}]',
 '[{"field_1":"企业版许可证","field_2":58000,"field_3":"2024-01-15","field_4":"completed","field_5":"张三"},{"field_1":"标准版许可证","field_2":28000,"field_3":"2024-01-20","field_4":"confirmed","field_5":"李四"},{"field_1":"咨询服务","field_2":15000,"field_3":"2024-02-01","field_4":"pending","field_5":"张三"}]'),

-- 2. 客户跟踪
('客户跟踪', 'icon-user', '管理客户信息、跟进活动和商机状态', '业务管理',
 '[{"name":"客户名称","fieldKey":"field_1","fieldType":"text","width":200,"required":1},{"name":"联系人","fieldKey":"field_2","fieldType":"person","width":120},{"name":"邮箱","fieldKey":"field_3","fieldType":"email","width":180},{"name":"电话","fieldKey":"field_4","fieldType":"phone","width":140},{"name":"客户等级","fieldKey":"field_5","fieldType":"select","width":100,"options":{"options":[{"id":"vip","name":"VIP","color":"#F56C6C"},{"id":"a","name":"A级","color":"#E6A23C"},{"id":"b","name":"B级","color":"#409EFF"},{"id":"c","name":"C级","color":"#909399"}]}},{"name":"跟进状态","fieldKey":"field_6","fieldType":"select","width":120,"options":{"options":[{"id":"new","name":"新客户","color":"#409EFF"},{"id":"following","name":"跟进中","color":"#E6A23C"},{"id":"signed","name":"已签约","color":"#67C23A"},{"id":"lost","name":"已流失","color":"#909399"}]}},{"name":"最近跟进","fieldKey":"field_7","fieldType":"date","width":120},{"name":"最近活动","fieldKey":"field_8","fieldType":"textarea","width":280},{"name":"活动类型","fieldKey":"field_9","fieldType":"select","width":120,"options":{"options":[{"id":"meeting","name":"会议","color":"#409EFF"},{"id":"call","name":"电话","color":"#67C23A"},{"id":"email","name":"邮件","color":"#E6A23C"},{"id":"wechat","name":"企业微信","color":"#07C160"}]}},{"name":"下次跟进","fieldKey":"field_10","fieldType":"date","width":120},{"name":"负责人","fieldKey":"field_11","fieldType":"person","width":120}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按等级看板","viewType":"kanban","config":{"groupBy":"field_5"}},{"name":"按活动类型看板","viewType":"kanban","config":{"groupBy":"field_9"}},{"name":"客户卡片","viewType":"gallery","config":{}}]',
 '[{"field_1":"JD","field_2":"张伟","field_3":"zhangwei@jd.com","field_4":"13800138001","field_5":"vip","field_6":"following","field_7":"2025-03-10","field_8":"项目例会：JD Project Management，确认里程碑与风险清单","field_9":"meeting","field_10":"2025-03-17","field_11":"李娜"},{"field_1":"Alibaba","field_2":"王磊","field_3":"wanglei@alibaba.com","field_4":"13800138002","field_5":"a","field_6":"following","field_7":"2025-02-15","field_8":"方案沟通：Alibaba ERP Upgrade，确定数据迁移窗口","field_9":"wechat","field_10":"2025-02-22","field_11":"王磊"},{"field_1":"ByteDance","field_2":"刘洋","field_3":"liuyang@bytedance.com","field_4":"13800138003","field_5":"a","field_6":"new","field_7":"2025-04-01","field_8":"需求澄清：ByteDance Marketing Platform，补充投放归因指标","field_9":"email","field_10":"2025-04-08","field_11":"王磊"}]'),

-- 3. 项目汇报
('项目汇报', 'icon-folder', '项目进度跟踪与里程碑管理', '项目管理',
 '[{"name":"项目名称","fieldKey":"field_1","fieldType":"text","width":200,"required":1},{"name":"负责人","fieldKey":"field_2","fieldType":"person","width":100},{"name":"进度","fieldKey":"field_3","fieldType":"progress","width":150},{"name":"优先级","fieldKey":"field_4","fieldType":"select","width":100,"options":{"options":[{"id":"high","name":"高","color":"#F56C6C"},{"id":"medium","name":"中","color":"#E6A23C"},{"id":"low","name":"低","color":"#67C23A"}]}},{"name":"状态","fieldKey":"field_5","fieldType":"select","width":100,"options":{"options":[{"id":"planning","name":"规划中","color":"#909399"},{"id":"in_progress","name":"进行中","color":"#E6A23C"},{"id":"completed","name":"已完成","color":"#67C23A"},{"id":"on_hold","name":"暂停","color":"#F56C6C"}]}},{"name":"截止日期","fieldKey":"field_6","fieldType":"date","width":120},{"name":"说明","fieldKey":"field_7","fieldType":"textarea","width":200}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按状态看板","viewType":"kanban","config":{"groupBy":"field_5"}}]',
 '[{"field_1":"官网改版","field_2":"张三","field_3":75,"field_4":"high","field_5":"in_progress","field_6":"2024-03-01"},{"field_1":"移动端开发","field_2":"李四","field_3":30,"field_4":"medium","field_5":"planning","field_6":"2024-06-01"}]'),

-- 4. 周报月报
('周报月报', 'icon-file', '团队周报和月报汇总', '团队协作',
 '[{"name":"报告标题","fieldKey":"field_1","fieldType":"text","width":200,"required":1},{"name":"报告类型","fieldKey":"field_2","fieldType":"select","width":100,"options":{"options":[{"id":"weekly","name":"周报","color":"#409EFF"},{"id":"monthly","name":"月报","color":"#67C23A"}]}},{"name":"提交人","fieldKey":"field_3","fieldType":"person","width":100},{"name":"提交日期","fieldKey":"field_4","fieldType":"date","width":120},{"name":"本期完成","fieldKey":"field_5","fieldType":"textarea","width":250},{"name":"下期计划","fieldKey":"field_6","fieldType":"textarea","width":250},{"name":"问题风险","fieldKey":"field_7","fieldType":"textarea","width":200}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按类型看板","viewType":"kanban","config":{"groupBy":"field_2"}}]',
 '[{"field_1":"第5周工作周报","field_2":"weekly","field_3":"张三","field_4":"2024-02-02","field_5":"完成模块A开发","field_6":"开始模块B测试","field_7":"无"}]'),

-- 5. 库存管理
('库存管理', 'icon-kanban', '产品库存跟踪和管理', '业务管理',
 '[{"name":"产品名称","fieldKey":"field_1","fieldType":"text","width":200,"required":1},{"name":"SKU","fieldKey":"field_2","fieldType":"text","width":120},{"name":"库存数量","fieldKey":"field_3","fieldType":"number","width":100},{"name":"单价","fieldKey":"field_4","fieldType":"currency","width":100},{"name":"分类","fieldKey":"field_5","fieldType":"select","width":100,"options":{"options":[{"id":"electronics","name":"电子产品","color":"#409EFF"},{"id":"office","name":"办公用品","color":"#67C23A"},{"id":"food","name":"食品","color":"#E6A23C"},{"id":"other","name":"其他","color":"#909399"}]}},{"name":"最低库存","fieldKey":"field_6","fieldType":"number","width":100},{"name":"供应商","fieldKey":"field_7","fieldType":"text","width":150}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按分类看板","viewType":"kanban","config":{"groupBy":"field_5"}}]',
 '[{"field_1":"笔记本电脑","field_2":"SKU001","field_3":50,"field_4":5999,"field_5":"electronics","field_6":10,"field_7":"联想"},{"field_1":"A4打印纸","field_2":"SKU002","field_3":200,"field_4":35,"field_5":"office","field_6":50,"field_7":"天章"}]'),

-- 6. 需求收集
('需求收集', 'icon-list', '产品需求收集和优先级管理', '项目管理',
 '[{"name":"需求标题","fieldKey":"field_1","fieldType":"text","width":200,"required":1},{"name":"提交人","fieldKey":"field_2","fieldType":"person","width":100},{"name":"优先级","fieldKey":"field_3","fieldType":"select","width":100,"options":{"options":[{"id":"p0","name":"P0-紧急","color":"#F56C6C"},{"id":"p1","name":"P1-高","color":"#E6A23C"},{"id":"p2","name":"P2-中","color":"#409EFF"},{"id":"p3","name":"P3-低","color":"#909399"}]}},{"name":"状态","fieldKey":"field_4","fieldType":"select","width":100,"options":{"options":[{"id":"new","name":"待评审","color":"#909399"},{"id":"accepted","name":"已采纳","color":"#67C23A"},{"id":"developing","name":"开发中","color":"#409EFF"},{"id":"done","name":"已完成","color":"#67C23A"},{"id":"rejected","name":"已拒绝","color":"#F56C6C"}]}},{"name":"需求描述","fieldKey":"field_5","fieldType":"textarea","width":300},{"name":"提交日期","fieldKey":"field_6","fieldType":"date","width":120}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按状态看板","viewType":"kanban","config":{"groupBy":"field_4"}},{"name":"按优先级看板","viewType":"kanban","config":{"groupBy":"field_3"}}]',
 '[{"field_1":"支持暗色模式","field_2":"用户A","field_3":"p1","field_4":"accepted","field_5":"希望增加暗色主题","field_6":"2024-01-10"},{"field_1":"移动端适配","field_2":"用户B","field_3":"p0","field_4":"developing","field_5":"手机端显示异常","field_6":"2024-01-15"}]'),

-- 7. Bug追踪
('Bug追踪', 'icon-tag', '软件Bug跟踪和修复管理', '项目管理',
 '[{"name":"Bug标题","fieldKey":"field_1","fieldType":"text","width":250,"required":1},{"name":"严重程度","fieldKey":"field_2","fieldType":"select","width":100,"options":{"options":[{"id":"critical","name":"致命","color":"#F56C6C"},{"id":"major","name":"严重","color":"#E6A23C"},{"id":"minor","name":"一般","color":"#409EFF"},{"id":"trivial","name":"轻微","color":"#909399"}]}},{"name":"状态","fieldKey":"field_3","fieldType":"select","width":100,"options":{"options":[{"id":"open","name":"待修复","color":"#F56C6C"},{"id":"fixing","name":"修复中","color":"#E6A23C"},{"id":"testing","name":"测试中","color":"#409EFF"},{"id":"closed","name":"已关闭","color":"#67C23A"}]}},{"name":"负责人","fieldKey":"field_4","fieldType":"person","width":100},{"name":"发现日期","fieldKey":"field_5","fieldType":"date","width":120},{"name":"Bug描述","fieldKey":"field_6","fieldType":"textarea","width":300}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按严重程度看板","viewType":"kanban","config":{"groupBy":"field_2"}},{"name":"按状态看板","viewType":"kanban","config":{"groupBy":"field_3"}}]',
 '[{"field_1":"登录页面白屏","field_2":"critical","field_3":"fixing","field_4":"张三","field_5":"2024-01-18","field_6":"Chrome浏览器打开登录页面偶尔白屏"},{"field_1":"导出CSV中文乱码","field_2":"major","field_3":"open","field_4":"李四","field_5":"2024-01-20","field_6":"导出CSV文件用Excel打开中文显示乱码"}]'),

-- 8. OKR目标
('OKR目标', 'icon-bookmark', 'OKR目标与关键结果管理', '团队协作',
 '[{"name":"目标(O)","fieldKey":"field_1","fieldType":"text","width":250,"required":1},{"name":"负责人","fieldKey":"field_2","fieldType":"person","width":100},{"name":"周期","fieldKey":"field_3","fieldType":"select","width":100,"options":{"options":[{"id":"q1","name":"Q1","color":"#409EFF"},{"id":"q2","name":"Q2","color":"#67C23A"},{"id":"q3","name":"Q3","color":"#E6A23C"},{"id":"q4","name":"Q4","color":"#F56C6C"}]}},{"name":"进度","fieldKey":"field_4","fieldType":"progress","width":150},{"name":"评分","fieldKey":"field_5","fieldType":"rating","width":120},{"name":"状态","fieldKey":"field_6","fieldType":"select","width":100,"options":{"options":[{"id":"not_started","name":"未开始","color":"#909399"},{"id":"on_track","name":"进展顺利","color":"#67C23A"},{"id":"at_risk","name":"有风险","color":"#E6A23C"},{"id":"behind","name":"落后","color":"#F56C6C"}]}},{"name":"关键结果(KR)","fieldKey":"field_7","fieldType":"textarea","width":300}]',
 '[{"name":"表格视图","viewType":"grid","config":{}},{"name":"按周期看板","viewType":"kanban","config":{"groupBy":"field_3"}},{"name":"OKR卡片","viewType":"gallery","config":{}}]',
 '[{"field_1":"提升产品用户体验","field_2":"产品团队","field_3":"q1","field_4":60,"field_5":3,"field_6":"on_track","field_7":"KR1: NPS提升至50+\\nKR2: 用户任务完成率>85%"},{"field_1":"扩大市场份额","field_2":"销售团队","field_3":"q1","field_4":40,"field_5":2,"field_6":"at_risk","field_7":"KR1: 新签客户20家\\nKR2: 续约率>90%"}]');
