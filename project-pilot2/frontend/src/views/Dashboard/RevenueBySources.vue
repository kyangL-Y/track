<template>
  <div
    class="rounded-3xl bg-white p-8 shadow-lg shadow-gray-200/50 transition-shadow duration-300 hover:shadow-xl dark:bg-gray-900 dark:shadow-none dark:hover:shadow-gray-950/50"
  >
    <p class="mb-6 text-sm font-medium uppercase tracking-wider text-gray-500 dark:text-gray-400">
      按来源分类的营收
    </p>

    <div v-if="loading" class="h-48 animate-pulse rounded-2xl bg-gray-100 dark:bg-gray-800"></div>

    <div v-else-if="error" class="py-8 text-center text-gray-400">
      <p>加载失败</p>
      <button
        class="mt-2 text-sm text-indigo-600 hover:underline dark:text-indigo-400"
        @click="loadStats"
      >
        重试
      </button>
    </div>

    <div v-else-if="!sources.length" class="py-8 text-center text-gray-400">暂无数据</div>

    <div v-else>
      <DoughnutChart
        :labels="chartLabels"
        :data="chartData"
        :background-color="colors"
        height="200px"
      />

      <div class="mt-6 space-y-3">
        <div
          v-for="(source, index) in sources"
          :key="source.source"
          class="flex items-center justify-between"
        >
          <div class="flex items-center gap-3">
            <span
              class="h-3 w-3 shrink-0 rounded-full"
              :style="{ backgroundColor: colors[index] }"
            ></span>
            <p class="text-sm text-gray-600 dark:text-gray-300">{{ source.source }}</p>
          </div>
          <p class="text-sm font-semibold text-gray-800 dark:text-white">
            {{ formatCurrency(source.revenue) }}
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, watch, computed } from 'vue'
  import DoughnutChart from '@/components/Chart/DoughnutChart.vue'
  import { formatCurrency } from '@/utils/formatters'
  import { getRevenueBySources } from '@/api/dashboard'

  const props = defineProps({
    filters: { type: Object, required: true },
  })

  const loading = ref(true)
  const error = ref(false)
  const sources = ref([])
  const colors = ['#8979FF', '#63CFE5', '#FFA8A1', '#FFD66B', '#A8E6CF']

  const chartLabels = computed(() => sources.value.map(s => s.source))
  const chartData = computed(() => sources.value.map(s => s.revenue))

  const loadStats = async () => {
    loading.value = true
    error.value = false
    try {
      const response = await getRevenueBySources(props.filters)
      sources.value = (response || []).filter(s => s.revenue > 0)
    } catch (err) {
      console.error('加载来源营收失败', err)
      window.$toast.error('加载来源营收失败')
      error.value = true
      sources.value = []
    } finally {
      loading.value = false
    }
  }

  watch(() => `${props.filters.startDate}|${props.filters.endDate}`, loadStats, { immediate: true })
</script>
