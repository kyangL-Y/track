<template>
  <div class="st-dash-shell">
    <section class="st-dash-topbar">
      <div class="st-dash-topbar-copy">
        <span class="st-dash-kicker">Dashboard Builder</span>
        <div class="st-dash-title-row">
          <h3 class="st-dash-title">把高频指标沉淀成固定看板</h3>
          <span class="st-dash-badge">
            {{ widgets.length ? `${widgets.length} 个组件` : '空白仪表盘' }}
          </span>
        </div>
        <p class="st-dash-desc">
          先搭建基础指标卡，再补图表和进度环。这里更适合作为稳定总览，而不是一次性的分析草图。
        </p>
        <div class="st-dash-pills">
          <span
            v-for="pill in contextPills"
            :key="pill.label"
            class="st-dash-pill"
            :class="`st-dash-pill--${pill.tone}`"
          >
            {{ pill.label }}
          </span>
        </div>
      </div>

      <div class="st-dash-actions">
        <button
          v-for="starter in widgetStarters"
          :key="starter.type"
          class="st-dash-add-btn"
          :disabled="starter.requiresField && !availableFieldCount"
          @click="addWidget(starter.type)"
        >
          <span class="st-dash-add-icon">
            <svg
              v-if="starter.iconType === 'metric'"
              class="w-3.5 h-3.5"
              viewBox="0 0 16 16"
              fill="none"
            >
              <rect
                x="2"
                y="5"
                width="12"
                height="7"
                rx="1.5"
                stroke="currentColor"
                stroke-width="1.3"
              />
              <path d="M5 8h6" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
            </svg>
            <svg
              v-else-if="starter.iconType === 'bar'"
              class="w-3.5 h-3.5"
              viewBox="0 0 16 16"
              fill="none"
            >
              <rect
                x="2"
                y="8"
                width="3"
                height="6"
                rx="0.5"
                stroke="currentColor"
                stroke-width="1.2"
              />
              <rect
                x="6.5"
                y="4"
                width="3"
                height="10"
                rx="0.5"
                stroke="currentColor"
                stroke-width="1.2"
              />
              <rect
                x="11"
                y="6"
                width="3"
                height="8"
                rx="0.5"
                stroke="currentColor"
                stroke-width="1.2"
              />
            </svg>
            <svg
              v-else-if="starter.iconType === 'pie'"
              class="w-3.5 h-3.5"
              viewBox="0 0 16 16"
              fill="none"
            >
              <circle cx="8" cy="8" r="6" stroke="currentColor" stroke-width="1.3" />
              <path d="M8 2v6h6" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
            </svg>
            <svg
              v-else-if="starter.iconType === 'line'"
              class="w-3.5 h-3.5"
              viewBox="0 0 16 16"
              fill="none"
            >
              <path
                d="M2 12l3.5-4 3 2.5L14 4"
                stroke="currentColor"
                stroke-width="1.3"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
            <svg v-else class="w-3.5 h-3.5" viewBox="0 0 16 16" fill="none">
              <circle cx="8" cy="8" r="6" stroke="currentColor" stroke-width="1.3" />
              <path
                d="M8 4v4l3 2"
                stroke="currentColor"
                stroke-width="1.3"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
          </span>
          <span class="st-dash-add-copy">
            <strong>{{ starter.label }}</strong>
            <span>{{ starter.hint }}</span>
          </span>
        </button>
      </div>
    </section>

    <div class="st-dash-summary-grid">
      <article v-for="card in summaryCards" :key="card.label" class="st-dash-summary-card">
        <span class="st-dash-summary-label">{{ card.label }}</span>
        <strong class="st-dash-summary-value">{{ card.value }}</strong>
        <span class="st-dash-summary-hint">{{ card.hint }}</span>
      </article>
    </div>

    <div v-if="!widgets.length" class="st-dash-empty">
      <div class="st-dash-empty-icon icon-chart"></div>
      <div class="st-dash-empty-copy">
        <strong class="st-dash-empty-title">仪表盘还是空的</strong>
        <p class="st-dash-empty-desc">
          建议先放 1 个指标卡、1 个柱状图，再决定是否继续加饼图或进度环，避免第一版过度堆叠。
        </p>
      </div>
      <div class="st-dash-empty-pills">
        <span class="st-dash-empty-pill">指标卡</span>
        <span class="st-dash-empty-pill">柱状图</span>
        <span class="st-dash-empty-pill">进度环</span>
      </div>
    </div>

    <div v-else class="st-dash-grid">
      <article v-for="(widget, idx) in widgets" :key="widget.id" class="st-dash-widget">
        <div class="st-dash-widget-head">
          <div class="st-dash-widget-copy">
            <span class="st-dash-widget-kicker">{{ getWidgetTypeLabel(widget.type) }}</span>
            <input v-model="widget.title" class="st-dash-widget-title-input" />
          </div>
          <button class="st-dash-remove-btn" @click="removeWidget(idx)">
            <svg class="w-3.5 h-3.5" viewBox="0 0 16 16" fill="none">
              <path
                d="M4 4l8 8M12 4l-8 8"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
              />
            </svg>
          </button>
        </div>

        <div class="st-dash-widget-config">
          <select v-model="widget.fieldKey" class="st-dash-select">
            <option v-for="f in widgetFields(widget.type)" :key="f.fieldKey" :value="f.fieldKey">
              {{ f.name }}
            </option>
          </select>
          <select v-model="widget.aggregation" class="st-dash-select">
            <option value="sum">求和</option>
            <option value="avg">平均</option>
            <option value="count">计数</option>
            <option value="min">最小</option>
            <option value="max">最大</option>
          </select>
        </div>

        <div class="st-dash-widget-body">
          <div v-if="widget.type === 'metric'" class="st-dash-metric">
            <span class="st-dash-metric-value">{{ computeMetric(widget) }}</span>
            <span class="st-dash-metric-label">{{ widget.title || '指标' }}</span>
          </div>

          <div v-else-if="widget.type === 'progress'" class="st-dash-progress">
            <svg viewBox="0 0 100 100" class="st-dash-progress-ring">
              <circle cx="50" cy="50" r="42" fill="none" stroke="#e2e8f0" stroke-width="8" />
              <circle
                cx="50"
                cy="50"
                r="42"
                fill="none"
                stroke="url(#dash-grad)"
                stroke-width="8"
                stroke-linecap="round"
                :stroke-dasharray="264"
                :stroke-dashoffset="264 - (264 * computeProgress(widget)) / 100"
                transform="rotate(-90 50 50)"
              />
              <defs>
                <linearGradient id="dash-grad">
                  <stop offset="0%" stop-color="#4f46e5" />
                  <stop offset="100%" stop-color="#8b5cf6" />
                </linearGradient>
              </defs>
            </svg>
            <span class="st-dash-progress-value">{{ computeProgress(widget) }}%</span>
          </div>

          <div v-else class="st-dash-placeholder">
            <div class="st-dash-placeholder-icon icon-chart"></div>
            <strong class="st-dash-placeholder-title">{{ getWidgetTypeLabel(widget.type) }}</strong>
            <p class="st-dash-placeholder-desc">
              当前字段：
              {{ widget.fieldKey ? getFieldName(widget.fieldKey) : '未选择' }}
            </p>
            <span class="st-dash-placeholder-value">{{ computeMetric(widget) }}</span>
          </div>
        </div>
      </article>
    </div>
  </div>
