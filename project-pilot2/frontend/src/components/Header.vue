<template>
  <header
    class="sticky top-0 z-[200] border-b border-slate-200 bg-white/95 shadow-sm backdrop-blur transition-all dark:border-slate-800 dark:bg-slate-900/95"
  >
    <div class="flex h-12 items-center gap-2 px-3">
      <div class="flex shrink-0 items-center gap-1.5">
        <button
          type="button"
          aria-label="切换侧边栏"
          title="切换侧边栏"
          class="max-lg:hidden inline-flex h-8 w-8 items-center justify-center rounded-md text-slate-500 transition-colors hover:bg-slate-100 hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
          @click="toggleSidebar"
        >
          <span class="icon-menu text-base"></span>
        </button>
        <router-link to="/dashboard" class="shrink-0">
          <img
            class="h-5 max-sm:hidden"
            :src="isDarkMode ? '/images/dark-logo.svg' : '/images/logo.svg'"
            alt="ProjectPilot"
          />
          <img
            class="h-5 sm:hidden"
            :src="isDarkMode ? '/images/mobile-dark-logo.svg' : '/images/mobile-light-logo.svg'"
            alt="ProjectPilot"
          />
        </router-link>
      </div>

      <div ref="searchContainer" class="relative mx-1 hidden flex-1 md:block lg:mx-3">
        <input
          id="global-search"
          v-model="searchQuery"
          type="text"
          autocomplete="off"
          aria-label="全局搜索"
          placeholder="搜索或按 ⌘K 打开命令面板..."
          class="h-8 w-full max-w-[420px] rounded-md border border-slate-200 bg-slate-50/80 px-3 pl-8 pr-14 text-[13px] text-slate-700 transition-all placeholder:text-slate-400 focus:border-indigo-500 focus:bg-white focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-indigo-500/30 dark:border-slate-700 dark:bg-slate-800/80 dark:text-slate-200 dark:placeholder:text-slate-500 dark:focus:bg-slate-900"
          @input="debouncedSearch"
          @focus="showResults = searchResults !== null"
        />
        <span
          class="icon-search absolute left-2.5 top-1/2 -translate-y-1/2 text-xs text-slate-400"
        ></span>
        <span
          class="pointer-events-none absolute right-2 top-1/2 hidden -translate-y-1/2 rounded border border-slate-200 bg-white px-1 py-px text-[10px] font-medium text-slate-400 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-500 lg:block"
        >
          ⌘K
        </span>

        <!-- Search Results Dropdown -->
        <div
          v-if="showResults && searchResults && hasResults"
          class="absolute left-0 top-full z-[300] mt-2 max-h-[420px] w-full max-w-[480px] overflow-y-auto rounded-xl border border-slate-200 bg-white p-1 shadow-xl dark:border-slate-700 dark:bg-slate-900"
        >
          <!-- Clients -->
          <div v-if="searchResults.clients?.length">
            <div
              class="rounded-md bg-slate-100 px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:bg-slate-800 dark:text-slate-400"
            >
              客户
            </div>
            <button
              v-for="item in searchResults.clients"
              :key="'c-' + item.id"
              type="button"
              class="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors hover:bg-slate-50 dark:hover:bg-slate-800"
              @click="goTo('/clients/' + item.id)"
            >
              <span class="icon-contact text-indigo-500"></span>
              <span class="text-slate-800 dark:text-slate-100">{{ item.name }}</span>
              <span v-if="item.organization" class="text-xs text-slate-500">
                {{ item.organization }}
              </span>
            </button>
          </div>

          <!-- Projects -->
          <div v-if="searchResults.projects?.length">
            <div
              class="rounded-md bg-slate-100 px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:bg-slate-800 dark:text-slate-400"
            >
              项目
            </div>
            <button
              v-for="item in searchResults.projects"
              :key="'p-' + item.id"
              type="button"
              class="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors hover:bg-slate-50 dark:hover:bg-slate-800"
              @click="goTo('/projects/' + item.id)"
            >
              <span class="icon-leads text-indigo-500"></span>
              <span class="text-slate-800 dark:text-slate-100">{{ item.name }}</span>
            </button>
          </div>

          <!-- Leads -->
          <div v-if="searchResults.leads?.length">
            <div
              class="rounded-md bg-slate-100 px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:bg-slate-800 dark:text-slate-400"
            >
              线索
            </div>
            <button
              v-for="item in searchResults.leads"
              :key="'l-' + item.id"
              type="button"
              class="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors hover:bg-slate-50 dark:hover:bg-slate-800"
              @click="goTo('/leads/' + item.id)"
            >
              <span class="icon-activity text-indigo-500"></span>
              <span class="text-slate-800 dark:text-slate-100">{{ item.title }}</span>
            </button>
          </div>

          <!-- Persons -->
          <div v-if="searchResults.persons?.length">
            <div
              class="rounded-md bg-slate-100 px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:bg-slate-800 dark:text-slate-400"
            >
              联系人
            </div>
            <button
              v-for="item in searchResults.persons"
              :key="'pe-' + item.id"
              type="button"
              class="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors hover:bg-slate-50 dark:hover:bg-slate-800"
              @click="goTo('/organizations')"
            >
              <span class="icon-contact text-indigo-500"></span>
              <span class="text-slate-800 dark:text-slate-100">{{ item.name }}</span>
            </button>
          </div>

          <!-- Documents -->
          <div v-if="searchResults.documents?.length">
            <div
              class="rounded-md bg-slate-100 px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:bg-slate-800 dark:text-slate-400"
            >
              文档
            </div>
            <button
              v-for="item in searchResults.documents"
              :key="'d-' + item.id"
              type="button"
              class="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors hover:bg-slate-50 dark:hover:bg-slate-800"
              @click="goTo('/knowledge/spaces/' + item.spaceId)"
            >
              <span class="icon-note text-amber-500"></span>
              <span class="text-slate-800 dark:text-slate-100">{{ item.title }}</span>
            </button>
          </div>
        </div>
      </div>

      <div class="flex shrink-0 items-center gap-0.5">
        <button
          type="button"
          aria-label="快速创建"
          title="快速创建"
          :aria-expanded="showQuickCreate"
          data-tour="header-quick-create"
          class="hidden h-7 items-center gap-1 rounded-md bg-indigo-600 px-2.5 text-xs font-medium text-white transition hover:bg-indigo-700 dark:bg-indigo-500 dark:hover:bg-indigo-600 md:inline-flex"
          @click="showQuickCreate = !showQuickCreate"
        >
          <span class="icon-add text-xs"></span>
          新建
        </button>
        <button
          type="button"
          aria-label="打开搜索"
          class="inline-flex h-8 w-8 items-center justify-center rounded-md text-slate-500 transition-colors hover:bg-slate-100 hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 md:hidden"
          @click="showMobileSearch = !showMobileSearch"
        >
          <span class="icon-search text-base"></span>
        </button>
        <button
          type="button"
          aria-label="快速创建"
          class="inline-flex h-8 w-8 items-center justify-center rounded-md text-indigo-600 transition-colors hover:bg-indigo-50 dark:text-indigo-400 dark:hover:bg-indigo-500/10 md:hidden"
          @click="showQuickCreate = !showQuickCreate"
        >
          <span class="icon-add text-base"></span>
        </button>
        <div class="flex h-8 w-8 items-center justify-center">
          <NotificationCenter />
        </div>
        <button
          type="button"
          :aria-label="isDarkMode ? '切换到浅色模式' : '切换到深色模式'"
          class="inline-flex h-8 w-8 items-center justify-center rounded-md text-slate-500 transition-colors hover:bg-slate-100 hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800"
          @click="toggleDarkMode"
        >
          <span :class="isDarkMode ? 'icon-light' : 'icon-dark'" class="text-base"></span>
        </button>
        <div ref="profileDropdown" class="relative ml-0.5">
          <button
            type="button"
            aria-label="打开用户菜单"
            :aria-expanded="showProfileMenu"
            class="flex h-7 w-7 items-center justify-center rounded-full bg-indigo-600 text-xs font-semibold text-white transition-all hover:brightness-95"
            @click="showProfileMenu = !showProfileMenu"
          >
            {{ userInitial }}
          </button>

          <!-- Dropdown Menu -->
          <div
            v-if="showProfileMenu"
            class="absolute right-0 mt-2 w-48 rounded-xl border border-slate-200 bg-white shadow-lg dark:border-slate-700 dark:bg-slate-900"
          >
            <div class="border-b border-slate-100 px-4 py-2.5 dark:border-slate-800">
              <span class="text-xs text-slate-500 dark:text-slate-400">ProjectPilot v1.0.0</span>
            </div>
            <div class="py-1">
              <router-link
                to="/settings/profile"
                class="block px-4 py-2 text-sm text-slate-700 hover:bg-slate-50 dark:text-slate-200 dark:hover:bg-slate-800"
                @click="showProfileMenu = false"
              >
                我的账户
              </router-link>
              <button
                type="button"
                class="block w-full px-4 py-2 text-left text-sm text-slate-700 hover:bg-slate-50 dark:text-slate-200 dark:hover:bg-slate-800"
                @click="handleOpenOnboarding"
              >
                新手引导
              </button>
              <a
                href="#"
                class="block px-4 py-2 text-sm text-slate-700 hover:bg-slate-50 dark:text-slate-200 dark:hover:bg-slate-800"
                @click.prevent="handleLogout"
              >
                退出登录
              </a>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Quick Create Modal -->
    <div
      v-if="showQuickCreate"
      class="fixed inset-0 z-[300] flex items-center justify-center bg-slate-950/55"
      @click.self="showQuickCreate = false"
    >
      <div
        class="m-4 w-full max-w-[500px] rounded-2xl bg-[#f7f8f9] p-6 shadow-2xl dark:bg-[#161b20]"
      >
        <h3 class="mb-4 text-xl font-bold text-slate-800 dark:text-slate-100">快速创建</h3>
        <div class="grid grid-cols-2 gap-4">
          <router-link
            to="/clients/create"
            class="flex items-center gap-3 rounded-xl border border-slate-200 bg-white/80 p-4 transition-colors hover:bg-white dark:border-slate-700 dark:bg-slate-900/70 dark:hover:bg-slate-900"
            @click="showQuickCreate = false"
          >
            <span class="icon-contact text-3xl text-indigo-500"></span>
            <span class="text-slate-700 dark:text-slate-200">新建客户</span>
          </router-link>
          <router-link
            to="/projects/create"
            class="flex items-center gap-3 rounded-xl border border-slate-200 bg-white/80 p-4 transition-colors hover:bg-white dark:border-slate-700 dark:bg-slate-900/70 dark:hover:bg-slate-900"
            @click="showQuickCreate = false"
          >
            <span class="icon-leads text-3xl text-indigo-500"></span>
            <span class="text-slate-700 dark:text-slate-200">新建项目</span>
          </router-link>
          <router-link
            to="/knowledge/create"
            class="flex items-center gap-3 rounded-xl border border-amber-200 bg-white/80 p-4 transition-colors hover:bg-white dark:border-amber-500/30 dark:bg-slate-900/70 dark:hover:bg-slate-900"
            @click="showQuickCreate = false"
          >
            <span class="icon-note text-3xl text-amber-500"></span>
            <span class="text-slate-700 dark:text-slate-200">新建文档</span>
          </router-link>
          <router-link
            to="/activities/create"
            class="flex items-center gap-3 rounded-xl border border-slate-200 bg-white/80 p-4 transition-colors hover:bg-white dark:border-slate-700 dark:bg-slate-900/70 dark:hover:bg-slate-900"
            @click="showQuickCreate = false"
          >
            <span class="icon-activity text-3xl text-indigo-500"></span>
            <span class="text-slate-700 dark:text-slate-200">新建活动</span>
          </router-link>
        </div>
      </div>
    </div>

    <!-- Mobile Search Overlay -->
    <div
      v-if="showMobileSearch"
      role="dialog"
      aria-modal="true"
      aria-label="移动搜索"
      class="fixed inset-0 z-[300] bg-[#f4f6f7] dark:bg-[#0f1419] md:hidden"
      @keydown.esc="closeMobileSearch"
    >
      <div class="flex items-center gap-3 border-b border-slate-200 p-4 dark:border-slate-800">
        <button
          type="button"
          aria-label="关闭搜索"
          title="关闭搜索"
          class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-xl p-2 text-slate-600 transition-colors hover:bg-slate-200/80 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:ring-offset-2 focus-visible:ring-offset-[#f4f6f7] dark:text-slate-300 dark:hover:bg-slate-800 dark:focus-visible:ring-offset-[#0f1419]"
          @click="closeMobileSearch"
        >
          <span class="icon-left-arrow text-xl"></span>
        </button>
        <div class="relative flex-1">
          <input
            v-model="searchQuery"
            type="text"
            autofocus
            aria-label="移动端搜索"
            placeholder="搜索..."
            class="h-12 w-full rounded-xl border border-slate-300 bg-white px-12 pr-4 text-lg text-slate-900 focus:border-indigo-500 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500/30 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-100"
            @input="debouncedSearch"
          />
          <span
            class="icon-search absolute left-4 top-1/2 -translate-y-1/2 text-xl text-slate-400"
          ></span>
        </div>
      </div>
      <div class="max-h-[calc(100vh-80px)] overflow-y-auto px-4 py-3">
        <div v-if="hasResults" class="space-y-4">
          <section
            v-for="section in resultSections"
            :key="'mobile-' + section.key"
            class="rounded-xl border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-900"
          >
            <h3
              class="border-b border-slate-100 px-3 py-2 text-xs font-semibold uppercase tracking-wider text-slate-500 dark:border-slate-700 dark:text-slate-400"
            >
              {{ section.title }}
            </h3>
            <div class="p-1">
              <button
                v-for="item in section.items"
                :key="section.key + '-' + item.id"
                type="button"
                class="flex min-h-[44px] w-full items-center gap-3 rounded-lg px-3 py-2 text-left transition-colors hover:bg-slate-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 focus-visible:ring-offset-1 dark:hover:bg-slate-800 dark:focus-visible:ring-offset-slate-900"
                @click="goToFromMobile(getResultPath(section.key, item))"
              >
                <span :class="[section.icon, 'text-indigo-500 text-base']"></span>
                <span class="min-w-0 flex-1">
                  <span
                    class="block truncate text-sm font-medium text-slate-900 dark:text-slate-100"
                  >
                    {{ getResultPrimaryText(section.key, item) }}
                  </span>
                  <span
                    v-if="getResultSecondaryText(section.key, item)"
                    class="block truncate text-xs text-slate-500 dark:text-slate-400"
                  >
                    {{ getResultSecondaryText(section.key, item) }}
                  </span>
                </span>
                <span class="icon-right-arrow text-sm text-slate-400"></span>
              </button>
            </div>
          </section>
        </div>
        <div
          v-else-if="searchQuery.trim()"
          class="rounded-xl border border-dashed border-slate-300 px-4 py-8 text-center text-sm text-slate-500 dark:border-slate-700 dark:text-slate-400"
        >
          未找到匹配结果
        </div>
        <div
          v-else
          class="rounded-xl border border-dashed border-slate-300 px-4 py-8 text-center text-sm text-slate-500 dark:border-slate-700 dark:text-slate-400"
        >
          输入关键词开始搜索
        </div>
      </div>
    </div>
  </header>
</template>

<script setup>
  import { ref, computed, onMounted, onUnmounted } from 'vue'
  import { useRouter } from 'vue-router'
  import { useUserStore } from '@/stores/user'
  import request from '@/utils/request'
  import NotificationCenter from '@/components/notification/NotificationCenter.vue'

  const router = useRouter()
  const userStore = useUserStore()

  const isDarkMode = ref(false)
  const searchQuery = ref('')
  const showQuickCreate = ref(false)
  const showProfileMenu = ref(false)
  const showMobileSearch = ref(false)
  const profileDropdown = ref(null)
  const searchContainer = ref(null)
  const searchResults = ref(null)
  const showResults = ref(false)

  let searchTimer = null

  const userInitial = computed(() => {
    const name = userStore.userInfo?.nickname || userStore.userInfo?.username || 'U'
    return name.charAt(0).toUpperCase()
  })

  const resultSections = computed(() => {
    const data = searchResults.value
    if (!data) return []

    const sections = [
      { key: 'clients', title: '客户', icon: 'icon-contact', items: data.clients || [] },
      { key: 'projects', title: '项目', icon: 'icon-leads', items: data.projects || [] },
      { key: 'leads', title: '线索', icon: 'icon-activity', items: data.leads || [] },
      { key: 'persons', title: '联系人', icon: 'icon-contact', items: data.persons || [] },
      { key: 'documents', title: '文档', icon: 'icon-note', items: data.documents || [] },
    ]

    return sections.filter(section => Array.isArray(section.items) && section.items.length > 0)
  })

  const hasResults = computed(() => {
    return resultSections.value.length > 0
  })

  // 切换侧边栏
  function toggleSidebar() {
    window.emitter.emit('toggle-sidebar')
  }

  // 切换深色模式
  function toggleDarkMode() {
    isDarkMode.value = !isDarkMode.value
    if (isDarkMode.value) {
      document.documentElement.classList.add('dark')
      localStorage.setItem('dark_mode', '1')
      window.emitter.emit('change-theme', 'dark')
    } else {
      document.documentElement.classList.remove('dark')
      localStorage.setItem('dark_mode', '0')
      window.emitter.emit('change-theme', 'light')
    }
  }

  // 搜索处理（debounce 300ms）
  function debouncedSearch() {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      handleSearch()
    }, 300)
  }

  async function handleSearch() {
    const keyword = searchQuery.value.trim()
    if (!keyword) {
      searchResults.value = null
      showResults.value = false
      return
    }
    try {
      const data = await request.get('/search', { params: { keyword, limit: 5 } })
      searchResults.value = data
      showResults.value = true
    } catch (_e) {
      searchResults.value = null
      showResults.value = false
    }
  }

  function goTo(path) {
    showResults.value = false
    searchQuery.value = ''
    searchResults.value = null
    router.push(path)
  }

  function goToFromMobile(path) {
    closeMobileSearch()
    goTo(path)
  }

  function closeMobileSearch() {
    showMobileSearch.value = false
  }

  function getResultPath(sectionKey, item) {
    if (sectionKey === 'clients') return `/clients/${item.id}`
    if (sectionKey === 'projects') return `/projects/${item.id}`
    if (sectionKey === 'leads') return `/leads/${item.id}`
    if (sectionKey === 'persons') return '/organizations'
    if (sectionKey === 'documents') return `/knowledge/spaces/${item.spaceId}`
    return '/dashboard'
  }

  function getResultPrimaryText(sectionKey, item) {
    if (sectionKey === 'leads') return item.title
    if (sectionKey === 'documents') return item.title
    return item.name
  }

  function getResultSecondaryText(sectionKey, item) {
    if (sectionKey === 'clients') return item.organization || ''
    return ''
  }

  // 退出登录
  function handleLogout() {
    userStore.logout()
    showProfileMenu.value = false
    router.push('/login')
  }

  function handleOpenOnboarding() {
    showProfileMenu.value = false
    window.emitter?.emit('onboarding:start-main')
  }

  // 点击外部关闭下拉菜单
  function handleClickOutside(event) {
    if (profileDropdown.value && !profileDropdown.value.contains(event.target)) {
      showProfileMenu.value = false
    }
    if (searchContainer.value && !searchContainer.value.contains(event.target)) {
      showResults.value = false
    }
  }

  onMounted(() => {
    const saved = localStorage.getItem('dark_mode')
    const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches
    const shouldDark = saved !== null ? saved === '1' : prefersDark
    if (shouldDark) {
      isDarkMode.value = true
      document.documentElement.classList.add('dark')
    }
    document.addEventListener('click', handleClickOutside)
  })

  onUnmounted(() => {
    document.removeEventListener('click', handleClickOutside)
    if (searchTimer) clearTimeout(searchTimer)
  })
</script>
