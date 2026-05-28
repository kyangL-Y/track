<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">{{ currentTitle }}</h1>
    </div>

    <div class="grid gap-3 xl:grid-cols-[280px_minmax(0,1fr)]">
      <!-- 侧边信息架构 -->
      <aside
        class="rounded-2xl border border-gray-200 bg-white p-3 shadow-sm dark:border-gray-800 dark:bg-gray-900 md:p-4"
      >
        <div
          class="rounded-xl border border-gray-200 bg-gray-50 p-3 dark:border-gray-700 dark:bg-gray-800/60"
        >
          <h2 class="text-sm font-semibold text-gray-800 dark:text-gray-100">个人设置</h2>
          <p class="mt-1 text-xs leading-5 text-gray-600 dark:text-gray-300">
            维护个人资料与账号安全配置，所有入口保持路由一致。
          </p>
        </div>
        <nav class="mt-3 flex flex-col gap-2" aria-label="设置导航">
          <router-link
            v-for="item in personalMenus"
            :key="item.path"
            :to="item.path"
            class="group flex min-h-[44px] items-center gap-3 rounded-xl border border-transparent px-3 py-2 text-sm transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70"
            :class="
              isActive(item.path)
                ? 'border-indigo-200 bg-indigo-50 text-brandColor shadow-sm dark:border-indigo-800 dark:bg-indigo-900/20'
                : 'text-gray-700 hover:border-gray-200 hover:bg-gray-50 dark:text-gray-300 dark:hover:border-gray-700 dark:hover:bg-gray-800'
            "
            :aria-current="isActive(item.path) ? 'page' : null"
          >
            <span
              class="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-white text-base text-gray-500 ring-1 ring-gray-200 dark:bg-gray-900 dark:text-gray-300 dark:ring-gray-700"
            >
              <span :class="item.icon"></span>
            </span>
            <span class="min-w-0 flex-1">
              <span class="block truncate font-medium">{{ item.name }}</span>
              <span class="block truncate text-xs text-gray-500 dark:text-gray-400">
                {{ item.description }}
              </span>
            </span>
            <svg
              class="h-4 w-4 shrink-0 text-gray-400 transition-transform group-hover:translate-x-0.5"
              viewBox="0 0 20 20"
              fill="none"
              aria-hidden="true"
            >
              <path
                d="M7.5 5L12.5 10L7.5 15"
                stroke="currentColor"
                stroke-width="1.75"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
          </router-link>
        </nav>
      </aside>

      <!-- 主阅读区域 -->
      <section
        class="rounded-2xl border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-800 dark:bg-gray-900 md:p-6 lg:p-8"
        :aria-label="`${currentTitle}内容区域`"
      >
        <div class="mx-auto w-full max-w-4xl">
          <router-view />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
  import { computed } from 'vue'
  import { useRoute } from 'vue-router'

  const route = useRoute()

  const personalMenus = [
    {
      name: '个人资料',
      path: '/settings/profile',
      icon: 'icon-user',
      description: '更新头像、姓名和联系方式',
    },
    {
      name: '账号安全',
      path: '/settings/account',
      icon: 'icon-setting',
      description: '管理密码、登录保护与安全验证',
    },
  ]

  const activeMenu = computed(() => personalMenus.find(item => isActive(item.path)))

  const currentTitle = computed(() => {
    return route.meta?.title || activeMenu.value?.name || '系统设置'
  })

  const currentDescription = computed(() => {
    return (
      route.meta?.description || activeMenu.value?.description || '统一管理个人信息与账号安全配置。'
    )
  })

  const currentMetaChip = computed(() => {
    return activeMenu.value ? `${activeMenu.value.name}模块` : '系统设置模块'
  })

  const isActive = path => {
    return route.path === path || route.path.startsWith(path + '/')
  }
</script>
