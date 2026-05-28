# ProjectPilot 功能冒烟测试记录（Smoke Tests）

> 目的：按模块快速验证核心功能“能跑、能用、无明显回归”。
> 说明：本文档包含可执行的测试步骤与预期结果，并记录每次执行的结果。

---

## 运行前准备

### 依赖

- MySQL（后端 `application-dev.yml` 需要）
- Redis（可选：如果不可用应验证“缓存降级不影响主流程”）

### 环境变量（推荐用本地脚本注入）

优先方式：复制 `backend/.smoke-env.ps1.example` 为 `backend/.smoke-env.ps1`（不要提交到仓库），并填入真实值。脚本的最小契约是 `DB_URL + DB_USERNAME + DB_PASSWORD`；如果只提供这三项，`scripts/smoke-test.ps1` 会从 `DB_URL` 自动解析 `host` / `port` / `dbName` 供迁移前置检查与 `mysql` CLI 使用：

```powershell
# 最小必填
$env:DB_URL='jdbc:mysql://localhost:3306/project_pilot?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true'
$env:DB_USERNAME='root'
$env:DB_PASSWORD='***'

# 可选：仅在你想覆盖 DB_URL 解析结果时设置
# $env:DB_HOST='localhost'
# $env:DB_PORT='3306'
# $env:DB_NAME='project_pilot'

$env:REDIS_HOST='localhost'
$env:REDIS_PORT='6379'
$env:REDIS_PASSWORD=''
```

如果 `backend/.smoke-env.ps1` 不存在，首次运行 `scripts/smoke-test.ps1` 会自动生成该模板并退出，提示你补齐上述变量后再重试。

然后运行自动化冒烟脚本（推荐）：

```powershell
cd backend
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/smoke-test.ps1
```

如果你的环境里已经存在云数据库环境变量（例如 `DB_HOST` / `DB_PORT` / `DB_MASTER_USERNAME` / `DB_MASTER_PASSWORD`），脚本会自动使用云 DB；此时即使没有 `backend/.smoke-env.ps1` 也可以直接运行。

### 迁移前置检查

默认流程下，脚本会在启动后端前执行 smoke 依赖的 SQL 补齐脚本，因此会先做一次清晰的 preflight：

- 需要 `mysql` CLI 已在 `PATH` 中。
- 需要可用于迁移的数据库连接信息：`DB_USERNAME`，以及来自 `DB_URL` 或拆分变量的 `DB_HOST` / `DB_PORT` / `dbName`。
- 当 `DB_URL` 存在但格式不是 `jdbc:mysql://host:port/dbName?...` 时，脚本会直接报错并提示修正，而不是在迁移阶段才以模糊错误失败。

如果你只是复用一个已经手动启动好的后端实例，可以改用：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/smoke-test.ps1 -SkipBackendStart
```

---

## 冒烟测试清单

### A. 认证（Auth）

1) 注册用户
- 请求：`POST /api/auth/register`
- 期望：返回 `code=200`

2) 登录
- 请求：`POST /api/auth/login`
- 期望：返回 `code=200` 且 `data.token` 非空

3) 当前用户
- 请求：`GET /api/auth/me`（携带 `Authorization: Bearer <token>`）
- 期望：返回当前用户信息

### B. 项目（Projects）

1) 创建项目（JSON）
- 请求：`POST /api/projects`（JSON）
- 期望：返回项目 `id`，名称为 `__smoke__...`

2) 查询项目详情
- 请求：`GET /api/projects/{id}`
- 期望：返回项目详情，且权限校验正确（非本人不可读）

3) 更新项目
- 请求：`PUT /api/projects/{id}`
- 期望：更新成功；缓存 `project` 被驱逐（避免脏读）

4) 更新项目状态
- 请求：`PUT /api/projects/{id}/status`
- 期望：更新成功；缓存 `project` 被驱逐（避免脏读）

### C. 任务（Tasks）

1) 创建任务
- 请求：`POST /api/tasks`
- 期望：返回任务 `id`，归属到 `projectId`

2) 列表查询
- 请求：`GET /api/tasks?projectId=...`
- 期望：分页返回，数据包含刚创建的任务

3) 更新/移动
- 请求：`PUT /api/tasks/{id}` / `PUT /api/tasks/{id}/move`
- 期望：状态更新成功

### D. 通知（Notifications）

1) 发送通知
- 请求：`POST /api/notifications/send`
- 期望：返回成功；通知落库（重启后仍可查）

2) 列表与未读数
- 请求：`GET /api/notifications/list/{userId}`、`GET /api/notifications/unread/{userId}`
- 期望：列表包含刚发送的通知；未读数正确

3) 标记已读
- 请求：`POST /api/notifications/read/{notificationId}`
- 期望：未读数下降

### E. 健康度（Project Health）

1) 计算健康度（落库）
- 请求：`POST /api/projects/health/calculate/{projectId}`
- 期望：返回 metrics；历史接口能查到记录

2) 概览/趋势/预测
- 请求：`GET /api/projects/health/overview`、`GET /api/projects/health/trend/{projectId}`
- 期望：返回结构正确；AI 不可用时能降级不崩溃

### F. Redis 降级（可选）

在 Redis 关闭/不可达时：
- 期望：项目详情、健康度计算等核心接口仍可用（只是不走缓存）。

---

## 执行记录

> 每次执行将记录时间、环境、结果与问题。

| 时间 | 环境 | 结果 | 备注 |
|---|---|---|---|
| 2026-02-23 | dev | 通过 ✅ | `scripts/smoke-test.ps1` 使用云 DB 环境变量运行；执行前自动补齐缺失表/列（`notifications`、`users.is_super_admin`、`risks`） |
| 2026-02-24 | dev | 通过 ✅ | 修复缓存异常降级后再次全量通过（含 `projects.detail` / 健康度历史 / 通知读写） |
