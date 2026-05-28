# ProjectPilot 交接续文档（给 Claude）

日期：2026-02-24  
目标：把本轮修复/变更与当前可运行状态交接给 Claude，便于后续接手排查与发布。

---

## 0. 当前结论（可用性）

- 前端：`http://127.0.0.1:5173/` 可访问；`/api/*` 已通过 Vite 代理打到后端；`/ws` SockJS/STOMP 也已代理到后端。
- 后端：`http://127.0.0.1:8080/`（Spring Boot 3.2 / Java 17）。
- 功能冒烟：`backend/scripts/smoke-test.ps1 -SkipBackendStart` 通过 ✅（含 auth/projects/tasks/notifications/health）。

---

## 1. 关键问题与修复摘要

### 1.1 登录接口 404/403（浏览器端）

现象：
- 浏览器访问 `:5173/api/auth/login` 早期出现 404（或 403）。

根因/修复：
- Vite dev server 未代理 `/api` → 已在 `frontend/vite.config.ts` 增加 proxy：`/api -> http://127.0.0.1:8080`。
- 后端 CORS 默认仅允许 `http://localhost:5173`，浏览器实际 Origin 常为 `http://127.0.0.1:5173` → 已在 `backend/SecurityConfig` 的默认 allowed-origins 中补齐 127.0.0.1。

涉及文件：
- `project-pilot/frontend/vite.config.ts`
- `project-pilot/backend/src/main/java/com/projectpilot/config/SecurityConfig.java`

### 1.2 前端 UI 样式“只剩文字”

现象：
- 页面仅剩最基本文字样式，Tailwind/UI 不生效。

修复：
- 在入口 `main.js` 恢复引入 Tailwind/UI 样式文件。

涉及文件：
- `project-pilot/frontend/src/main.js`

### 1.3 `stadium.js` 报错（控制台大量 Error 堆栈）

现象：
- 控制台报 `stadium.js:1:2654` 等，且堆栈行列号很大。

说明/处置：
- 该报错多数情况下来自浏览器扩展注入脚本（常见为 `chrome-extension://.../stadium.js`），与项目源码无关；建议用无痕窗口（禁用扩展）验证。
- 同时为了避免“请求不存在的 /stadium.js 导致返回 index.html 被当 JS 执行”的报错，增加了一个占位静态文件。

涉及文件：
- `project-pilot/frontend/public/stadium.js`

### 1.4 通知接口 403/崩溃（Header/NotificationCenter mounted hook）

现象：
- 页面 mounted 时 `NotificationCenter` 触发拉通知或订阅，若接口不匹配/未登录会报错并连锁导致 UI 异常。

修复（两层）：
1) 统一通知 API 与后端现有 `SmartNotificationController` 对齐（支持 list/unread/read/read-all/preferences）。
2) 后端兼容前端旧接口路径：
   - `GET /api/notifications?page=1&limit=20`（返回当前登录用户通知）
   - `POST /api/notifications/read { ids: ... }`
   - `POST /api/notifications/read-all`（当前用户）
   - `GET|PUT /api/notifications/preferences`（当前用户）

涉及文件：
- `project-pilot/frontend/src/api/index.js`
- `project-pilot/frontend/src/components/notification/NotificationCenter.vue`
- `project-pilot/backend/src/main/java/com/projectpilot/controller/SmartNotificationController.java`

### 1.5 `/ws` SockJS/STOMP 404 + STOMP “no underlying connection”

现象：
- 前端尝试连接 `ws://127.0.0.1:5173/ws/...`，出现 404，随后 STOMP subscribe 抛异常。

根因/修复：
- 后端 WebSocket 端点在 `8080` 的 `/ws`，但 Vite 未代理 `/ws` → 已在 `vite.config.ts` 增加 `/ws` 代理并启用 `ws: true`。
- 前端订阅逻辑在“尚未真正连接完成”时就调用 subscribe → 在 `useWebSocket` 中增加 `connected && client.connected` 守卫，避免直接抛错；连接成功后会自动重订阅。

涉及文件：
- `project-pilot/frontend/vite.config.ts`
- `project-pilot/frontend/src/composables/useWebSocket.js`
- 后端端点配置：`project-pilot/backend/src/main/java/com/projectpilot/config/WebSocketConfig.java`

