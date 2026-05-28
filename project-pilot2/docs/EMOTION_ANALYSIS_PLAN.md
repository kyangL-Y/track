# ProjectPilot 用户-客户情感分析实施方案（V1）

## 1. 目标与范围

### 1.1 业务目标
在现有 ProjectPilot 的沟通与会议能力上，新增“用户-客户关系健康度”分析，支持：

1. 聊天记录情感分析（文本）
2. 通话记录情感分析（录音转写后文本）
3. 客户级趋势与风险告警
4. 与现有通知体系联动（高风险自动提醒）

### 1.2 本期范围（V1）
- **包含**：文本情感、通话转写后情感、客户趋势、告警
- **不包含**：声纹情绪学特征（音高/语速等）、自动化决策闭环（仅预警不自动处置）

---

## 2. 现状与复用点

### 2.1 前端可复用
- 统一 API 封装与请求链路：`frontend/src/api/index.js`
- 文件上传能力（FormData）：`frontend/src/api/index.js:417`
- 会议相关 API（转写/摘要/行动项入口）：
  - `frontend/src/api/index.js:368`
  - `frontend/src/api/index.js:371`
  - `frontend/src/api/index.js:374`

### 2.2 后端可复用
- 会议 AI 控制器入口：`backend/src/main/java/com/projectpilot/controller/AiMeetingController.java:40`
- 会议 AI 服务实现：`backend/src/main/java/com/projectpilot/service/impl/AiMeetingServiceImpl.java`
- 安全基础：
  - JWT 认证链：`backend/src/main/java/com/projectpilot/config/SecurityConfig.java`
  - 审计拦截：`backend/src/main/java/com/projectpilot/config/AuditInterceptor.java:34`
  - 统一异常：`backend/src/main/java/com/projectpilot/exception/GlobalExceptionHandler.java`

### 2.3 当前缺口
- 通话转写在服务实现中仍是占位，未接真实 ASR。
- 缺少情感结果专用数据表与查询 API。
- 缺少“上传 -> 异步处理 -> 聚合 -> 告警”的完整编排。

### 2.4 当前-目标 API 映射（避免实现偏差）
| 能力 | 当前 API（已存在） | 目标 API（新增） | 说明 |
|---|---|---|---|
| 会议转写 | `POST /api/ai/meetings/transcribe` | `POST /api/ai/sentiment/call/analyze/{callRecordId}` | 现有会议转写保留；情感模块走独立分析接口 |
| 会议摘要 | `POST /api/ai/meetings/summary` | `GET /api/ai/sentiment/client/{clientId}/trend` | 摘要与情感趋势解耦 |
| 文件上传 | `POST /api/files/upload`（经 `fileApi.upload`） | `POST /api/ai/sentiment/call/upload` | 采用“两步上传”模式，见 6.3 |

---

## 3. 总体架构

```text
数据接入层 -> 预处理层 -> 分析层 -> 聚合层 -> 告警与展示层
```

### 3.1 数据接入层
1. 聊天记录导入（CSV/JSON/API）
2. 通话录音上传（文件）

### 3.2 预处理层
1. 字段标准化（clientId、sessionId、speaker、timestamp）
2. 脱敏（手机号、邮箱、证件号）
3. 去重（`project_id + channel + biz_id` 为主键幂等，`content_hash` 用于重复内容识别与审计）

### 3.3 分析层
1. ASR 转写（仅通话）
2. 文本情感分类（SKEP）
3. V1.5 起启用低置信度 LLM 复判

### 3.4 聚合层
- 会话级：情感标签、分值、证据句
- 客户级：日/周趋势、负向占比、风险等级

### 3.5 告警与展示层
- 客户详情页展示趋势
- 负向高风险触发通知（复用现有通知模块）

---

## 4. 模型与推理策略

### 4.1 推荐组合（V1）
1. **文本情感主模型**：PaddleNLP SKEP（自部署）
2. **通话转写模型**：Whisper（优先 API 或中小模型起步）

### 4.2 推理策略
1. 常规路径：`Text -> SKEP -> 结果`
2. 通话路径：`Audio -> ASR -> Text -> SKEP`
3. **V1.5（默认关闭）**：`Text -> SKEP(conf<阈值) -> LLM复判`

### 4.3 输出字段标准
- `sentimentLabel`: POSITIVE / NEUTRAL / NEGATIVE
- `sentimentScore`: [-1, 1]
- `confidence`: [0, 1]
- `evidence`: 触发证据句（可多条）

### 4.4 业务维度策略（V1）

**结论**：需要设置少量业务维度，但不建议在 V1 过度自定义。

#### 4.4.1 通用维度（直接复用模型输出）
- `sentimentLabel`
- `sentimentScore`
- `confidence`
- `evidence`

