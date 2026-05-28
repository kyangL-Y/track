<template>
  <div class="flex flex-col gap-4">
    <!-- 页面头部 -->
    <div class="flex items-center justify-between gap-3">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">项目管理</h1>
      <button
        type="button"
        class="primary-button h-8 rounded-md px-2.5 text-xs"
        data-tour="projects-create"
        @click="router.push(projectCreateRoute)"
      >
        <span class="icon-add text-base"></span>
        创建项目
      </button>
    </div>

    <div
      v-if="isSourceEntry"
      class="rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200"
    >
      <div class="flex flex-wrap items-center justify-between gap-3">
        <p>当前项目列表承接 {{ sourceLabel }}，可继续查看交付状态、排查风险或直接发起续约动作。</p>
        <button type="button" class="text-brandColor hover:underline" @click="goBackToInsights">
          {{ sourceBackLabel }}
        </button>
      </div>
    </div>

    <div
      v-if="trackingReady && trackingPanel"
      class="rounded-2xl border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-800 dark:bg-gray-900"
      data-testid="project-list-tracking-panel"
    >
      <div class="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p class="text-xs font-medium uppercase tracking-[0.2em] text-blue-500">大客户追踪</p>
          <h2 class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">项目列表闭环总览</h2>
          <p class="mt-2 text-sm leading-6 text-gray-600 dark:text-gray-300">
            {{ trackingPanel.currentStage.reason }}
          </p>
        </div>
        <span
          class="rounded-full px-2.5 py-1 text-xs font-medium"
          :class="getToneClass(trackingPanel.currentStage.tone)"
        >
          {{ trackingPanel.currentStage.label }}
        </span>
      </div>

      <div class="mt-4 grid gap-3 sm:grid-cols-4">
        <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
          <p class="text-xs text-gray-500">项目总数</p>
          <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
            {{ trackingPanel.metrics.totalProjects }}
          </p>
        </div>
        <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
          <p class="text-xs text-gray-500">执行中</p>
          <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
            {{ trackingPanel.metrics.activeCount }}
          </p>
        </div>
        <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
          <p class="text-xs text-gray-500">风险项目</p>
          <p class="mt-1 text-lg font-semibold text-red-600">
            {{ trackingPanel.metrics.riskCount }}
          </p>
        </div>
        <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
          <p class="text-xs text-gray-500">平均健康分</p>
          <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
            {{ trackingPanel.metrics.avgHealthScore }}
          </p>
        </div>
      </div>

      <div class="mt-4 grid gap-2 md:grid-cols-2">
        <button
          v-for="action in trackingPanel.actions"
          :key="action.key"
          type="button"
          class="rounded-xl border border-gray-200 p-3 text-left transition hover:border-brandColor hover:bg-blue-50/70 dark:border-gray-700 dark:hover:border-brandColor dark:hover:bg-blue-900/10"
          data-testid="project-list-action"
          @click="openTrackingAction(action)"
        >
          <div class="flex items-center justify-between gap-3">
            <span class="text-sm font-semibold text-gray-900 dark:text-white">
              {{ action.label }}
            </span>
            <span
              class="rounded-full px-2 py-0.5 text-[11px] font-medium"
              :class="getToneClass(action.tone)"
            >
              {{ action.ctaLabel || '去执行' }}
            </span>
          </div>
          <p class="mt-2 text-xs leading-5 text-gray-600 dark:text-gray-300">
            {{ action.description }}
          </p>
        </button>
      </div>
    </div>

    <!-- DataGrid -->
    <DataGrid
      ref="datagridRef"
      :src="apiUrl"
      :include-columns="projectVisibleColumns"
      :column-labels="projectColumnLabels"
      :sortable-columns="projectSortableColumns"
      :request-params="datagridRequestParams"
      :record-filter="matchesClientContext"
      :detail-route-builder="buildProjectDetailRoute"
      :edit-route-builder="buildProjectEditRoute"
      @batch-action="handleBatchAction"
      class="rounded-2xl overflow-hidden shadow-sm"
    />
  </div>
</template>

