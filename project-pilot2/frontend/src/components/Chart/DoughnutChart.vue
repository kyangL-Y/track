<template>
  <div
    class="relative w-full rounded-2xl bg-white p-4 shadow-lg shadow-gray-200/50 dark:bg-gray-900 dark:shadow-gray-900/30"
    :style="{ minHeight: height }"
  >
    <canvas :id="chartId"></canvas>
  </div>
</template>

<script setup>
  import { ref, onMounted, watch, onBeforeUnmount } from 'vue'
  import { Chart, DoughnutController, ArcElement, Tooltip, Legend } from 'chart.js'
  Chart.register(DoughnutController, ArcElement, Tooltip, Legend)

  const props = defineProps({
    labels: {
      type: Array,
      required: true,
    },
    data: {
      type: Array,
      required: true,
    },
    backgroundColor: {
      type: Array,
      default: () => ['#8979FF', '#63CFE5', '#FFA8A1', '#FFD66B', '#A8E6CF', '#FF8B94'],
    },
    options: {
      type: Object,
      default: () => ({}),
    },
    height: {
      type: String,
      default: '200px',
    },
  })

  const chartId = ref(`chart-${Math.random().toString(36).substr(2, 9)}`)
  let chartInstance = null

  const defaultOptions = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: {
        display: false,
      },
      tooltip: {
        backgroundColor: 'rgba(17, 24, 39, 0.9)',
        titleColor: '#fff',
        bodyColor: '#e5e7eb',
        borderColor: 'rgba(255, 255, 255, 0.1)',
        borderWidth: 1,
        cornerRadius: 12,
        padding: 12,
      },
    },
    cutout: '65%',
  }

  const createChart = () => {
    const canvas = document.getElementById(chartId.value)
    if (!canvas) return

    if (chartInstance) {
      chartInstance.destroy()
    }

    const ctx = canvas.getContext('2d')
    chartInstance = new Chart(ctx, {
      type: 'doughnut',
      data: {
        labels: props.labels,
        datasets: [
          {
            data: props.data,
            backgroundColor: props.backgroundColor,
            borderWidth: 0,
          },
        ],
      },
      options: {
        ...defaultOptions,
        ...props.options,
      },
    })
  }

  onMounted(() => {
    createChart()
  })

  watch(
    () => [props.labels, props.data],
    () => {
      createChart()
    },
    { deep: true }
  )

  onBeforeUnmount(() => {
    if (chartInstance) {
      chartInstance.destroy()
    }
  })
</script>