#### 4.4.2 业务维度（V1 最小集合，建议必须）
- `riskLevel`：LOW / MEDIUM / HIGH
- `issueTarget`：PRODUCT / PRICE / DELIVERY / SERVICE / OTHER
- `trendWindow`：7d / 30d（用于客户级负向趋势观察与告警）

#### 4.4.3 实施原则
1. 先用最小维度上线，先解决“可告警、可跟进”的业务动作问题。
2. 避免 V1 引入过多标签导致标注成本和误判噪音上升。
3. 通过 `sentiment_feedback` 持续校正后，再扩展到 V1.5（如流失意图、投诉升级意图等）。

---

## 5. 数据库设计（建议）

### 5.1 新增表

#### a) `conversation_messages`
- `id`（主键）
- `project_id`
- `client_id`
- `session_id`
- `channel`（wechat/email/call_transcript/...）
- `speaker`（user/client/system）
- `biz_id`（来源业务ID，幂等）
- `content`（脱敏后文本）
- `content_hash`
- `occurred_at`
- `created_at` / `updated_at` / `deleted`

**索引建议**：
- 唯一键：`uk_proj_channel_biz(project_id, channel, biz_id)`
- 普通索引：`idx_client_time(client_id, occurred_at)`

#### b) `call_records`
- `id`（主键）
- `project_id`
- `client_id`
- `call_biz_id`（来源业务ID，幂等）
- `recording_url`
- `duration_seconds`
- `asr_status`（PENDING/RUNNING/SUCCESS/FAILED）
- `asr_error`
- `transcript_ref`
- `created_at` / `updated_at` / `deleted`

**索引建议**：
- 唯一键：`uk_proj_callbiz(project_id, call_biz_id)`

#### c) `sentiment_results`
- `id`（主键）
- `project_id`
- `client_id`
- `source_type`（CHAT/CALL）
- `source_ref_id`（统一指向内部记录主键：`conversation_messages.id` / `call_records.id`）
- `source_biz_id`（可选：来源业务ID，便于追溯）
- `sentiment_label`
- `sentiment_score`
- `confidence`
- `evidence_json`
- `risk_level`（LOW/MEDIUM/HIGH）
- `issue_target`（PRODUCT/PRICE/DELIVERY/SERVICE/OTHER）
- `model_name`
- `model_version`
- `created_at`

**索引建议**：
- 普通索引：`idx_client_created(client_id, created_at)`
- 普通索引：`idx_source(source_type, source_ref_id)`

#### d) `client_sentiment_daily`
- `id`（主键）
- `project_id`
- `client_id`
- `stat_date`
- `positive_count`
- `neutral_count`
- `negative_count`
- `avg_score`
- `negative_ratio_7d`
- `negative_ratio_30d`
- `risk_level`
- `created_at` / `updated_at`

**索引建议**：
- 唯一键：`uk_proj_client_date(project_id, client_id, stat_date)`

#### e) `sentiment_feedback`
- `id`
- `project_id`
- `client_id`
- `result_id`（关联 `sentiment_results.id`）
- `correct_label`
- `comment`
- `feedback_by`
- `created_at`

#### f) `sentiment_consents`
- `id`
- `project_id`
- `client_id`
- `consent_type`（TEXT_ANALYSIS/CALL_ANALYSIS）
- `consent_status`（GRANTED/REVOKED）
- `consented_at`
- `consented_by`
- `evidence_ref`（协议版本/录入凭证）
- `created_at` / `updated_at`

#### g) `sentiment_deletion_requests`
- `id`
- `project_id`
- `client_id`
- `request_reason`
- `status`（PENDING/RUNNING/SUCCESS/FAILED）
- `requested_by`
- `requested_at`
- `finished_at`
- `audit_ref`
- `created_at` / `updated_at`

---

## 6. API 设计（V1）

### 6.1 数据接入
1. `POST /api/ai/sentiment/chat/import`
   - 入参：聊天消息数组（最小必填：`projectId`、`clientId`、`channel`、`bizId`、`sessionId`、`speaker`、`content`、`occurredAt`）
   - 出参：导入数量、去重数量、失败明细

2. `POST /api/ai/sentiment/call/upload`
   - 入参：`fileId` + `projectId` + `clientId` + `callBizId`
   - 出参：`callRecordId` + `asrStatus`

### 6.2 分析与查询
3. `POST /api/ai/sentiment/call/analyze/{callRecordId}`
   - 手动触发通话情感分析（按 `call_records.id`）

4. `POST /api/ai/sentiment/chat/analyze/{messageId}`
   - 手动触发聊天情感分析（按 `conversation_messages.id`）

5. `GET /api/ai/sentiment/client/{clientId}/trend`
   - 返回日/周趋势

