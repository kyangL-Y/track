<template>
  <div class="flex flex-1 flex-col gap-4 p-3 sm:p-4">
    <div class="flex items-center justify-between gap-3">
      <div data-tour="dashboard-overview">
        <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">总览</h1>
        <p class="text-xs text-slate-500 dark:text-slate-400">{{ dashboardSubtitle }}</p>
      </div>
      <div class="flex gap-2">
        <label for="dashboard-start-date" class="sr-only">开始日期</label>
        <input
          id="dashboard-start-date"
          v-model="filters.startDate"
          type="date"
          class="h-8 w-[130px] rounded-md border border-slate-200 bg-white px-2 text-[13px] text-slate-700 transition focus:border-indigo-500 focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-indigo-500/30 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
          @change="loadAllStats"
        />
        <label for="dashboard-end-date" class="sr-only">结束日期</label>
        <input
          id="dashboard-end-date"
          v-model="filters.endDate"
          type="date"
          class="h-8 w-[130px] rounded-md border border-slate-200 bg-white px-2 text-[13px] text-slate-700 transition focus:border-indigo-500 focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-indigo-500/30 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200"
          @change="loadAllStats"
        />
      </div>
    </div>

    <CockpitPanel
      :model="cockpitModel"
      :loading="cockpitLoading"
      :error="cockpitError"
      @retry="loadCockpit"
    />

    <div class="flex gap-4 max-xl:flex-wrap">
      <div class="flex flex-1 flex-col gap-4 max-xl:flex-auto">
        <RevenueStats :filters="filters" />
        <OverallStats :filters="filters" />
        <TotalLeadsStats :filters="filters" />
        <div class="flex gap-4 max-lg:flex-wrap">
          <TopProducts :filters="filters" />
          <TopPersons :filters="filters" />
        </div>
      </div>
      <div class="flex w-[340px] max-w-full flex-col gap-4 max-sm:w-full">
        <LeadsByStages :filters="filters" />
        <RevenueBySources :filters="filters" />
        <RevenueByTypes :filters="filters" />
      </div>
    </div>
  </div>
</template>

<script setup>
  import { computed, ref, onMounted } from 'vue'
  import { useUserStore } from '@/stores/user'
  import { getList as getClients } from '@/api/client'
  import { getProjects } from '@/api/project'
  import { getTasks } from '@/api/task'
  import { extractList } from '@/utils/formatters'
  import CockpitPanel from './Dashboard/CockpitPanel.vue'
  import RevenueStats from './Dashboard/RevenueStats.vue'
  import OverallStats from './Dashboard/OverallStats.vue'
  import TotalLeadsStats from './Dashboard/TotalLeadsStats.vue'
  import TopProducts from './Dashboard/TopProducts.vue'
  import TopPersons from './Dashboard/TopPersons.vue'
  import LeadsByStages from './Dashboard/LeadsByStages.vue'
  import RevenueBySources from './Dashboard/RevenueBySources.vue'
  import RevenueByTypes from './Dashboard/RevenueByTypes.vue'
  import { buildDashboardCockpitModel } from './Dashboard/composables/cockpit.js'

  const userStore = useUserStore()
  const isAdmin = computed(() => userStore.isAdmin)
  const cockpitModel = ref(buildDashboardCockpitModel())
  const cockpitLoading = ref(false)
  const cockpitError = ref('')

  // 日期筛选
  const filters = ref({
    startDate: getDefaultStartDate(),
    endDate: getDefaultEndDate(),
  })

  // 获取默认开始日期（180天前）
  function getDefaultStartDate() {
    const date = new Date()
    date.setDate(date.getDate() - 180)
    return date.toISOString().split('T')[0]
  }

  // 获取默认结束日期（今天）
  function getDefaultEndDate() {
    return new Date().toISOString().split('T')[0]
  }

  // 加载所有统计数据
  const loadAllStats = () => {
    // 子组件会监听 filters 的变化自动加载
    loadCockpit()
  }

  const loadCockpit = async () => {
    cockpitLoading.value = true
    cockpitError.value = ''

    try {
      const [clientResult, projectResult, taskResult] = await Promise.allSettled([
        getClients({ page: 1, size: 100 }),
        getProjects({ size: 100 }),
        getTasks({ page: 1, perPage: 100 }),
      ])

      const clients = clientResult.status === 'fulfilled' ? extractList(clientResult.value) : []
      const projects = projectResult.status === 'fulfilled' ? extractList(projectResult.value) : []
      const tasks = taskResult.status === 'fulfilled' ? extractList(taskResult.value) : []

      cockpitModel.value = buildDashboardCockpitModel(
        {
          clients,
          projects,
          tasks,
        },
        {
          now: new Date().toLocaleString('zh-CN'),
        }
      )

      if (
        clientResult.status === 'rejected' ||
        projectResult.status === 'rejected' ||
        taskResult.status === 'rejected'
      ) {
        cockpitError.value = '部分经营数据加载失败，当前展示可用数据。'
      }
    } catch (error) {
      console.error('加载经营驾驶舱失败:', error)
      cockpitError.value = '经营驾驶舱加载失败，请稍后重试。'
      cockpitModel.value = buildDashboardCockpitModel()
    } finally {
      cockpitLoading.value = false
    }
  }

  const dashboardSubtitle = computed(() =>
    isAdmin.value ? '企业经营全景与关键增长指标' : '你的工作重点与团队关键业务指标'
  )

  onMounted(() => {
    loadAllStats()
  })
</script>