### 1.6 缓存导致的 500（`GET /api/projects/{id}`）

现象：
- 冒烟中 `projects.detail` 偶发/必现 500（根因是缓存异常未正确降级，或序列化时间类型导致 Redis 缓存读写失败）。

修复：
- `CacheConfig` 改为继承 `CachingConfigurerSupport`，显式覆盖 `cacheManager()` 与 `errorHandler()`，确保缓存切面真的使用自定义 error handler。
- Redis JSON serializer 注册 `JavaTimeModule`，避免 `LocalDate/LocalDateTime` 序列化问题。

涉及文件：
- `project-pilot/backend/src/main/java/com/projectpilot/config/CacheConfig.java`
- `project-pilot/backend/src/test/java/com/projectpilot/service/CacheConfigTest.java`

### 1.7 Spring Security 未登录/无权限返回码与前端解包

现象：
- Spring Security 默认 401/403 响应结构不一定带 `{code, message, data}`，前端 `request.js` 会把非信封当作未知错误，体验差。

修复：
- 在 `SecurityConfig` 增加 `authenticationEntryPoint` 与 `accessDeniedHandler`，强制输出统一信封结构：
  - 401：`{"code":401,"message":"未登录或登录已过期","data":null}`
  - 403：`{"code":403,"message":"无权限访问","data":null}`

涉及文件：
- `project-pilot/backend/src/main/java/com/projectpilot/config/SecurityConfig.java`

---

## 2. 账号与登录（重要）

说明：数据库不会存明文密码，只存 BCrypt 哈希；“以前的 admin 密码”无法从库里反解。

当前可用登录账号（已重置并启用）：
- 用户名：`admin`
- 密码：`admin123`

如浏览器出现“已登录但一直报 401/403/跳转异常”，建议先清理本地存储：
```js
localStorage.removeItem('token');
localStorage.removeItem('userInfo');
location.href = '/login';
```

---

## 3. 如何运行（无 Docker）

### 3.1 一键启动

在 `project-pilot` 目录：
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/start-dev.ps1
```

### 3.2 常见端口

- 后端：8080
- 前端：5173

### 3.3 注意：mvn 打包 jar 失败（Windows 文件占用）

如果执行 `mvn package` 报无法 rename jar，说明有 java 进程正占用 `target/project-pilot-backend-1.0.0.jar`。
需要先停掉对应 `java.exe -jar ...project-pilot-backend-1.0.0.jar` 进程，再重新打包。

---

## 4. 冒烟测试（建议 Claude 接手后复跑）

```powershell
cd backend
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/smoke-test.ps1 -SkipBackendStart
```

文档记录：
- `project-pilot/docs/SMOKE_TESTS.md`

---

## 5. 仍可能出现的“噪音报错”

### 5.1 stadium.js 报错

如果控制台 `stadium.js` 的 URL 是 `chrome-extension://...`，属于扩展注入；请在无痕窗口或禁用扩展后复现再判断。

### 5.2 测试日志里出现 WARN 堆栈

后端单测里 `CacheConfigTest` 会主动触发并验证 errorHandler“不抛异常”，因此会在日志中看到 warn 堆栈（属于预期）。

---

## 6. 本轮主要改动文件清单（供 Claude 直接定位）

后端：
- `project-pilot/backend/src/main/java/com/projectpilot/config/SecurityConfig.java`
- `project-pilot/backend/src/main/java/com/projectpilot/config/CacheConfig.java`
- `project-pilot/backend/src/main/java/com/projectpilot/controller/SmartNotificationController.java`
- `project-pilot/backend/src/test/java/com/projectpilot/service/CacheConfigTest.java`

前端：
- `project-pilot/frontend/vite.config.ts`
- `project-pilot/frontend/src/main.js`
- `project-pilot/frontend/src/api/index.js`
- `project-pilot/frontend/src/components/notification/NotificationCenter.vue`
- `project-pilot/frontend/src/composables/useWebSocket.js`
- `project-pilot/frontend/public/stadium.js`

文档：
- `project-pilot/docs/CODEX_TASKS.md`
- `project-pilot/docs/SMOKE_TESTS.md`

