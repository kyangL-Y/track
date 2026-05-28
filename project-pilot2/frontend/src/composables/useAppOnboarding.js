import { nextTick } from 'vue'
import { driver } from 'driver.js'
import router from '@/router'
import {
  clearOnboardingAutoStartFlag,
  clearOnboardingFlowContext,
  isOnboardingCompleted,
  readOnboardingFlowContext,
  readOnboardingStatus,
  writeOnboardingStatus,
} from '@/composables/onboardingState'

const STEP_WAIT_TIMEOUT_MS = 10000

export const ONBOARDING_TOURS = [
  {
    id: 'main-flow',
    title: '主流程引导',
    description: '从线索到客户、报价、项目和智能表格，走完整条核心业务闭环。',
    summary: '适合第一次上手，建议先走这一层。',
    recommended: true,
    stepsCount: 21,
  },
  {
    id: 'daily-work',
    title: '日常操作引导',
    description: '带你认识搜索、快捷创建、侧边导航，以及客户、产品、知识库等日常入口。',
    summary: '适合熟悉每天最常用的入口和工作区。',
    stepsCount: 10,
  },
  {
    id: 'execution-flow',
    title: '项目执行引导',
    description: '围绕项目详情、任务推进、知识沉淀和智能表格，补齐交付执行链路。',
    summary: '需要系统里已有项目数据，推荐在主流程之后使用。',
    stepsCount: 11,
    requiresProject: true,
  },
  {
    id: 'admin-flow',
    title: '管理员引导',
    description: '覆盖系统管理员最常用的入口：用户、角色、销售管道、线索来源和标签。',
    summary: '仅管理员需要，帮助快速理解系统治理入口。',
    stepsCount: 6,
    requiresAdmin: true,
  },
]

