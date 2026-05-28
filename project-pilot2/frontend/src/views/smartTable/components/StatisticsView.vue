<template>
  <div class="st-stat-shell">
    <section class="st-stat-topbar">
      <div class="st-stat-topbar-copy">
        <span class="st-stat-kicker">Statistics Builder</span>
        <div class="st-stat-title-row">
          <h3 class="st-stat-title">围绕当前表快速构建统计视角</h3>
          <span class="st-stat-badge">{{ chartTypeLabel }}</span>
        </div>
        <p class="st-stat-desc">
          先确定分组字段，再选择值字段和聚合方式；图表与明细表会保持同一统计口径。
        </p>
        <div class="st-stat-pills">
          <span
            v-for="pill in contextPills"
            :key="pill.label"
            class="st-stat-pill"
            :class="`st-stat-pill--${pill.tone}`"
          >
            {{ pill.label }}
          </span>
        </div>
      </div>

      <div class="st-stat-controls">
        <label class="st-stat-field">
          <span class="st-stat-label">图表类型</span>
          <select v-model="chartType" class="st-stat-input">
            <option value="bar">柱状图</option>
            <option value="pie">饼图</option>
            <option value="line">折线图</option>
          </select>
        </label>
        <label class="st-stat-field">
          <span class="st-stat-label">分组字段</span>
          <select v-model="groupField" class="st-stat-input">
            <option value="">请选择</option>
            <option v-for="f in groupableFields" :key="f.fieldKey" :value="f.fieldKey">
              {{ f.name }}
            </option>
          </select>
        </label>
        <label class="st-stat-field">
          <span class="st-stat-label">值字段</span>
          <select v-model="valueField" class="st-stat-input">
            <option value="_count">记录数</option>
            <option v-for="f in numericFields" :key="f.fieldKey" :value="f.fieldKey">
              {{ f.name }}
            </option>
          </select>
        </label>
        <label v-if="valueField !== '_count'" class="st-stat-field">
          <span class="st-stat-label">聚合方式</span>
          <select v-model="aggFunction" class="st-stat-input">
            <option value="SUM">求和</option>
            <option value="AVG">平均</option>
            <option value="MIN">最小</option>
            <option value="MAX">最大</option>
          </select>
        </label>
      </div>
    </section>

    <div class="st-stat-summary-grid">
      <article v-for="card in summaryCards" :key="card.label" class="st-stat-summary-card">
        <span class="st-stat-summary-label">{{ card.label }}</span>
        <strong class="st-stat-summary-value">{{ card.value }}</strong>
        <span class="st-stat-summary-hint">{{ card.hint }}</span>
      </article>
    </div>

    <div v-if="!groupField" class="st-stat-empty">
      <div class="st-stat-empty-icon icon-chart"></div>
      <div class="st-stat-empty-copy">
        <strong class="st-stat-empty-title">先选择分组字段，再生成统计图表</strong>
        <p class="st-stat-empty-desc">推荐优先选择状态、负责人、阶段、日期这类离散或可聚合字段。</p>
      </div>
      <div class="st-stat-empty-pills">
        <span class="st-stat-empty-pill">状态分布</span>
        <span class="st-stat-empty-pill">负责人工作量</span>
        <span class="st-stat-empty-pill">阶段转化</span>
      </div>
    </div>

    <div v-else-if="!chartData.length" class="st-stat-empty">
      <div class="st-stat-empty-icon icon-list"></div>
      <div class="st-stat-empty-copy">
        <strong class="st-stat-empty-title">当前字段下还没有可用于统计的样本</strong>
        <p class="st-stat-empty-desc">
          可以更换分组字段，或者检查当前记录在这个字段上的值是否为空。
        </p>
      </div>
      <div class="st-stat-empty-pills">
        <span class="st-stat-empty-pill">{{ getFieldName(groupField) }}</span>
        <span class="st-stat-empty-pill">
          {{ valueField === '_count' ? '记录数' : getFieldName(valueField) }}
        </span>
      </div>
    </div>

    <template v-else>
      <section class="st-stat-chart-card">
        <div class="st-stat-section-head">
          <div>
            <span class="st-stat-section-kicker">Chart Preview</span>
            <h4 class="st-stat-section-title">
              {{ getFieldName(groupField) }} -
              {{
                valueField === '_count' ? '记录数' : `${getFieldName(valueField)} (${aggFunction})`
              }}
            </h4>
          </div>
          <span class="st-stat-section-badge">{{ chartData.length }} 个分组</span>
        </div>

        <div v-if="chartType === 'bar'" class="st-stat-bar-chart">
          <div class="st-stat-y-axis">
            <span>{{ maxValue }}</span>
            <span>{{ Math.round(maxValue / 2) }}</span>
            <span>0</span>
          </div>
          <div class="st-stat-bar-grid">
            <div v-for="(item, i) in chartData" :key="i" class="st-stat-bar-item">
              <div class="st-stat-bar-track">
                <div
                  class="st-stat-bar-fill"
                  :style="{
                    height: `${(item.value / maxValue) * 240}px`,
                    backgroundColor: colors[i % colors.length],
                  }"
                ></div>
              </div>
              <span class="st-stat-bar-label" :title="item.label">{{ item.label }}</span>
            </div>
          </div>
        </div>

        <div v-else-if="chartType === 'pie'" class="st-stat-pie-layout">
          <svg width="250" height="250" viewBox="0 0 100 100" class="st-stat-pie-chart">
            <circle
              v-for="(item, i) in pieData"
              :key="i"
              cx="50"
              cy="50"
              r="40"
              fill="transparent"
              :stroke="colors[i % colors.length]"
              stroke-width="20"
              :stroke-dasharray="item.dash"
              :stroke-dashoffset="item.offset"
            />
          </svg>
          <div class="st-stat-pie-legend">
            <div v-for="(item, i) in chartData" :key="i" class="st-stat-pie-legend-item">
              <span
                class="st-stat-pie-legend-dot"
                :style="{ backgroundColor: colors[i % colors.length] }"
              ></span>
              <span class="st-stat-pie-legend-label">{{ item.label }}</span>
              <strong class="st-stat-pie-legend-value">{{ item.value }}</strong>
              <span class="st-stat-pie-legend-percent">
                {{ Math.round((item.value / (totalValue || 1)) * 100) }}%
              </span>
            </div>
          </div>
        </div>

        <div v-else class="st-stat-line-chart">
          <div class="st-stat-y-axis">
            <span>{{ maxValue }}</span>
            <span>{{ Math.round(maxValue / 2) }}</span>
            <span>0</span>
          </div>
          <div class="st-stat-line-stage">
            <svg
              class="st-stat-line-svg"
              :viewBox="`0 0 ${chartData.length * 100} 250`"
              preserveAspectRatio="none"
            >
              <polyline :points="linePoints" fill="none" stroke="#4f46e5" stroke-width="2.5" />
              <circle
                v-for="(item, i) in chartData"
                :key="i"
                :cx="i * 100 + 50"
                :cy="250 - (item.value / maxValue) * 230 - 10"
                r="4"
                fill="#4f46e5"
              />
            </svg>
            <div class="st-stat-line-labels">
              <span
                v-for="(item, i) in chartData"
                :key="i"
                class="st-stat-line-label"
                :title="item.label"
              >
                {{ item.label }}
              </span>
            </div>
          </div>
        </div>
      </section>

      <section class="st-stat-table-card">
        <div class="st-stat-section-head">
          <div>
            <span class="st-stat-section-kicker">Breakdown</span>
            <h4 class="st-stat-section-title">分组明细</h4>
          </div>
          <span class="st-stat-section-badge">合计 {{ totalValue }}</span>
        </div>

        <table class="st-stat-table">
          <thead>
            <tr>
              <th>{{ getFieldName(groupField) }}</th>
              <th class="st-stat-table-number">
                {{ valueField === '_count' ? '记录数' : getFieldName(valueField) }}
              </th>
              <th class="st-stat-table-number">占比</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(item, i) in chartData" :key="i">
              <td>
                <div class="st-stat-table-label-wrap">
                  <span
                    class="st-stat-table-color"
                    :style="{ backgroundColor: colors[i % colors.length] }"
                  ></span>
                  <span>{{ item.label }}</span>
                </div>
              </td>
              <td class="st-stat-table-number">{{ item.value }}</td>
              <td class="st-stat-table-number">
                {{ Math.round((item.value / (totalValue || 1)) * 100) }}%
              </td>
            </tr>
            <tr class="st-stat-table-total">
              <td>合计</td>
              <td class="st-stat-table-number">{{ totalValue }}</td>
              <td class="st-stat-table-number">100%</td>
            </tr>
          </tbody>
        </table>
      </section>
    </template>
  </div>
