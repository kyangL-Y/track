<template>
  <div class="configuration-page">
    <section class="hero-panel">
      <div class="hero-main">
        <nav aria-label="面包屑导航">
          <ol class="flex items-center gap-1 text-gray-500">
            <li>
              <router-link to="/dashboard" class="breadcrumb-link">总览</router-link>
            </li>
            <li aria-hidden="true" class="text-gray-400">/</li>
            <li>
              <router-link to="/settings" class="breadcrumb-link">设置</router-link>
            </li>
            <li aria-hidden="true" class="text-gray-400">/</li>
            <li
              aria-current="page"
              class="inline-flex min-h-[44px] items-center px-2 text-gray-800 dark:text-white"
            >
              系统配置
            </li>
          </ol>
        </nav>

        <h1 class="hero-title">系统配置</h1>
        <p class="hero-description">
          {{ availabilitySummary }}
        </p>

        <ul class="hero-tips" aria-label="快捷提示">
          <li>输入至少 2 个字符开始检索</li>
          <li>按 ↑/↓ 快速浏览结果，按 Esc 关闭搜索</li>
          <li>配置保存后立即生效于当前服务实例</li>
        </ul>
      </div>

      <div ref="searchContainerRef" class="hero-search">
        <p class="hero-search-title">快速查找配置项</p>
        <p class="hero-search-description">支持模糊匹配，直接跳转到目标配置页面。</p>

        <label for="configuration-search" class="sr-only">搜索配置项</label>
        <i
          class="icon-search absolute top-[75px] flex items-center text-2xl text-gray-500 ltr:left-3 rtl:right-3"
          aria-hidden="true"
        ></i>
        <input
          id="configuration-search"
          ref="searchInputRef"
          v-model="searchTerm"
          type="text"
          class="search-input peer block w-full rounded-xl border bg-white px-10 text-gray-600 transition-all hover:border-gray-400 focus:border-gray-400 dark:border-gray-700 dark:bg-gray-950 dark:text-gray-300"
          :class="{ 'border-gray-400': isDropdownOpen }"
          placeholder="搜索配置项..."
          aria-haspopup="listbox"
          :aria-expanded="isDropdownOpen ? 'true' : 'false'"
          aria-controls="configuration-search-results"
          autocomplete="off"
          @input="handleSearch"
          @click="searchTerm.length >= 2 ? (isDropdownOpen = true) : null"
          @keydown="handleSearchInputKeydown"
        />

        <div
          v-if="isDropdownOpen"
          id="configuration-search-results"
          role="listbox"
          tabindex="-1"
          class="absolute top-[124px] z-20 w-full rounded-xl border border-gray-200 bg-white shadow-lg dark:border-gray-800 dark:bg-gray-900"
        >
          <div v-if="isSearching" class="p-4">
            <div class="shimmer h-[42px] w-full rounded-md"></div>
          </div>
          <div v-else class="grid max-h-[400px] overflow-y-auto">
            <router-link
              v-for="(result, index) in searchResults"
              :key="result.key"
              :to="result.url"
              role="option"
              :aria-label="`打开 ${result.title}`"
              class="search-result-link"
              data-search-result
              @keydown="handleResultKeydown($event, index)"
              @click="isDropdownOpen = false"
            >
              {{ result.title }}
            </router-link>
            <div
              v-if="searchResults.length === 0"
              class="p-4 text-sm font-semibold text-gray-600 dark:text-gray-300"
            >
              未找到结果
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="capability-overview" aria-label="系统配置功能状态">
      <article class="capability-card capability-card-ready">
        <h2>已实现功能</h2>
        <p>
          已实现 {{ implementedCount }} 个模块，可直接进入并保存配置。当前可用：{{
            implementedPreviewText
          }}
        </p>
      </article>

      <article class="capability-card capability-card-limit">
        <h2>当前限制</h2>
        <p>{{ limitNote }}</p>
      </article>

      <article class="capability-card capability-card-plan">
        <h2>开发中模块</h2>
        <p>{{ inProgressNote }}</p>
      </article>
    </section>

    <p class="capability-boundary" role="note">
      可用边界：仅标记为“已实现”的模块可进入配置页；“开发中/限制”模块会显示当前不可用原因。
    </p>

    <div class="category-section-list">
      <section
        v-for="category in configCategories"
        :key="category.key"
        class="category-section-card"
      >
        <header class="category-section-header">
          <h2 class="category-title">{{ category.name }}</h2>
          <p class="category-description">{{ category.info }}</p>
        </header>

        <div class="category-grid">
          <router-link
            v-for="item in getImplementedChildren(category)"
            :key="item.key"
            :to="`/settings/configuration/${category.key}/${item.key}`"
            class="config-card group"
            :aria-label="`进入 ${item.name}`"
          >
            <div v-if="item.icon" class="config-card-icon">
              <i :class="item.icon" class="text-2xl" aria-hidden="true"></i>
            </div>
            <div class="config-card-main">
              <div class="config-card-topline">
                <p class="config-card-title">{{ item.name }}</p>
                <span class="config-card-action is-ready" aria-hidden="true">已实现</span>
              </div>
              <p class="config-card-description">{{ item.info }}</p>
            </div>
          </router-link>

          <div
            v-for="item in getUnavailableChildren(category)"
            :key="`unavailable-${item.key}`"
            class="config-card is-disabled"
            role="note"
            :aria-label="`${item.name} ${getStatusLabelByItem(category.key, item.key)}`"
          >
            <div v-if="item.icon" class="config-card-icon">
              <i :class="item.icon" class="text-2xl" aria-hidden="true"></i>
            </div>
            <div class="config-card-main">
              <div class="config-card-topline">
                <p class="config-card-title">{{ item.name }}</p>
                <span
                  class="config-card-action"
                  :class="getStatusClassByItem(category.key, item.key)"
                  aria-hidden="true"
                >
                  {{ getStatusLabelByItem(category.key, item.key) }}
                </span>
              </div>
              <p class="config-card-description">{{ item.info }}</p>
              <p class="config-card-note">
                <span class="sr-only">不可用原因：</span>
                {{ getUnavailableHint(category.key, item.key) }}
              </p>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, onUnmounted } from 'vue'
  import { getImplementationStatus, searchConfiguration } from '@/api/settings'

  const searchTerm = ref('')
  const isDropdownOpen = ref(false)
  const isSearching = ref(false)
  const searchResults = ref([])
  const searchContainerRef = ref(null)
  const searchInputRef = ref(null)
  let searchTimeout = null
  const fallbackLimitNote = '当前采用进程内内存存储，服务重启后配置值会重置为默认值。'
  const fallbackInProgressNote = '后端模板尚在开发中，当前入口已预留。'

  const configCategories = ref([
    {
      key: 'general',
      name: '常规设置',
      info: '配置系统的基本设置，如公司信息、区域设置等',
      children: [
        {
          key: 'general',
          name: '常规',
          info: '基本系统设置',
          icon: 'icon-settings',
          defaultStatus: 'implemented',
        },
        {
          key: 'locales',
          name: '语言设置',
          info: '配置系统支持的语言',
          icon: 'icon-language',
          defaultStatus: 'implemented',
        },
        {
          key: 'currencies',
          name: '货币设置',
          info: '配置系统支持的货币',
          icon: 'icon-currency',
          defaultStatus: 'implemented',
        },
        {
          key: 'security-policy',
          name: '安全策略',
          info: '密码规则、登录限制与会话策略',
          icon: 'icon-setting',
          defaultStatus: 'implemented',
        },
      ],
    },
    {
      key: 'sales',
      name: '销售设置',
      info: '配置销售相关的设置，如报价、订单等',
      children: [
        {
          key: 'quotes',
          name: '报价设置',
          info: '配置报价单相关设置',
          icon: 'icon-quote',
          defaultStatus: 'implemented',
        },
        {
          key: 'invoices',
          name: '发票设置',
          info: '配置发票相关设置',
          icon: 'icon-invoice',
          defaultStatus: 'implemented',
        },
        {
          key: 'discount-rules',
          name: '折扣策略',
          info: '按客户等级和产品类型配置折扣规则',
          icon: 'icon-quote',
          defaultStatus: 'implemented',
        },
        {
          key: 'approval-flow',
          name: '审批流程',
          info: '配置报价审批节点、条件与通知策略',
          icon: 'icon-workflow',
          defaultStatus: 'implemented',
        },
      ],
    },
    {
      key: 'integration',
      name: '集成设置',
      info: '外部系统连接、密钥与回调策略',
      children: [
        {
          key: 'integration-webhook',
          name: '外部回调模板',
          info: '统一管理外部回调协议和签名规则',
          icon: 'icon-settings-webhooks',
          defaultStatus: 'implemented',
        },
        {
          key: 'integration-openapi',
          name: '开放接口授权',
          info: '管理 API 密钥、调用范围与到期时间',
          icon: 'icon-setting',
          defaultStatus: 'implemented',
        },
      ],
    },
  ])

  const toModuleKey = (categoryKey, itemKey) => `${categoryKey}.${itemKey}`
  const collectFallbackKeys = status => {
    return configCategories.value.flatMap(category =>
      category.children
        .filter(item => item.defaultStatus === status)
        .map(item => toModuleKey(category.key, item.key))
    )
  }

  const statusState = ref({
    implementedKeys: collectFallbackKeys('implemented'),
    inProgressKeys: collectFallbackKeys('in-progress'),
    inProgressReasons: {},
    limitedReasons: {},
    implementationNote: fallbackInProgressNote,
    persistenceNote: fallbackLimitNote,
  })

  const normalizeStringArray = input => {
    if (!Array.isArray(input)) {
      return []
    }
    return input.filter(item => typeof item === 'string' && item.length > 0)
  }

  const normalizeReasonMap = input => {
    if (!input || typeof input !== 'object' || Array.isArray(input)) {
      return {}
    }

    const result = {}
    Object.entries(input).forEach(([key, value]) => {
      if (typeof value === 'string' && value.trim().length > 0) {
        result[key] = value.trim()
      }
    })
    return result
  }

  const fetchImplementationStatus = async () => {
    try {
      const response = await getImplementationStatus()
      const implementation = response?.implementation ?? {}
      const persistence = response?.persistence ?? {}
      const hasImplementedKeys = Array.isArray(implementation.implementedKeys)
      const hasInProgressKeys = Array.isArray(implementation.inProgressKeys)

      statusState.value = {
        implementedKeys: hasImplementedKeys
          ? normalizeStringArray(implementation.implementedKeys)
          : statusState.value.implementedKeys,
        inProgressKeys: hasInProgressKeys
          ? normalizeStringArray(implementation.inProgressKeys)
          : statusState.value.inProgressKeys,
        inProgressReasons: normalizeReasonMap(implementation.inProgressReasons),
        limitedReasons: normalizeReasonMap(implementation.limitedReasons),
        implementationNote:
          typeof implementation.note === 'string' && implementation.note.trim().length > 0
            ? implementation.note.trim()
            : statusState.value.implementationNote,
        persistenceNote:
          typeof persistence.note === 'string' && persistence.note.trim().length > 0
            ? persistence.note.trim()
            : statusState.value.persistenceNote,
      }
    } catch {
      // 保持 fallback 状态，避免接口抖动导致页面不可读
    }
  }

  const implementedKeySet = computed(() => new Set(statusState.value.implementedKeys))
  const inProgressKeySet = computed(() => new Set(statusState.value.inProgressKeys))

  const getItemStatus = (categoryKey, itemKey) => {
    const moduleKey = toModuleKey(categoryKey, itemKey)
    if (implementedKeySet.value.has(moduleKey)) {
      return 'implemented'
    }
    if (inProgressKeySet.value.has(moduleKey)) {
      return 'in-progress'
    }
    return 'limited'
  }

  const allModuleEntries = computed(() =>
    configCategories.value.flatMap(category =>
      category.children.map(item => ({
        categoryKey: category.key,
        item,
      }))
    )
  )

  const implementedCount = computed(() => {
    return allModuleEntries.value.filter(
      entry => getItemStatus(entry.categoryKey, entry.item.key) === 'implemented'
    ).length
  })

  const inProgressCount = computed(() => {
    return allModuleEntries.value.filter(
      entry => getItemStatus(entry.categoryKey, entry.item.key) === 'in-progress'
    ).length
  })

  const limitedCount = computed(() => {
    return allModuleEntries.value.filter(
      entry => getItemStatus(entry.categoryKey, entry.item.key) === 'limited'
    ).length
  })

  const availabilitySummary = computed(() => {
    if (inProgressCount.value === 0 && limitedCount.value === 0) {
      return '统一管理系统关键参数、销售流程与区域信息。当前版本配置中心建议模块已全部实现并可直接使用。'
    }
    return `统一管理系统关键参数、销售流程与区域信息。当前版本后端接口标记 ${implementedCount.value} 个模块可直接使用、${inProgressCount.value} 个模块开发中、${limitedCount.value} 个模块受当前范围限制。`
  })

  const implementedPreviewText = computed(() => {
    const implementedNames = allModuleEntries.value
      .filter(entry => getItemStatus(entry.categoryKey, entry.item.key) === 'implemented')
      .map(entry => entry.item.name)
    if (implementedNames.length === 0) {
      return '暂无'
    }
    const preview = implementedNames.slice(0, 4).join('、')
    return implementedNames.length > 4 ? `${preview} 等` : preview
  })

  const limitNote = computed(() => statusState.value.persistenceNote || fallbackLimitNote)

  const inProgressNote = computed(() => {
    if (inProgressCount.value > 0) {
      return `后端当前标记 ${inProgressCount.value} 个模块开发中；对应卡片会标注当前不可用原因。`
    }
    return '全部实现'
  })

  const getImplementedChildren = category => {
    return category.children.filter(item => getItemStatus(category.key, item.key) === 'implemented')
  }

  const getUnavailableChildren = category => {
    return category.children.filter(item => getItemStatus(category.key, item.key) !== 'implemented')
  }

  const getStatusLabelByItem = (categoryKey, itemKey) => {
    return getItemStatus(categoryKey, itemKey) === 'in-progress' ? '开发中' : '限制'
  }

  const getStatusClassByItem = (categoryKey, itemKey) => {
    return getItemStatus(categoryKey, itemKey) === 'in-progress' ? 'is-planned' : 'is-limited'
  }

  const getUnavailableHint = (categoryKey, itemKey) => {
    const moduleKey = toModuleKey(categoryKey, itemKey)
    const status = getItemStatus(categoryKey, itemKey)
    if (status === 'in-progress') {
      return (
        statusState.value.inProgressReasons[moduleKey] ||
        statusState.value.implementationNote ||
        fallbackInProgressNote
      )
    }
    return (
      statusState.value.limitedReasons[moduleKey] ||
      '该模块尚未纳入后端可读写模板清单，当前版本不可配置。'
    )
  }

  const getSearchResultElements = () => {
    const searchContainer = searchContainerRef.value
    if (!searchContainer) {
      return []
    }
    return Array.from(searchContainer.querySelectorAll('[data-search-result]'))
  }

  const focusResultByIndex = index => {
    const resultElements = getSearchResultElements()
    if (resultElements[index]) {
      resultElements[index].focus()
    }
  }

  const handleSearchInputKeydown = event => {
    if (event.key === 'ArrowDown' && isDropdownOpen.value && searchResults.value.length > 0) {
      event.preventDefault()
      focusResultByIndex(0)
      return
    }

    if (event.key === 'Escape') {
      isDropdownOpen.value = false
    }
  }

  const handleResultKeydown = (event, index) => {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      focusResultByIndex(index + 1)
      return
    }

    if (event.key === 'ArrowUp') {
      event.preventDefault()
      if (index === 0) {
        searchInputRef.value?.focus()
        return
      }
      focusResultByIndex(index - 1)
      return
    }

    if (event.key === 'Escape') {
      event.preventDefault()
      isDropdownOpen.value = false
      searchInputRef.value?.focus()
    }
  }

  const handleSearch = () => {
    if (searchTimeout) {
      clearTimeout(searchTimeout)
    }

    searchTimeout = setTimeout(async () => {
      if (searchTerm.value.length <= 1) {
        searchResults.value = []
        isDropdownOpen.value = false
        return
      }

      isDropdownOpen.value = true
      isSearching.value = true

      try {
        const response = await searchConfiguration({ query: searchTerm.value })
        searchResults.value = response || []
      } catch (error) {
        window.$toast.error(error.response?.data?.message || '搜索配置失败')
        searchResults.value = []
      } finally {
        isSearching.value = false
      }
    }, 500)
  }

  const handleClickOutside = e => {
    const searchContainer = searchContainerRef.value
    if (searchContainer && !searchContainer.contains(e.target)) {
      isDropdownOpen.value = false
    }
  }

  onMounted(async () => {
    window.addEventListener('click', handleClickOutside)
    await fetchImplementationStatus()
  })

  onUnmounted(() => {
    window.removeEventListener('click', handleClickOutside)
    if (searchTimeout) {
      clearTimeout(searchTimeout)
    }
  })
