<template>
  <aside
    ref="sidebar"
    class="fixed top-12 z-[140] hidden h-[calc(100vh-48px)] w-[220px] transition-all duration-200 group-[.sidebar-collapsed]/container:w-[72px] lg:block"
  >
    <div
      class="flex h-full flex-col overflow-hidden border-r border-slate-200/80 bg-white/95 px-2 py-1.5 backdrop-blur-sm dark:border-slate-800 dark:bg-slate-900/95"
    >
      <div
        class="mb-1 hidden items-center px-1.5 group-[.sidebar-collapsed]/container:flex group-[.sidebar-collapsed]/container:justify-center"
      >
        <span class="h-1.5 w-1.5 rounded-full bg-indigo-500"></span>
      </div>

      <div
        class="journal-scroll flex-1 overflow-y-auto overflow-x-hidden pb-1 group-[.sidebar-collapsed]/container:overflow-visible"
      >
        <nav class="space-y-2" aria-label="主侧边导航">
          <section v-for="section in groupedMainMenu" :key="section.key" class="space-y-0.5">
            <div class="px-1.5 pt-1">
              <p
                class="text-[10px] font-semibold uppercase tracking-wider text-slate-400 group-[.sidebar-collapsed]/container:hidden dark:text-slate-500"
              >
                {{ section.title }}
              </p>
            </div>

            <div class="grid gap-0.5">
              <div
                v-for="menuItem in section.items"
                :key="menuItem.key"
                class="group/item relative"
                :class="isMenuActive(menuItem) ? 'z-10' : 'z-0'"
              >
                <button
                  v-if="menuItem.children"
                  type="button"
                  class="peer flex h-[34px] w-full items-center gap-2 rounded-lg px-2 text-left transition-all duration-150 focus-visible:outline-none"
                  :class="[menuButtonClass(menuItem), menuFocusClass()]"
                  :data-tour="getMenuTourKey(menuItem)"
                  :aria-expanded="expandedMenu === menuItem.key ? 'true' : 'false'"
                  :aria-controls="`submenu-${menuItem.key}`"
                  :aria-current="isMenuActive(menuItem) ? 'page' : null"
                  @click="toggleSubmenu(menuItem.key)"
                >
                  <span
                    class="h-4 w-[3px] shrink-0 rounded-full transition-all"
                    :class="menuRailClass(menuItem)"
                  ></span>
                  <span class="text-lg" :class="[menuItem.icon, menuIconClass(menuItem)]"></span>
                  <span
                    class="flex flex-1 items-center justify-between text-[13px] font-medium group-[.sidebar-collapsed]/container:hidden"
                    :class="menuLabelClass(menuItem)"
                  >
                    <span>{{ menuItem.name }}</span>
                    <i
                      class="icon-right-arrow rtl:icon-left-arrow text-xs transition-transform"
                      :class="[
                        expandedMenu === menuItem.key ? 'rotate-90' : '',
                        isMenuActive(menuItem)
                          ? 'text-emerald-600 dark:text-emerald-300'
                          : 'text-slate-400',
                      ]"
                    ></i>
                  </span>
                </button>

                <router-link
                  v-else
                  :to="menuItem.path"
                  class="peer flex h-[34px] items-center gap-2 rounded-lg px-2 transition-all duration-150 focus-visible:outline-none"
                  :class="[menuButtonClass(menuItem), menuFocusClass()]"
                  :data-tour="getMenuTourKey(menuItem)"
                  :aria-current="isActive(menuItem.path) ? 'page' : null"
                >
                  <span
                    class="h-4 w-[3px] shrink-0 rounded-full transition-all"
                    :class="menuRailClass(menuItem)"
                  ></span>
                  <span class="text-lg" :class="[menuItem.icon, menuIconClass(menuItem)]"></span>
                  <span
                    class="truncate text-[13px] font-medium group-[.sidebar-collapsed]/container:hidden"
                    :class="menuLabelClass(menuItem)"
                  >
                    {{ menuItem.name }}
                  </span>
                </router-link>

                <span
                  class="pointer-events-none absolute left-[calc(100%+6px)] top-1/2 hidden -translate-y-1/2 whitespace-nowrap rounded-md bg-slate-900 px-2 py-0.5 text-[11px] font-medium text-white opacity-0 shadow transition group-[.sidebar-collapsed]/container:block group-[.sidebar-collapsed]/container:group-hover/item:opacity-100 dark:bg-slate-100 dark:text-slate-900"
                >
                  {{ menuItem.name }}
                </span>

                <div
                  v-if="menuItem.children && expandedMenu === menuItem.key"
                  :id="`submenu-${menuItem.key}`"
                  class="mt-0.5 ml-4 border-l border-emerald-300/60 pl-2 dark:border-emerald-500/30 group-[.sidebar-collapsed]/container:hidden"
                >
                  <router-link
                    v-for="subItem in menuItem.children"
                    :key="subItem.key"
                    :to="subItem.path"
                    class="flex h-[30px] items-center rounded-md px-2 text-[13px] transition focus-visible:outline-none"
                    :class="[submenuLinkClass(subItem), submenuFocusClass()]"
                    :aria-current="isActive(subItem.path) ? 'page' : null"
                  >
                    {{ subItem.name }}
                  </router-link>
                </div>
              </div>
            </div>
          </section>
        </nav>

        <div
          v-if="adminMenuItem"
          class="mt-2 rounded-lg border border-amber-200/60 bg-amber-50/50 p-1 dark:border-amber-500/20 dark:bg-amber-500/5"
        >
          <div class="px-1.5">
            <p
              class="py-0.5 text-[10px] font-semibold uppercase tracking-wider text-amber-600 dark:text-amber-400 group-[.sidebar-collapsed]/container:hidden"
            >
              系统管理
            </p>
          </div>

          <div class="group/item relative">
            <button
              type="button"
              class="peer flex h-[34px] w-full items-center gap-2 rounded-lg px-2 text-left transition-all duration-150 focus-visible:outline-none"
              :class="[menuButtonClass(adminMenuItem, true), menuFocusClass(true)]"
              :data-tour="getMenuTourKey(adminMenuItem)"
              :aria-expanded="expandedMenu === adminMenuItem.key ? 'true' : 'false'"
              :aria-controls="`submenu-${adminMenuItem.key}`"
              :aria-current="isMenuActive(adminMenuItem) ? 'page' : null"
              @click="toggleSubmenu(adminMenuItem.key)"
            >
              <span
                class="h-4 w-[3px] shrink-0 rounded-full transition-all"
                :class="menuRailClass(adminMenuItem, true)"
              ></span>
              <span
                class="text-lg"
                :class="[adminMenuItem.icon, menuIconClass(adminMenuItem, true)]"
              ></span>
              <span
                class="flex flex-1 items-center justify-between text-[13px] font-medium group-[.sidebar-collapsed]/container:hidden"
                :class="menuLabelClass(adminMenuItem, true)"
              >
                <span>{{ adminMenuItem.name }}</span>
                <i
                  class="icon-right-arrow rtl:icon-left-arrow text-xs transition-transform"
                  :class="[
                    expandedMenu === adminMenuItem.key ? 'rotate-90' : '',
                    isMenuActive(adminMenuItem)
                      ? 'text-amber-600 dark:text-amber-300'
                      : 'text-amber-500 dark:text-amber-300',
                  ]"
                ></i>
              </span>
            </button>

            <span
              class="pointer-events-none absolute left-[calc(100%+6px)] top-1/2 hidden -translate-y-1/2 whitespace-nowrap rounded-md bg-slate-900 px-2 py-0.5 text-[11px] font-medium text-white opacity-0 shadow transition group-[.sidebar-collapsed]/container:block group-[.sidebar-collapsed]/container:group-hover/item:opacity-100 dark:bg-slate-100 dark:text-slate-900"
            >
              {{ adminMenuItem.name }}
            </span>

            <div
              v-if="expandedMenu === adminMenuItem.key"
              :id="`submenu-${adminMenuItem.key}`"
              class="mt-0.5 ml-4 border-l border-amber-300/60 pl-2 dark:border-amber-500/30 group-[.sidebar-collapsed]/container:hidden"
            >
              <router-link
                v-for="subItem in adminMenuItem.children"
                :key="subItem.key"
                :to="subItem.path"
                class="flex h-[30px] items-center rounded-md px-2 text-[13px] transition focus-visible:outline-none"
                :class="[submenuLinkClass(subItem, true), submenuFocusClass(true)]"
                :aria-current="isActive(subItem.path) ? 'page' : null"
              >
                {{ subItem.name }}
              </router-link>
            </div>
          </div>
        </div>
      </div>
    </div>
  </aside>
