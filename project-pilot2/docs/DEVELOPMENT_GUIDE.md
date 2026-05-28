# ProjectPilot 开发指南

## 环境要求

| 工具 | 版本 |
|------|------|
| JDK | 17+ |
| Node.js | 18+ |
| pnpm | 8+ |
| Maven | 3.8+ |
| MySQL | 8.0+ |
| Milvus | 2.x (可选) |

## 项目架构

```
project-pilot/
├── backend/     # Spring Boot 3.2 + MyBatis-Plus
├── frontend/    # Vue 3.4 + Vite 5
├── docs/        # 项目文档
├── release/     # 发布产物
└── scripts/     # 工具脚本
```

## 后端开发

### 启动

```bash
cd backend
# 复制环境变量模板
cp .env.example .env
# 编辑 .env 填入数据库和密钥配置
# 启动 (默认 http://localhost:8080)
./scripts/start-dev.ps1
```

### 分层架构

```
Controller → Service → Mapper → Database
    ↓           ↓
   DTO/VO    Entity
```

| 层 | 职责 | 命名规范 |
|----|------|----------|
| Controller | 接收请求、参数校验、返回响应 | `XxxController` |
| Service | 业务逻辑 | `XxxService` / `XxxServiceImpl` |
| Mapper | 数据库操作 (MyBatis-Plus) | `XxxMapper` + XML |
| Entity | 数据库表映射 | `@TableName` |
| DTO | 请求参数 | `XxxDTO` / `XxxRequest` |
| VO | 响应数据 | `XxxVO` / `XxxResponse` |

### 编码规范

- 统一响应格式: `Result<T>` 包装 (code/message/data)
- 软删除: `@TableLogic` + `deleted` 字段
- 自动填充: `createdAt`/`updatedAt` 通过 MyBatis-Plus MetaObjectHandler
- JSON 字段: 使用 `JacksonTypeHandler` 映射
- 认证: JWT Token，`@PreAuthorize` 控制权限
- 事务: Service 层 `@Transactional(rollbackFor = Exception.class)`

### 新增模块步骤

1. 创建 Entity (`entity/Xxx.java`) — `@TableName`, `@TableId(type=AUTO)`, Lombok `@Data`
2. 创建 Mapper (`mapper/XxxMapper.java`) — 继承 `BaseMapper<Xxx>`
3. 创建 Service 接口 + Impl (`service/XxxService.java`, `service/impl/XxxServiceImpl.java`)
4. 创建 Controller (`controller/XxxController.java`) — `@RestController`, `@RequestMapping("/api/xxx")`
5. 如需 DTO/VO，创建对应类
6. 编写单元测试 (`test/.../XxxServiceImplTest.java`)

### 运行测试

```bash
cd backend
mvn test                                    # 全部测试
mvn test -Dtest="com.projectpilot.service.*Test"  # 仅 Service 层
```

## 前端开发

### 启动

```bash
cd frontend
pnpm install
pnpm dev    # http://localhost:5173
```

### 目录约定

| 目录 | 用途 | 示例 |
|------|------|------|
| `src/api/` | API 封装，一个模块一个文件 | `client.js`, `task.js` |
| `src/views/` | 页面组件，按模块分目录 | `views/clients/ClientList.vue` |
| `src/components/` | 公共组件 | `AIAssistant.vue` |
| `src/stores/` | Pinia Store | `user.js` |
| `src/utils/` | 工具函数 | `request.js`, `html.js` |

### API 封装规范

```javascript
// src/api/xxx.js
import request from '@/utils/request'

export function getList(params) {
  return request.get('/xxx', { params })
}
export function create(data) {
  return request.post('/xxx', data)
}
```

`request.js` 自动注入 JWT Token 并统一处理响应/错误。

### 新增页面步骤

1. 创建 API 文件 (`src/api/xxx.js`)
2. 创建页面组件 (`src/views/xxx/XxxList.vue`)
3. 注册路由 (`src/router/index.js`)
4. 编写测试 (`src/__tests__/xxx.test.js`)

### 运行测试

```bash
pnpm test              # 单次运行
pnpm test:watch        # 监听模式
pnpm test:coverage     # 覆盖率报告
```

## 数据库

### 初始化

```bash
mysql -u root -p < backend/src/main/resources/sql/00_init_all.sql
```

### 迁移脚本

SQL 迁移文件位于 `backend/src/main/resources/sql/`，按编号顺序执行：

| 文件 | 内容 |
|------|------|
| `00_init_all.sql` | 全量初始化（权威脚本） |
| `01_crm_tables.sql` ~ `10_advanced_features.sql` | 增量迁移 |

### 约定

- 表名: 小写下划线 (`smart_table_fields`)
- 主键: `id BIGINT AUTO_INCREMENT`
- 软删除: `deleted TINYINT DEFAULT 0`
- 时间戳: `created_at`, `updated_at` DATETIME
- JSON 字段: 使用 MySQL JSON 类型

## Git 规范

- 分支: `main` (生产) / `dev` (开发) / `feature/xxx` / `fix/xxx`
- 提交: Conventional Commits (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`)
- 禁止 `--force` push
- 重构前先 `git stash`

## 部署

详见 `docs/deployment/DEPLOY_BAOTA.md`

- 前端: Nginx 静态文件 (端口 18000)
- 后端: Java JAR (端口 18080)
- Nginx 反向代理 `/api` → 后端