const MAIN_FLOW_STEPS = [
  {
    key: 'dashboard-overview',
    route: '/dashboard',
    selector: '[data-tour="dashboard-overview"]',
    title: '先看总览仪表盘',
    description: '登录后先看这里。你可以快速确认最近的业务趋势、关键指标和当前工作重点。',
    nextBtnText: '开始建线索',
    side: 'bottom',
  },
  {
    key: 'leads-create',
    route: '/leads',
    selector: '[data-tour="leads-create"]',
    title: '第一步：创建线索',
    description:
      '先从线索开始。点击这里新增一条商机，建议先录入一个演示案例，例如“华智酒店年度合作”。',
    nextBtnText: '去填线索',
    side: 'bottom',
  },
  {
    key: 'lead-create-basic',
    route: '/leads/create',
    selector: '[data-tour="lead-create-basic"]',
    title: '填写线索基础信息',
    description:
      '这里至少填 3 项：线索标题、预期价值、预期关闭日期。示例可填“华智酒店年度合作 / 120000 / 本月内关闭”。',
    nextBtnText: '去联系人信息',
    side: 'right',
    allowInteraction: true,
  },
  {
    key: 'lead-create-contact',
    route: '/leads/create',
    selector: '[data-tour="lead-create-contact"]',
    title: '补齐联系人信息',
    description:
      '建议直接填写联系人姓名、电话、公司。保存线索时，这个联系人会同步沉淀到客户模块，方便后续跟进。',
    nextBtnText: '去线索设置',
    side: 'right',
    allowInteraction: true,
  },
  {
    key: 'lead-create-settings',
    route: '/leads/create',
    selector: '[data-tour="lead-create-settings"]',
    title: '确认来源、阶段和负责人',
    description:
      '这里决定线索归属。建议先选销售管道、当前阶段、来源和负责人，保证后续看板推进和统计分析都准确。',
    nextBtnText: '准备保存线索',
    side: 'left',
    allowInteraction: true,
  },
  {
    key: 'lead-create-save',
    route: '/leads/create',
    selector: '[data-tour="lead-create-save"]',
    title: '保存这条线索',
    description:
      '点击保存后，这条线索会正式进入系统。保存成功后再点下一步，系统会带你进入客户跟进环节。',
    nextBtnText: '我已保存线索',
    side: 'left',
    requireContext: ['leadSaved', 'clientId'],
    requireMessage: '请先保存线索，并确保已填写或选择联系人。',
    allowInteraction: true,
  },
  {
    key: 'client-detail-overview',
    route: ({ context }) => (context.clientId ? `/clients/${context.clientId}` : null),
    selector: '[data-tour="client-detail-overview"]',
    title: '第二步：进入客户跟进',
    description:
      '你刚才在线索里录入的联系人，现在已经作为客户主体沉淀到了客户模块。先确认客户名称、联系方式和组织信息是否正确。',
    nextBtnText: '记录活动',
    side: 'right',
  },
  {
    key: 'client-add-activity',
    route: ({ context }) => (context.clientId ? `/clients/${context.clientId}` : null),
    selector: '[data-tour="client-add-activity"]',
    title: '补第一条跟进活动',
    description:
      '点击“添加活动”，建议记录一条首次沟通，如“电话确认需求”或“现场拜访”。这样团队后面能直接看见跟进轨迹。',
    nextBtnText: '去沟通记录',
    side: 'bottom',
  },
  {
    key: 'client-communications-tab',
    route: ({ context }) =>
      context.clientId
        ? { path: `/clients/${context.clientId}`, query: { tab: 'communications' } }
        : null,
    selector: '[data-tour="client-communications-tab"]',
    title: '把需求沉淀到沟通记录',
    description:
      '活动记录的是“发生了什么”，沟通记录沉淀的是“谈成了什么”。先切到这里，再补一条沟通摘要。',
    nextBtnText: '去新增沟通',
    side: 'bottom',
  },
  {
    key: 'client-add-communication',
    route: ({ context }) =>
      context.clientId
        ? { path: `/clients/${context.clientId}`, query: { tab: 'communications' } }
        : null,
    selector: '[data-tour="client-add-communication"]',
    title: '新增第一条沟通记录',
    description:
      '建议填写：沟通方式“电话/微信”，摘要“确认住宿系统升级需求”，详细内容里写清预算、周期、下一步责任人。',
    nextBtnText: '去建报价',
    side: 'left',
  },
  {
    key: 'quotes-create',
    route: '/quotes',
    selector: '[data-tour="quotes-create"]',
    title: '第三步：进入报价阶段',
    description: '需求明确后就该生成报价。点击这里创建一份正式报价，方便后续发送、确认和追踪。',
    nextBtnText: '去填报价',
    side: 'bottom',
  },
  {
    key: 'quote-create-basic',
    route: ({ context }) => ({
      path: '/quotes/create',
      query: {
        ...(context.clientId ? { personId: String(context.clientId) } : {}),
        ...(context.leadId ? { leadId: String(context.leadId) } : {}),
      },
    }),
    selector: '[data-tour="quote-create-basic"]',
    title: '填写报价基础信息',
    description:
      '主题建议写“华智酒店年度合作报价”。客户选择刚才的客户，线索可关联刚才线索，到期时间建议设置为 7 到 15 天后。',
    nextBtnText: '去产品明细',
    side: 'right',
    allowInteraction: true,
  },
  {
    key: 'quote-create-items',
    route: ({ context }) => ({
      path: '/quotes/create',
      query: {
        ...(context.clientId ? { personId: String(context.clientId) } : {}),
        ...(context.leadId ? { leadId: String(context.leadId) } : {}),
      },
    }),
    selector: '[data-tour="quote-create-items"]',
    title: '补齐报价产品项',
    description:
      '至少添加 1 条产品明细，填写数量、单价和折扣。这里决定最终报价金额，也是后续成交和项目预算的基础。',
    nextBtnText: '准备保存报价',
    side: 'top',
    allowInteraction: true,
  },
  {
    key: 'quote-create-save',
    route: ({ context }) => ({
      path: '/quotes/create',
      query: {
        ...(context.clientId ? { personId: String(context.clientId) } : {}),
        ...(context.leadId ? { leadId: String(context.leadId) } : {}),
      },
    }),
    selector: '[data-tour="quote-create-save"]',
    title: '保存这份报价',
    description: '保存成功后，客户、线索和金额关系就串起来了。确认保存后再继续下一步项目管理。',
    nextBtnText: '我已保存报价',
    side: 'left',
    requireContext: ['quoteSaved'],
    requireMessage: '请先保存报价，再继续后续项目流程。',
    allowInteraction: true,
  },
  {
    key: 'projects-create',
    route: '/projects',
    selector: '[data-tour="projects-create"]',
    title: '第四步：把成交工作落到项目',
    description:
      '当方案进入执行阶段，就要建立项目。点击这里创建项目，把交付周期、预算和后续任务都管理起来。',
    nextBtnText: '去填项目',
    side: 'bottom',
  },
  {
    key: 'project-create-basic',
    route: ({ context }) => ({
      path: '/projects/create',
      query: {
        ...(context.clientId ? { clientId: String(context.clientId), type: '大客户合作' } : {}),
      },
    }),
    selector: '[data-tour="project-create-basic"]',
    title: '填写项目核心信息',
    description:
      '项目名称可写“华智酒店年度合作交付”，类型选“大客户合作”，客户选刚才那位客户，确保业务链路完整。',
    nextBtnText: '去补交付信息',
    side: 'right',
    allowInteraction: true,
  },
  {
    key: 'project-create-delivery',
    route: ({ context }) => ({
      path: '/projects/create',
      query: {
        ...(context.clientId ? { clientId: String(context.clientId), type: '大客户合作' } : {}),
      },
    }),
    selector: '[data-tour="project-create-delivery"]',
    title: '补预算、时间和交付说明',
    description:
      '这里至少补 3 类内容：开始/结束时间、预算、项目描述。描述建议写清交付范围、关键节点和验收目标。',
    nextBtnText: '准备保存项目',
    side: 'right',
    allowInteraction: true,
  },
  {
    key: 'project-create-save',
    route: ({ context }) => ({
      path: '/projects/create',
      query: {
        ...(context.clientId ? { clientId: String(context.clientId), type: '大客户合作' } : {}),
      },
    }),
    selector: '[data-tour="project-create-save"]',
    title: '保存项目并开始执行',
    description: '项目保存后，后续就可以在项目详情里继续管理任务、风险、进度和交付资料。',
    nextBtnText: '我已保存项目',
    side: 'left',
    requireContext: ['projectSaved'],
    requireMessage: '请先保存项目，再进入智能表格环节。',
    allowInteraction: true,
  },
  {
    key: 'smart-table-create',
    route: '/smart-tables',
    selector: '[data-tour="smart-table-create"]',
    title: '第五步：补充自定义业务台账',
    description:
      '当标准模块不够用时，用智能表格补充台账。建议先新建一张“客户回访计划表”或“项目交付检查表”。',
    nextBtnText: '打开创建',
    side: 'right',
    allowInteraction: true,
  },
  {
    key: 'smart-table-name-input',
    route: '/smart-tables',
    selector: '[data-tour="smart-table-name-input"]',
    title: '先把第一张表命名清楚',
    description:
      '建议直接用业务动作来命名，比如“客户回访计划表”“项目交付检查表”。这样团队一眼就知道这张表是干什么的。',
    nextBtnText: '看工作区',
    side: 'bottom',
    allowInteraction: true,
  },
  {
    key: 'smart-table-workspace',
    route: '/smart-tables',
    selector: '[data-tour="smart-table-workspace"]',
    title: '这里是自定义业务工作区',
    description:
      '你可以把零散工作沉淀成表。建议至少创建“客户名称、跟进日期、状态、备注”4 个字段。到这里，你已经走完了从线索到客户、跟进、报价、项目、再到自定义台账的完整流程。',
    nextBtnText: '完成全流程',
    side: 'bottom',
  },
]

