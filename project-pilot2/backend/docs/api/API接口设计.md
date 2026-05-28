# ProjectPilot REST API 接口设计规范

**基于 Spring Boot + JWT 认证**

## API 基础规范

### 基础 URL
```
http://localhost:8080/api
```

### 认证方式
- JWT Token 认证
- Header: `Authorization: Bearer {token}`

### 响应格式
```json
{
  "success": true,
  "message": "操作成功",
  "data": {},
  "timestamp": "2026-02-05T10:30:00Z"
}
```

### 错误响应格式
```json
{
  "success": false,
  "message": "错误信息",
  "error": "ERROR_CODE",
  "timestamp": "2026-02-05T10:30:00Z"
}
```

### HTTP 状态码
- 200: 成功
- 201: 创建成功
- 400: 请求参数错误
- 401: 未认证
- 403: 无权限
- 404: 资源不存在
- 500: 服务器错误

---

## 1. 认证模块 API

### 1.1 用户登录
```
POST /api/auth/login
```

**请求体**:
```json
{
  "email": "admin@example.com",
  "password": "password123",
  "remember": false
}
```

**响应**:
```json
{
  "success": true,
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": 1,
      "name": "管理员",
      "email": "admin@example.com",
      "role": {
        "id": 1,
        "name": "管理员"
      }
    }
  }
}
```

### 1.2 用户登出
```
POST /api/auth/logout
```

### 1.3 刷新 Token
```
POST /api/auth/refresh
```

### 1.4 忘记密码
```
POST /api/auth/forgot-password
```

**请求体**:
```json
{
  "email": "user@example.com"
}
```

### 1.5 重置密码
```
POST /api/auth/reset-password
```

**请求体**:
```json
{
  "token": "reset_token",
  "password": "new_password",
  "password_confirmation": "new_password"
}
```

### 1.6 获取当前用户信息
```
GET /api/auth/me
```

---

## 2. 客户管理 API

### 2.1 客户列表
```
GET /api/persons
```

**查询参数**:
- `page`: 页码（默认 1）
- `per_page`: 每页数量（默认 15）
- `search`: 搜索关键词
- `organization_id`: 组织 ID
- `sort`: 排序字段
- `order`: 排序方向（asc/desc）

