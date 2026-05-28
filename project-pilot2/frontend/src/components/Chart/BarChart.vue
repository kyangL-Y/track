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
  import {
    Chart,
    BarController,
    BarElement,
    CategoryScale,
    LinearScale,
    Tooltip,
    Legend,
  } from 'chart.js'
  Chart.register(BarController, BarElement, CategoryScale, LinearScale, Tooltip, Legend)

  const props = defineProps({
    labels: {
      type: Array,
      required: true,
    },
    datasets: {
      type: Array,
      required: true,
    },
    options: {
      type: Object,
      default: () => ({}),
    },
    height: {
      type: String,
      default: '300px',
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
    scales: {
      y: {
        beginAtZero: true,
        grid: {
          display: true,
          color: 'rgba(0, 0, 0, 0.04)',
          drawBorder: false,
        },
        ticks: {
          padding: 8,
          color: '#9ca3af',
        },
      },
      x: {
        grid: {
          display: false,
        },
        ticks: {
          padding: 8,
          color: '#9ca3af',
        },
      },
    },
    elements: {
      bar: {
        borderRadius: 8,
        borderSkipped: false,
      },
    },
  }

  const createChart = () => {
    const canvas = document.getElementById(chartId.value)
    if (!canvas) return

    if (chartInstance) {
      chartInstance.destroy()
    }

    const ctx = canvas.getContext('2d')
    chartInstance = new Chart(ctx, {
      type: 'bar',
      data: {
        labels: props.labels,
        datasets: props.datasets,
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
    () => [props.labels, props.datasets],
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