<script setup>
  import { ref, onMounted, onUnmounted, computed } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import DataGrid from '@/components/DataGrid/index.vue'
  import { deleteProject, getProjects } from '@/api/project'
  import { extractList } from '@/utils/formatters'
  import { buildProjectListTrackingPanel } from './composables/listTracking.js'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
  } from '../shared/composables/sourceContext.js'

  const route = useRoute()
  const router = useRouter()
  const datagridRef = ref(null)
  const trackingProjects = ref([])
  const trackingReady = ref(false)
  const apiUrl = '/projects'
  const projectVisibleColumns = [
    'id',
    'name',
    'type',
    'status',
    'startDate',
    'endDate',
    'budget',
    'riskCount',
    'healthScore',
  ]
  const projectSortableColumns = ['id', 'name', 'startDate', 'endDate', 'budget', 'healthScore']
  const projectColumnLabels = {
    id: '编号',
    name: '项目名称',
    type: '项目类型',
    status: '状态',
    startDate: '开始日期',
    endDate: '结束日期',
    budget: '预算',
    riskCount: '风险数量',
    healthScore: '健康度',
  }

  const sourceContext = computed(() => buildSourceContext(route.query))
  const returnTo = computed(() => sourceContext.value.returnTo)
  const routeQueryBase = computed(() => buildRouteQueryBase(sourceContext.value))
  const isSourceEntry = computed(() => !!sourceContext.value.from || !!sourceContext.value.returnTo)
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))
  const hasClientScope = computed(
    () =>
      Boolean(sourceContext.value.clientId || sourceContext.value.clientName) &&
      Boolean(sourceContext.value.from || sourceContext.value.returnTo)
  )
  const datagridRequestParams = computed(() => ({
    clientId: hasClientScope.value ? sourceContext.value.clientId || undefined : undefined,
    clientName: hasClientScope.value ? sourceContext.value.clientName || undefined : undefined,
  }))
  const projectCreateRoute = computed(() => ({
    path: '/projects/create',
    query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
  }))
  const trackingPanel = computed(() =>
    buildProjectListTrackingPanel(trackingProjects.value, {
      routeQueryBase: routeQueryBase.value,
      clientId: sourceContext.value.clientId,
    })
  )

  const normalizeText = value => (typeof value === 'string' ? value.trim() : '')
  const normalizeId = value => {
    const textValue = normalizeText(value)
    if (textValue) return textValue
    const numberValue = Number(value)
    return Number.isFinite(numberValue) ? String(numberValue) : ''
  }
  const matchesClientContext = project => {
    if (!hasClientScope.value) return true

    const routeClientId = normalizeId(sourceContext.value.clientId)
    const routeClientName = normalizeText(sourceContext.value.clientName)
    if (!routeClientId && !routeClientName) return true

    const projectClientId = normalizeId(project?.clientId ?? project?.client_id)
    const projectClientName = normalizeText(project?.clientName ?? project?.client_name)

    if (routeClientId) {
      return projectClientId === routeClientId
    }
    if (routeClientName) {
      // 某些接口不返回 clientName，避免把整页误筛空。
      if (!projectClientName) return true
      return projectClientName === routeClientName
    }
    return false
  }

  const getToneClass = tone => {
    const map = {
      primary: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-200',
      success: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      warning: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-300',
      info: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200',
    }
    return map[tone] || map.info
  }

  const openTrackingAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  const buildProjectDetailRoute = projectId => ({
    path: `/projects/${projectId}`,
    query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
  })

  const buildProjectEditRoute = projectId => ({
    path: `/projects/${projectId}/edit`,
    query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
  })

  const goBackToInsights = () => {
    if (returnTo.value) {
      router.push(returnTo.value)
      return
    }
    router.push('/clients')
  }

  const loadTrackingProjects = async () => {
    trackingReady.value = false
    try {
      const params = { size: 100 }
      if (sourceContext.value.clientId) params.clientId = sourceContext.value.clientId
      if (sourceContext.value.clientName) params.clientName = sourceContext.value.clientName
      const response = await getProjects(params)
      trackingProjects.value = extractList(response).filter(matchesClientContext)
    } catch (error) {
      console.error('加载项目追踪总览失败:', error)
      trackingProjects.value = []
    } finally {
      trackingReady.value = true
    }
  }

  const onAiRefresh = target => {
    if (typeof target !== 'string') return
    if (target.startsWith('project:')) {
      datagridRef.value?.refresh?.()
      loadTrackingProjects()
    }
  }

  const handleBatchAction = async payload => {
    if (payload?.action !== 'delete') return

    const ids = Array.isArray(payload?.ids)
      ? payload.ids.map(id => Number(id)).filter(id => Number.isFinite(id))
      : []
    if (!ids.length) {
      window.$toast?.warning?.('请选择要删除的项目')
      return
    }

    if (!window.confirm(`确定要删除选中的 ${ids.length} 个项目吗？此操作不可撤销。`)) {
      return
    }

    const results = await Promise.allSettled(ids.map(id => deleteProject(id)))
    const successCount = results.filter(result => result.status === 'fulfilled').length
    const failedCount = ids.length - successCount

    if (failedCount === 0) {
      window.$toast?.success?.(`已删除 ${successCount} 个项目`)
    } else if (successCount === 0) {
      window.$toast?.error?.('批量删除失败，请稍后重试')
    } else {
      window.$toast?.warning?.(`已删除 ${successCount} 个项目，${failedCount} 个删除失败`)
    }

    datagridRef.value?.refresh?.()
    loadTrackingProjects()
  }

  onMounted(() => {
    loadTrackingProjects()
    window.emitter?.on('ai-data-refresh', onAiRefresh)
  })

  onUnmounted(() => {
    window.emitter?.off('ai-data-refresh', onAiRefresh)
  })
</script>

<style scoped></style>