</template>

<script setup>
  import { computed, ref } from 'vue'

  const props = defineProps({
    fields: { type: Array, default: () => [] },
    records: { type: Array, default: () => [] },
  })

  const chartType = ref('bar')
  const groupField = ref('')
  const valueField = ref('_count')
  const aggFunction = ref('SUM')

  const colors = [
    '#4f46e5',
    '#22c55e',
    '#f59e0b',
    '#ef4444',
    '#8b5cf6',
    '#06b6d4',
    '#ec4899',
    '#f97316',
    '#64748b',
  ]
  const numericTypes = ['number', 'currency', 'percent', 'rating', 'progress', 'formula']

  const chartTypeLabel = computed(
    () =>
      ({
        bar: '柱状图',
        pie: '饼图',
        line: '折线图',
      })[chartType.value] || '统计图'
  )

  const groupableFields = computed(() =>
    props.fields.filter(f =>
      ['select', 'multi_select', 'checkbox', 'person', 'text', 'date'].includes(f.fieldType)
    )
  )

  const numericFields = computed(() => props.fields.filter(f => numericTypes.includes(f.fieldType)))

  const contextPills = computed(() => {
    const pills = [
      { label: `${props.records.length} 条记录`, tone: 'neutral' },
      { label: `${groupableFields.value.length} 个可分组字段`, tone: 'primary' },
      { label: `${numericFields.value.length} 个数值字段`, tone: 'info' },
    ]

    if (groupField.value) {
      pills.push({ label: `分组 · ${getFieldName(groupField.value)}`, tone: 'success' })
    }

    return pills
  })

  const summaryCards = computed(() => [
    {
      label: '统计样本',
      value: `${props.records.length}`,
      hint: props.records.length ? '当前表中可用于聚合的记录总数' : '还没有可分析的记录样本',
    },
    {
      label: '当前图表',
      value: chartTypeLabel.value,
      hint: groupField.value ? '图表和下方明细表使用同一统计口径' : '选择分组字段后开始生成图表',
    },
    {
      label: '统计口径',
      value: valueField.value === '_count' ? '记录数' : aggFunction.value,
      hint:
        valueField.value === '_count'
          ? '直接按记录数量比较各分组'
          : `${getFieldName(valueField.value)} 的 ${aggFunction.value} 聚合`,
    },
  ])

  function getFieldName(key) {
    return props.fields.find(f => f.fieldKey === key)?.name || key
  }

  function getGroupLabel(field, value) {
    if (!value && value !== 0 && value !== false) return '(空)'
    const currentField = props.fields.find(item => item.fieldKey === field)
    if (currentField?.fieldType === 'select' && currentField.options?.options) {
      const option = currentField.options.options.find(item => item.id === value)
      return option ? option.name : String(value)
    }
    if (currentField?.fieldType === 'checkbox') return value ? '是' : '否'
    return String(value)
  }

  const chartData = computed(() => {
    if (!groupField.value) return []

    const groups = {}
    for (const record of props.records) {
      const key = record.data?.[groupField.value] ?? ''
      if (!groups[key]) groups[key] = []
      groups[key].push(record)
    }

    return Object.entries(groups)
      .map(([key, records]) => {
        let value
        if (valueField.value === '_count') {
          value = records.length
        } else {
          const numbers = records
            .map(record => Number(record.data?.[valueField.value]))
            .filter(number => !Number.isNaN(number))

          if (!numbers.length) {
            value = 0
          } else {
            switch (aggFunction.value) {
              case 'SUM':
                value = numbers.reduce((left, right) => left + right, 0)
                break
              case 'AVG':
                value = numbers.reduce((left, right) => left + right, 0) / numbers.length
                break
              case 'MIN':
                value = Math.min(...numbers)
                break
              case 'MAX':
                value = Math.max(...numbers)
                break
              default:
                value = 0
            }
          }
        }

        return {
          key,
          label: getGroupLabel(groupField.value, key),
          value: Math.round(value * 100) / 100,
        }
      })
      .sort((left, right) => right.value - left.value)
  })

  const totalValue = computed(() => chartData.value.reduce((sum, item) => sum + item.value, 0))
  const maxValue = computed(() => Math.max(...chartData.value.map(item => item.value), 1))

  const pieData = computed(() => {
    const total = totalValue.value || 1
    const radius = 40
    const circumference = 2 * Math.PI * radius
    let cumulative = 0

    return chartData.value.map(item => {
      const ratio = item.value / total
      const dash = `${ratio * circumference} ${circumference}`
      const offset = -cumulative * circumference
      cumulative += ratio
      return { dash, offset }
    })
  })

  const linePoints = computed(() =>
    chartData.value
      .map((item, index) => `${index * 100 + 50},${250 - (item.value / maxValue.value) * 230 - 10}`)
      .join(' ')
  )