**响应**:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": 1,
        "name": "张三",
        "emails": ["zhangsan@example.com"],
        "contact_numbers": ["13800138000"],
        "job_title": "经理",
        "organization": {
          "id": 1,
          "name": "ABC 公司"
        },
        "user": {
          "id": 1,
          "name": "销售员"
        },
        "created_at": "2026-01-01T00:00:00Z"
      }
    ],
    "total": 100,
    "page": 1,
    "per_page": 15
  }
}
```

### 2.2 客户详情
```
GET /api/persons/{id}
```

### 2.3 创建客户
```
POST /api/persons
```

**请求体**:
```json
{
  "name": "张三",
  "emails": ["zhangsan@example.com"],
  "contact_numbers": ["13800138000"],
  "job_title": "经理",
  "organization_id": 1,
  "user_id": 1,
  "attributes": {
    "custom_field_1": "value1"
  }
}
```

### 2.4 更新客户
```
PUT /api/persons/{id}
```

### 2.5 删除客户
```
DELETE /api/persons/{id}
```

---

## 3. 线索管理 API

### 3.1 线索列表
```
GET /api/leads
```

**查询参数**:
- `page`, `per_page`, `search`, `sort`, `order`
- `status`: 状态（0=进行中, 1=已赢单, 2=已输单）
- `lead_pipeline_id`: 销售管道 ID
- `lead_stage_id`: 销售阶段 ID
- `user_id`: 负责人 ID

### 3.2 线索详情
```
GET /api/leads/{id}
```

**响应**:
```json
{
  "success": true,
  "data": {
    "id": 1,
    "title": "大客户合作项目",
    "description": "项目描述",
    "lead_value": 100000.00,
    "status": 0,
    "person": {
      "id": 1,
      "name": "张三"
    },
    "user": {
      "id": 1,
      "name": "销售员"
    },
    "lead_source": {
      "id": 1,
      "name": "网站"
    },
    "lead_type": {
      "id": 1,
      "name": "新业务"
    },
    "lead_pipeline": {
      "id": 1,
      "name": "标准销售流程"
    },
    "lead_stage": {
      "id": 1,
      "name": "初步接触"
    },
    "expected_close_date": "2026-03-01",
    "created_at": "2026-01-01T00:00:00Z"
  }
}
```

### 3.3 创建线索
```
POST /api/leads
```

### 3.4 更新线索
```
PUT /api/leads/{id}
```

### 3.5 删除线索
```
DELETE /api/leads/{id}
```

### 3.6 转换线索状态
```
POST /api/leads/{id}/convert
```

**请求体**:
```json
{
  "status": 1,
  "lost_reason": "价格原因"
}
```

---

## 4. 产品管理 API

### 4.1 产品列表
```
GET /api/products
```

### 4.2 产品详情
```
GET /api/products/{id}
```

**响应**:
```json
{
  "success": true,
  "data": {
    "id": 1,
    "sku": "PROD-001",
    "name": "产品A",
    "description": "产品描述",
    "price": 1000.00,
    "quantity": 100,
    "inventories": [
      {
        "warehouse": {
          "id": 1,
          "name": "主仓库"
        },
        "location": {
          "id": 1,
          "name": "A区"
        },
        "in_stock": 50,
        "allocated": 10
      }
    ],
    "created_at": "2026-01-01T00:00:00Z"
  }
}
```

### 4.3 创建产品
```
POST /api/products
```

### 4.4 更新产品
```
PUT /api/products/{id}
```

### 4.5 删除产品
```
DELETE /api/products/{id}
```

---

## 5. 报价管理 API

### 5.1 报价列表
```
GET /api/quotes
```

### 5.2 报价详情
```
GET /api/quotes/{id}
```

**响应**:
```json
{
  "success": true,
  "data": {
    "id": 1,
    "subject": "产品采购报价",
    "description": "报价说明",
    "person": {
      "id": 1,
      "name": "张三"
    },
    "user": {
      "id": 1,
      "name": "销售员"
    },
    "items": [
      {
        "id": 1,
        "product": {
          "id": 1,
          "name": "产品A"
        },
        "sku": "PROD-001",
        "quantity": 10,
        "price": 1000.00,
        "total": 10000.00,
        "discount_amount": 500.00,
        "tax_amount": 1300.00
      }
    ],
    "billing_address": {
      "address": "北京市朝阳区",
      "city": "北京",
      "state": "北京市",
      "country": "中国",
      "postcode": "100000"
    },
    "shipping_address": {},
    "sub_total": 20000.00,
    "discount_amount": 500.00,
    "tax_amount": 2600.00,
    "adjustment_amount": 0.00,
    "grand_total": 22100.00,
    "expired_at": "2026-03-01T00:00:00Z",
    "created_at": "2026-01-01T00:00:00Z"
  }
}
```

### 5.3 创建报价
```
POST /api/quotes
```

### 5.4 更新报价
```
PUT /api/quotes/{id}
```

### 5.5 删除报价
```
DELETE /api/quotes/{id}
```

### 5.6 生成报价 PDF
```
GET /api/quotes/{id}/pdf
```

---

## 6. 活动管理 API

### 6.1 活动列表
```
GET /api/activities
```

**查询参数**:
- `type`: 活动类型（call, meeting, lunch, task, deadline）
- `is_done`: 是否完成
- `date_from`, `date_to`: 日期范围

### 6.2 活动详情
```
GET /api/activities/{id}
```

### 6.3 创建活动
```
POST /api/activities
```

**请求体**:
```json
{
  "title": "客户会议",
  "type": "meeting",
  "comment": "讨论合作细节",
  "schedule_from": "2026-02-10T10:00:00Z",
  "schedule_to": "2026-02-10T11:00:00Z",
  "location": "会议室A",
  "participants": [
    {
      "user_id": 1
    },
    {
      "person_id": 1
    }
  ],
  "lead_ids": [1]
}
```

### 6.4 更新活动
```
PUT /api/activities/{id}
```

### 6.5 删除活动
```
DELETE /api/activities/{id}
```

### 6.6 标记活动完成
```
POST /api/activities/{id}/complete
```

---

## 7. 邮件管理 API

### 7.1 邮件列表
```
GET /api/mail
```

**查询参数**:
- `folder`: 文件夹（inbox, sent, draft, trash, spam）
- `is_read`: 是否已读

### 7.2 邮件详情
```
GET /api/mail/{id}
```

### 7.3 发送邮件
```
POST /api/mail
```

**请求体**:
```json
{
  "to": ["recipient@example.com"],
  "cc": [],
  "bcc": [],
  "subject": "邮件主题",
  "body": "<p>邮件内容</p>",
  "attachments": []
}
```

### 7.4 标记已读
```
PUT /api/mail/{id}/read
```

### 7.5 删除邮件
```
DELETE /api/mail/{id}
```

---

## 8. 组织管理 API

### 8.1 组织列表
```
GET /api/organizations
```

### 8.2 组织详情
```
GET /api/organizations/{id}
```

### 8.3 创建组织
```
POST /api/organizations
```

### 8.4 更新组织
```
PUT /api/organizations/{id}
```

### 8.5 删除组织
```
DELETE /api/organizations/{id}
```

---

## 9. 设置模块 API

### 9.1 用户管理
```
GET    /api/settings/users
POST   /api/settings/users
GET    /api/settings/users/{id}
PUT    /api/settings/users/{id}
DELETE /api/settings/users/{id}
```

### 9.2 角色管理
```
GET    /api/settings/roles
POST   /api/settings/roles
GET    /api/settings/roles/{id}
PUT    /api/settings/roles/{id}
DELETE /api/settings/roles/{id}
```

### 9.3 销售管道管理
```
GET    /api/settings/pipelines
POST   /api/settings/pipelines
GET    /api/settings/pipelines/{id}
PUT    /api/settings/pipelines/{id}
DELETE /api/settings/pipelines/{id}
```

### 9.4 标签管理
```
GET    /api/settings/tags
POST   /api/settings/tags
GET    /api/settings/tags/{id}
PUT    /api/settings/tags/{id}
DELETE /api/settings/tags/{id}
```

### 9.5 属性管理
```
GET    /api/settings/attributes
POST   /api/settings/attributes
GET    /api/settings/attributes/{id}
PUT    /api/settings/attributes/{id}
DELETE /api/settings/attributes/{id}
```

### 9.6 邮件模板管理
```
GET    /api/settings/email-templates
POST   /api/settings/email-templates
GET    /api/settings/email-templates/{id}
PUT    /api/settings/email-templates/{id}
DELETE /api/settings/email-templates/{id}
```

### 9.7 Webhook 管理
```
GET    /api/settings/webhooks
POST   /api/settings/webhooks
GET    /api/settings/webhooks/{id}
PUT    /api/settings/webhooks/{id}
DELETE /api/settings/webhooks/{id}
```

### 9.8 工作流管理
```
GET    /api/settings/workflows
POST   /api/settings/workflows
GET    /api/settings/workflows/{id}
PUT    /api/settings/workflows/{id}
DELETE /api/settings/workflows/{id}
```

### 9.9 仓库管理
```
GET    /api/settings/warehouses
POST   /api/settings/warehouses
GET    /api/settings/warehouses/{id}
PUT    /api/settings/warehouses/{id}
DELETE /api/settings/warehouses/{id}
```

### 9.10 Web 表单管理
```
GET    /api/settings/web-forms
POST   /api/settings/web-forms
GET    /api/settings/web-forms/{id}
PUT    /api/settings/web-forms/{id}
DELETE /api/settings/web-forms/{id}
```

### 9.11 营销事件管理
```
GET    /api/settings/marketing/events
POST   /api/settings/marketing/events
GET    /api/settings/marketing/events/{id}
PUT    /api/settings/marketing/events/{id}
DELETE /api/settings/marketing/events/{id}
```

### 9.12 营销活动管理
```
GET    /api/settings/marketing/campaigns
POST   /api/settings/marketing/campaigns
GET    /api/settings/marketing/campaigns/{id}
PUT    /api/settings/marketing/campaigns/{id}
DELETE /api/settings/marketing/campaigns/{id}
```

### 9.13 系统配置
```
GET /api/settings/configuration
PUT /api/settings/configuration
```

### 9.14 用户账户设置
```
GET /api/settings/account
PUT /api/settings/account
```

---

## 10. 仪表盘 API

### 10.1 总体统计
```
GET /api/dashboard/stats
```

**响应**:
```json
{
  "success": true,
  "data": {
    "total_leads": 150,
    "total_customers": 80,
    "total_revenue": 1500000.00,
    "total_products": 50
  }
}
```

### 10.2 线索按阶段统计
```
GET /api/dashboard/leads-by-stages
```

### 10.3 收入按来源统计
```
GET /api/dashboard/revenue-by-sources
```

### 10.4 收入按类型统计
```
GET /api/dashboard/revenue-by-types
```

### 10.5 热门客户
```
GET /api/dashboard/top-persons
```

### 10.6 热门产品
```
GET /api/dashboard/top-products
```

---

## 11. 通用 API

### 11.1 文件上传
```
POST /api/upload
```

**请求**: multipart/form-data

**响应**:
```json
{
  "success": true,
  "data": {
    "url": "/uploads/file.jpg",
    "name": "file.jpg",
    "size": 102400
  }
}
```

### 11.2 国家列表
```
GET /api/countries
```

### 11.3 省/州列表
```
GET /api/countries/{country_id}/states
```

---

## API 实现优先级

### P0 - 核心功能（必须实现）
1. 认证模块（登录、登出、获取用户信息）
2. 客户管理（CRUD）
3. 线索管理（CRUD）
4. 产品管理（CRUD）
5. 报价管理（CRUD）

### P1 - 重要功能
1. 活动管理
2. 邮件管理
3. 组织管理
4. 用户管理
5. 角色管理

### P2 - 辅助功能
1. 销售管道管理
2. 标签管理
3. 属性管理
4. 仪表盘统计

### P3 - 高级功能
1. 邮件模板
2. Webhook
3. 工作流
4. 数据导入
5. 仓库管理
6. Web 表单
7. 营销模块

---

## 下一步

1. ~~创建 Spring Boot 项目结构~~ ✅
2. ~~实现 JWT 认证~~ ✅
3. ~~实现 P0 核心 API~~ ✅
4. ~~实现 P1-P3 API~~ ✅
5. 集成 Swagger/OpenAPI 自动生成文档

---

## 12. 任务模块 API

**Base Path:** `/api/tasks`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/tasks` | 任务列表（分页，支持 projectId/status/priority/type/assigneeId/search 筛选） |
| POST | `/api/tasks` | 创建任务 |
| GET | `/api/tasks/{id}` | 任务详情 |
| PUT | `/api/tasks/{id}` | 更新任务 |
| DELETE | `/api/tasks/{id}` | 删除任务 |
| DELETE | `/api/tasks` | 批量删除（ids 参数） |
| GET | `/api/tasks/kanban` | 看板数据（按状态分组） |
| PUT | `/api/tasks/{id}/move` | 看板拖拽移动（status + sortOrder） |
| GET | `/api/tasks/{id}/subtasks` | 子任务列表 |
| GET | `/api/tasks/{id}/comments` | 任务评论列表 |
| POST | `/api/tasks/{id}/comments` | 添加评论 |
| GET | `/api/tasks/{id}/logs` | 任务变更日志 |
| GET | `/api/tasks/labels` | 标签列表 |
| POST | `/api/tasks/labels` | 创建标签 |
| GET | `/api/tasks/stats` | 项目任务统计 |

