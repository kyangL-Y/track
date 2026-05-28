# 变更摘要

本文件只记录高层变更，避免写入任何真实账号、密码、Token、内网地址等敏感信息。

## 2026-02

- 前端：
  - 修复 Vue 模板多行事件表达式导致的构建失败（改为函数调用）。
  - `eslint`/`type-check`/`prettier` 质量门禁修复到可通过。
  - 清理 `v-html`，统一改为 `v-safe-html`（DOMPurify 指令）并对文本做 HTML escape，降低 XSS 风险。
  - 修复智能表格公式字段使用 `eval` 的高风险实现，改为安全公式解析器（仅支持数字/四则运算/括号/`{var}` 变量）。
  - `npm run test` 在无测试文件时不再失败（`--passWithNoTests`）。
- 后端：
  - Maven 本地仓库改为项目内 `.m2/repository`，避免环境中默认 `~/.m2` 不可写导致构建失败。
  - 移除 `application.yml` 中固定 `spring.profiles.active=dev`，避免生产环境误用 dev profile。
  - 排除 `commons-logging` 依赖冲突（使用 Spring 自带 `spring-jcl`）。
  - 统一数据库初始化脚本为 `backend/src/main/resources/sql/00_init_all.sql`，补齐后端实体需要的表（含 tasks/workflows/document_blocks/ai_commands 等），修正风险表 `risks` 与实体映射不一致。
  - 修复后端编译问题：`AiMeetingServiceImpl` 缺失 `LocalDate` import。
  - 补充最小安全单元测试：`JwtTokenProvider`、`JwtAuthenticationFilter`。
  - 修复 `JwtTokenProvider` 在 token 过期时抛异常的问题（改为返回 `false`/视为过期）。
  - 权限模型调整：引入 `SUPER_ADMIN`（`users.is_super_admin = 1`）作为系统设置最高权限；管理员权限不再依赖用户名硬编码。
  - 初始化脚本不再插入任何默认用户/默认密码，避免可预测入口。
- 文档：
  - 归档文档结构到 `docs/` 与 `backend/docs/`，删除冗余测试报告与包含敏感信息的过程记录。
  - 数据库文档更新为单一权威脚本路径，历史脚本移动到 `sql/legacy/`、拆分脚本移动到 `sql/modules/`。
  - 增加 GitHub Actions `CI` 工作流（frontend + backend 质量门禁）。
  - release 产物整理：移除解压后的 `release/**/upload/`，只保留 zip，并提供清理脚本 `scripts/clean-release.ps1`。
