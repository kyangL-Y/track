<template>
  <div class="lg:hidden">
    <nav class="fixed inset-x-0 bottom-3 z-40 px-3" aria-label="移动端主导航">
      <div
        class="mx-auto max-w-xl rounded-3xl border border-slate-200/80 bg-white/95 p-1.5 shadow-[0_20px_45px_-24px_rgba(15,23,42,0.7)] backdrop-blur dark:border-slate-700 dark:bg-slate-900/95"
      >
        <div class="grid grid-cols-5 gap-1">
          <router-link
            v-for="item in filteredPrimaryTabs"
            :key="item.key"
            :to="item.path"
            :aria-label="item.ariaLabel"
            class="flex min-h-[52px] flex-col items-center justify-center rounded-2xl px-1 py-1.5 text-[11px] font-medium transition"
            :class="
              itemIsActive(item)
                ? 'bg-indigo-500 text-white shadow-md shadow-indigo-500/30'
                : 'text-slate-500 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'
            "
          >
            <span :class="[item.icon, 'text-xl leading-none']"></span>
            <span class="mt-0.5 leading-none">{{ item.name }}</span>
          </router-link>

          <button
            type="button"
            class="flex min-h-[52px] flex-col items-center justify-center rounded-2xl px-1 py-1.5 text-[11px] font-medium text-slate-500 transition hover:bg-slate-100 hover:text-indigo-600 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-indigo-300"
            :aria-label="isDrawerOpen ? '收起更多菜单' : '打开更多菜单'"
            aria-controls="mobile-nav-drawer"
            :aria-expanded="isDrawerOpen ? 'true' : 'false'"
            @click="toggleDrawer"
          >
            <span class="icon-more text-xl leading-none"></span>
            <span class="mt-0.5 leading-none">更多</span>
          </button>
        </div>
      </div>
    </nav>

    <transition
      enter-active-class="transition duration-300 ease-out"
      enter-from-class="translate-y-full opacity-0"
      enter-to-class="translate-y-0 opacity-100"
      leave-active-class="transition duration-200 ease-in"
      leave-from-class="translate-y-0 opacity-100"
      leave-to-class="translate-y-full opacity-0"
    >
      <div v-if="isDrawerOpen" class="fixed inset-0 z-50">
        <button
          type="button"
          class="absolute inset-0 bg-slate-950/50 backdrop-blur-sm"
          aria-label="关闭更多菜单"
          @click="closeDrawer"
        ></button>

        <section
          id="mobile-nav-drawer"
          role="dialog"
          aria-modal="true"
          aria-label="移动端更多功能"
          class="absolute inset-x-2 bottom-2 flex max-h-[84vh] flex-col overflow-hidden rounded-3xl border border-slate-200 bg-white shadow-2xl dark:border-slate-700 dark:bg-slate-900"
        >
          <div class="flex justify-center pt-2.5">
            <div class="h-1.5 w-12 rounded-full bg-slate-300 dark:bg-slate-600"></div>
          </div>

          <div class="flex items-center gap-3 px-4 pb-3 pt-2.5">
            <div
              class="flex h-11 w-11 items-center justify-center rounded-2xl bg-gradient-to-br from-indigo-500 to-emerald-600 text-sm font-semibold text-white"
            >
              {{ userInitials }}
            </div>
            <div class="min-w-0 flex-1">
              <p class="truncate text-sm font-semibold text-slate-900 dark:text-white">
                {{ userName }}
              </p>
              <p class="truncate text-xs text-slate-500 dark:text-slate-400">{{ userMeta }}</p>
            </div>
            <button
              type="button"
              class="inline-flex h-9 w-9 items-center justify-center rounded-xl text-slate-500 transition hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-100"
              aria-label="关闭更多菜单"
              @click="closeDrawer"
            >
              <span class="icon-close"></span>
            </button>
          </div>

          <div class="flex-1 overflow-y-auto px-3 pb-4">
            <section>
              <h3 class="px-1 text-xs font-semibold uppercase tracking-[0.16em] text-slate-400">
                快捷入口
              </h3>
              <div class="mt-2 grid grid-cols-2 gap-2">
                <router-link
                  v-for="item in filteredQuickLinks"
                  :key="item.key"
                  :to="item.path"
                  :aria-label="item.ariaLabel"
                  class="flex min-h-[56px] items-center gap-2.5 rounded-2xl border px-3 py-2 text-sm transition"
                  :class="
                    itemIsActive(item)
                      ? 'border-indigo-500 bg-indigo-500 text-white shadow-md shadow-indigo-500/30'
                      : 'border-slate-200 bg-slate-50/70 text-slate-700 hover:border-indigo-300 hover:bg-indigo-50/50 dark:border-slate-700 dark:bg-slate-800/70 dark:text-slate-100 dark:hover:border-indigo-500/40 dark:hover:bg-indigo-500/12'
                  "
                  @click="closeDrawer"
                >
                  <span :class="[item.icon, 'text-lg']"></span>
                  <span class="truncate font-medium">{{ item.name }}</span>
                </router-link>
              </div>
            </section>

            <section v-if="filteredAdminLinks.length" class="mt-5">
              <h3
                class="px-1 text-xs font-semibold uppercase tracking-[0.16em] text-amber-600 dark:text-amber-300"
              >
                管理中心
              </h3>
              <div
                class="mt-2 grid gap-1.5 rounded-2xl border border-amber-200/75 bg-amber-50/70 p-2 dark:border-amber-500/30 dark:bg-amber-500/10"
              >
                <router-link
                  v-for="item in filteredAdminLinks"
                  :key="item.key"
                  :to="item.path"
                  :aria-label="item.ariaLabel"
                  class="flex min-h-[44px] items-center gap-2.5 rounded-xl px-3 py-2 text-sm transition"
                  :class="
                    itemIsActive(item)
                      ? 'bg-amber-500 text-white shadow-sm shadow-amber-500/30'
                      : 'text-slate-700 hover:bg-amber-100 dark:text-slate-100 dark:hover:bg-amber-500/18'
                  "
                  @click="closeDrawer"
                >
                  <span :class="[item.icon, 'text-base']"></span>
                  <span class="truncate">{{ item.name }}</span>
                </router-link>
              </div>
            </section>

            <section
              class="mt-5 rounded-2xl border border-slate-200 bg-slate-50/70 p-2 dark:border-slate-700 dark:bg-slate-800/70"
            >
              <router-link
                to="/settings/account"
                aria-label="进入账号安全"
                class="flex min-h-[44px] items-center gap-2.5 rounded-xl px-3 py-2 text-sm text-slate-700 transition hover:bg-slate-100 dark:text-slate-100 dark:hover:bg-slate-700"
                :class="
                  isActive('/settings/account')
                    ? 'bg-indigo-500 text-white hover:bg-indigo-500'
                    : ''
                "
                @click="closeDrawer"
              >
                <span class="icon-setting text-base"></span>
                <span>账号安全</span>
              </router-link>

              <button
                type="button"
                aria-label="退出登录"
                class="mt-1 flex min-h-[44px] w-full items-center gap-2.5 rounded-xl px-3 py-2 text-left text-sm text-rose-600 transition hover:bg-rose-50 dark:text-rose-300 dark:hover:bg-rose-900/25"
                @click="handleLogout"
              >
                <span class="icon-logout text-base"></span>
                <span>退出登录</span>
              </button>
            </section>
          </div>
        </section>
      </div>
    </transition>
  </div>