---

## 13. 智能表格模块 API

### 13.1 表格 CRUD

**Base Path:** `/api/smart-tables`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/smart-tables` | 表格列表 |
| POST | `/api/smart-tables` | 创建表格 |
| GET | `/api/smart-tables/{id}` | 表格详情（含字段、视图、记录） |
| PUT | `/api/smart-tables/{id}` | 更新表格 |
| DELETE | `/api/smart-tables/{id}` | 删除表格 |
| POST | `/api/smart-tables/from-template/{templateId}` | 从模板创建 |

### 13.2 字段管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/smart-tables/{tableId}/fields` | 字段列表 |
| POST | `/api/smart-tables/{tableId}/fields` | 添加字段 |
| PUT | `/api/smart-tables/{tableId}/fields/{fieldId}` | 更新字段 |
| DELETE | `/api/smart-tables/{tableId}/fields/{fieldId}` | 删除字段 |
| PUT | `/api/smart-tables/{tableId}/fields/reorder` | 字段排序 |

### 13.3 记录管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/smart-tables/{tableId}/records` | 记录列表 |
| GET | `/api/smart-tables/{tableId}/records/{recordId}` | 记录详情 |
| POST | `/api/smart-tables/{tableId}/records` | 创建记录 |
| PUT | `/api/smart-tables/{tableId}/records/{recordId}` | 更新记录 |
| DELETE | `/api/smart-tables/{tableId}/records/{recordId}` | 删除记录 |
| DELETE | `/api/smart-tables/{tableId}/records` | 批量删除 |