</script>

<style scoped>
  .configuration-page {
    @apply flex flex-col gap-6;
  }

  .hero-panel {
    @apply grid gap-5 rounded-2xl border border-gray-200 bg-gradient-to-r from-slate-50 via-white to-gray-50 p-5 shadow-sm dark:border-gray-800 dark:from-gray-900 dark:via-gray-900 dark:to-gray-950 lg:grid-cols-[minmax(0,1.2fr)_minmax(340px,1fr)];
  }

  .hero-main {
    @apply flex flex-col gap-3;
  }

  .hero-title {
    @apply text-2xl font-bold text-gray-900 dark:text-white;
  }

  .hero-description {
    @apply max-w-2xl text-sm leading-6 text-gray-600 dark:text-gray-300;
  }

  .hero-tips {
    @apply grid gap-2 text-xs font-medium text-gray-600 dark:text-gray-300;
  }

  .hero-tips li {
    @apply inline-flex min-h-[36px] items-center rounded-full bg-white px-3 py-1.5 ring-1 ring-gray-200 dark:bg-gray-900 dark:ring-gray-700;
  }

  .hero-search {
    @apply relative grid content-start gap-2 rounded-xl border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-700 dark:bg-gray-900;
  }

  .hero-search-title {
    @apply text-sm font-semibold text-gray-900 dark:text-white;
  }

  .hero-search-description {
    @apply mb-2 text-xs text-gray-600 dark:text-gray-300;
  }

  .breadcrumb-link {
    @apply inline-flex min-h-[44px] items-center rounded px-2 transition-colors duration-200 hover:text-brandColor focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .search-input {
    @apply min-h-[44px] py-2 leading-6 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .search-result-link {
    @apply flex min-h-[44px] cursor-pointer items-center border-b px-4 py-2 text-sm font-semibold text-gray-600 transition-colors duration-200 last:border-b-0 hover:bg-gray-100 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor dark:border-gray-800 dark:text-gray-300 dark:hover:bg-gray-950;
  }

  .category-section-list {
    @apply grid gap-5;
  }

  .capability-overview {
    @apply grid grid-cols-1 gap-3 md:grid-cols-3;
  }

  .capability-card {
    @apply grid gap-1 rounded-2xl border p-4 shadow-sm;
  }

  .capability-card h2 {
    @apply text-sm font-semibold;
  }

  .capability-card p {
    @apply text-xs leading-5;
  }

  .capability-card-ready {
    @apply border-emerald-200 bg-emerald-50/70 text-emerald-800 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-200;
  }

  .capability-card-limit {
    @apply border-amber-200 bg-amber-50/70 text-amber-800 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-200;
  }

  .capability-card-plan {
    @apply border-slate-200 bg-slate-50/80 text-slate-700 dark:border-slate-700 dark:bg-slate-900/70 dark:text-slate-300;
  }

  .capability-boundary {
    @apply rounded-xl border border-gray-200 bg-white px-4 py-2 text-xs leading-5 text-gray-600 shadow-sm dark:border-gray-700 dark:bg-gray-900 dark:text-gray-300;
  }

  .category-section-card {
    @apply grid gap-4 rounded-2xl border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-800 dark:bg-gray-900;
  }

  .category-section-header {
    @apply grid gap-1;
  }

  .category-title {
    @apply text-base font-semibold text-gray-900 dark:text-white;
  }

  .category-description {
    @apply text-sm leading-6 text-gray-600 dark:text-gray-300;
  }

  .category-grid {
    @apply grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3;
  }

  .config-card {
    @apply flex min-h-[44px] items-start gap-3 rounded-xl border border-gray-200 bg-gradient-to-br from-white to-gray-50 p-3 transition-all duration-200 hover:-translate-y-0.5 hover:border-gray-300 hover:shadow-md focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor dark:border-gray-700 dark:from-gray-900 dark:to-gray-950 dark:hover:border-gray-500;
  }

  .config-card-icon {
    @apply flex h-11 w-11 shrink-0 items-center justify-center rounded-lg bg-gray-100 text-gray-700 dark:bg-gray-800 dark:text-gray-200;
  }

  .config-card-main {
    @apply grid min-w-0 gap-1;
  }

  .config-card-topline {
    @apply flex items-center justify-between gap-3;
  }

  .config-card-title {
    @apply truncate text-sm font-semibold text-gray-900 dark:text-white;
  }

  .config-card-action {
    @apply rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-semibold text-gray-600 transition-colors duration-200 group-hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-300 dark:group-hover:bg-gray-700;
  }

  .config-card-action.is-ready {
    @apply bg-emerald-100 text-emerald-700 group-hover:bg-emerald-200 dark:bg-emerald-500/20 dark:text-emerald-200 dark:group-hover:bg-emerald-500/30;
  }

  .config-card-action.is-planned {
    @apply bg-slate-200 text-slate-700 dark:bg-slate-700 dark:text-slate-200;
  }

  .config-card-action.is-limited {
    @apply bg-amber-100 text-amber-700 dark:bg-amber-500/20 dark:text-amber-200;
  }

  .config-card.is-disabled {
    @apply cursor-not-allowed border-dashed opacity-85 hover:translate-y-0 hover:shadow-none;
  }

  .config-card-description {
    @apply text-xs leading-5 text-gray-600 dark:text-gray-300;
  }

  .config-card-note {
    @apply text-[11px] text-slate-500 dark:text-slate-400;
  }

  .shimmer {
    background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
    background-size: 200% 100%;
    animation: shimmer 1.5s infinite;
  }

  @keyframes shimmer {
    0% {
      background-position: 200% 0;
    }
    100% {
      background-position: -200% 0;
    }
  }
</style>