const DAILY_WORK_STEPS = [
  {
    key: 'dashboard-overview',
    route: '/dashboard',
    selector: '[data-tour="dashboard-overview"]',
    title: '先看日常总览',
    description: '每天登录先看总览，这里适合快速判断今天的重点业务和待处理事项。',
    nextBtnText: '看全局搜索',
    side: 'bottom',
  },
  {
    key: 'header-search',
    route: '/dashboard',
    selector: '#global-search',
    title: '全局搜索入口',
    description: '找客户、项目、线索、文档时，先用这里，不需要一层层翻菜单。',
    nextBtnText: '看快捷创建',
    side: 'bottom',
  },
  {
    key: 'header-quick-create',
    route: '/dashboard',
    selector: '[data-tour="header-quick-create"]',
    title: '快捷创建入口',
    description: '临时要新建客户、项目、文档或活动时，用右上角这个入口最快。',
    nextBtnText: '看客户入口',
    side: 'bottom',
  },
  {
    key: 'nav-clients',
    route: '/dashboard',
    selector: '[data-tour="nav-clients"]',
    title: '客户入口',
    description: '客户模块是业务中心。回访、续约、经营分析，基本都要从这里回看客户状态。',
    nextBtnText: '看产品入口',
    side: 'right',
  },
  {
    key: 'nav-products',
    route: '/dashboard',
    selector: '[data-tour="nav-products"]',
    title: '产品入口',
    description: '产品模块维护标准产品清单，报价时会直接引用这里的数据。',
    nextBtnText: '看知识库入口',
    side: 'right',
  },
  {
    key: 'nav-knowledge',
    route: '/dashboard',
    selector: '[data-tour="nav-knowledge"]',
    title: '知识库入口',
    description: '流程说明、交付文档、客户资料都建议放到知识库，减少信息散落。',
    nextBtnText: '看设置入口',
    side: 'right',
  },
  {
    key: 'nav-settings',
    route: '/dashboard',
    selector: '[data-tour="nav-settings"]',
    title: '设置入口',
    description: '账号设置、管理员配置、系统参数，都从这里统一进入。',
    nextBtnText: '去客户列表',
    side: 'right',
  },
  {
    key: 'clients-create',
    route: '/clients',
    selector: '[data-tour="clients-create"]',
    title: '客户列表常用动作',
    description: '需要手工录入客户时，直接在这里创建。适合不是从线索自动沉淀进来的客户。',
    nextBtnText: '去产品列表',
    side: 'bottom',
  },
  {
    key: 'products-create',
    route: '/products',
    selector: '[data-tour="products-create"]',
    title: '产品列表常用动作',
    description: '报价前先确保产品库里有标准产品、SKU 和价格，这里是维护入口。',
    nextBtnText: '去知识库',
    side: 'bottom',
  },
  {
    key: 'knowledge-create-space',
    route: '/knowledge',
    selector: '[data-tour="knowledge-create-space"]',
    title: '知识库沉淀入口',
    description:
      '建议按业务主题创建空间，比如“客户交付文档”“销售话术”或“项目复盘”。这就是日常沉淀知识的入口。',
    nextBtnText: '完成日常操作层',
    side: 'bottom',
  },
]