### 13.4 视图管理

**Base Path:** `/api/smart-tables/views`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/smart-tables/views` | 创建视图 |
| PUT | `/api/smart-tables/views/{viewId}` | 更新视图 |
| DELETE | `/api/smart-tables/views/{viewId}` | 删除视图 |
| GET | `/api/smart-tables/views/table/{tableId}` | 表格的所有视图 |
| GET | `/api/smart-tables/views/{viewId}/data` | 视图数据（支持7种视图类型） |
| POST | `/api/smart-tables/views/{viewId}/duplicate` | 复制视图 |
| POST | `/api/smart-tables/views/{viewId}/filter` | 应用过滤 |
| PUT | `/api/smart-tables/views/{viewId}/convert` | 转换视图类型 |

### 13.5 字段关联

**Base Path:** `/api/smart-tables/relations`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/smart-tables/relations` | 创建关联 |
| GET | `/api/smart-tables/relations/table/{tableId}` | 表格关联列表 |
| GET | `/api/smart-tables/relations/field/{fieldId}` | 字段关联详情 |
| DELETE | `/api/smart-tables/relations/{relationId}` | 删除关联 |
| GET | `/api/smart-tables/relations/related/{tableId}/{recordId}/{relationFieldId}` | 关联记录 |

### 13.6 公式引擎

