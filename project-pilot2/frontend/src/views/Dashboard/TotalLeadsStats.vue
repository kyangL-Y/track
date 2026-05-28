<template>
  <div
    class="rounded-3xl bg-white p-8 shadow-lg shadow-gray-200/50 transition-shadow duration-300 hover:shadow-xl dark:bg-gray-900 dark:shadow-none dark:hover:shadow-gray-950/50"
  >
    <p class="mb-6 text-sm font-medium uppercase tracking-wider text-gray-500 dark:text-gray-400">
      线索统计
    </p>

    <div v-if="loading" class="h-64 animate-pulse rounded-2xl bg-gray-100 dark:bg-gray-800"></div>

    <div v-else-if="error" class="py-8 text-center text-gray-400">
      <p>加载线索统计失败</p>
      <button
        class="mt-2 text-sm text-indigo-600 hover:underline dark:text-indigo-400"
        @click="loadStats"
      >
        重试
      </button>
    </div>

    <div v-else-if="!stats.all.length" class="py-8 text-center text-gray-400">暂无数据</div>

    <div v-else>
      <BarChart :labels="chartLabels" :datasets="chartDatasets" height="250px" />

      <div class="mt-6 flex justify-center gap-8">
        <div class="flex items-center gap-2">
          <span class="h-3 w-3 rounded-sm bg-[#8979FF]"></span>
          <p class="text-sm text-gray-600 dark:text-gray-400">总数</p>
        </div>
        <div class="flex items-center gap-2">
          <span class="h-3 w-3 rounded-sm bg-[#63CFE5]"></span>
          <p class="text-sm text-gray-600 dark:text-gray-400">赢单</p>
        </div>
        <div class="flex items-center gap-2">
          <span class="h-3 w-3 rounded-sm bg-[#FFA8A1]"></span>
          <p class="text-sm text-gray-600 dark:text-gray-400">输单</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, watch, computed } from 'vue'
  import BarChart from '@/components/Chart/BarChart.vue'
  import { getLeadsStats } from '@/api/dashboard'

  const props = defineProps({
    filters: { type: Object, required: true },
  })

  const loading = ref(true)
  const error = ref(false)
  const stats = ref({ all: [], won: [], lost: [] })

  const chartLabels = computed(() => stats.value.all.map(item => item.label))
  const chartDatasets = computed(() => [
    {
      label: '总数',
      data: stats.value.all.map(item => item.count),
      barThickness: 24,
      backgroundColor: '#8979FF',
      borderWidth: 0,
    },
    {
      label: '赢单',
      data: stats.value.won.map(item => item.count),
      barThickness: 24,
      backgroundColor: '#63CFE5',
      borderWidth: 0,
    },
    {
      label: '输单',
      data: stats.value.lost.map(item => item.count),
      barThickness: 24,
      backgroundColor: '#FFA8A1',
      borderWidth: 0,
    },
  ])

  const loadStats = async () => {
    loading.value = true
    error.value = false
    try {
      const response = await getLeadsStats(props.filters)
      stats.value = response || { all: [], won: [], lost: [] }
    } catch (err) {
      console.error('加载线索统计失败', err)
      window.$toast.error('加载线索统计失败')
      error.value = true
    } finally {
      loading.value = false
    }
  }

  watch(() => `${props.filters.startDate}|${props.filters.endDate}`, loadStats, { immediate: true })
</script>
