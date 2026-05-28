# ProjectPilot Frontend

Vue 3 单页应用，为 ProjectPilot 智能项目追踪平台提供用户界面。

## 技术栈

- **框架**: Vue 3.4 + Composition API
- **构建**: Vite 5 + TypeScript
- **路由**: Vue Router 4
- **状态管理**: Pinia
- **样式**: Tailwind CSS + 暗色模式
- **HTTP**: Axios
- **编辑器**: TipTap (富文本 + 协同编辑)
- **图表**: Chart.js, DHTMLX Gantt, FullCalendar
- **表单**: VeeValidate
- **实时协同**: Yjs + HocusPocus
- **包管理**: pnpm

## 快速开始

```bash
# 安装依赖
pnpm install

# 启动开发服务器 (http://localhost:5173)
pnpm dev

# 构建生产版本
pnpm build

# 预览生产构建
pnpm preview
```

## 代码质量

```bash
pnpm lint          # ESLint 检查
pnpm format        # Prettier 格式化
pnpm type-check    # TypeScript 类型检查
pnpm test          # Vitest 单元测试
pnpm test:coverage # 测试覆盖率报告
```

## 项目结构

```
src/
├── api/            # API 接口封装 (19 模块)
├── components/     # 公共组件
├── directives/     # 自定义指令 (debounce, dompurify, tooltip)
├── layouts/        # 页面布局
├── plugins/        # 插件 (axios, toast, emitter)
├── router/         # 路由配置 (60+ 路由)
├── stores/         # Pinia 状态管理
├── styles/         # 全局样式 + Tailwind
├── test/           # 测试配置和 setup
├── utils/          # 工具函数 (request, html)
└── views/          # 页面视图
    ├── dashboard/  # 仪表盘
    ├── clients/    # 客户管理
    ├── leads/      # 线索管理
    ├── projects/   # 项目管理
    ├── tasks/      # 任务管理
    ├── knowledge/  # 知识库
    ├── smartTable/  # 智能表格
    └── settings/   # 系统设置
```