**Base Path:** `/api/smart-tables/formulas`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/smart-tables/formulas/cache/{tableId}/{recordId}/{fieldId}` | 缓存结果 |
| POST | `/api/smart-tables/formulas/calculate` | 计算公式 |
| GET | `/api/smart-tables/formulas/record/{tableId}/{recordId}` | 记录所有公式结果 |
| DELETE | `/api/smart-tables/formulas/cache/record/{tableId}/{recordId}` | 清除记录缓存 |
| DELETE | `/api/smart-tables/formulas/cache/field/{tableId}/{fieldId}` | 清除字段缓存 |

### 13.7 表单 & 模板

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/smart-tables/{tableId}/forms` | 表单列表 |
| POST | `/api/smart-tables/{tableId}/forms` | 创建表单 |
| PUT | `/api/smart-tables/{tableId}/forms/{formId}` | 更新表单 |
| DELETE | `/api/smart-tables/{tableId}/forms/{formId}` | 删除表单 |
| GET | `/api/smart-table-templates` | 模板列表 |
| GET | `/api/smart-table-templates/{id}` | 模板详情 |

---

## 14. AI 助手模块 API

### 14.1 全局 AI 助手

**Base Path:** `/api/ai/global`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/ai/global/chat` | AI 对话（支持会话） |
| POST | `/api/ai/global/command` | 执行 AI 命令 |
| POST | `/api/ai/global/question` | AI 问答 |
| POST | `/api/ai/global/report` | 生成报告 |
| POST | `/api/ai/global/analyze` | 数据分析 |
| GET | `/api/ai/global/recommendations/{userId}` | AI 推荐 |
| GET | `/api/ai/global/automation/{userId}` | 自动化建议 |
| POST | `/api/ai/global/predict` | 预测分析 |
| POST | `/api/ai/global/query` | 自然语言查询 |
| GET | `/api/ai/global/history/{userId}/{sessionId}` | 对话历史 |
| DELETE | `/api/ai/global/history/{userId}/{sessionId}` | 清除历史 |
| GET | `/api/ai/global/capabilities` | AI 能力列表 |

### 14.2 AI 会议助手

**Base Path:** `/api/ai/meetings`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/ai/meetings` | 创建会议 |
| POST | `/api/ai/meetings/{meetingId}/agenda` | AI 生成议程 |
| POST | `/api/ai/meetings/transcribe` | 录音转写 |
| POST | `/api/ai/meetings/summary` | 生成会议摘要 |
| POST | `/api/ai/meetings/extract-actions` | 提取行动项 |
| POST | `/api/ai/meetings/schedule` | 智能排期 |
| POST | `/api/ai/meetings/{meetingId}/remind` | 发送提醒 |
| GET | `/api/ai/meetings/{meetingId}/efficiency` | 会议效率分析 |
| GET | `/api/ai/meetings/history/{projectId}` | 会议历史 |
| POST | `/api/ai/meetings/{meetingId}/ask` | 会议 AI 问答 |
| GET | `/api/ai/meetings/{meetingId}/report` | 会议报告 |

