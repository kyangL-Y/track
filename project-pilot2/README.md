# ProjectPilot - 智能项目追踪平台

一站式企业级 CRM + 项目管理平台，集成 AI 智能建议（RAG + Milvus + Qwen）、自动化工作流、知识库协作等 15+ 功能模块。

## 功能模块总览

| 模块 | 说明 |
|------|------|
| 总览仪表盘 | 销售数据概览，线索统计、营收分析、阶段分布、趋势图表 |
| 客户管理 | 客户信息 CRUD，搜索筛选、标签分类、健康度评分、导入导出 |
| 线索管理 | 销售线索全流程跟踪，管道视图、阶段流转、来源/类型管理 |
| 活动管理 | 电话、会议、午餐等销售活动记录，日历视图 |
| 产品管理 | 产品目录与定价信息管理 |
| 报价管理 | 客户报价单创建与管理，支持 PDF 导出 |
| 组织管理 | 客户所属公司/组织信息，联系人关联 |
| 项目管理 | 项目全生命周期管理，大客户/通用双模式，AI 智能建议，健康度监控 |
| 任务管理 | 任务分配与跟踪，看板视图、子任务、状态流转 |
| 知识库 | 团队知识沉淀，多空间、文档树、Block 编辑器、实时协作 |
| 智能表格 | 自定义数据表格，多视图（表格/看板/甘特图）、公式计算、表单收集 |
| 工作流 | 自动化业务流程，条件触发、多步骤执行、模板库 |
| 营销管理 | 营销活动与营销事件管理 |
| AI 助手 | 全局 AI 对话、写作助手、会议助手（基于 Qwen LLM） |
| 客户门户 | 面向客户的自助服务入口 |
| 系统设置 | 用户管理、角色权限（RBAC）、标签、自定义属性、分组、仓库 |
| 通知中心 | 智能通知推送与管理 |
| 文件管理 | 文件上传与管理（腾讯云 COS） |

## 技术栈

### 后端
| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.2.2 | 应用框架 |
| MyBatis-Plus | 3.5.5 | ORM |
| Spring Security + JWT | jjwt 0.12.5 | 认证授权 |
| MySQL | 8.0+ | 关系数据库 |
| Redis | - | 缓存 |
| Milvus | 2.3.x | 向量数据库（AI 检索） |
| 阿里云 DashScope | Qwen + text-embedding-v2 | LLM + Embedding |
| 腾讯云 COS | 5.6.191 | 对象存储 |
| WebSocket | - | 实时协作 |
| SpringDoc OpenAPI | 2.3.0 | API 文档（Swagger UI） |

### 前端
| 技术 | 版本 | 用途 |
|------|------|------|
| Vue | 3.4 | UI 框架（Composition API） |
| Vue Router | 4 | 路由 |
| Pinia | - | 状态管理 |
| Tailwind CSS | - | 样式 |
| ECharts | - | 图表 |
| Axios | - | HTTP 客户端 |

## 快速开始

### 环境要求
- JDK 17+
- Node.js 18+
- MySQL 8.0+
- Maven 3.8+
- Redis（可选，用于缓存）
- Milvus 2.x（可选，用于 AI 向量检索）

### 一键启动

```bash
# 1. 克隆项目
git clone <repo-url> && cd project-pilot

# 2. 初始化数据库
mysql -u root -p < backend/src/main/resources/sql/00_init_all.sql

# 3. 启动后端（默认 dev 环境，PowerShell 推荐脚本方式）
cd backend && ./scripts/start-dev.ps1

# 4. 启动前端（新终端）
cd frontend && npm install && npm run dev
```

如果你坚持直接调用 Maven，在 PowerShell 中请改用：

```powershell
cd backend
mvn --% spring-boot:run -Dspring-boot.run.profiles=dev
```

后端服务: http://localhost:8080 | 前端服务: http://localhost:5173 | API 文档: http://localhost:8080/swagger-ui.html

### 手动配置

配置文件按环境分层：
- `application.yml` — 公共配置
- `application-dev.yml` — 开发环境
- `application-prod.yml` — 生产环境（敏感信息通过环境变量注入）

## 目录结构

```
project-pilot/
├── backend/
│   └── src/main/java/com/projectpilot/
│       ├── config/          # 配置类（Security, CORS, Cache, WebSocket, OpenAPI）
│       ├── controller/      # REST 控制器（47 个）
│       ├── service/         # 业务服务层 + AI 服务
│       ├── mapper/          # MyBatis Mapper
│       ├── entity/          # 数据库实体
│       ├── dto/             # 请求 DTO
│       ├── vo/              # 响应 VO
│       ├── security/        # JWT 过滤器
│       └── common/          # 通用响应封装
├── frontend/
│   └── src/
│       ├── api/             # API 接口封装（17 模块）
│       ├── components/      # 公共组件（AI、图表、表单、智能表格、工作流）
│       ├── views/           # 页面视图（22 模块）
│       ├── stores/          # Pinia 状态管理
│       ├── router/          # 路由配置
│       └── composables/     # 组合式函数
├── docs/                    # 项目文档
└── scripts/                 # 脚本工具
```

## 初始化账号

1. 通过 `POST /api/auth/register` 注册第一个账号
2. 在数据库中将该用户的 `users.is_super_admin` 设为 `1`
3. 超级管理员可在「设置」中创建用户、分配角色

## 环境变量

| 变量 | 说明 | 必填 |
|------|------|------|
| `SPRING_PROFILES_ACTIVE` | 运行环境（dev/prod） | 是 |
| `DB_URL` | 数据库连接 URL | 是 |
| `DB_USERNAME` | 数据库用户名 | 是 |
| `DB_PASSWORD` | 数据库密码 | 是 |
| `JWT_SECRET` | JWT 签名密钥（生产环境必须设置强密钥） | 是 |
| `COS_SECRET_ID` | 腾讯云 COS SecretId | 否 |
| `COS_SECRET_KEY` | 腾讯云 COS SecretKey | 否 |
| `COS_BUCKET` | 腾讯云 COS Bucket | 否 |
| `DASHSCOPE_API_KEY` | 阿里云 DashScope API Key（AI 功能） | 否 |

参考 `backend/.env.example` 配置。

## AI 智能建议架构

```
项目信息 → Embedding (text-embedding-v2) → 向量检索 (Milvus) → 相关历史案例 → Qwen LLM → 洞察 + 风险 + 建议
```