const EXECUTION_FLOW_STEPS = [
  {
    key: 'nav-projects',
    route: '/dashboard',
    selector: '[data-tour="nav-projects"]',
    title: '项目执行从这里开始',
    description: '交付阶段最常用的是项目模块。这里负责把成交后的执行工作真正落地。',
    nextBtnText: '去项目列表',
    side: 'right',
  },
  {
    key: 'projects-create',
    route: '/projects',
    selector: '[data-tour="projects-create"]',
    title: '项目列表入口',
    description: '进入项目列表后，可以继续新建项目，也可以回到已有项目做执行推进。',
    nextBtnText: '去项目详情',
    side: 'bottom',
  },
  {
    key: 'project-detail-overview',
    route: ({ context }) => (context.projectId ? `/projects/${context.projectId}` : null),
    selector: '[data-tour="project-detail-overview"]',
    title: '看项目基本盘',
    description: '先确认项目类型、时间、预算和描述，这里决定整个执行链路的基础信息是否完整。',
    nextBtnText: '看任务概览',
    side: 'right',
    requireContext: ['projectId'],
    requireMessage: '请先完成主流程引导，或先创建一个项目，再启动项目执行引导。',
  },
  {
    key: 'project-detail-tasks',
    route: ({ context }) => (context.projectId ? `/projects/${context.projectId}` : null),
    selector: '[data-tour="project-detail-tasks"]',
    title: '看项目任务概览',
    description: '这里负责看待办、进行中、审核中和已完成数量，是判断项目推进是否卡住的第一入口。',
    nextBtnText: '看知识沉淀',
    side: 'left',
    requireContext: ['projectId'],
  },
  {
    key: 'project-detail-documents',
    route: ({ context }) => (context.projectId ? `/projects/${context.projectId}` : null),
    selector: '[data-tour="project-detail-documents"]',
    title: '看项目文档沉淀',
    description: '交付资料、方案文档和项目说明建议从这里回链到知识库，保证资料能被团队复用。',
    nextBtnText: '看行动面板',
    side: 'left',
    requireContext: ['projectId'],
  },
  {
    key: 'project-detail-actions',
    route: ({ context }) => (context.projectId ? `/projects/${context.projectId}` : null),
    selector: '[data-tour="project-detail-actions"]',
    title: '看下一步行动面板',
    description: '这里会汇总当前进度、风险和建议动作。项目经理每天可以从这里判断先做什么。',
    nextBtnText: '看任务入口',
    side: 'left',
    requireContext: ['projectId'],
  },
  {
    key: 'nav-tasks',
    route: ({ context }) => ({
      path: '/tasks',
      query: context.projectId ? { projectId: String(context.projectId) } : undefined,
    }),
    selector: '[data-tour="nav-tasks"]',
    title: '任务模块入口',
    description: '执行层的推进颗粒度最终都落在任务。你可以从侧边栏随时进入任务中心。',
    nextBtnText: '看筛选区',
    side: 'right',
  },
  {
    key: 'tasks-filters',
    route: ({ context }) => ({
      path: '/tasks',
      query: context.projectId ? { projectId: String(context.projectId) } : undefined,
    }),
    selector: '[data-tour="tasks-filters"]',
    title: '任务筛选区',
    description: '项目执行时，最常用的是按项目、状态、优先级、负责人筛选，快速锁定风险任务。',
    nextBtnText: '看创建任务',
    side: 'bottom',
  },
  {
    key: 'tasks-create',
    route: ({ context }) => ({
      path: '/tasks',
      query: context.projectId ? { projectId: String(context.projectId) } : undefined,
    }),
    selector: '[data-tour="tasks-create"]',
    title: '创建任务入口',
    description: '新的交付事项、里程碑、缺陷修复，都从这里建任务，确保项目推进有责任人和截止时间。',
    nextBtnText: '看智能表格',
    side: 'bottom',
  },
  {
    key: 'nav-smart-tables',
    route: '/tasks',
    selector: '[data-tour="nav-smart-tables"]',
    title: '执行补充台账入口',
    description: '当项目需要维护检查表、问题台账、验收清单时，通常会配合智能表格一起使用。',
    nextBtnText: '去智能表格工作区',
    side: 'right',
  },
  {
    key: 'smart-table-workspace',
    route: '/smart-tables',
    selector: '[data-tour="smart-table-workspace"]',
    title: '执行层的自定义工作区',
    description: '这里适合补交付检查表、风险清单、验收台账。项目执行层到这里就完整闭环了。',
    nextBtnText: '完成执行层',
    side: 'bottom',
  },
]