### 14.3 AI 写作助手

**Base Path:** `/api/ai/writing`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/ai/writing/command` | 执行写作命令 |
| GET | `/api/ai/writing/session/{userId}/{sessionId}` | 会话历史 |
| POST | `/api/ai/writing/session/{userId}` | 新建会话 |
| POST | `/api/ai/writing/expand` | 内容扩写 |
| POST | `/api/ai/writing/summarize` | 内容摘要 |
| POST | `/api/ai/writing/translate` | 翻译 |
| POST | `/api/ai/writing/rewrite` | 改写（指定语气） |
| POST | `/api/ai/writing/generate` | 内容生成 |
| POST | `/api/ai/writing/extract-tasks` | 提取任务 |
| POST | `/api/ai/writing/autocomplete` | 自动补全 |
| POST | `/api/ai/writing/grammar-check` | 语法检查 |

---

## 15. 知识库模块 API

**Base Path:** `/api/knowledge`

### 15.1 空间管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/knowledge/spaces` | 空间列表 |
| POST | `/api/knowledge/spaces` | 创建空间 |
| GET | `/api/knowledge/spaces/{id}` | 空间详情 |
| PUT | `/api/knowledge/spaces/{id}` | 更新空间 |
| DELETE | `/api/knowledge/spaces/{id}` | 删除空间 |
| GET | `/api/knowledge/spaces/{spaceId}/members` | 成员列表 |
| POST | `/api/knowledge/spaces/{spaceId}/members` | 添加成员 |
| PUT | `/api/knowledge/spaces/members/{memberId}` | 更新权限 |
| DELETE | `/api/knowledge/spaces/members/{memberId}` | 移除成员 |
| GET | `/api/knowledge/spaces/{spaceId}/logs` | 空间操作日志 |

