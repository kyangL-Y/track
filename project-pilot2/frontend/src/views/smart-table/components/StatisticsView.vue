<template>
  <div class="statistics-view">
    <!-- 统计卡片区 -->
    <div class="stat-cards">
      <div v-for="(stat, index) in statCards" :key="index" class="stat-card">
        <div class="stat-header">
          <span class="stat-label">{{ stat.label }}</span>
          <div
            v-if="stat.trend != null"
            :class="['stat-trend', stat.trend >= 0 ? 'trend-up' : 'trend-down']"
          >
            <i :class="stat.trend >= 0 ? 'fas fa-arrow-up' : 'fas fa-arrow-down'"></i>
            {{ Math.abs(stat.trend) }}%
          </div>
        </div>
        <div class="stat-value">{{ formatStatValue(stat.value, stat.format) }}</div>
        <div v-if="stat.description" class="stat-description">{{ stat.description }}</div>
      </div>
    </div>

    <!-- 图表区域 -->
    <div class="chart-section">
      <div class="chart-grid">
        <div
          v-for="(chart, index) in charts"
          :key="index"
          class="chart-card"
          :style="getChartSpan(chart)"
        >
          <div class="chart-card-header">
            <h3 class="chart-title">{{ chart.title }}</h3>
            <div class="chart-actions">
              <button
                v-for="type in chartTypeOptions"
                :key="type.value"
                :class="['chart-type-btn', { active: chart.chartType === type.value }]"
                :title="type.label"
                @click="chart.chartType = type.value"
              >
                <i :class="type.icon"></i>
              </button>
            </div>
          </div>
          <div class="chart-body">
            <!-- 柱状图 -->
            <div v-if="chart.chartType === 'bar'" class="bar-chart">
              <div v-for="(item, i) in chart.data" :key="i" class="bar-item">
                <div class="bar-label">{{ item.label }}</div>
                <div class="bar-track">
                  <div
                    class="bar-fill"
                    :style="{
                      width: getBarWidth(item.value, chart.data) + '%',
                      background: feishuColors[i % feishuColors.length],
                    }"
                  ></div>
                </div>
                <div class="bar-value">{{ item.value }}</div>
              </div>
            </div>

            <!-- 饼图（简化版） -->
            <div v-else-if="chart.chartType === 'pie'" class="pie-chart">
              <div class="pie-visual">
                <svg viewBox="0 0 100 100" class="pie-svg">
                  <circle
                    v-for="(segment, i) in getPieSegments(chart.data)"
                    :key="i"
                    cx="50"
                    cy="50"
                    r="40"
                    fill="transparent"
                    :stroke="feishuColors[i % feishuColors.length]"
                    stroke-width="20"
                    :stroke-dasharray="segment.dashArray"
                    :stroke-dashoffset="segment.offset"
                    :transform="'rotate(-90 50 50)'"
                  />
                </svg>
              </div>
              <div class="pie-legend">
                <div v-for="(item, i) in chart.data" :key="i" class="legend-item">
                  <span
                    class="legend-dot"
                    :style="{ background: feishuColors[i % feishuColors.length] }"
                  ></span>
                  <span class="legend-label">{{ item.label }}</span>
                  <span class="legend-value">{{ item.value }}</span>
                </div>
              </div>
            </div>

            <!-- 折线图占位 -->
            <div v-else-if="chart.chartType === 'line'" class="line-chart-placeholder">
              <i class="fas fa-chart-line"></i>
              <span>折线图区域</span>
            </div>

            <!-- 空状态 -->
            <div v-if="!chart.data || chart.data.length === 0" class="chart-empty">
              <i class="fas fa-chart-bar"></i>
              <span>暂无数据</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref } from 'vue'

  defineProps({
    statCards: {
      type: Array,
      default: () => [
        { label: '总记录数', value: 0, format: 'number', trend: null, description: '' },
      ],
    },
    charts: {
      type: Array,
      default: () => [],
    },
  })

  // 飞书色板
  const feishuColors = [
    '#3370FF',
    '#34C724',
    '#FF7D00',
    '#F54A45',
    '#6B3FC2',
    '#0E7A8A',
    '#245BDB',
    '#1F8C1F',
    '#CC7A00',
    '#CC3833',
    '#4040BF',
    '#CC2266',
  ]

  const chartTypeOptions = [
    { value: 'bar', label: '柱状图', icon: 'fas fa-chart-bar' },
    { value: 'pie', label: '饼图', icon: 'fas fa-chart-pie' },
    { value: 'line', label: '折线图', icon: 'fas fa-chart-line' },
  ]

  function formatStatValue(value, format) {
    if (value == null) return '--'
    if (format === 'currency') return `¥${Number(value).toLocaleString()}`
    if (format === 'percent') return `${value}%`
    return Number(value).toLocaleString()
  }

  function getChartSpan(chart) {
    return chart.span === 2 ? { gridColumn: 'span 2' } : {}
  }

  function getBarWidth(value, data) {
    const max = Math.max(...data.map(d => d.value), 1)
    return (value / max) * 100
  }

  function getPieSegments(data) {
    if (!data || data.length === 0) return []
    const total = data.reduce((sum, d) => sum + d.value, 0)
    if (total === 0) return []
    const circumference = 2 * Math.PI * 40
    let accumulated = 0
    return data.map(d => {
      const ratio = d.value / total
      const segment = {
        dashArray: `${circumference * ratio} ${circumference * (1 - ratio)}`,
        offset: -circumference * accumulated,
      }
      accumulated += ratio
      return segment
    })
  }