const ADMIN_FLOW_STEPS = [
  {
    key: 'nav-admin',
    route: '/dashboard',
    selector: '[data-tour="nav-admin"]',
    title: '管理员入口',
    description: '系统治理相关的操作都集中在这里，普通用户不会经常用到。',
    nextBtnText: '去用户管理',
    side: 'right',
  },
  {
    key: 'admin-users-add',
    route: '/admin/system/users',
    selector: '[data-tour="admin-users-add"]',
    title: '用户管理',
    description: '新增、删除、批量管理用户都从这里操作。系统管理员通常会先维护这一层。',
    nextBtnText: '去角色管理',
    side: 'bottom',
  },
  {
    key: 'admin-roles-add',
    route: '/admin/system/roles',
    selector: '[data-tour="admin-roles-add"]',
    title: '角色管理',
    description: '角色决定菜单和权限边界。需要给不同管理员分工时，这里是核心入口。',
    nextBtnText: '去销售管道',
    side: 'bottom',
  },
  {
    key: 'admin-pipelines-add',
    route: '/admin/system/pipelines',
    selector: '[data-tour="admin-pipelines-add"]',
    title: '销售管道配置',
    description: '销售流程怎么走、阶段怎么分，首先看这里。线索和报价流程都会受它影响。',
    nextBtnText: '去线索来源',
    side: 'bottom',
  },
  {
    key: 'admin-sources-create',
    route: '/admin/system/sources',
    selector: '[data-tour="admin-sources-create"]',
    title: '线索来源配置',
    description: '广告投放、老客转介绍、官网表单等来源口径都在这里统一维护，方便后续统计。',
    nextBtnText: '去标签管理',
    side: 'bottom',
  },
  {
    key: 'admin-tags-add',
    route: '/admin/system/tags',
    selector: '[data-tour="admin-tags-add"]',
    title: '标签管理',
    description:
      '客户、线索、业务对象需要统一标签体系时，从这里建立标准。管理员层的核心入口到这里就走完了。',
    nextBtnText: '完成管理员层',
    side: 'bottom',
  },
]