</template>

<script setup>
  import { ref, computed } from 'vue'
  import { useRoute } from 'vue-router'
  import { useUserStore } from '@/stores/user'
  import { filterAccessibleMenuItems } from '@/router/access'

  const route = useRoute()
  const userStore = useUserStore()
  const isDrawerOpen = ref(false)

  const primaryTabs = [
    {
      key: 'dashboard',
      name: '总览',
      icon: 'icon-dashboard',
      path: '/dashboard',
      ariaLabel: '进入总览',
    },
    { key: 'clients', name: '客户', icon: 'icon-contact', path: '/clients', ariaLabel: '进入客户' },
    {
      key: 'projects',
      name: '项目',
      icon: 'icon-folder',
      path: '/projects',
      ariaLabel: '进入项目',
    },
    { key: 'tasks', name: '任务', icon: 'icon-activity', path: '/tasks', ariaLabel: '进入任务' },
  ]

  const quickLinks = [
    {
      key: 'quick-dashboard',
      name: '总览',
      icon: 'icon-dashboard',
      path: '/dashboard',
      ariaLabel: '进入总览',
    },
    { key: 'quick-leads', name: '线索', icon: 'icon-leads', path: '/leads', ariaLabel: '进入线索' },
    {
      key: 'quick-clients',
      name: '客户',
      icon: 'icon-contact',
      path: '/clients',
      ariaLabel: '进入客户',
    },
    {
      key: 'quick-projects',
      name: '项目',
      icon: 'icon-folder',
      path: '/projects',
      ariaLabel: '进入项目',
    },
    {
      key: 'quick-tasks',
      name: '任务',
      icon: 'icon-activity',
      path: '/tasks',
      ariaLabel: '进入任务',
    },
    {
      key: 'quick-workflows',
      name: '工作流',
      icon: 'icon-workflow',
      path: '/workflows',
      ariaLabel: '进入工作流',
    },
    {
      key: 'quick-knowledge',
      name: '知识库',
      icon: 'icon-note',
      path: '/knowledge',
      ariaLabel: '进入知识库',
    },
    {
      key: 'quick-activities',
      name: '活动',
      icon: 'icon-activity',
      path: '/activities',
      ariaLabel: '进入活动',
    },
    {
      key: 'quick-settings',
      name: '设置',
      icon: 'icon-setting',
      path: '/settings/profile',
      activePath: '/settings',
      ariaLabel: '进入设置',
    },
    {
      key: 'quick-basehub',
      name: '智能表格 2.0',
      icon: 'icon-table',
      path: '/basehub',
      ariaLabel: '进入智能表格 2.0',
    },
    {
      key: 'quick-smart-tables',
      name: '智能表格',
      icon: 'icon-table',
      path: '/smart-tables',
      ariaLabel: '进入智能表格',
    },
  ]

  const adminLinks = [
    {
      key: 'admin-notifications',
      name: '发送通知',
      icon: 'icon-notification',
      path: '/admin/notifications',
      ariaLabel: '进入发送通知',
    },
    {
      key: 'admin-announcements',
      name: '公告管理',
      icon: 'icon-notification',
      path: '/admin/announcements',
      ariaLabel: '进入公告管理',
    },
    {
      key: 'admin-banners',
      name: '横幅管理',
      icon: 'icon-menu',
      path: '/admin/banners',
      ariaLabel: '进入横幅管理',
    },
    {
      key: 'admin-users',
      name: '用户管理',
      icon: 'icon-user',
      path: '/admin/system/users',
      ariaLabel: '进入用户管理',
    },
    {
      key: 'admin-roles',
      name: '角色管理',
      icon: 'icon-settings-group',
      path: '/admin/system/roles',
      ariaLabel: '进入角色管理',
    },

    {
      key: 'admin-groups',
      name: '用户组',
      icon: 'icon-settings-group',
      path: '/admin/system/groups',
      ariaLabel: '进入用户组管理',
    },
    {
      key: 'admin-pipelines',
      name: '销售管道',
      icon: 'icon-settings-pipeline',
      path: '/admin/system/pipelines',
      ariaLabel: '进入销售管道管理',
    },
    {
      key: 'admin-sources',
      name: '线索来源',
      icon: 'icon-settings-sources',
      path: '/admin/system/sources',
      ariaLabel: '进入线索来源管理',
    },
    {
      key: 'admin-types',
      name: '线索类型',
      icon: 'icon-settings-type',
      path: '/admin/system/types',
      ariaLabel: '进入线索类型管理',
    },
    {
      key: 'admin-tags',
      name: '标签管理',
      icon: 'icon-tag',
      path: '/admin/system/tags',
      ariaLabel: '进入标签管理',
    },
    {
      key: 'admin-attributes',
      name: '自定义属性',
      icon: 'icon-settings-attributes',
      path: '/admin/system/attributes',
      ariaLabel: '进入自定义属性管理',
    },
    {
      key: 'admin-webhooks',
      name: 'Webhook 管理',
      icon: 'icon-settings-webhooks',
      path: '/admin/system/webhooks',
      ariaLabel: '进入 Webhook 管理',
    },
    {
      key: 'admin-warehouses',
      name: '仓库管理',
      icon: 'icon-settings-warehouse',
      path: '/admin/system/warehouses',
      ariaLabel: '进入仓库管理',
    },
    {
      key: 'admin-webforms',
      name: 'Web 表单管理',
      icon: 'icon-settings-webforms',
      path: '/admin/system/web-forms',
      ariaLabel: '进入 Web 表单管理',
    },
    {
      key: 'admin-imports',
      name: '数据导入',
      icon: 'icon-download',
      path: '/admin/system/data-transfer/imports',
      ariaLabel: '进入数据导入管理',
    },
    {
      key: 'admin-configuration',
      name: '系统配置',
      icon: 'icon-configuration',
      path: '/admin/system/configuration',
      ariaLabel: '进入系统配置',
    },
    {
      key: 'admin-marketing-events',
      name: '营销事件',
      icon: 'icon-calendar',
      path: '/admin/system/marketing/events',
      ariaLabel: '进入营销事件管理',
    },
    {
      key: 'admin-marketing-campaigns',
      name: '营销活动',
      icon: 'icon-activity',
      path: '/admin/system/marketing/campaigns',
      ariaLabel: '进入营销活动管理',
    },
  ]

  const filteredPrimaryTabs = computed(() => filterAccessibleMenuItems(userStore, primaryTabs))
  const filteredQuickLinks = computed(() => filterAccessibleMenuItems(userStore, quickLinks))
  const filteredAdminLinks = computed(() => filterAccessibleMenuItems(userStore, adminLinks))

  // Current user info
  const userName = computed(() => {
    const nickname = userStore.userInfo?.nickname
    const username = userStore.userInfo?.username
    return nickname || username || '访客用户'
  })

  const userMeta = computed(() => {
    const username = userStore.userInfo?.username
    if (username) {
      return `账号：${username}`
    }
    return userStore.isLoggedIn ? '已登录用户' : '未登录'
  })

  const userInitials = computed(() => {
    const normalized = String(userName.value || '')
      .replace(/\s+/g, '')
      .trim()
    if (!normalized) {
      return '访客'
    }
    return normalized.slice(0, 2).toUpperCase()
  })

  const isActive = path => {
    if (!path || path === '#') return false
    if (path === '/') {
      return route.path === '/'
    }
    return route.path === path || route.path.startsWith(path + '/')
  }

  const itemIsActive = item => {
    return isActive(item.activePath || item.path)
  }

  const toggleDrawer = () => {
    isDrawerOpen.value = !isDrawerOpen.value
  }

  const closeDrawer = () => {
    isDrawerOpen.value = false
  }

  const handleLogout = async () => {
    closeDrawer()
    await userStore.logout()
  }
</script>