</template>

<script setup>
  import { computed, ref } from 'vue'

  const props = defineProps({
    fields: { type: Array, default: () => [] },
    records: { type: Array, default: () => [] },
  })

  const widgets = ref([])
  let widgetIdSeq = 1

  const numericFields = computed(() =>
    props.fields.filter(f =>
      ['number', 'currency', 'percent', 'progress', 'rating'].includes(f.fieldType)
    )
  )
  const selectFields = computed(() =>
    props.fields.filter(f => ['select', 'multi_select'].includes(f.fieldType))
  )

  const availableFieldCount = computed(() => numericFields.value.length + selectFields.value.length)

  const widgetStarters = [
    {
      type: 'metric',
      iconType: 'metric',
      label: '指标卡',
      hint: '适合总量和平均值',
      requiresField: true,
    },
    {
      type: 'bar',
      iconType: 'bar',
      label: '柱状图',
      hint: '适合分类对比',
      requiresField: true,
    },
    {
      type: 'pie',
      iconType: 'pie',
      label: '饼图',
      hint: '适合占比分析',
      requiresField: true,
    },
    {
      type: 'line',
      iconType: 'line',
      label: '折线图',
      hint: '适合趋势线索',
      requiresField: true,
    },
    {
      type: 'progress',
      iconType: 'progress',
      label: '进度环',
      hint: '适合完成率',
      requiresField: true,
    },
  ]

  const contextPills = computed(() => [
    { label: `${props.records.length} 条记录`, tone: 'neutral' },
    { label: `${numericFields.value.length} 个数值字段`, tone: 'primary' },
    { label: `${selectFields.value.length} 个分类字段`, tone: 'info' },
  ])

  const summaryCards = computed(() => [
    {
      label: '组件数量',
      value: `${widgets.value.length}`,
      hint: widgets.value.length ? '当前仪表盘中已放置的组件数' : '建议先从 2-3 个核心组件开始',
    },
    {
      label: '数据样本',
      value: `${props.records.length}`,
      hint: props.records.length ? '所有组件都基于当前表记录直接计算' : '当前没有可用于汇总的数据',
    },
    {
      label: '字段基础',
      value: `${availableFieldCount.value}`,
      hint: availableFieldCount.value
        ? '可作为组件来源的字段总数'
        : '当前缺少可用于看板的小组件字段',
    },
  ])

  function widgetFields(type) {
    if (type === 'metric' || type === 'progress') {
      return numericFields.value
    }
    return [...numericFields.value, ...selectFields.value]
  }

  function addWidget(type) {
    const defaultField = widgetFields(type)[0]?.fieldKey || ''
    const nextWidgetId = widgetIdSeq
    widgetIdSeq += 1
    widgets.value.push({
      id: nextWidgetId,
      type,
      title: getWidgetTypeLabel(type),
      fieldKey: defaultField,
      aggregation: 'sum',
    })
  }

  function removeWidget(index) {
    widgets.value.splice(index, 1)
  }

  function getFieldName(key) {
    return props.fields.find(field => field.fieldKey === key)?.name || key
  }

  function getWidgetTypeLabel(type) {
    return (
      {
        metric: '指标卡',
        bar: '柱状图',
        pie: '饼图',
        line: '折线图',
        progress: '进度环',
      }[type] || '组件'
    )
  }

  function computeMetric(widget) {
    if (!widget.fieldKey) return '-'

    const values = props.records
      .map(record => record.data?.[widget.fieldKey])
      .filter(value => value != null)
    const numbers = values.map(Number).filter(number => !Number.isNaN(number))

    switch (widget.aggregation) {
      case 'sum':
        return numbers.reduce((left, right) => left + right, 0).toLocaleString()
      case 'avg':
        return numbers.length
          ? (numbers.reduce((left, right) => left + right, 0) / numbers.length).toFixed(1)
          : '0'
      case 'count':
        return values.length
      case 'min':
        return numbers.length ? Math.min(...numbers).toLocaleString() : '-'
      case 'max':
        return numbers.length ? Math.max(...numbers).toLocaleString() : '-'
      default:
        return values.length
    }
  }

  function computeProgress(widget) {
    if (!widget.fieldKey) return 0
    const values = props.records
      .map(record => record.data?.[widget.fieldKey])
      .filter(value => value != null)
      .map(Number)
      .filter(number => !Number.isNaN(number))

    if (!values.length) return 0

    const average = values.reduce((left, right) => left + right, 0) / values.length
    return Math.min(100, Math.round(average))
  }
