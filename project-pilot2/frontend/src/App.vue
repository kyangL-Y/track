<template>
  <template v-if="isReady">
    <component :is="layout">
      <ErrorBoundary>
        <router-view />
      </ErrorBoundary>
    </component>
    <AppOnboarding />
    <AIAssistant v-if="showGlobalComponents" />
    <AIWritingAssistant v-if="showGlobalComponents" />
    <CommandPalette v-if="showGlobalComponents" />
  </template>
</template>

<script setup>
  import { computed, defineAsyncComponent, markRaw, ref, watch } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import MainLayout from '@/layouts/MainLayout.vue'
  import AnonymousLayout from '@/layouts/AnonymousLayout.vue'
  import ErrorBoundary from '@/components/common/ErrorBoundary.vue'
  import AppOnboarding from '@/components/onboarding/AppOnboarding.vue'
  import { useAiStore } from '@/stores/ai'

  const AIAssistant = defineAsyncComponent(() => import('@/components/ai/AIAssistant.vue'))
  const AIWritingAssistant = defineAsyncComponent(
    () => import('@/components/ai/AIWritingAssistant.vue')
  )
  const CommandPalette = defineAsyncComponent(() => import('@/components/CommandPalette.vue'))

  const route = useRoute()
  const router = useRouter()
  const aiStore = useAiStore()
  const isReady = ref(false)

  router.isReady().then(() => {
    isReady.value = true
  })

  const layout = computed(() => {
    return route.meta.layout === 'anonymous' ? markRaw(AnonymousLayout) : markRaw(MainLayout)
  })
  const showGlobalComponents = computed(() => {
    return route.meta.layout !== 'anonymous'
  })

  const PAGE_TYPE_MAP = {
    '/dashboard': { pageType: '总览', pageTitle: '总览仪表盘' },
    '/clients': { pageType: '客户', pageTitle: '客户列表' },
    '/leads': { pageType: '线索', pageTitle: '线索管理' },
    '/projects': { pageType: '项目', pageTitle: '项目列表' },
    '/tasks': { pageType: '任务', pageTitle: '任务管理' },
    '/activities': { pageType: '活动', pageTitle: '活动列表' },
    '/products': { pageType: '产品', pageTitle: '产品管理' },
    '/quotes': { pageType: '报价', pageTitle: '报价管理' },
    '/knowledge': { pageType: '知识库', pageTitle: '知识库' },
    '/smart-tables': { pageType: '智能表格', pageTitle: '智能表格' },
    '/workflows': { pageType: '工作流', pageTitle: '工作流' },
    '/settings': { pageType: '设置', pageTitle: '系统设置' },
  }

  watch(
    () => route.path,
    path => {
      if (!path || route.meta.layout === 'anonymous') return
      const idMatch = path.match(/\/(\w+)\/(\d+)/)
      if (idMatch) {
        const section = idMatch[1]
        const entityId = idMatch[2]
        const title = route.meta?.title || section
        aiStore.updateContext({
          route: path,
          pageType: `${section} 详情`,
          pageTitle: title,
          entityId,
          entityName: '',
          summary: '',
        })
        return
      }
      for (const [prefix, info] of Object.entries(PAGE_TYPE_MAP)) {
        if (path === prefix || path.startsWith(prefix + '/')) {
          aiStore.updateContext({
            route: path,
            ...info,
            entityId: null,
            entityName: '',
            summary: '',
          })
          return
        }
      }
      aiStore.updateContext({
        route: path,
        pageType: route.meta?.title || '页面',
        pageTitle: route.meta?.title || '',
        entityId: null,
        entityName: '',
        summary: '',
      })
    },
    { immediate: true }
  )
</script>

<style>
  #app {
    width: 100%;
    height: 100%;
  }
</style>