</script>

<style scoped>
  .st-stat-shell {
    display: flex;
    flex-direction: column;
    gap: 16px;
    height: 100%;
    overflow-y: auto;
    padding: 20px;
  }

  .st-stat-topbar,
  .st-stat-chart-card,
  .st-stat-table-card,
  .st-stat-summary-card {
    border: 1px solid rgba(226, 232, 240, 0.82);
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.92)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 36%);
    box-shadow:
      0 16px 30px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .st-stat-topbar,
  .st-stat-chart-card,
  .st-stat-table-card {
    border-radius: 24px;
    padding: 18px;
  }

  .st-stat-topbar {
    display: grid;
    grid-template-columns: minmax(0, 1.1fr) minmax(320px, 1fr);
    gap: 18px;
  }

  .st-stat-topbar-copy,
  .st-stat-controls {
    display: flex;
    min-width: 0;
    flex-direction: column;
  }

  .st-stat-topbar-copy {
    gap: 10px;
  }

  .st-stat-controls {
    gap: 12px;
  }

  .st-stat-kicker,
  .st-stat-section-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
  }

  .st-stat-title-row,
  .st-stat-section-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .st-stat-title,
  .st-stat-section-title {
    margin: 0;
    color: var(--st-text-primary);
    font-weight: 800;
    letter-spacing: -0.04em;
  }

  .st-stat-title {
    font-size: 22px;
  }

  .st-stat-section-title {
    font-size: 18px;
  }

  .st-stat-badge,
  .st-stat-section-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-stat-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.7;
  }

  .st-stat-pills,
  .st-stat-empty-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-stat-pill,
  .st-stat-empty-pill {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-stat-pill--primary {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-stat-pill--info {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-stat-pill--success {
    border-color: var(--st-success-light);
    background: var(--st-success-light);
    color: var(--st-success);
  }

  .st-stat-pill--neutral {
    border-color: var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .st-stat-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .st-stat-label,
  .st-stat-summary-label {
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-stat-input {
    min-height: 42px;
    border-radius: 14px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    padding: 0 12px;
    color: var(--st-text-primary);
    font-size: 13px;
  }

  .st-stat-summary-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;
  }

  .st-stat-summary-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 8px;
    border-radius: 20px;
    padding: 16px;
  }

  .st-stat-summary-value {
    color: var(--st-text-primary);
    font-size: 26px;
    font-weight: 800;
    line-height: 1.1;
  }

  .st-stat-summary-hint,
  .st-stat-table {
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.6;
  }

  .st-stat-empty {
    display: flex;
    min-height: 240px;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
    border-radius: 24px;
    border: 1px dashed var(--st-border-brand);
    background: var(--st-bg-surface);
    padding: 28px 20px;
    text-align: center;
  }

  .st-stat-empty-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 64px;
    height: 64px;
    border-radius: 22px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 24px;
  }

  .st-stat-empty-copy {
    display: flex;
    max-width: 460px;
    flex-direction: column;
    gap: 6px;
  }

  .st-stat-empty-title {
    color: var(--st-text-primary);
    font-size: 18px;
    font-weight: 800;
  }

  .st-stat-empty-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.7;
  }

  .st-stat-bar-chart,
  .st-stat-line-chart {
    display: grid;
    grid-template-columns: 44px minmax(0, 1fr);
    gap: 14px;
    min-height: 320px;
  }

  .st-stat-y-axis {
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    align-items: flex-end;
    color: var(--st-text-muted);
    font-size: 10px;
    padding-bottom: 32px;
  }

  .st-stat-bar-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(64px, 1fr));
    gap: 12px;
    align-items: end;
    min-height: 320px;
    border-left: 1px solid var(--st-border-light);
    border-bottom: 1px solid var(--st-border-light);
    padding: 16px 12px 32px;
  }

  .st-stat-bar-item {
    display: flex;
    min-width: 0;
    flex-direction: column;
    align-items: center;
    gap: 8px;
  }

  .st-stat-bar-track {
    display: flex;
    align-items: end;
    justify-content: center;
    width: 100%;
    min-height: 240px;
  }

  .st-stat-bar-fill {
    width: min(58px, 100%);
    border-radius: 16px 16px 6px 6px;
    transition: height 0.2s ease;
  }

  .st-stat-bar-label,
  .st-stat-line-label {
    color: var(--st-text-secondary);
    font-size: 11px;
    text-align: center;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    width: 100%;
  }

  .st-stat-pie-layout {
    display: grid;
    grid-template-columns: minmax(220px, 280px) minmax(0, 1fr);
    gap: 20px;
    align-items: center;
  }

  .st-stat-pie-chart {
    justify-self: center;
    transform: rotate(-90deg);
  }

  .st-stat-pie-legend {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .st-stat-pie-legend-item {
    display: grid;
    grid-template-columns: 12px minmax(0, 1fr) auto auto;
    gap: 10px;
    align-items: center;
    font-size: 13px;
  }

  .st-stat-pie-legend-dot,
  .st-stat-table-color {
    display: inline-flex;
    width: 10px;
    height: 10px;
    border-radius: 999px;
  }

  .st-stat-pie-legend-label {
    color: var(--st-text-secondary);
  }

  .st-stat-pie-legend-value {
    color: var(--st-text-primary);
  }

  .st-stat-pie-legend-percent {
    color: var(--st-text-muted);
    font-size: 12px;
  }

  .st-stat-line-stage {
    display: flex;
    min-width: 0;
    flex-direction: column;
    border-left: 1px solid var(--st-border-light);
    border-bottom: 1px solid var(--st-border-light);
    padding: 16px 12px 16px;
  }

  .st-stat-line-svg {
    width: 100%;
    height: 250px;
  }

  .st-stat-line-labels {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(64px, 1fr));
    gap: 10px;
    margin-top: 8px;
  }

  .st-stat-table {
    width: 100%;
    border-collapse: collapse;
    margin-top: 16px;
  }

  .st-stat-table th,
  .st-stat-table td {
    padding: 12px 10px;
    border-top: 1px solid var(--st-border-light);
  }

  .st-stat-table th {
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    text-align: left;
  }

  .st-stat-table-number {
    text-align: right;
  }

  .st-stat-table-label-wrap {
    display: inline-flex;
    align-items: center;
    gap: 10px;
    color: var(--st-text-secondary);
  }

  .st-stat-table-total td {
    color: var(--st-text-primary);
    font-weight: 800;
  }

  .dark .st-stat-topbar,
  .dark .st-stat-chart-card,
  .dark .st-stat-table-card,
  .dark .st-stat-summary-card {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
  }

  .dark .st-stat-title,
  .dark .st-stat-section-title,
  .dark .st-stat-summary-value,
  .dark .st-stat-empty-title,
  .dark .st-stat-pie-legend-value,
  .dark .st-stat-table-total td {
    color: var(--st-text-primary);
  }

  .dark .st-stat-desc,
  .dark .st-stat-summary-hint,
  .dark .st-stat-empty-desc,
  .dark .st-stat-bar-label,
  .dark .st-stat-line-label,
  .dark .st-stat-table,
  .dark .st-stat-pie-legend-label,
  .dark .st-stat-pie-legend-percent,
  .dark .st-stat-table-label-wrap {
    color: var(--st-text-muted);
  }

  .dark .st-stat-kicker,
  .dark .st-stat-section-kicker {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-stat-badge,
  .dark .st-stat-section-badge {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-stat-pill,
  .dark .st-stat-empty-pill,
  .dark .st-stat-input {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }

  .dark .st-stat-pill--primary {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-stat-pill--info {
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .dark .st-stat-pill--success {
    background: var(--st-success-light);
    color: var(--st-success);
  }

  .dark .st-stat-empty {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
  }

  .dark .st-stat-empty-icon {
    background: var(--st-bg-sunken);
    color: var(--st-brand);
  }

  .dark .st-stat-y-axis,
  .dark .st-stat-label,
  .dark .st-stat-summary-label,
  .dark .st-stat-table th {
    color: var(--st-text-muted);
  }

  .dark .st-stat-bar-grid,
  .dark .st-stat-line-stage,
  .dark .st-stat-table th,
  .dark .st-stat-table td {
    border-color: var(--st-border);
  }

  @media (max-width: 1024px) {
    .st-stat-topbar,
    .st-stat-pie-layout {
      grid-template-columns: 1fr;
    }

    .st-stat-summary-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