</script>

<style scoped>
  .st-dash-shell {
    display: flex;
    flex-direction: column;
    gap: 16px;
    height: 100%;
    overflow-y: auto;
    padding: 20px;
  }

  .st-dash-topbar,
  .st-dash-summary-card,
  .st-dash-widget {
    border: 1px solid var(--st-border);
    background:
      linear-gradient(180deg, var(--st-bg-surface), var(--st-bg-sunken)),
      radial-gradient(circle at top left, var(--st-border-brand), transparent 36%);
    box-shadow:
      0 16px 30px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 var(--st-bg-surface);
  }

  .st-dash-topbar {
    display: grid;
    grid-template-columns: minmax(0, 1.1fr) minmax(320px, 1fr);
    gap: 18px;
    border-radius: 24px;
    padding: 18px;
  }

  .st-dash-topbar-copy,
  .st-dash-actions {
    display: flex;
    min-width: 0;
    flex-direction: column;
  }

  .st-dash-topbar-copy {
    gap: 10px;
  }

  .st-dash-actions {
    gap: 10px;
  }

  .st-dash-kicker {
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

  .st-dash-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-dash-title {
    margin: 0;
    color: var(--st-text-primary);
    font-size: 22px;
    font-weight: 800;
    letter-spacing: -0.04em;
  }

  .st-dash-badge {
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

  .st-dash-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.7;
  }

  .st-dash-pills,
  .st-dash-empty-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-dash-pill,
  .st-dash-empty-pill {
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

  .st-dash-pill--primary {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-dash-pill--info {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-dash-pill--neutral {
    border-color: var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .st-dash-add-btn {
    display: grid;
    grid-template-columns: 32px minmax(0, 1fr);
    gap: 10px;
    align-items: center;
    min-height: 56px;
    border-radius: 16px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    padding: 10px 12px;
    color: var(--st-text-primary);
    text-align: left;
    transition:
      border-color 0.2s ease,
      background 0.2s ease,
      color 0.2s ease,
      transform 0.2s ease;
  }

  .st-dash-add-btn:hover:not(:disabled) {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
    transform: translateY(-1px);
  }

  .st-dash-add-btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  .st-dash-add-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    border-radius: 12px;
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-dash-add-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 2px;
  }

  .st-dash-add-copy strong {
    font-size: 12px;
    font-weight: 700;
  }

  .st-dash-add-copy span {
    color: var(--st-text-secondary);
    font-size: 11px;
    line-height: 1.5;
  }

  .st-dash-summary-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;
  }

  .st-dash-summary-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 8px;
    border-radius: 20px;
    padding: 16px;
  }

  .st-dash-summary-label {
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-dash-summary-value {
    color: var(--st-text-primary);
    font-size: 26px;
    font-weight: 800;
    line-height: 1.1;
  }

  .st-dash-summary-hint {
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.6;
  }

  .st-dash-empty {
    display: flex;
    min-height: 260px;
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

  .st-dash-empty-icon {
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

  .st-dash-empty-copy {
    display: flex;
    max-width: 460px;
    flex-direction: column;
    gap: 6px;
  }

  .st-dash-empty-title {
    color: var(--st-text-primary);
    font-size: 18px;
    font-weight: 800;
  }

  .st-dash-empty-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.7;
  }

  .st-dash-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
  }

  .st-dash-widget {
    display: flex;
    min-height: 240px;
    flex-direction: column;
    border-radius: 20px;
    overflow: hidden;
  }

  .st-dash-widget-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
    padding: 14px 16px 12px;
    border-bottom: 1px solid var(--st-border-light);
  }

  .st-dash-widget-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 4px;
  }

  .st-dash-widget-kicker {
    color: var(--st-text-muted);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-dash-widget-title-input {
    border: 0;
    padding: 0;
    background: transparent;
    color: var(--st-text-primary);
    font-size: 14px;
    font-weight: 700;
  }

  .st-dash-remove-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    border-radius: 12px;
    border: 1px solid var(--st-border-light);
    background: var(--st-bg-surface);
    color: var(--st-text-muted);
  }

  .st-dash-widget-config {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
    padding: 12px 16px;
    border-bottom: 1px solid var(--st-border-light);
  }

  .st-dash-select {
    min-height: 36px;
    border-radius: 12px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    padding: 0 10px;
    color: var(--st-text-primary);
    font-size: 12px;
  }

  .st-dash-widget-body {
    display: flex;
    min-height: 0;
    flex: 1;
    align-items: center;
    justify-content: center;
    padding: 18px;
  }

  .st-dash-metric {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    text-align: center;
  }

  .st-dash-metric-value {
    font-size: 36px;
    font-weight: 800;
    line-height: 1.05;
    font-variant-numeric: tabular-nums;
    background: linear-gradient(135deg, var(--st-brand), #8b5cf6);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
  }

  .st-dash-metric-label {
    color: var(--st-text-muted);
    font-size: 12px;
    font-weight: 600;
  }

  .st-dash-progress {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .st-dash-progress-ring {
    width: 112px;
    height: 112px;
  }

  .st-dash-progress-value {
    position: absolute;
    color: var(--st-brand);
    font-size: 22px;
    font-weight: 800;
  }

  .st-dash-placeholder {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    text-align: center;
  }

  .st-dash-placeholder-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 48px;
    height: 48px;
    border-radius: 16px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 20px;
  }

  .st-dash-placeholder-title {
    color: var(--st-text-primary);
    font-size: 15px;
    font-weight: 700;
  }

  .st-dash-placeholder-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.6;
  }

  .st-dash-placeholder-value {
    color: var(--st-brand);
    font-size: 18px;
    font-weight: 800;
  }

  .dark .st-dash-topbar,
  .dark .st-dash-summary-card,
  .dark .st-dash-widget {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
  }

  .dark .st-dash-title,
  .dark .st-dash-summary-value,
  .dark .st-dash-empty-title,
  .dark .st-dash-widget-title-input,
  .dark .st-dash-placeholder-title {
    color: var(--st-text-primary);
  }

  .dark .st-dash-desc,
  .dark .st-dash-summary-hint,
  .dark .st-dash-empty-desc,
  .dark .st-dash-add-copy span,
  .dark .st-dash-placeholder-desc {
    color: var(--st-text-muted);
  }

  .dark .st-dash-kicker {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-dash-badge {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-dash-pill,
  .dark .st-dash-empty-pill,
  .dark .st-dash-add-btn,
  .dark .st-dash-remove-btn,
  .dark .st-dash-select {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
  }

  .dark .st-dash-pill--primary {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-dash-pill--info {
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .dark .st-dash-add-icon,
  .dark .st-dash-placeholder-icon {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-dash-empty {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
  }

  .dark .st-dash-empty-icon {
    background: var(--st-bg-sunken);
    color: var(--st-brand);
  }

  .dark .st-dash-summary-label,
  .dark .st-dash-widget-kicker {
    color: var(--st-text-muted);
  }

  .dark .st-dash-widget-head,
  .dark .st-dash-widget-config {
    border-color: var(--st-border);
  }

  @media (max-width: 1200px) {
    .st-dash-topbar,
    .st-dash-grid {
      grid-template-columns: 1fr;
    }
  }

  @media (max-width: 1024px) {
    .st-dash-summary-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
