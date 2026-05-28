<template>
  <section
    class="space-y-4"
    :aria-busy="loading ? 'true' : 'false'"
    aria-live="polite"
    aria-label="总体统计"
  >
    <h2 class="sr-only">总体统计概览</h2>

    <div
      v-if="loading"
      class="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 lg:gap-8"
      role="status"
      aria-label="总体统计加载中"
    >
      <div v-for="i in 6" :key="i" class="animate-pulse">
        <div class="h-28 rounded-3xl bg-gray-100 dark:bg-gray-800"></div>
      </div>
    </div>

    <div
      v-else-if="error"
      class="rounded-3xl bg-white p-8 shadow-lg shadow-gray-200/50 dark:bg-gray-900 dark:shadow-none"
      role="alert"
      aria-live="assertive"
    >
      <div class="py-8 text-center text-gray-400">
        <p>加载总体统计失败</p>
        <button
          class="mt-2 rounded px-2 py-1 text-sm text-indigo-600 transition-colors hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-300 focus-visible:ring-offset-2 dark:text-indigo-400 dark:focus-visible:ring-offset-gray-900"
          aria-label="重新加载总体统计"
          @click="loadStats"
        >
          重试
        </button>
      </div>
    </div>

    <div v-else class="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 lg:gap-8">
      <!-- 平均线索价值 -->
      <StatCard
        title="平均线索价值"
        :value="formatCurrency(stats.averageLeadValue.total)"
        :progress="stats.averageLeadValue.progress"
      />

      <!-- 总线索数 -->
      <StatCard
        title="总线索数"
        :value="stats.totalLeads.total"
        :progress="stats.totalLeads.progress"
      />

      <!-- 平均每日线索 -->
      <StatCard
        title="平均每日线索"
        :value="stats.averageLeadsPerDay.total.toFixed(2)"
        :progress="stats.averageLeadsPerDay.progress"
      />

      <!-- 总报价数 -->
      <StatCard
        title="总报价数"
        :value="stats.totalQuotations.total"
        :progress="stats.totalQuotations.progress"
      />

      <!-- 总客户数 -->
      <StatCard
        title="总客户数"
        :value="stats.totalPersons.total"
        :progress="stats.totalPersons.progress"
      />

      <!-- 总组织数 -->
      <StatCard
        title="总组织数"
        :value="stats.totalOrganizations.total"
        :progress="stats.totalOrganizations.progress"
      />
    </div>
  </section>
</template>

<script setup>
  import { ref, watch } from 'vue'
  import StatCard from './StatCard.vue'
  import { formatCurrency } from '@/utils/formatters'
  import { getOverallStats } from '@/api/dashboard'

  const props = defineProps({
    filters: {
      type: Object,
      required: true,
    },
  })

  const loading = ref(true)
  const error = ref(false)
  const stats = ref({
    averageLeadValue: { total: 0, progress: 0 },
    totalLeads: { total: 0, progress: 0 },
    averageLeadsPerDay: { total: 0, progress: 0 },
    totalQuotations: { total: 0, progress: 0 },
    totalPersons: { total: 0, progress: 0 },
    totalOrganizations: { total: 0, progress: 0 },
  })

  const loadStats = async () => {
    loading.value = true
    error.value = false
    try {
      const response = await getOverallStats(props.filters)
      const d = response || {}
      const safe = v => (v && typeof v === 'object' ? v : { total: v ?? 0, progress: 0 })
      stats.value = {
        averageLeadValue: safe(d.averageLeadValue),
        totalLeads: safe(d.totalLeads),
        averageLeadsPerDay: safe(d.averageLeadsPerDay),
        totalQuotations: safe(d.totalQuotations),
        totalPersons: safe(d.totalPersons),
        totalOrganizations: safe(d.totalOrganizations),
      }
    } catch (err) {
      console.error('加载总体统计失败', err)
      window.$toast.error('加载总体统计失败')
      error.value = true
    } finally {
      loading.value = false
    }
  }

  watch(() => `${props.filters.startDate}|${props.filters.endDate}`, loadStats, { immediate: true })
</script>