</template>

<script setup>
  import { computed, onMounted, ref, watch } from 'vue'
  import { useRoute } from 'vue-router'
  import { useUserStore } from '@/stores/user'
  import { filterAccessibleMenuItems } from '@/router/access'

  const route = useRoute()
  const userStore = useUserStore()
  const sidebar = ref(null)
  const expandedMenu = ref('')

  const allMenuItems = [
    {
      key: 'dashboard',
      name: '总览',
      icon: 'icon-dashboard',
      path: '/dashboard',
    },
    {
      key: 'leads',
      name: '线索',
      icon: 'icon-leads',
      path: '/leads',
    },
    {
      key: 'clients',
      name: '客户',
      icon: 'icon-contact',
      path: '/clients',
    },
    {
      key: 'products',
      name: '产品',
      icon: 'icon-product',
      path: '/products',
    },
    {
      key: 'quotes',
      name: '报价',
      icon: 'icon-quote',
      path: '/quotes',
    },
    {
      key: 'activities',
      name: '活动',
      icon: 'icon-activity',
      path: '/activities',
    },
    {
      key: 'projects',
      name: '项目',
      icon: 'icon-folder',
      path: '/projects',
    },
    {
      key: 'tasks',
      name: '任务',
      icon: 'icon-activity',
      path: '/tasks',
    },
    {
      key: 'knowledge',
      name: '知识库',
      icon: 'icon-note',
      path: '/knowledge',
    },
    {
      key: 'basehub',
      name: '智能表格 2.0',
      icon: 'icon-table',
      path: '/basehub',
    },
    {
      key: 'smart-tables',
      name: '智能表格',
      icon: 'icon-table',
      path: '/smart-tables',
    },
    {
      key: 'workflows',
      name: '工作流',
      icon: 'icon-workflow',
      path: '/workflows',
    },
    {
      key: 'settings',
      name: '设置',
      icon: 'icon-setting',
      path: '/settings',
    },
    {
      key: 'admin-management',
      name: '管理',
      icon: 'icon-notification',
      path: '/admin',
      adminOnly: true,
      children: [
        { key: 'admin-notifications', name: '发送通知', path: '/admin/notifications' },
        { key: 'admin-announcements', name: '公告管理', path: '/admin/announcements' },
        { key: 'admin-banners', name: '横幅管理', path: '/admin/banners' },
        { key: 'admin-users', name: '用户管理', path: '/admin/system/users' },
        { key: 'admin-roles', name: '角色管理', path: '/admin/system/roles' },
        { key: 'admin-groups', name: '用户组', path: '/admin/system/groups' },
        { key: 'admin-pipelines', name: '销售管道', path: '/admin/system/pipelines' },
        { key: 'admin-sources', name: '线索来源', path: '/admin/system/sources' },
        { key: 'admin-types', name: '线索类型', path: '/admin/system/types' },
        { key: 'admin-tags', name: '标签管理', path: '/admin/system/tags' },
        { key: 'admin-attributes', name: '自定义属性', path: '/admin/system/attributes' },
        { key: 'admin-webhooks', name: 'Webhooks', path: '/admin/system/webhooks' },
        { key: 'admin-warehouses', name: '仓库管理', path: '/admin/system/warehouses' },
        { key: 'admin-web-forms', name: 'Web表单管理', path: '/admin/system/web-forms' },
        { key: 'admin-imports', name: '数据导入', path: '/admin/system/data-transfer/imports' },
        { key: 'admin-configuration', name: '系统配置', path: '/admin/system/configuration' },
        { key: 'admin-marketing-events', name: '营销事件', path: '/admin/system/marketing/events' },
        {
          key: 'admin-marketing-campaigns',
          name: '营销活动',
          path: '/admin/system/marketing/campaigns',
        },
      ],
    },
  ]

  const menuItems = computed(() => {
    return filterAccessibleMenuItems(userStore, allMenuItems)
  })

  const mainMenuItems = computed(() => {
    return menuItems.value.filter(item => item.key !== 'admin-management')
  })

  const sectionBlueprint = [
    {
      key: 'workspace',
      title: '工作区',
      itemKeys: ['dashboard', 'activities', 'tasks', 'projects', 'knowledge'],
    },
    {
      key: 'business',
      title: '业务',
      itemKeys: ['leads', 'clients', 'products', 'quotes', 'basehub', 'smart-tables', 'workflows'],
    },
    {
      key: 'system',
      title: '系统',
      itemKeys: ['settings'],
    },
  ]

  const groupedMainMenu = computed(() => {
    const menuMap = new Map(mainMenuItems.value.map(item => [item.key, item]))
    const consumedKeys = new Set()

    const sections = sectionBlueprint
      .map(section => {
        const items = section.itemKeys.map(itemKey => menuMap.get(itemKey)).filter(Boolean)
        items.forEach(item => consumedKeys.add(item.key))
        return { key: section.key, title: section.title, items }
      })
      .filter(section => section.items.length)

    const ungroupedItems = mainMenuItems.value.filter(item => !consumedKeys.has(item.key))
    if (ungroupedItems.length) {
      sections.push({
        key: 'other',
        title: '其他',
        items: ungroupedItems,
      })
    }

    return sections
  })

  const adminMenuItem = computed(() => {
    return menuItems.value.find(item => item.key === 'admin-management')
  })

  function isActive(path) {
    if (!path || path === '#') return false
    return route.path === path || route.path.startsWith(path + '/')
  }

  function isMenuActive(menuItem) {
    if (!menuItem) return false
    if (isActive(menuItem.path)) return true
    if (menuItem.children?.length) {
      return menuItem.children.some(child => isActive(child.path))
    }
    return false
  }

  function toggleSubmenu(menuKey) {
    if (expandedMenu.value === menuKey) {
      expandedMenu.value = ''
      return
    }
    expandedMenu.value = menuKey
  }

  function getMenuTourKey(menuItem) {
    const map = {
      dashboard: 'nav-dashboard',
      leads: 'nav-leads',
      clients: 'nav-clients',
      products: 'nav-products',
      quotes: 'nav-quotes',
      projects: 'nav-projects',
      tasks: 'nav-tasks',
      knowledge: 'nav-knowledge',
      basehub: 'nav-basehub',
      'smart-tables': 'nav-smart-tables',
      settings: 'nav-settings',
      'admin-management': 'nav-admin',
    }
    return map[menuItem?.key] || null
  }

  function menuButtonClass(menuItem, isAdmin = false) {
    if (isMenuActive(menuItem)) {
      return isAdmin
        ? 'bg-amber-100/80 text-amber-900 dark:bg-amber-500/15 dark:text-amber-50'
        : 'bg-indigo-50 text-indigo-900 dark:bg-indigo-500/15 dark:text-indigo-50'
    }
    return isAdmin
      ? 'text-slate-600 hover:bg-amber-50/80 hover:text-slate-900 dark:text-slate-300 dark:hover:bg-amber-500/10'
      : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-800/60'
  }

  function menuFocusClass(isAdmin = false) {
    return isAdmin
      ? 'focus-visible:ring-2 focus-visible:ring-amber-500/90 focus-visible:ring-offset-2 dark:focus-visible:ring-offset-slate-900'
      : 'focus-visible:ring-2 focus-visible:ring-emerald-500/90 focus-visible:ring-offset-2 dark:focus-visible:ring-offset-slate-900'
  }

  function menuRailClass(menuItem, isAdmin = false) {
    if (isMenuActive(menuItem)) {
      return isAdmin ? 'bg-amber-500 dark:bg-amber-400' : 'bg-indigo-500 dark:bg-indigo-400'
    }
    return 'bg-transparent'
  }

  function menuIconClass(menuItem, isAdmin = false) {
    if (isMenuActive(menuItem)) {
      return isAdmin ? 'text-amber-600 dark:text-amber-300' : 'text-indigo-600 dark:text-indigo-300'
    }
    return isAdmin ? 'text-amber-500 dark:text-amber-400' : 'text-slate-400 dark:text-slate-500'
  }

  function menuLabelClass(menuItem, isAdmin = false) {
    if (isMenuActive(menuItem)) {
      return isAdmin ? 'text-amber-900 dark:text-amber-50' : 'text-indigo-900 dark:text-indigo-50'
    }
    return 'text-slate-600 dark:text-slate-300'
  }

  function submenuLinkClass(subItem, isAdmin = false) {
    if (isActive(subItem.path)) {
      return isAdmin
        ? 'bg-amber-100/80 text-amber-900 font-medium dark:bg-amber-500/15 dark:text-amber-50'
        : 'bg-indigo-50 text-indigo-900 font-medium dark:bg-indigo-500/15 dark:text-indigo-50'
    }
    return isAdmin
      ? 'text-slate-500 hover:bg-amber-50/80 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-amber-500/10'
      : 'text-slate-500 hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800/60'
  }

  function submenuFocusClass(isAdmin = false) {
    return isAdmin
      ? 'focus-visible:ring-2 focus-visible:ring-amber-500/80'
      : 'focus-visible:ring-2 focus-visible:ring-emerald-500/80'
  }

  function syncExpandedMenuByRoute() {
    const activeParent = menuItems.value.find(item =>
      item.children?.some(child => isActive(child.path))
    )
    expandedMenu.value = activeParent?.key || ''
  }

  onMounted(() => {
    syncExpandedMenuByRoute()
  })

  watch(
    () => route.path,
    () => {
      syncExpandedMenuByRoute()
    }
  )
</script>