const TOUR_STEP_MAP = {
  'main-flow': MAIN_FLOW_STEPS,
  'daily-work': DAILY_WORK_STEPS,
  'execution-flow': EXECUTION_FLOW_STEPS,
  'admin-flow': ADMIN_FLOW_STEPS,
}

const runtime = {
  driverInstance: null,
  active: false,
  activeIndex: 0,
  userId: '',
  tourId: '',
  finalizeAction: '',
}

const pause = ms => new Promise(resolve => window.setTimeout(resolve, ms))

const getFlowContext = () => readOnboardingFlowContext()

const getActiveTour = () =>
  ONBOARDING_TOURS.find(tour => tour.id === runtime.tourId) || ONBOARDING_TOURS[0]

const getActiveSteps = () => TOUR_STEP_MAP[runtime.tourId] || MAIN_FLOW_STEPS

const resetRuntime = () => {
  runtime.driverInstance = null
  runtime.active = false
  runtime.activeIndex = 0
  runtime.userId = ''
  runtime.tourId = ''
  runtime.finalizeAction = ''
}

const waitForElement = (selector, timeoutMs = STEP_WAIT_TIMEOUT_MS) =>
  new Promise(resolve => {
    const startedAt = Date.now()

    const check = () => {
      const element = document.querySelector(selector)
      if (element) {
        resolve(element)
        return
      }

      if (Date.now() - startedAt >= timeoutMs) {
        resolve(null)
        return
      }

      window.setTimeout(check, 120)
    }

    check()
  })

const flushUi = async () => {
  await nextTick()
  await pause(80)
  await nextTick()
}

const dismissTour = persist => {
  if (!runtime.driverInstance) {
    resetRuntime()
    return
  }

  runtime.finalizeAction = persist ? 'dismiss' : 'restart'
  runtime.driverInstance.destroy()
}

const completeTour = () => {
  if (!runtime.driverInstance) return

  runtime.finalizeAction = 'complete'
  runtime.driverInstance.destroy()
  window.$toast?.success?.(`${getActiveTour().title}已完成`)
}

const getProgressText = index => `第 ${index + 1} 步 / 共 ${getActiveSteps().length} 步`

const resolveStepRoute = step => {
  if (!step?.route) return null
  if (typeof step.route === 'function') {
    return step.route({ context: getFlowContext(), userId: runtime.userId })
  }
  return step.route
}

const ensureStepRequirement = step => {
  const requiredKeys = Array.isArray(step?.requireContext) ? step.requireContext : []
  if (!requiredKeys.length) return true

  const context = getFlowContext()
  const missing = requiredKeys.filter(key => !context?.[key])
  if (!missing.length) return true

  window.$toast?.warning?.(step.requireMessage || '请先完成当前步骤，再继续下一步')
  return false
}

const buildStepConfig = (step, index) => {
  const isFirstStep = index === 0
  const isLastStep = index === getActiveSteps().length - 1
  const finalStepHint = '完成后如果想重新查看，可在右上角头像菜单里点击「新手引导」。'

  return {
    element: () => document.querySelector(step.selector),
    disableActiveInteraction: !step.allowInteraction,
    popover: {
      title: step.title,
      description: isLastStep ? `${step.description} ${finalStepHint}` : step.description,
      side: step.side || 'bottom',
      align: step.align || 'start',
      showButtons: isFirstStep ? ['next', 'close'] : ['previous', 'next', 'close'],
      nextBtnText: isLastStep ? step.nextBtnText || '完成' : step.nextBtnText || '下一步',
      prevBtnText: '上一步',
      progressText: getProgressText(index),
      onPopoverRender: popover => {
        if (popover?.progress) {
          popover.progress.textContent = getProgressText(index)
        }
      },
      onNextClick: () => {
        if (!ensureStepRequirement(step)) return

        if (isLastStep) {
          completeTour()
          return
        }

        goToStep(index + 1)
      },
      onPrevClick: () => {
        if (!isFirstStep) {
          goToStep(index - 1)
        }
      },
      onCloseClick: () => {
        dismissTour(true)
      },
    },
  }
}

