# Frontend Quality Gates

本项目使用 `npm` 脚本（不是 pnpm）。以下检查项优先保证可在 CI 里稳定复现。

## 必过（PR Gate）

- [ ] Lint: `npm run lint:check`
- [ ] Type check: `npm run type-check`
- [ ] Format check: `npm run format:check`
- [ ] Unit tests: `npm run test`（当前允许无测试文件时返回 0）

## 构建（Release Gate）

- [ ] Build: `npm run build`
- [ ] Bundle size/性能：视业务需要再加 size-limit（当前未强制）

## 安全（Release Gate）

- [ ] 无硬编码密钥/密码/Token（包括文档与示例）
- [ ] 禁止 `v-html` 直出未净化内容（统一用 `v-safe-html` 指令或 DOMPurify sanitize）