### 15.2 文档管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/knowledge/spaces/{spaceId}/documents` | 文档树 |
| POST | `/api/knowledge/spaces/{spaceId}/documents` | 在空间中创建文档 |
| GET | `/api/knowledge/documents/{id}` | 文档详情 |
| POST | `/api/knowledge/documents` | 创建文档 |
| PUT | `/api/knowledge/documents/{id}` | 更新文档 |
| DELETE | `/api/knowledge/documents/{id}` | 删除文档 |
| POST | `/api/knowledge/documents/{id}/move` | 移动文档 |
| GET | `/api/knowledge/search` | 全文搜索 |
| GET | `/api/knowledge/documents/{id}/versions` | 版本历史 |
| POST | `/api/knowledge/documents/{id}/restore/{version}` | 恢复版本 |
| POST | `/api/knowledge/documents/{id}/link-project` | 关联项目 |
| GET | `/api/knowledge/projects/{projectId}/documents` | 项目文档 |
| GET | `/api/knowledge/projects/{projectId}/recommend-documents` | AI 推荐文档 |

### 15.3 收藏 & 关注

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/knowledge/documents/{id}/favorite` | 收藏文档 |
| DELETE | `/api/knowledge/documents/{id}/favorite` | 取消收藏 |
| GET | `/api/knowledge/favorites` | 我的收藏 |
| POST | `/api/knowledge/documents/{id}/follow` | 关注文档 |
| DELETE | `/api/knowledge/documents/{id}/follow` | 取消关注 |
| GET | `/api/knowledge/follows` | 我的关注 |
| GET | `/api/knowledge/documents/{id}/followers` | 文档关注者 |

### 15.4 评论 & 日志

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/knowledge/documents/{id}/comments` | 添加评论（支持行内、引用、@提及） |
| GET | `/api/knowledge/documents/{id}/comments` | 文档评论列表 |
| POST | `/api/knowledge/comments/{id}/reply` | 回复评论 |
| DELETE | `/api/knowledge/comments/{id}` | 删除评论 |
| PUT | `/api/knowledge/comments/{id}/resolve` | 解决评论 |
| PUT | `/api/knowledge/comments/{id}/reopen` | 重新打开评论 |
| GET | `/api/knowledge/mentions` | 我的 @提及 |
| GET | `/api/knowledge/documents/{id}/logs` | 文档操作日志 |

### 15.5 模板

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/knowledge/templates` | 模板列表 |
| POST | `/api/knowledge/templates` | 创建模板 |
| POST | `/api/knowledge/templates/{templateId}/create-document` | 从模板创建文档 |
| DELETE | `/api/knowledge/templates/{templateId}` | 删除模板 |

### 15.6 文档块

**Base Path:** `/api/documents/blocks`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/documents/blocks/document/{documentId}` | 文档所有块 |
| POST | `/api/documents/blocks` | 创建块 |
| PUT | `/api/documents/blocks/{blockId}/content` | 更新块内容 |
| PUT | `/api/documents/blocks/{blockId}/move` | 移动块 |
| DELETE | `/api/documents/blocks/{blockId}` | 删除块 |
| POST | `/api/documents/blocks/{blockId}/duplicate` | 复制块 |
| GET | `/api/documents/blocks/{blockId}/children` | 子块列表 |

---

## 16. 工作流模块 API

### 16.1 工作流定义

**Base Path:** `/api/workflows`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/workflows` | 工作流列表（分页 + 搜索） |
| GET | `/api/workflows/{id}` | 工作流详情 |
| POST | `/api/workflows` | 创建工作流 |
| PUT | `/api/workflows/{id}` | 更新工作流 |
| DELETE | `/api/workflows/{id}` | 删除工作流 |

### 16.2 工作流执行

**Base Path:** `/api/workflows/executions`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/workflows/executions/{workflowId}/execute` | 执行工作流 |
| GET | `/api/workflows/executions/history/{workflowId}` | 执行历史 |
| GET | `/api/workflows/executions/{executionId}` | 执行详情 |
| POST | `/api/workflows/executions/{executionId}/cancel` | 取消执行 |
| POST | `/api/workflows/executions/{executionId}/retry` | 重试执行 |
| GET | `/api/workflows/executions/running` | 运行中的执行 |

---

