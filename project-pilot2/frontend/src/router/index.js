import { createRouter, createWebHistory } from 'vue-router'
import {
  PUBLIC_PATH_PREFIXES,
  canAccessRoute,
  decorateRoutesWithAccessMeta,
  routeMatchesPath,
} from './access'

const rawRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', layout: 'anonymous' },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { title: '注册', layout: 'anonymous' },
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('@/views/ForgotPassword.vue'),
    meta: { title: '忘记密码', layout: 'anonymous' },
  },
  {
    path: '/reset-password',
    name: 'ResetPassword',
    component: () => import('@/views/ResetPassword.vue'),
    meta: { title: '重置密码', layout: 'anonymous' },
  },
  {
    path: '/',
    redirect: '/dashboard',
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('@/views/Dashboard.vue'),
    meta: { title: '总览' },
  },
  {
    path: '/announcements/:id',
    name: 'AnnouncementDetail',
    component: () => import('@/views/announcements/Detail.vue'),
    meta: { title: '公告详情' },
  },
  {
    path: '/clients',
    name: 'ClientList',
    component: () => import('@/views/clients/List.vue'),
    meta: { title: '客户列表' },
  },
  {
    path: '/clients/create',
    name: 'ClientCreate',
    component: () => import('@/views/clients/Create.vue'),
    meta: { title: '创建客户' },
  },
  {
    path: '/clients/:id/edit',
    name: 'ClientEdit',
    component: () => import('@/views/clients/Edit.vue'),
    meta: { title: '编辑客户' },
  },
  {
    path: '/clients/:id/insights',
    name: 'ClientInsights',
    component: () => import('@/views/clients/Insights.vue'),
    meta: { title: '经营洞察' },
  },
  {
    path: '/clients/:id',
    name: 'ClientDetail',
    component: () => import('@/views/clients/Detail.vue'),
    meta: { title: '客户详情' },
  },
  {
    path: '/leads',
    name: 'LeadList',
    component: () => import('@/views/leads/List.vue'),
    meta: { title: '线索管理' },
  },
  {
    path: '/leads/create',
    name: 'LeadCreate',
    component: () => import('@/views/leads/Create.vue'),
    meta: { title: '创建线索' },
  },
  {
    path: '/leads/:id/edit',
    name: 'LeadEdit',
    component: () => import('@/views/leads/Edit.vue'),
    meta: { title: '编辑线索' },
  },
  {
    path: '/leads/:id',
    name: 'LeadDetail',
    component: () => import('@/views/leads/Detail.vue'),
    meta: { title: '线索详情' },
  },
  {
    path: '/activities',
    name: 'ActivityList',
    component: () => import('@/views/activities/List.vue'),
    meta: { title: '活动管理' },
  },
  {
    path: '/products',
    name: 'ProductList',
    component: () => import('@/views/products/List.vue'),
    meta: { title: '产品管理' },
  },
  {
    path: '/products/create',
    name: 'ProductCreate',
    component: () => import('@/views/products/Create.vue'),
    meta: { title: '创建产品' },
  },
  {
    path: '/products/:id/edit',
    name: 'ProductEdit',
    component: () => import('@/views/products/Edit.vue'),
    meta: { title: '编辑产品' },
  },
  {
    path: '/products/:id',
    name: 'ProductDetail',
    component: () => import('@/views/products/Detail.vue'),
    meta: { title: '产品详情' },
  },
  {
    path: '/quotes',
    name: 'QuoteList',
    component: () => import('@/views/quotes/List.vue'),
    meta: { title: '报价管理' },
  },
  {
    path: '/quotes/create',
    name: 'QuoteCreate',
    component: () => import('@/views/quotes/Create.vue'),
    meta: { title: '创建报价' },
  },
  {
    path: '/quotes/:id/edit',
    name: 'QuoteEdit',
    component: () => import('@/views/quotes/Edit.vue'),
    meta: { title: '编辑报价' },
  },
  {
    path: '/quotes/:id',
    name: 'QuoteDetail',
    component: () => import('@/views/quotes/Detail.vue'),
    meta: { title: '报价详情' },
  },
  {
    path: '/quotes/:id/pdf',
    name: 'QuotePDF',
    component: () => import('@/views/quotes/PDF.vue'),
    meta: { title: '报价单' },
  },
  {
    path: '/organizations',
    name: 'OrganizationList',
    component: () => import('@/views/organizations/List.vue'),
    meta: { title: '组织管理' },
  },
  {
    path: '/organizations/create',
    name: 'OrganizationCreate',
    component: () => import('@/views/organizations/Create.vue'),
    meta: { title: '创建组织' },
  },
  {
    path: '/organizations/:id/edit',
    name: 'OrganizationEdit',
    component: () => import('@/views/organizations/Edit.vue'),
    meta: { title: '编辑组织' },
  },
  // Legacy settings URLs compatibility redirects
  {
    path: '/users/:id',
    redirect: to => `/admin/system/users/${to.params.id}/edit`,
  },
  {
    path: '/users/:id/edit',
    redirect: to => `/admin/system/users/${to.params.id}/edit`,
  },
  {
    path: '/roles/:id',
    redirect: to => `/admin/system/roles/${to.params.id}/edit`,
  },
  {
    path: '/roles/:id/edit',
    redirect: to => `/admin/system/roles/${to.params.id}/edit`,
  },
  {
    path: '/lead-pipelines/:id',
    redirect: to => `/admin/system/pipelines/${to.params.id}/edit`,
  },
  {
    path: '/lead-pipelines/:id/edit',
    redirect: to => `/admin/system/pipelines/${to.params.id}/edit`,
  },
  {
    path: '/tags/:id',
    redirect: to => `/admin/system/tags/${to.params.id}/edit`,
  },
  {
    path: '/tags/:id/edit',
    redirect: to => `/admin/system/tags/${to.params.id}/edit`,
  },
  {
    path: '/attributes/:id',
    redirect: to => `/admin/system/attributes/${to.params.id}/edit`,
  },
  {
    path: '/attributes/:id/edit',
    redirect: to => `/admin/system/attributes/${to.params.id}/edit`,
  },
  {
    path: '/webhooks/:id',
    redirect: to => `/admin/system/webhooks/${to.params.id}/edit`,
  },
  {
    path: '/webhooks/:id/edit',
    redirect: to => `/admin/system/webhooks/${to.params.id}/edit`,
  },
  {
    path: '/data-transfer/imports/:id',
    redirect: to => `/admin/system/data-transfer/imports/${to.params.id}/edit`,
  },
  {
    path: '/data-transfer/imports/:id/edit',
    redirect: to => `/admin/system/data-transfer/imports/${to.params.id}/edit`,
  },
  {
    path: '/warehouses/:id',
    redirect: to => `/admin/system/warehouses/${to.params.id}`,
  },
  {
    path: '/warehouses/:id/edit',
    redirect: to => `/admin/system/warehouses/${to.params.id}/edit`,
  },
  {
    path: '/web-forms/:id',
    redirect: to => `/admin/system/web-forms/${to.params.id}/edit`,
  },
  {
    path: '/web-forms/:id/edit',
    redirect: to => `/admin/system/web-forms/${to.params.id}/edit`,
  },
  {
    path: '/groups/:id',
    redirect: '/admin/system/groups',
  },
  {
    path: '/groups/:id/edit',
    redirect: '/admin/system/groups',
  },
  {
    path: '/lead-sources/:id',
    redirect: '/admin/system/sources',
  },
  {
    path: '/lead-sources/:id/edit',
    redirect: '/admin/system/sources',
  },
  {
    path: '/lead-types/:id',
    redirect: '/admin/system/types',
  },
  {
    path: '/lead-types/:id/edit',
    redirect: '/admin/system/types',
  },
  {
    path: '/marketing/events/:id',
    redirect: '/admin/system/marketing/events',
  },
  {
    path: '/marketing/events/:id/edit',
    redirect: '/admin/system/marketing/events',
  },
  {
    path: '/marketing/campaigns/:id',
    redirect: '/admin/system/marketing/campaigns',
  },
  {
    path: '/marketing/campaigns/:id/edit',
    redirect: '/admin/system/marketing/campaigns',
  },
  {
    path: '/settings',
    name: 'Settings',
    alias: '/admin/system',
    component: () => import('@/views/settings/Index.vue'),
    meta: { title: '系统设置' },
    redirect: '/settings/profile',
    children: [
      {
        path: 'profile',
        name: 'SettingsProfile',
        component: () => import('@/views/settings/Profile.vue'),
        meta: { title: '个人设置' },
      },
      {
        path: 'users',
        name: 'SettingsUsers',
        component: () => import('@/views/settings/users/List.vue'),
        meta: { title: '用户管理' },
      },
      {
        path: 'users/create',
        name: 'SettingsUsersCreate',
        component: () => import('@/views/settings/users/Create.vue'),
        meta: { title: '创建用户' },
      },
      {
        path: 'users/:id/edit',
        name: 'SettingsUsersEdit',
        component: () => import('@/views/settings/users/Edit.vue'),
        meta: { title: '编辑用户' },
      },
      // Roles
      {
        path: 'roles',
        name: 'SettingsRoles',
        component: () => import('@/views/settings/roles/List.vue'),
        meta: { title: '角色管理' },
      },
      {
        path: 'roles/create',
        name: 'SettingsRolesCreate',
        component: () => import('@/views/settings/roles/Create.vue'),
        meta: { title: '创建角色' },
      },
      {
        path: 'roles/:id/edit',
        name: 'SettingsRolesEdit',
        component: () => import('@/views/settings/roles/Edit.vue'),
        meta: { title: '编辑角色' },
      },
      // Pipelines
      {
        path: 'pipelines',
        name: 'SettingsPipelines',
        component: () => import('@/views/settings/pipelines/List.vue'),
        meta: { title: '销售管道' },
      },
      {
        path: 'pipelines/create',
        name: 'SettingsPipelinesCreate',
        component: () => import('@/views/settings/pipelines/Create.vue'),
        meta: { title: '创建管道' },
      },
      {
        path: 'pipelines/:id/edit',
        name: 'SettingsPipelinesEdit',
        component: () => import('@/views/settings/pipelines/Edit.vue'),
        meta: { title: '编辑管道' },
      },
      // Tags
      {
        path: 'tags',
        name: 'SettingsTags',
        component: () => import('@/views/settings/tags/List.vue'),
        meta: { title: '标签管理' },
      },
      {
        path: 'tags/create',
        name: 'SettingsTagsCreate',
        component: () => import('@/views/settings/tags/Create.vue'),
        meta: { title: '创建标签' },
      },
      {
        path: 'tags/:id/edit',
        name: 'SettingsTagsEdit',
        component: () => import('@/views/settings/tags/Edit.vue'),
        meta: { title: '编辑标签' },
      },
      // Attributes
      {
        path: 'attributes',
        name: 'SettingsAttributes',
        component: () => import('@/views/settings/attributes/List.vue'),
        meta: { title: '属性管理' },
      },
      {
        path: 'attributes/create',
        name: 'SettingsAttributesCreate',
        component: () => import('@/views/settings/attributes/Create.vue'),
        meta: { title: '创建属性' },
      },
      {
        path: 'attributes/:id/edit',
        name: 'SettingsAttributesEdit',
        component: () => import('@/views/settings/attributes/Edit.vue'),
        meta: { title: '编辑属性' },
      },
      // Webhooks
      {
        path: 'webhooks',
        name: 'SettingsWebhooks',
        component: () => import('@/views/settings/webhooks/List.vue'),
        meta: { title: 'Webhook管理' },
      },
      {
        path: 'webhooks/create',
        name: 'SettingsWebhooksCreate',
        component: () => import('@/views/settings/webhooks/Create.vue'),
        meta: { title: '创建Webhook' },
      },
      {
        path: 'webhooks/:id/edit',
        name: 'SettingsWebhooksEdit',
        component: () => import('@/views/settings/webhooks/Edit.vue'),
        meta: { title: '编辑Webhook' },
      },
      // Workflows (redirected to new unified routes)
      {
        path: 'workflows',
        name: 'SettingsWorkflows',
        redirect: '/workflows',
      },
      {
        path: 'workflows/create',
        name: 'SettingsWorkflowsCreate',
        redirect: '/workflows/create',
      },
      {
        path: 'workflows/:id/edit',
        name: 'SettingsWorkflowsEdit',
        redirect: to => `/workflows/${to.params.id}/edit`,
      },
      // Data Transfer - Imports
      {
        path: 'data-transfer/imports',
        name: 'SettingsDataTransferImports',
        component: () => import('@/views/settings/data-transfer/imports/List.vue'),
        meta: { title: '数据导入' },
      },
      {
        path: 'data-transfer/imports/create',
        name: 'SettingsDataTransferImportsCreate',
        component: () => import('@/views/settings/data-transfer/imports/Create.vue'),
        meta: { title: '创建导入任务' },
      },
      {
        path: 'data-transfer/imports/:id/edit',
        name: 'SettingsDataTransferImportsEdit',
        component: () => import('@/views/settings/data-transfer/imports/Edit.vue'),
        meta: { title: '编辑导入任务' },
      },
      {
        path: 'data-transfer/imports/:id/import',
        name: 'SettingsDataTransferImportsProgress',
        component: () => import('@/views/settings/data-transfer/imports/Import.vue'),
        meta: { title: '导入进度' },
      },
      // Configuration
      {
        path: 'configuration',
        name: 'SettingsConfiguration',
        component: () => import('@/views/settings/configuration/List.vue'),
        meta: { title: '系统配置' },
      },
      {
        path: 'configuration/:category/:key',
        name: 'SettingsConfigurationEdit',
        component: () => import('@/views/settings/configuration/Edit.vue'),
        meta: { title: '编辑配置' },
      },
      // User Account
      {
        path: 'account',
        name: 'SettingsAccount',
        component: () => import('@/views/settings/account/Edit.vue'),
        meta: { title: '账号安全' },
      },
      // Sources
      {
        path: 'sources',
        name: 'SettingsSources',
        component: () => import('@/views/settings/sources/List.vue'),
        meta: { title: '线索来源' },
      },
      // Types
      {
        path: 'types',
        name: 'SettingsTypes',
        component: () => import('@/views/settings/types/List.vue'),
        meta: { title: '线索类型' },
      },
      // Groups
      {
        path: 'groups',
        name: 'SettingsGroups',
        component: () => import('@/views/settings/groups/List.vue'),
        meta: { title: '用户分组' },
      },
      // Warehouses
      {
        path: 'warehouses',
        name: 'SettingsWarehouses',
        component: () => import('@/views/settings/warehouses/List.vue'),
        meta: { title: '仓库管理' },
      },
      {
        path: 'warehouses/create',
        name: 'SettingsWarehousesCreate',
        component: () => import('@/views/settings/warehouses/Create.vue'),
        meta: { title: '创建仓库' },
      },
      {
        path: 'warehouses/:id/edit',
        name: 'SettingsWarehousesEdit',
        component: () => import('@/views/settings/warehouses/Edit.vue'),
        meta: { title: '编辑仓库' },
      },
      {
        path: 'warehouses/:id',
        name: 'SettingsWarehousesDetail',
        component: () => import('@/views/settings/warehouses/Detail.vue'),
        meta: { title: '仓库详情' },
      },
      // Web Forms
      {
        path: 'web-forms',
        name: 'SettingsWebForms',
        component: () => import('@/views/settings/web-forms/List.vue'),
        meta: { title: 'Web表单管理' },
      },
      {
        path: 'web-forms/create',
        name: 'SettingsWebFormsCreate',
        component: () => import('@/views/settings/web-forms/Create.vue'),
        meta: { title: '创建Web表单' },
      },
      {
        path: 'web-forms/:id/edit',
        name: 'SettingsWebFormsEdit',
        component: () => import('@/views/settings/web-forms/Edit.vue'),
        meta: { title: '编辑Web表单' },
      },
      // Marketing
      {
        path: 'marketing/events',
        name: 'SettingsMarketingEvents',
        component: () => import('@/views/settings/marketing/events/List.vue'),
        meta: { title: '营销事件' },
      },
      {
        path: 'marketing/campaigns',
        name: 'SettingsMarketingCampaigns',
        component: () => import('@/views/settings/marketing/campaigns/List.vue'),
        meta: { title: '营销活动' },
      },
    ],
  },
  {
    path: '/projects',
    name: 'ProjectList',
    component: () => import('@/views/projects/List.vue'),
    meta: { title: '项目管理' },
  },
  {
    path: '/projects/create',
    name: 'ProjectCreate',
    component: () => import('@/views/projects/Create.vue'),
    meta: { title: '创建项目' },
  },
  {
    path: '/projects/:id/edit',
    name: 'ProjectEdit',
    component: () => import('@/views/projects/Edit.vue'),
    meta: { title: '编辑项目' },
  },
  {
    path: '/projects/:id',
    name: 'ProjectDetail',
    component: () => import('@/views/projects/Detail.vue'),
    meta: { title: '项目详情' },
  },
  {
    path: '/tasks',
    name: 'TaskList',
    component: () => import('@/views/tasks/List.vue'),
    meta: { title: '任务管理' },
  },
  {
    path: '/tasks/create',
    name: 'TaskCreate',
    component: () => import('@/views/tasks/Create.vue'),
    meta: { title: '创建任务' },
  },
  {
    path: '/tasks/:id/edit',
    name: 'TaskEdit',
    component: () => import('@/views/tasks/Edit.vue'),
    meta: { title: '编辑任务' },
  },
  {
    path: '/tasks/:id',
    name: 'TaskDetail',
    component: () => import('@/views/tasks/Detail.vue'),
    meta: { title: '任务详情' },
  },
  {
    path: '/smart-tables',
    name: 'SmartTableIndex',
    component: () => import('@/views/smartTable/SmartTableIndex.vue'),
    meta: { title: '智能表格' },
  },
  {
    path: '/basehub',
    name: 'BaseHubIndex',
    component: () => import('@/views/basehub/BaseHubIndex.vue'),
    meta: { title: '智能表格 2.0' },
  },
  {
    path: '/knowledge',
    name: 'KnowledgeSpaceList',
    component: () => import('@/views/knowledge/SpaceList.vue'),
    meta: { title: '知识库' },
  },
  {
    path: '/knowledge/spaces/:id',
    name: 'KnowledgeSpaceDetail',
    component: () => import('@/views/knowledge/DocumentTree.vue'),
    meta: { title: '文档浏览' },
  },
  {
    path: '/knowledge/spaces/:id/documents',
    name: 'KnowledgeDocumentTree',
    component: () => import('@/views/knowledge/DocumentTree.vue'),
    meta: { title: '文档浏览' },
  },
  {
    path: '/documents/:id',
    name: 'DocumentDetail',
    component: () => import('@/views/DocumentDetail.vue'),
    meta: { title: '文档详情' },
  },
  // Workflows (new unified routes)
  {
    path: '/workflows',
    name: 'Workflows',
    component: () => import('@/views/workflows/Index.vue'),
    meta: { title: '工作流' },
  },
  {
    path: '/workflows/create',
    name: 'WorkflowsCreate',
    component: () => import('@/views/workflows/Create.vue'),
    meta: { title: '创建工作流' },
  },
  {
    path: '/workflows/:id/edit',
    name: 'WorkflowsEdit',
    component: () => import('@/views/workflows/Edit.vue'),
    meta: { title: '编辑工作流' },
  },
  {
    path: '/workflow-builder',
    name: 'WorkflowBuilder',
    redirect: '/workflows',
  },
  {
    path: '/workflow-builder/:id',
    name: 'WorkflowBuilderEdit',
    redirect: to => `/workflows/${to.params.id}/edit`,
  },
  {
    path: '/client-portal',
    name: 'ClientPortal',
    component: () => import('@/views/ClientPortal.vue'),
    meta: { title: '客户门户', layout: 'anonymous' },
  },
  {
    path: '/help',
    redirect: '/settings/account',
  },
  {
    path: '/public/form/:token',
    name: 'PublicForm',
    component: () => import('@/views/publicForm/PublicFormView.vue'),
    meta: { title: '表单', layout: 'anonymous' },
  },
  // Admin management pages (SUPER_ADMIN only)
  {
    path: '/admin/notifications',
    name: 'AdminNotificationSend',
    component: () => import('@/views/admin/NotificationSendView.vue'),
    meta: { title: '发送通知', adminOnly: true },
  },
  {
    path: '/admin/announcements',
    name: 'AdminAnnouncementManage',
    component: () => import('@/views/admin/AnnouncementManageView.vue'),
    meta: { title: '公告管理', adminOnly: true },
  },
  {
    path: '/admin/banners',
    name: 'AdminBannerManage',
    component: () => import('@/views/admin/BannerManageView.vue'),
    meta: { title: '横幅管理', adminOnly: true },
  },
  // 404 页面 - 必须放在最后
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在' },
  },
]

