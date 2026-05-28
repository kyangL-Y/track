# ProjectPilot AI 升级 — 续对话文档

> 生成时间：2026-02-26 | 供下次会话恢复上下文使用

---

## 一、五阶段计划执行状态

| 阶段 | 内容 | 状态 |
|------|------|------|
| Phase 1 | 性能优化：N+1 查询重构 + SQL 聚合 + 索引 | ✅ 完成 |
| Phase 2 | AI 操控平台后端：7 个 Handler + Function Calling + 风险分级 | ✅ 完成 |
| Phase 3 | AI 操控平台前端：uiHints / 确认流程 / 刷新事件 | ⚠️ 95% |
| Phase 4 | AI 写作集成：EditorAIToolbar → AIWritingAssistant 回调链 | ✅ 完成 |
| Phase 5 | Redis 报表缓存（5 分钟 TTL） | ✅ 完成 |

---

## 二、本次会话完成的工作

### 2.1 线索（Leads）模块修复

**后端**
- `LeadController.java`：list 和 detail 端点增加实体关联enrichment（Person / LeadStage / LeadPipeline），使用批量查询避免 N+1
- `LeadStageController.java`：补充 `code` 字段（won/lost 区分）和 `sortOrder`
- `LeadPipelineController.java`：同上修复

**前端**
- `List.vue`：修复 columnLabels 驼峰→蛇形匹配；看板布局从固定宽度改为 `flex-1 min-w-0` 等分；修复 person/stage 字段引用
- `Detail.vue`：修复活动时间线 icon 映射和 content/description 兼容

### 2.2 DashScope Function Calling 修复（核心）

**问题**：`QwenService.chatWithTools()` 将 `tools` 数组放在请求 JSON 根级别，DashScope 原生 API 要求放在 `parameters` 内部，导致模型忽略工具定义，始终返回纯文本。

**修复**（`QwenService.java`）：
```java
// 修复前（不生效）
root.set("parameters", parameters);
root.set("tools", tools);  // ← 根级别，被忽略

// 修复后（生效）
parameters.set("tools", tools);  // ← 放入 parameters 内部
root.set("parameters", parameters);
```

同时：
- `max_tokens` 从 1500 提升到 4000（智能表格 tool_call 含 fields + records 需要更多 token）
- `GlobalAiAssistantServiceImpl` prompt 中补充"智能表格"关键词

**验证**：后端日志确认 Qwen 返回了 `tool_calls` 响应，`create_smart_table` 成功触发并入库。

### 2.3 智能表格 AI 创建

`CreateSmartTableHandler`（Phase 2 额外新增）：
- 创建表格 → 添加自定义字段 → 插入预填数据行
- 字段名→fieldKey 映射解析
- 风险级别：LOW（直接执行）

---

## 三、已知未完成项

### 3.1 `ai-data-refresh` 事件监听（Phase 3.2）— ✅ 已完成

5 个页面已全部订阅 `ai-data-refresh` 事件，含类型守卫 + `onUnmounted` 清理：
- `views/tasks/List.vue` → `task:*`
- `views/projects/List.vue` → `project:*`
- `views/clients/List.vue` → `client:*`
- `views/smartTable/SmartTableIndex.vue` → `smart_table:*`
- `views/knowledge/SpaceList.vue`（非 Index.vue）→ `document:*`

### 3.2 线索模块 Mock 数据 — ✅ 已持久化

**实体修复**：
- `Activity.java` 补 `leadId` + `personId` 字段（DB 列已存在）
- `LeadStage.java` 补 `pipelineId` + `probability` 字段（DB 列已存在）

**Controller 重写**：
- `LeadStageController` — 改为 `LeadStageMapper` 查 DB，按 `sortOrder` 排序
- `LeadPipelineController` — 改为 `LeadPipelineMapper` + `LeadStageMapper` 查 DB，批量获取阶段
- `LeadController` 活动/备注端点 — 改为 `ActivityMapper` 按 `lead_id` 查询
  - 活动 = `type != 'note'` 的 Activity
  - 备注 = `type = 'note'` 的 Activity
  - `addActivity` / `addNote` 均入库持久化

**前端适配**：
- `Detail.vue` 活动内容显示改为 `activity.comment || activity.content || activity.description`

**仍为 Mock**：标签（tags）端点 — 无 DB 表定义，保留硬编码

### 3.3 智能表格查看报错 — ✅ 已处理

- `rulesUpda` 错误来自未使用的 `vee-validate` 依赖（装了但从未 import）
- 已从 `package.json` 移除 `vee-validate`、`@vee-validate/rules`、`@vee-validate/i18n`
- `stadium.js` 错误确认为浏览器扩展，非应用问题
- 下次 `npm install` 后 Vite 缓存自动清理

---

## 四、关键文件索引

### 后端

| 文件 | 说明 |
|------|------|
| `service/ai/QwenService.java` | DashScope API 调用，Function Calling 入口 |
| `service/ai/AiToolSchemas.java` | 7 个工具的 JSON Schema 定义 |
| `service/ai/AiActionExecutionService.java` | Action 分发 + 风险检查 |
| `service/ai/AiActionPolicyService.java` | LOW/MEDIUM/HIGH 风险分级 |
| `service/ai/EntityResolverService.java` | 名称→ID 模糊解析 |
| `service/ai/action/*.java` | 7 个 Handler 实现 |
| `service/impl/GlobalAiAssistantServiceImpl.java` | AI 助手主流程（chat + 报表） |
| `service/cache/ReportCacheService.java` | Redis 报表缓存 |
| `controller/LeadController.java` | 线索 CRUD + enrichment |

### 前端

| 文件 | 说明 |
|------|------|
| `components/ai/AIAssistant.vue` | AI 对话面板，uiHints/确认流程 |
| `components/ai/AIWritingAssistant.vue` | AI 写作面板，编辑器回调链 |
| `components/ai/EditorAIToolbar.vue` | 编辑器浮动工具栏 |
| `views/leads/List.vue` | 线索列表（看板+表格双视图） |
| `views/leads/Detail.vue` | 线索详情（阶段导航+活动时间线） |
| `views/smartTable/SmartTableIndex.vue` | 智能表格主页面 |

---

## 五、技术要点备忘

- DashScope 原生 API 端点：`https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation`
  - `tools` 必须放在 `parameters` 对象内，不是根级别
  - 模型 `tool_calls` 的 `arguments` 可能是 string 或 object，需兼容处理
- MyBatis-Plus 批量查询用 `selectBatchIds(Collection)` 避免 N+1
- 看板等分布局用 `flex-1 min-w-0` 而非固定宽度
- AI 操作风险分级：LOW 直接执行，MEDIUM 需确认，HIGH 禁止
- 前端 `request.js` 的 axios 拦截器自动解包 `Result.data`，API 函数返回的直接是 data 层
