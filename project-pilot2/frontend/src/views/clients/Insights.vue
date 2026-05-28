<template>
  <div class="mx-auto flex max-w-6xl flex-col gap-3 p-4">
    <div class="flex items-center justify-between gap-3">
      <button
        type="button"
        class="inline-flex items-center gap-1 text-sm text-brandColor hover:underline"
        @click="goBack"
      >
        <span class="icon-left-arrow text-xs"></span>
        返回详情
      </button>

      <button class="primary-button" :disabled="loading" @click="handleRefresh">
        {{ loading ? '刷新中...' : '刷新分析' }}
      </button>
    </div>

    <div
      v-if="loading && !insights"
      class="rounded-xl border border-gray-200 bg-white p-6 text-sm text-gray-500 dark:border-gray-800 dark:bg-gray-900 dark:text-gray-400"
    >
      正在加载客户洞察...
    </div>

    <template v-else-if="insights">
      <div
        class="rounded-xl border border-gray-200 bg-white p-5 dark:border-gray-800 dark:bg-gray-900"
      >
        <div class="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p class="text-xs font-semibold uppercase tracking-[0.18em] text-brandColor">
              经营洞察
            </p>
            <h1 class="mt-1 text-2xl font-semibold text-slate-900 dark:text-slate-100">
              {{ insights.clientName }} - AI 客户洞察
            </h1>
            <p class="mt-2 max-w-3xl text-sm leading-6 text-gray-600 dark:text-gray-300">
              {{ journey.currentStage.reason }}
            </p>
          </div>

          <div class="flex flex-wrap gap-2">
            <span class="tag" :class="toneClass(journey.currentStage.tone)">
              {{ journey.currentStage.label }}
            </span>
            <span class="tag tag-neutral">{{ journey.summary.strategicLevelLabel }}</span>
          </div>
        </div>

        <div class="mt-4 grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
          <div class="metric-card">
            <span class="metric-label">客户健康</span>
            <span class="metric-value">{{ journey.summary.healthScore }}</span>
          </div>
          <div class="metric-card">
            <span class="metric-label">项目总数</span>
            <span class="metric-value">{{ journey.summary.totalProjects }}</span>
          </div>
          <div class="metric-card">
            <span class="metric-label">进行中项目</span>
            <span class="metric-value">{{ journey.summary.inProgressProjects }}</span>
          </div>
          <div class="metric-card">
            <span class="metric-label">风险 / 机会</span>
            <span class="metric-value">
              {{ journey.summary.riskCount }} / {{ journey.summary.opportunityCount }}
            </span>
          </div>
        </div>

        <div class="mt-4 grid gap-3 lg:grid-cols-2">
          <div
            v-for="phase in journey.phases"
            :key="phase.key"
            class="rounded-xl border p-4"
            :class="phaseClass(phase.status)"
          >
            <div class="flex items-center justify-between gap-3">
              <span class="font-semibold">{{ phase.label }}</span>
              <span class="text-xs font-medium">{{ phaseStatusLabel(phase.status) }}</span>
            </div>
            <p class="mt-2 text-sm leading-6 opacity-90">{{ phase.summary }}</p>
          </div>
        </div>

        <div class="mt-4 grid gap-3 lg:grid-cols-2">
          <button
            v-for="action in journey.actionLinks"
            :key="action.key"
            type="button"
            class="rounded-xl border border-gray-200 bg-gray-50 p-4 text-left transition hover:border-brandColor hover:bg-blue-50 dark:border-gray-700 dark:bg-gray-800 dark:hover:bg-blue-900/20"
            @click="handleJourneyAction(action)"
          >
            <div class="flex items-center justify-between gap-3">
              <span class="font-semibold text-slate-900 dark:text-slate-100">
                {{ action.label }}
              </span>
              <span class="tag" :class="toneClass(action.tone)">
                {{ action.ctaLabel || '去执行' }}
              </span>
            </div>
            <p class="mt-2 text-sm leading-6 text-gray-600 dark:text-gray-300">
              {{ action.description }}
            </p>
          </button>
        </div>

        <div
          v-if="journey.nextActions.length"
          class="mt-4 rounded-xl bg-gray-50 p-4 dark:bg-gray-800"
        >
          <p class="text-sm font-semibold text-slate-900 dark:text-slate-100">推荐下一步</p>
          <ul class="mt-2 space-y-2 text-sm text-gray-600 dark:text-gray-300">
            <li
              v-for="(action, index) in journey.nextActions"
              :key="index"
              class="flex items-start gap-2"
            >
              <span class="mt-2 h-1.5 w-1.5 rounded-full bg-brandColor"></span>
              <span>{{ action }}</span>
            </li>
          </ul>
        </div>
      </div>

      <div class="grid gap-3 xl:grid-cols-3">
        <section class="insight-section">
          <div class="section-header">
            <h2>客户偏好</h2>
            <span class="tag tag-success">{{ preferences.length }} 条</span>
          </div>
          <div v-if="preferences.length" class="space-y-3">
            <article
              v-for="(item, index) in preferences"
              :key="index"
              class="insight-item border-l-4 border-emerald-500"
            >
              <div class="flex items-center justify-between gap-3">
                <p class="font-medium text-slate-900 dark:text-slate-100">{{ item.content }}</p>
                <span class="text-xs font-semibold text-emerald-600 dark:text-emerald-300">
                  {{ Math.round((item.confidence || 0) * 100) }}%
                </span>
              </div>
              <p class="mt-1 text-xs text-gray-500 dark:text-gray-400">
                来源：{{ item.sourceDescription || item.source || '系统分析' }}
              </p>
            </article>
          </div>
          <p v-else class="empty-text">暂无偏好洞察</p>
        </section>

        <section class="insight-section">
          <div class="section-header">
            <h2>风险提示</h2>
            <span class="tag tag-warning">{{ risks.length }} 条</span>
          </div>
          <div v-if="risks.length" class="space-y-3">
            <article
              v-for="(item, index) in risks"
              :key="index"
              class="insight-item border-l-4 border-amber-500"
            >
              <div class="flex items-center justify-between gap-3">
                <p class="font-medium text-slate-900 dark:text-slate-100">{{ item.content }}</p>
                <span class="text-xs font-semibold text-amber-600 dark:text-amber-300">
                  {{ Math.round((item.confidence || 0) * 100) }}%
                </span>
              </div>
              <p class="mt-1 text-xs text-gray-500 dark:text-gray-400">
                来源：{{ item.sourceDescription || item.source || '系统分析' }}
              </p>
            </article>
          </div>
          <p v-else class="empty-text">暂无风险提示</p>
        </section>

        <section class="insight-section">
          <div class="section-header">
            <h2>商机建议</h2>
            <span class="tag tag-primary">{{ opportunities.length }} 条</span>
          </div>
          <div v-if="opportunities.length" class="space-y-3">
            <article
              v-for="(item, index) in opportunities"
              :key="index"
              class="insight-item border-l-4 border-blue-500"
            >
              <div class="flex items-center justify-between gap-3">
                <p class="font-medium text-slate-900 dark:text-slate-100">{{ item.content }}</p>
                <span class="text-xs font-semibold text-blue-600 dark:text-blue-300">
                  {{ Math.round((item.confidence || 0) * 100) }}%
                </span>
              </div>
              <p class="mt-1 text-xs text-gray-500 dark:text-gray-400">
                来源：{{ item.sourceDescription || item.source || '系统分析' }}
              </p>
            </article>
          </div>
          <p v-else class="empty-text">暂无商机建议</p>
        </section>
      </div>

      <div class="grid gap-3 lg:grid-cols-2">
        <section class="insight-section">
          <div class="section-header">
            <h2>沟通建议</h2>
          </div>
          <ul
            v-if="communicationTips.length"
            class="space-y-2 text-sm text-gray-600 dark:text-gray-300"
          >
            <li
              v-for="(tip, index) in communicationTips"
              :key="index"
              class="flex items-start gap-2"
            >
              <span class="mt-2 h-1.5 w-1.5 rounded-full bg-violet-500"></span>
              <span>{{ tip }}</span>
            </li>
          </ul>
          <p v-else class="empty-text">暂无沟通建议</p>
        </section>

        <section class="insight-section">
          <div class="section-header">
            <h2>项目模式分析</h2>
          </div>
          <div class="grid gap-3 sm:grid-cols-2 text-sm">
            <div class="data-item">
              <span class="data-label">偏好项目类型</span>
              <span class="data-value">
                {{ projectPattern.preferredProjectType || '暂无数据' }}
              </span>
            </div>
            <div class="data-item">
              <span class="data-label">平均决策周期</span>
              <span class="data-value">{{ projectPattern.avgDecisionDays || 0 }} 天</span>
            </div>
            <div class="data-item">
              <span class="data-label">预算敏感度</span>
              <span class="data-value">
                {{ budgetSensitivityLabel(projectPattern.budgetSensitivity) }}
              </span>
            </div>
            <div class="data-item">
              <span class="data-label">需求变更频率</span>
              <span class="data-value">
                {{ changeFrequencyLabel(projectPattern.changeFrequency) }}
              </span>
            </div>
            <div class="data-item">
              <span class="data-label">偏好沟通方式</span>
              <span class="data-value">
                {{ projectPattern.preferredCommunication || '暂无数据' }}
              </span>
            </div>
            <div class="data-item">
              <span class="data-label">偏好会议时间</span>
              <span class="data-value">
                {{ projectPattern.preferredMeetingTime || '暂无数据' }}
              </span>
            </div>
          </div>
        </section>
      </div>
    </template>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { getDetail, getInsights } from '@/api/client'
  import { buildClientLifecycleJourney } from './composables/helpers.js'

  const route = useRoute()
  const router = useRouter()

  const loading = ref(false)
  const insights = ref(null)
  const clientDetail = ref(null)

  const clientId = computed(() => route.params.id)
  const journey = computed(() =>
    buildClientLifecycleJourney(clientDetail.value, insights.value, { clientId: clientId.value })
  )
  const preferences = computed(() => insights.value?.preferences || [])
  const risks = computed(() => insights.value?.risks || [])
  const opportunities = computed(() => insights.value?.opportunities || [])
  const communicationTips = computed(() => insights.value?.communicationTips || [])
  const projectPattern = computed(() => insights.value?.projectPattern || {})

  const loadInsights = async () => {
    loading.value = true
    try {
      const [insightsData, detailData] = await Promise.all([
        getInsights(clientId.value),
        getDetail(clientId.value),
      ])
      insights.value = insightsData
      clientDetail.value = detailData
    } catch (error) {
      console.error('加载客户洞察失败', error)
      window.$toast?.error('加载客户洞察失败')
    } finally {
      loading.value = false
    }
  }

  const goBack = () => {
    router.push(`/clients/${clientId.value}`)
  }

  const handleRefresh = async () => {
    await loadInsights()
    window.$toast?.success('分析已刷新')
  }

  const handleJourneyAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  const toneClass = tone => {
    const map = {
      primary: 'tag-primary',
      success: 'tag-success',
      warning: 'tag-warning',
      info: 'tag-neutral',
    }
    return map[tone] || 'tag-neutral'
  }

  const phaseClass = status => {
    const map = {
      done: 'border-green-200 bg-green-50 text-green-700 dark:border-green-900/40 dark:bg-green-900/20 dark:text-green-200',
      current:
        'border-blue-200 bg-blue-50 text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200',
      pending:
        'border-gray-200 bg-gray-50 text-gray-600 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-200',
    }
    return map[status] || map.pending
  }

  const phaseStatusLabel = status => {
    const map = {
      done: '已完成',
      current: '当前',
      pending: '待推进',
    }
    return map[status] || '待推进'
  }

  const budgetSensitivityLabel = sensitivity => {
    const map = {
      high: '高',
      medium: '中',
      low: '低',
    }
    return map[sensitivity] || '未知'
  }

  const changeFrequencyLabel = frequency => {
    const map = {
      high: '频繁',
      medium: '中等',
      low: '较少',
    }
    return map[frequency] || '未知'
  }

  onMounted(() => {
    loadInsights()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60;
  }

  .tag {
    @apply inline-flex items-center rounded-full px-2.5 py-1 text-xs font-medium;
  }

  .tag-primary {
    @apply bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-200;
  }

  .tag-success {
    @apply bg-emerald-100 text-emerald-700 dark:bg-emerald-900/30 dark:text-emerald-200;
  }

  .tag-warning {
    @apply bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-200;
  }

  .tag-neutral {
    @apply bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200;
  }

  .metric-card {
    @apply flex flex-col gap-2 rounded-xl border border-gray-200 bg-gray-50 p-4 dark:border-gray-700 dark:bg-gray-800;
  }

  .metric-label {
    @apply text-xs text-gray-500 dark:text-gray-400;
  }

  .metric-value {
    @apply text-xl font-semibold text-slate-900 dark:text-slate-100;
  }

  .insight-section {
    @apply rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900;
  }

  .section-header {
    @apply mb-3 flex items-center justify-between gap-3;
  }

  .section-header h2 {
    @apply text-base font-semibold text-slate-900 dark:text-slate-100;
  }

  .insight-item {
    @apply rounded-lg bg-gray-50 p-4 dark:bg-gray-800;
  }

  .empty-text {
    @apply text-sm text-gray-500 dark:text-gray-400;
  }

  .data-item {
    @apply rounded-lg bg-gray-50 p-3 dark:bg-gray-800;
  }

  .data-label {
    @apply block text-xs text-gray-500 dark:text-gray-400;
  }

  .data-value {
    @apply mt-1 block font-medium text-slate-900 dark:text-slate-100;
  }
</style>