const routes = decorateRoutesWithAccessMeta(rawRoutes)

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

import { useUserStore } from '@/stores/user'

const legacySettingsManagedPrefixes = [
  '/settings/users',
  '/settings/roles',
  '/settings/groups',
  '/settings/pipelines',
  '/settings/tags',
  '/settings/attributes',
  '/settings/webhooks',
  '/settings/workflows',
  '/settings/data-transfer',
  '/settings/configuration',
  '/settings/sources',
  '/settings/types',
  '/settings/warehouses',
  '/settings/web-forms',
  '/settings/marketing',
]

const isLegacySettingsManagedPath = path => {
  return legacySettingsManagedPrefixes.some(prefix => routeMatchesPath(path, prefix))
}

const toAdminSystemPath = path => path.replace(/^\/settings/, '/admin/system')

// 路由守卫
router.beforeEach(async (to, from, next) => {
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - ProjectPilot` : 'ProjectPilot'

  // 统一管理路径: /settings/* 管理模块迁移到 /admin/system/*
  if (isLegacySettingsManagedPath(to.path)) {
    next({
      path: toAdminSystemPath(to.path),
      query: to.query,
      hash: to.hash,
      replace: true,
    })
    return
  }

  // 获取 token
  const token = localStorage.getItem('token')

  // 匿名页面布局（登录、忘记密码等）
  if (
    to.meta.layout === 'anonymous' ||
    PUBLIC_PATH_PREFIXES.some(prefix => routeMatchesPath(to.path, prefix))
  ) {
    // 已登录用户访问登录页，跳转到首页
    if (token && (to.path === '/login' || to.path === '/register')) {
      next('/dashboard')
      return
    }
    next()
    return
  }

  // 需要登录的页面
  if (token) {
    const userStore = useUserStore()

    // 首次访问必须等 token 验证完成，避免无效 token 闪屏
    if (!userStore.tokenVerified) {
      let isValid = false
      try {
        isValid = await userStore.verifyToken()
      } catch (_e) {
        userStore.logout()
      }
      if (!isValid) {
        next({ path: '/login', query: { redirect: to.fullPath } })
        return
      }
    }

    if (!canAccessRoute(userStore, to)) {
      next('/settings/profile')
      return
    }

    next()
  } else {
    // 未登录，跳转到登录页，并记录原目标路径
    next({
      path: '/login',
      query: { redirect: to.fullPath },
    })
  }
})

export default router
