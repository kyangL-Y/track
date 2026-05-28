<template>
  <div
    v-if="loading"
    class="rounded-3xl bg-white p-8 shadow-lg shadow-gray-200/50 dark:bg-gray-900 dark:shadow-none"
  >
    <div class="flex animate-pulse gap-8">
      <div class="flex-1 space-y-4">
        <div class="h-24 rounded-2xl bg-gray-100 dark:bg-gray-800"></div>
        <div class="h-24 rounded-2xl bg-gray-100 dark:bg-gray-800"></div>
      </div>
      <div class="h-48 flex-1 rounded-2xl bg-gray-100 dark:bg-gray-800"></div>
    </div>
  </div>

  <div
    v-else-if="error"
    class="rounded-3xl bg-white p-8 shadow-lg shadow-gray-200/50 dark:bg-gray-900 dark:shadow-none"
  >
    <div class="py-8 text-center text-gray-400">
      <p>加载营收统计失败</p>
      <button
        class="mt-2 text-sm text-indigo-600 hover:underline dark:text-indigo-400"
        @click="loadStats"
      >
        重试
      </button>
    </div>
  </div>

  <div
    v-else
    class="rounded-3xl bg-white p-8 shadow-lg shadow-gray-200/50 transition-shadow duration-300 hover:shadow-xl dark:bg-gray-900 dark:shadow-none dark:hover:shadow-gray-950/50"
  >
    <div class="flex gap-8 max-md:flex-wrap">
      <!-- 营收卡片 -->
      <div class="flex gap-4 max-md:flex-wrap md:flex-col">
        <!-- 赢单营收 -->
        <div
          class="flex flex-col gap-3 rounded-2xl bg-green-50 px-6 py-6 dark:bg-green-900/20 max-sm:w-full"
        >
          <p
            class="text-sm font-medium uppercase tracking-wider text-green-600 dark:text-green-400"
          >
            赢单营收
          </p>
          <div class="flex flex-wrap items-end gap-3">
            <p class="text-3xl font-bold text-green-700 dark:text-green-300">
              {{ formatCurrency(stats.wonRevenue.total) }}
            </p>
            <div
              class="flex items-center gap-1 rounded-full bg-green-100 px-2.5 py-1 dark:bg-green-800/40"
            >
              <span
                class="text-sm font-semibold"
                :class="
                  stats.wonRevenue.progress >= 0
                    ? 'icon-stats-up text-green-600 dark:text-green-400'
                    : 'icon-stats-down text-red-600 dark:text-red-400'
                "
              ></span>
              <p
                class="text-sm font-semibold"
                :class="
                  stats.wonRevenue.progress >= 0
                    ? 'text-green-600 dark:text-green-400'
                    : 'text-red-600 dark:text-red-400'
                "
              >
                {{ Math.abs(stats.wonRevenue.progress).toFixed(2) }}%
              </p>
            </div>
          </div>
        </div>

        <!-- 输单营收 -->
        <div
          class="flex flex-col gap-3 rounded-2xl bg-red-50 px-6 py-6 dark:bg-red-900/20 max-sm:w-full"
        >
          <p class="text-sm font-medium uppercase tracking-wider text-red-600 dark:text-red-400">
            输单营收
          </p>
          <div class="flex flex-wrap items-end gap-3">
            <p class="text-3xl font-bold text-red-700 dark:text-red-300">
              {{ formatCurrency(stats.lostRevenue.total) }}
            </p>
            <div
              class="flex items-center gap-1 rounded-full bg-red-100 px-2.5 py-1 dark:bg-red-800/40"
            >
              <span
                class="text-sm font-semibold"
                :class="
                  stats.lostRevenue.progress >= 0
                    ? 'icon-stats-up text-green-600 dark:text-green-400'
                    : 'icon-stats-down text-red-600 dark:text-red-400'
                "
              ></span>
              <p
                class="text-sm font-semibold"
                :class="
                  stats.lostRevenue.progress >= 0
                    ? 'text-green-600 dark:text-green-400'
                    : 'text-red-600 dark:text-red-400'
                "
              >
                {{ Math.abs(stats.lostRevenue.progress).toFixed(2) }}%
              </p>
            </div>
          </div>
        </div>
      </div>

      <!-- 柱状图 -->
      <div
        class="flex w-full max-w-full flex-col gap-6 rounded-2xl bg-gray-50 p-6 dark:bg-gray-800/50"
      >
        <BarChart
          :labels="['赢单营收', '输单营收']"
          :datasets="chartDatasets"
          :options="chartOptions"
          height="150px"
        />

        <div class="flex justify-center gap-6">
          <div class="flex items-center gap-2">
            <span class="h-3 w-3 rounded-sm bg-green-500"></span>
            <p class="text-xs font-medium text-gray-600 dark:text-gray-400">赢单营收</p>
          </div>
          <div class="flex items-center gap-2">
            <span class="h-3 w-3 rounded-sm bg-red-500"></span>
            <p class="text-xs font-medium text-gray-600 dark:text-gray-400">输单营收</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, watch, computed } from 'vue'
  import BarChart from '@/components/Chart/BarChart.vue'
  import { formatCurrency as _formatCurrency } from '@/utils/formatters'
  import { getRevenueStats } from '@/api/dashboard'

  const formatCurrency = amount => _formatCurrency(amount, { decimals: true })

  const props = defineProps({
    filters: {
      type: Object,
      required: true,
    },
  })

  const loading = ref(true)
  const error = ref(false)
  const stats = ref({
    wonRevenue: { total: 0, progress: 0 },
    lostRevenue: { total: 0, progress: 0 },
  })

  const chartDatasets = computed(() => [
    {
      axis: 'y',
      data: [stats.value.wonRevenue.total, stats.value.lostRevenue.total],
      backgroundColor: ['#22c55e', '#ef4444'],
      borderWidth: 0,
      borderRadius: 8,
      barPercentage: 0.8,
      categoryPercentage: 0.7,
    },
  ])

  const chartOptions = {
    indexAxis: 'y',
    plugins: {
      legend: { display: false },
    },
    scales: {
      x: {
        beginAtZero: true,
        grid: { display: true, color: 'rgba(0, 0, 0, 0.05)' },
      },
      y: {
        beginAtZero: true,
        ticks: { display: false },
        grid: { display: false },
      },
    },
  }

  const loadStats = async () => {
    loading.value = true
    error.value = false
    try {
      const response = await getRevenueStats(props.filters)
      stats.value = response || {
        wonRevenue: { total: 0, progress: 0 },
        lostRevenue: { total: 0, progress: 0 },
      }
    } catch (err) {
      console.error('加载营收统计失败', err)
      window.$toast.error('加载营收统计失败')
      error.value = true
    } finally {
      loading.value = false
    }
  }

  watch(() => `${props.filters.startDate}|${props.filters.endDate}`, loadStats, { immediate: true })
</script>