## 17. 项目健康度 API

**Base Path:** `/api/projects/health`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/projects/health/calculate/{projectId}` | 计算健康度 |
| GET | `/api/projects/health/history/{projectId}` | 健康度历史 |
| GET | `/api/projects/health/overview` | 全项目健康概览 |
| GET | `/api/projects/health/predict/{projectId}` | AI 风险预测 |
| GET | `/api/projects/health/recommendations/{projectId}` | 改进建议 |
| POST | `/api/projects/health/batch-calculate` | 批量计算 |
| GET | `/api/projects/health/trend/{projectId}` | 健康趋势 |
| POST | `/api/projects/health/thresholds/{projectId}` | 设置阈值 |
| GET | `/api/projects/health/config/{projectId}` | 获取配置 |

---

## 18. 通知模块 API

**Base Path:** `/api/notifications`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/notifications/subscribe` | SSE 实时通知连接 |
| POST | `/api/notifications/send` | 发送通知 |
| POST | `/api/notifications/batch-send` | 批量发送 |
| GET | `/api/notifications/list/{userId}` | 通知列表（分页） |
| GET | `/api/notifications/unread/{userId}` | 未读数量 |
| POST | `/api/notifications/read/{notificationId}` | 标记已读 |
| POST | `/api/notifications/read-all/{userId}` | 全部已读 |
| POST | `/api/notifications/rules` | 创建通知规则 |
| POST | `/api/notifications/events` | 事件触发 |
| GET | `/api/notifications/preferences/{userId}` | 通知偏好 |
| PUT | `/api/notifications/preferences/{userId}` | 更新偏好 |

---

## 19. 协同编辑模块 API

### 19.1 在线状态

**Base Path:** `/api/collaboration/presence`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/collaboration/presence/update` | 更新在线状态 |
| GET | `/api/collaboration/presence/entity/{entityType}/{entityId}` | 实体在线用户 |
| POST | `/api/collaboration/presence/leave` | 用户离开 |
| GET | `/api/collaboration/presence/user/{userId}` | 用户所有会话 |
| POST | `/api/collaboration/presence/cleanup` | 清理过期会话 |

### 19.2 CRDT 操作

**Base Path:** `/api/collaboration/crdt`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/collaboration/crdt/apply` | 应用操作 |
| GET | `/api/collaboration/crdt/operations/{entityType}/{entityId}` | 操作历史 |
| GET | `/api/collaboration/crdt/state/{entityType}/{entityId}` | 当前状态 |
| POST | `/api/collaboration/crdt/sync/{entityType}/{entityId}` | 批量同步 |
| POST | `/api/collaboration/crdt/create` | 创建操作 |
| POST | `/api/collaboration/crdt/merge` | 合并操作 |
| POST | `/api/collaboration/crdt/cleanup/{entityType}/{entityId}` | 清理旧操作 |

---

## 20. 全局搜索 API

**Base Path:** `/api/search`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/search?keyword=xxx&limit=5` | 全局搜索（跨项目/任务/客户/文档） |

---

## 21. 客户门户 API

**Base Path:** `/api/client-portal`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/client-portal/tokens/generate` | 生成访问令牌 |
| POST | `/api/client-portal/tokens/validate` | 验证令牌 |
| POST | `/api/client-portal/tokens/revoke` | 撤销令牌 |
| GET | `/api/client-portal/tokens/{clientId}` | 客户令牌列表 |
| GET | `/api/client-portal/projects/{clientId}` | 可访问项目 |
| GET | `/api/client-portal/documents/{clientId}` | 可访问文档 |
| GET | `/api/client-portal/projects/{clientId}/{projectId}/progress` | 项目进度 |
| GET | `/api/client-portal/stats/{clientId}` | 访问统计 |
| PUT | `/api/client-portal/tokens/{tokenId}/permissions` | 更新权限 |
| PUT | `/api/client-portal/tokens/{tokenId}/extend` | 延长有效期 |
| GET | `/api/client-portal/access` | 门户访问入口 |