6. `GET /api/ai/sentiment/alerts`
   - 返回高风险客户列表

7. `POST /api/ai/sentiment/feedback`
   - 人工修正标签（写入 `sentiment_feedback`）

### 6.3 通话上传流程（两步上传，统一文件网关）
1. 前端先调用 `POST /api/files/upload` 上传录音文件，拿到 `fileId`。
2. 前端再调用 `POST /api/ai/sentiment/call/upload`，提交 `fileId + projectId + clientId + callBizId`。
3. 后端创建 `call_records` 并异步执行 ASR 与情感分析。

### 6.4 合规与数据生命周期 API
1. `POST /api/ai/sentiment/consent`
   - 记录客户同意（文本分析/通话分析授权范围、时间、操作人）
2. `POST /api/ai/sentiment/deletion-requests`
   - 提交数据删除请求（按 clientId/projectId）
3. `GET /api/ai/sentiment/deletion-requests/{id}`
   - 查询删除任务状态与审计结果

---

## 7. 安全与合规方案

### 7.1 访问控制
- 所有接口走 JWT。
- 采用 `@PreAuthorize` 做角色控制：
  - 运营/销售：仅查看有权限客户
  - 管理员：可查看全局
- 强制 `project/client` 数据域校验，避免越权读取。

### 7.2 敏感数据治理
- 入库前脱敏：手机号/邮箱/证件号。
- 原始录音与原文分级存储，默认不在业务页面直出。
- 模型输入默认走脱敏文本。
- 传输 TLS，加密存储（数据库与对象存储）。

### 7.3 审计与追踪
- 接入审计拦截，记录：用户、路径、IP、UA、时间。
- 记录模型版本、置信度、证据，保证可追溯。

### 7.4 防滥用
- 分析接口限流（按用户/项目）。
- 批量导入走异步任务队列，防止阻塞主链路。

### 7.5 合规要求（必须）
- 通话与文本分析需明确“用户告知与同意”记录。
- 设置数据保留周期（例如 90/180 天）与自动清理任务。
- 支持按客户/项目执行删除请求（可审计）。
- 若调用第三方模型，需明确数据处理协议与数据出境合规策略。
- 风险告警仅作为辅助判断，不直接替代人工决策。

---

## 8. 部署与资源建议

### 8.1 最小可用（MVP）
- SKEP 推理服务：`4 vCPU / 8GB RAM`
- ASR：优先云 API 或中小模型
- MySQL：沿用现有，新增表与索引

### 8.2 小规模生产
- SKEP：`8 vCPU / 16GB RAM`
- ASR：独立服务（建议 GPU 或外部 API）
- 异步任务：独立 worker 进程

### 8.3 成本策略
- 文本情感优先本地小模型（低成本）
- 通话转写按优先级分层：普通客户小模型，重点客户高精模型

---

## 9. 迭代计划

### 阶段1（V1）
- 聊天导入 + 通话上传
- SKEP 情感分析
- 客户趋势与基础告警

### 阶段2（V1.5）
- 低置信度 LLM 复判（feature flag）
- 标注反馈闭环
- 告警规则可配置

### 阶段3（V2）
- 声学特征融合（音高/语速/停顿）
- 更细粒度关系健康评分

---

## 10. 验收标准

1. 聊天与通话均可入库并可追踪处理状态。
2. 情感结果可按会话、客户维度查询。
3. 负向高风险可触发通知。
4. 非授权用户访问返回 403。
5. 审计日志可追踪关键操作。
6. 高并发导入不阻塞核心业务请求。
7. 数据到期自动清理可执行并有审计记录。

---

## 11. 实施清单（开发任务）

### 11.1 后端
- 新增 Entity/Mapper/Service/Controller：
  - `SentimentResult`
  - `ConversationMessage`
  - `CallRecord`
  - `ClientSentimentDaily`
  - `SentimentFeedback`
  - `SentimentConsent`
  - `SentimentDeletionRequest`
- 新增 SQL：`backend/src/main/resources/sql/17_sentiment_analysis.sql`
- 接入异步任务处理（ASR + 分析 + 聚合）
- 接入删除任务处理（分批删除 + 审计回写）

### 11.2 前端
- 新增 API 模块：`frontend/src/api/sentiment.js`
- 新增页面：
  - 客户情感趋势页
  - 风险告警列表页
  - 数据导入页（聊天/通话）

### 11.3 运维
- 模型服务部署（SKEP）
- ASR 服务（API 或自建）
- 日志与告警监控

---

## 12. 风险与回避

1. **误判风险**：通过 `confidence + evidence + 人工反馈` 降低。
2. **隐私风险**：强制脱敏与最小化存储。
3. **成本风险**：ASR 采用分层策略与批处理。
4. **性能风险**：导入与分析异步化，避免请求阻塞。
