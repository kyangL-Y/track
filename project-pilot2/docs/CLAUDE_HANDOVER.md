# ProjectPilot 接续文档（给 Claude）

## 1. 目标
继续处理 `project-pilot` 的联调收尾，重点是：
- 保持前端走 `18080` 后端（不是旧 `8080`）
- 确保 AI 助手“列出我的待办任务”直接返回任务列表，不说内部调用流程
- 用户反馈“日志像报错很多”，需要确认并降噪（如果需要）

---

## 2. 已完成变更（代码层）
### 前端
1. `project-pilot/frontend/vite.config.ts`
- 改为使用 `loadEnv`
- 新增代理目标变量：`VITE_API_PROXY_TARGET`
- `/api` 和 `/ws` 都走该 target

2. `project-pilot/frontend/.env.development`
- 已设置：
  - `VITE_API_PROXY_TARGET=http://127.0.0.1:18080`

3. `project-pilot/frontend/src/main.js`
- 已补：
  - `import '@fortawesome/fontawesome-free/css/all.min.css'`
- 作用：修复右下角两个圆形按钮无图标问题

4. `project-pilot/frontend/src/api/index.js`
- AI 接口路径已对齐后端：
  - `aiAssistantApi -> /ai/global/*`
  - `aiApi -> /ai/writing/*`
- 并附带 `userId`（从 `localStorage.userInfo`）

5. `project-pilot/frontend/src/components/ai/AIAssistant.vue`
6. `project-pilot/frontend/src/components/ai/AIWritingAssistant.vue`
- 已增强响应解析兼容性

### 后端
7. `project-pilot/backend/src/main/java/com/projectpilot/service/impl/GlobalAiAssistantServiceImpl.java`
- 在 `chat(...)` 中加了“待办任务”直查分支（优先于 LLM）
- 新增方法：
  - `isTodoTaskQuery`
  - `buildMyTodoTaskResult`
  - `toStatusLabel`
  - `toPriorityLabel`
- 作用：用户说“列出我的待办任务”时直接返回任务列表，避免“我将调用接口”这类话术

---

## 3. 已验证结果（历史验证）
1. 通过 `18080` 直调和 `5173` 代理调：
- `POST /api/ai/global/chat`（登录态）已返回直接任务列表（含 tasks 数组）
- 不再是“将要查询/需要参数”话术

2. `POST /api/auth/login` 走 `5173` 已返回 `200`（非 500）

3. 用户贴出的这类日志：
- `SqlSession ... not registered for synchronization`
- `Closing non transactional SqlSession`
- `SELECT ... presence_sessions ... Total: 0`
本质是 MyBatis 调试/信息日志，不是异常栈

---

## 4. 当前风险点（接手先检查）
> 上一轮会话被中断（turn aborted），请先确认服务是否还在。

请先执行：
- `netstat -ano | Select-String ':5173|:18080|:8080'`
- 确认：
  - 前端 dev: `5173` 在监听
  - 新后端: `18080` 在监听
  - 旧后端: `8080` 可能仍在（可保留，但前端不能指向它）

---

## 5. 接下来要做的事
### A. 先恢复可用环境
1. 启动后端（源码方式，确保补丁生效）：
- `cd E:\project_tracking\project-pilot\backend`
- `.\scripts\start-dev.ps1 -Port 18080`

2. 启动前端：
- `cd E:\project_tracking\project-pilot\frontend`
- `npm run dev`

### B. 回归验证
1. 登录
2. 在 AI 助手发送：`列出我的待办任务`
3. 预期：
- 直接输出任务列表
- 不输出“我需要调用后端服务接口”这种过程性文案

### C. 日志降噪（用户主诉“报错众多”）
如果用户希望日志清爽，调整 dev 日志级别（可选）：
- 关闭 MyBatis SQL stdout / 降级到 WARN
- 重点是隐藏非事务 SqlSession 的 info/debug 噪声

---

## 6. 建议交付给用户的话术
- “你贴的这段不是报错，是 MyBatis 正常调试日志；真正异常会带 ERROR/Exception/Caused by 堆栈。”
- “我已把 AI 待办查询改成直出结果，不会再说内部调用流程。”
- “现在你刷新页面后再试‘列出我的待办任务’，应直接出清单。”