</script>

<style scoped>
  .statistics-view {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--st-bg-body);
    border-radius: var(--st-radius-lg);
    overflow-y: auto;
    padding: var(--st-space-4);
    gap: var(--st-space-4);
  }

  /* ── 统计卡片 ── */
  .stat-cards {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
    gap: var(--st-space-4);
  }

  .stat-card {
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    padding: var(--st-space-4);
    box-shadow: var(--st-shadow-sm);
    transition: box-shadow var(--st-transition-normal);
  }

  .stat-card:hover {
    box-shadow: var(--st-shadow-md);
  }

  .stat-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: var(--st-space-2);
  }

  .stat-label {
    font-size: var(--st-text-sm);
    color: var(--st-text-muted);
    font-weight: var(--st-font-weight-medium);
  }

  .stat-trend {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    font-size: var(--st-text-xs);
    font-weight: var(--st-font-weight-medium);
    padding: 1px var(--st-space-1);
    border-radius: var(--st-radius-xs);
  }

  .trend-up {
    color: var(--st-success);
    background: var(--st-tag-green-bg);
  }

  .trend-down {
    color: var(--st-danger);
    background: var(--st-tag-red-bg);
  }

  .stat-value {
    font-size: var(--st-text-2xl);
    font-weight: var(--st-font-weight-bold);
    color: var(--st-text-primary);
    line-height: var(--st-line-height-tight);
  }

  .stat-description {
    font-size: var(--st-text-sm);
    color: var(--st-text-muted);
    margin-top: var(--st-space-1);
  }

  /* ── 图表区 ── */
  .chart-section {
    flex: 1;
  }

  .chart-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
    gap: var(--st-space-4);
  }

  .chart-card {
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    box-shadow: var(--st-shadow-sm);
    overflow: hidden;
    transition: box-shadow var(--st-transition-normal);
  }

  .chart-card:hover {
    box-shadow: var(--st-shadow-md);
  }

  .chart-card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-3) var(--st-space-4);
    border-bottom: 1px solid var(--st-border-light);
  }

  .chart-title {
    margin: 0;
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
  }

  .chart-actions {
    display: flex;
    gap: 2px;
    background: var(--st-bg-sunken);
    border-radius: var(--st-radius-sm);
    padding: 2px;
  }

  .chart-type-btn {
    width: 24px;
    height: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: none;
    background: transparent;
    color: var(--st-text-muted);
    border-radius: var(--st-radius-xs);
    cursor: pointer;
    font-size: var(--st-text-xs);
    transition: all var(--st-transition-fast);
  }

  .chart-type-btn.active {
    background: var(--st-bg-surface);
    color: var(--st-text-primary);
    box-shadow: var(--st-shadow-sm);
  }

  .chart-type-btn:not(.active):hover {
    color: var(--st-text-secondary);
  }

  .chart-body {
    padding: var(--st-space-4);
    min-height: 200px;
  }

  /* ── 柱状图 ── */
  .bar-chart {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-3);
  }

  .bar-item {
    display: flex;
    align-items: center;
    gap: var(--st-space-3);
  }

  .bar-label {
    min-width: 80px;
    font-size: var(--st-text-sm);
    color: var(--st-text-secondary);
    text-align: right;
    flex-shrink: 0;
  }

  .bar-track {
    flex: 1;
    height: 20px;
    background: var(--st-progress-bg);
    border-radius: var(--st-radius-sm);
    overflow: hidden;
  }

  .bar-fill {
    height: 100%;
    border-radius: var(--st-radius-sm);
    transition: width var(--st-transition-slow);
  }

  .bar-value {
    min-width: 40px;
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
  }

  /* ── 饼图 ── */
  .pie-chart {
    display: flex;
    align-items: center;
    gap: var(--st-space-6);
  }

  .pie-visual {
    width: 140px;
    height: 140px;
    flex-shrink: 0;
  }

  .pie-svg {
    width: 100%;
    height: 100%;
  }

  .pie-legend {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: var(--st-space-2);
  }

  .legend-item {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
  }

  .legend-dot {
    width: 8px;
    height: 8px;
    border-radius: var(--st-radius-full);
    flex-shrink: 0;
  }

  .legend-label {
    flex: 1;
    font-size: var(--st-text-sm);
    color: var(--st-text-secondary);
  }

  .legend-value {
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
  }

  /* ── 折线图占位 ── */
  .line-chart-placeholder {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-2);
    height: 160px;
    color: var(--st-text-disabled);
    font-size: var(--st-text-sm);
  }

  .line-chart-placeholder i {
    font-size: 32px;
  }

  /* ── 图表空状态 ── */
  .chart-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-2);
    height: 160px;
    color: var(--st-text-disabled);
    font-size: var(--st-text-sm);
  }

  .chart-empty i {
    font-size: 28px;
  }
</style>