const ensureDriver = () => {
  if (runtime.driverInstance) return runtime.driverInstance

  runtime.driverInstance = driver({
    animate: true,
    smoothScroll: true,
    allowClose: true,
    overlayOpacity: 0.62,
    stagePadding: 8,
    stageRadius: 14,
    showProgress: true,
    popoverClass: 'pp-onboarding-popover',
    nextBtnText: '下一步',
    prevBtnText: '上一步',
    doneBtnText: '完成',
    onDestroyed: () => {
      const storedStatus = readOnboardingStatus(runtime.userId, runtime.tourId)

      if (runtime.finalizeAction === 'complete') {
        writeOnboardingStatus(runtime.userId, 'completed', runtime.tourId)
      } else if (runtime.finalizeAction === 'restart') {
        resetRuntime()
        return
      } else if (runtime.finalizeAction === 'dismiss') {
        if (storedStatus?.status !== 'completed') {
          writeOnboardingStatus(runtime.userId, 'dismissed', runtime.tourId)
        }
      } else if (runtime.active && storedStatus?.status !== 'completed') {
        writeOnboardingStatus(runtime.userId, 'dismissed', runtime.tourId)
      }

      resetRuntime()
    },
  })

  runtime.driverInstance.setSteps(getActiveSteps().map(buildStepConfig))
  return runtime.driverInstance
}

const ensureStepContext = async step => {
  const targetRoute = resolveStepRoute(step)
  if (targetRoute) {
    const resolvedRoute = router.resolve(targetRoute)
    if (router.currentRoute.value.fullPath !== resolvedRoute.fullPath) {
      await router.push(targetRoute)
    }
  }

  await flushUi()
  return waitForElement(step.selector, step.timeoutMs)
}

const goToStep = async index => {
  const step = getActiveSteps()[index]
  if (!step) {
    completeTour()
    return
  }

  runtime.activeIndex = index

  try {
    const element = await ensureStepContext(step)
    if (!element) {
      console.warn(`[onboarding] 未找到引导目标: ${step.selector}`)
      dismissTour(false)
      return
    }

    const instance = ensureDriver()
    if (instance.isActive()) {
      instance.moveTo(index)
      instance.refresh()
      return
    }

    instance.drive(index)
  } catch (error) {
    console.error('[onboarding] 引导步骤切换失败:', error)
    dismissTour(false)
  }
}

export const getOnboardingTourBlocker = tourId => {
  const context = getFlowContext()

  if (tourId === 'execution-flow' && !context.projectId) {
    return '请先完成主流程引导，或先创建一个项目，再启动项目执行引导。'
  }

  return ''
}

export const startOnboardingTour = async ({ userId, tourId = 'main-flow', force = false } = {}) => {
  if (!userId || !tourId || !TOUR_STEP_MAP[tourId]) return false

  const blocker = getOnboardingTourBlocker(tourId)
  if (blocker) {
    window.$toast?.warning?.(blocker)
    return false
  }

  if (!force && readOnboardingStatus(userId, tourId)) {
    clearOnboardingAutoStartFlag()
    return false
  }

  if (runtime.active && runtime.driverInstance) {
    dismissTour(false)
    await pause(120)
  }

  runtime.active = true
  runtime.userId = String(userId)
  runtime.tourId = tourId
  runtime.activeIndex = 0
  runtime.finalizeAction = ''

  clearOnboardingAutoStartFlag()
  if (tourId === 'main-flow') {
    clearOnboardingFlowContext()
  }

  ensureDriver()
  await goToStep(0)
  return true
}

export const startMainOnboarding = async options =>
  startOnboardingTour({ ...options, tourId: 'main-flow' })

export const isMainOnboardingActive = () => runtime.active

export const useAppOnboarding = () => ({
  startMainOnboarding,
  startOnboardingTour,
  isCompleted: isOnboardingCompleted,
  isActive: isMainOnboardingActive,
})
