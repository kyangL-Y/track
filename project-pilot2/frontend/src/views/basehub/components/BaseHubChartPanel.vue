<template>
  <section class="basehub-card chart-panel">
    <header class="chart-header">
      <div>
        <strong>图表视图</strong>
        <p>{{ headerDescription }}</p>
      </div>
      <span>{{ viewState?.visibleRows || 0 }} 条</span>
    </header>

    <p v-if="error" class="chart-error">{{ error }}</p>

    <div v-if="loading" class="chart-loading">图表数据加载中...</div>
    <div v-else-if="!hasPoints" class="chart-empty">暂无可绘制数据，请调整维度或筛选条件。</div>
    <div v-else class="chart-content">
      <div class="chart-canvas-wrap">
        <canvas ref="canvasRef"></canvas>
      </div>
      <ul class="chart-legend">
        <li v-for="(point, index) in topPoints" :key="`${point.label}-${index}`">
          <span class="legend-color" :style="{ background: resolveColor(index) }"></span>
          <span class="legend-label">{{ point.label }}</span>
          <strong class="legend-value">{{ formatNumber(point.value) }}</strong>
        </li>
      </ul>
    </div>
  </section>
</template>

<script setup>
  import { Chart } from 'chart.js/auto'
  import { computed, onBeforeUnmount, ref, watch } from 'vue'

  const props = defineProps({
    viewState: {
      type: Object,
      default: () => ({}),
    },
    loading: {
      type: Boolean,
      default: false,
    },
    error: {
      type: String,
      default: '',
    },
  })

  const canvasRef = ref(null)
  let chartInstance = null

  const points = computed(() =>
    Array.isArray(props.viewState?.points) ? props.viewState.points : []
  )
  const hasPoints = computed(() => points.value.length > 0)
  const topPoints = computed(() => points.value.slice(0, 8))
  const headerDescription = computed(() => {
    const dimension = props.viewState?.dimensionFieldName || '记录维度'
    const metric =
      props.viewState?.aggregation === 'count'
        ? '计数'
        : `${props.viewState?.aggregation || 'sum'} ${props.viewState?.metricFieldName || ''}`.trim()
    return `${dimension} · ${metric}`
  })

  watch(
    () => [
      props.loading,
      props.viewState?.chartType,
      props.viewState?.labels,
      props.viewState?.values,
    ],
    () => {
      renderChart()
    },
    { immediate: true, deep: true }
  )

  onBeforeUnmount(() => {
    destroyChart()
  })

  function renderChart() {
    if (props.loading || !canvasRef.value) return
    destroyChart()
    if (!hasPoints.value) return

    const chartType = resolveChartType(props.viewState?.chartType)
    const labels = points.value.map(point => point.label)
    const values = points.value.map(point => Number(point.value || 0))
    const backgroundColor = labels.map((_, index) => resolveColor(index, 0.35))
    const borderColor = labels.map((_, index) => resolveColor(index, 0.95))
    const borderWidth = chartType === 'line' ? 3 : 1

    chartInstance = new Chart(canvasRef.value, {
      type: chartType,
      data: {
        labels,
        datasets: [
          {
            label: headerDescription.value,
            data: values,
            backgroundColor,
            borderColor,
            borderWidth,
            fill: chartType !== 'line',
            tension: chartType === 'line' ? 0.3 : 0,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            display: chartType === 'pie' || chartType === 'doughnut',
            position: 'bottom',
          },
          tooltip: {
            callbacks: {
              label(context) {
                return `${context.label}: ${formatNumber(context.parsed)}`
              },
            },
          },
        },
        scales:
          chartType === 'pie' || chartType === 'doughnut'
            ? {}
            : {
                y: {
                  ticks: {
                    callback(value) {
                      return formatNumber(value)
                    },
                  },
                },
              },
      },
    })
  }

  function destroyChart() {
    if (chartInstance) {
      chartInstance.destroy()
      chartInstance = null
    }
  }

  function resolveChartType(type) {
    const normalized = String(type || '').toLowerCase()
    if (['bar', 'line', 'pie', 'doughnut'].includes(normalized)) {
      return normalized
    }
    return 'bar'
  }

  function resolveColor(index, alpha = 1) {
    const palette = [
      [37, 99, 235],
      [15, 118, 110],
      [234, 88, 12],
      [168, 85, 247],
      [220, 38, 38],
      [59, 130, 246],
      [14, 116, 144],
      [202, 138, 4],
      [217, 70, 239],
      [22, 163, 74],
    ]
    const [r, g, b] = palette[index % palette.length]
    return `rgba(${r}, ${g}, ${b}, ${alpha})`
  }

  function formatNumber(value) {
    const numeric = Number(value)
    if (!Number.isFinite(numeric)) return '0'
    return numeric.toLocaleString('zh-CN', {
      maximumFractionDigits: numeric % 1 === 0 ? 0 : 2,
    })
  }
</script>

<style scoped>
  .basehub-card {
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 18px 40px -26px rgba(15, 23, 42, 0.4);
    backdrop-filter: blur(12px);
    padding: 16px;
  }

  .chart-panel {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .chart-header {
    display: flex;
    justify-content: space-between;
    gap: 12px;
  }

  .chart-header strong {
    color: #0f172a;
    font-size: 15px;
  }

  .chart-header p {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
  }

  .chart-header span {
    color: #64748b;
    font-size: 12px;
  }

  .chart-loading,
  .chart-empty {
    border: 1px dashed rgba(148, 163, 184, 0.45);
    border-radius: 14px;
    background: rgba(248, 250, 252, 0.8);
    color: #64748b;
    font-size: 13px;
    padding: 16px;
  }

  .chart-error {
    margin: 0;
    color: #b91c1c;
    font-size: 13px;
  }

  .chart-content {
    display: grid;
    grid-template-columns: 1.7fr 1fr;
    gap: 14px;
    min-height: 320px;
  }

  .chart-canvas-wrap {
    border: 1px solid rgba(226, 232, 240, 0.95);
    border-radius: 14px;
    background: #fff;
    padding: 12px;
    min-height: 300px;
    position: relative;
  }

  .chart-canvas-wrap canvas {
    width: 100%;
    height: 100%;
  }

  .chart-legend {
    list-style: none;
    margin: 0;
    padding: 0;
    border: 1px solid rgba(226, 232, 240, 0.95);
    border-radius: 14px;
    background: #fff;
    overflow: auto;
  }

  .chart-legend li {
    display: grid;
    grid-template-columns: auto 1fr auto;
    align-items: center;
    gap: 8px;
    padding: 10px 12px;
    border-bottom: 1px solid rgba(241, 245, 249, 0.95);
  }

  .chart-legend li:last-child {
    border-bottom: none;
  }

  .legend-color {
    width: 10px;
    height: 10px;
    border-radius: 999px;
  }

  .legend-label {
    color: #475569;
    font-size: 12px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .legend-value {
    color: #0f172a;
    font-size: 12px;
    font-weight: 700;
  }

  @media (max-width: 980px) {
    .chart-content {
      grid-template-columns: 1fr;
    }

    .chart-canvas-wrap {
      min-height: 260px;
    }
  }
</style>
