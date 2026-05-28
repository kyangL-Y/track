<template>
  <section class="basehub-card dashboard-panel">
    <header class="dashboard-header">
      <div>
        <strong>仪表盘视图</strong>
        <p>汇总关键指标、分布趋势和最新记录，适合管理层快速查看。</p>
      </div>
      <span>{{ viewState?.visibleRows || 0 }} 条</span>
    </header>

    <p v-if="error" class="dashboard-error">{{ error }}</p>
    <div v-if="loading" class="dashboard-empty">仪表盘加载中...</div>
    <div v-else-if="!rows.length" class="dashboard-empty">当前没有记录数据。</div>
    <template v-else>
      <div class="kpi-grid">
        <article v-for="item in kpis" :key="item.key" class="kpi-card">
          <small>{{ item.label }}</small>
          <strong>{{ formatValue(item.value, item.suffix) }}</strong>
        </article>
      </div>

      <div class="dashboard-main-grid">
        <section class="dashboard-card">
          <div class="dashboard-card-header">
            <strong>分布概览</strong>
            <span>{{ chartMeta }}</span>
          </div>
          <div v-if="chartPoints.length" class="bar-list">
            <article v-for="point in chartPoints" :key="point.label" class="bar-item">
              <div class="bar-copy">
                <span>{{ point.label }}</span>
                <strong>{{ formatNumber(point.value) }}</strong>
              </div>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: `${point.rate}%` }"></div>
              </div>
            </article>
          </div>
          <p v-else class="dashboard-tip">暂无可用分组数据。</p>
        </section>

        <section class="dashboard-card">
          <div class="dashboard-card-header">
            <strong>最新记录</strong>
            <span>Top {{ latestRows.length }}</span>
          </div>
          <ul class="latest-list">
            <li
              v-for="record in latestRows"
              :key="record.id"
              class="latest-item"
              :class="{ active: Number(activeRecordId) === Number(record.id) }"
              @click="$emit('select-record', record.id)"
            >
              <div class="latest-title">
                <strong>{{ resolvePrimaryValue(record) || `记录 #${record.id}` }}</strong>
                <small>#{{ record.id }}</small>
              </div>
              <div class="latest-meta">
                <span v-for="field in previewFields" :key="`${record.id}-${field.id}`">
                  {{ field.name }}: {{ resolveDisplayValue(record, field.id) || '-' }}
                </span>
              </div>
            </li>
          </ul>
        </section>
      </div>
    </template>
  </section>
</template>

<script setup>
  import { computed } from 'vue'
  import { getPrimaryField } from '@/views/basehub/utils'

  const props = defineProps({
    fields: {
      type: Array,
      default: () => [],
    },
    rows: {
      type: Array,
      default: () => [],
    },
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
    activeRecordId: {
      type: Number,
      default: null,
    },
  })

  defineEmits(['select-record'])

  const kpis = computed(() => (Array.isArray(props.viewState?.kpis) ? props.viewState.kpis : []))
  const latestRows = computed(() =>
    Array.isArray(props.viewState?.latestRows) ? props.viewState.latestRows : []
  )
  const primaryField = computed(() => getPrimaryField(props.fields))
  const previewFields = computed(() => {
    const primaryId = Number(primaryField.value?.id || 0)
    return props.fields.filter(field => Number(field.id) !== primaryId).slice(0, 2)
  })
  const chartMeta = computed(() => {
    const chart = props.viewState?.chart || {}
    const dimension = chart.dimensionFieldName || '维度'
    const aggregation = chart.aggregation || 'count'
    return `${dimension} · ${aggregation}`
  })
  const chartPoints = computed(() => {
    const points = Array.isArray(props.viewState?.chart?.points)
      ? props.viewState.chart.points.slice(0, 6)
      : []
    const maxValue = points.reduce((max, point) => Math.max(max, Number(point.value || 0)), 0)
    return points.map(point => ({
      ...point,
      rate: maxValue > 0 ? Math.max(6, Math.round((Number(point.value || 0) / maxValue) * 100)) : 0,
    }))
  })

  function resolvePrimaryValue(record) {
    if (!record) return ''
    return resolveDisplayValue(record, primaryField.value?.id)
  }

  function resolveDisplayValue(record, fieldId) {
    if (!record || !fieldId) return ''
    return String(record?.values?.[fieldId] ?? '').trim()
  }

  function formatNumber(value) {
    const numeric = Number(value)
    if (!Number.isFinite(numeric)) return '0'
    return numeric.toLocaleString('zh-CN', { maximumFractionDigits: numeric % 1 === 0 ? 0 : 2 })
  }

  function formatValue(value, suffix = '') {
    return `${formatNumber(value)}${suffix || ''}`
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

  .dashboard-panel {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .dashboard-header {
    display: flex;
    justify-content: space-between;
    gap: 12px;
  }

  .dashboard-header strong {
    color: #0f172a;
    font-size: 15px;
  }

  .dashboard-header p {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .dashboard-header span {
    color: #64748b;
    font-size: 12px;
  }

  .dashboard-error {
    margin: 0;
    color: #b91c1c;
    font-size: 13px;
  }

  .dashboard-empty {
    border: 1px dashed rgba(148, 163, 184, 0.45);
    border-radius: 14px;
    background: rgba(248, 250, 252, 0.8);
    color: #64748b;
    font-size: 13px;
    padding: 16px;
  }

  .kpi-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 10px;
  }

  .kpi-card {
    border: 1px solid rgba(219, 234, 254, 0.95);
    border-radius: 14px;
    background: linear-gradient(165deg, #eff6ff 0%, #f0fdfa 100%);
    padding: 12px;
  }

  .kpi-card small {
    color: #64748b;
    font-size: 12px;
  }

  .kpi-card strong {
    display: block;
    margin-top: 6px;
    color: #0f172a;
    font-size: 24px;
    line-height: 1.1;
  }

  .dashboard-main-grid {
    display: grid;
    grid-template-columns: 1.2fr 1fr;
    gap: 12px;
  }

  .dashboard-card {
    border: 1px solid rgba(226, 232, 240, 0.95);
    border-radius: 14px;
    background: #fff;
    padding: 12px;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .dashboard-card-header {
    display: flex;
    justify-content: space-between;
    gap: 10px;
    align-items: center;
  }

  .dashboard-card-header strong {
    color: #0f172a;
    font-size: 13px;
  }

  .dashboard-card-header span {
    color: #64748b;
    font-size: 12px;
  }

  .bar-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .bar-item {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .bar-copy {
    display: flex;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
  }

  .bar-copy span {
    color: #475569;
  }

  .bar-copy strong {
    color: #0f172a;
  }

  .bar-track {
    width: 100%;
    height: 8px;
    border-radius: 999px;
    background: #e2e8f0;
    overflow: hidden;
  }

  .bar-fill {
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
  }

  .latest-list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .latest-item {
    border: 1px solid rgba(226, 232, 240, 0.95);
    border-radius: 12px;
    padding: 10px;
    cursor: pointer;
  }

  .latest-item.active {
    border-color: rgba(37, 99, 235, 0.45);
    background: rgba(239, 246, 255, 0.7);
  }

  .latest-title {
    display: flex;
    justify-content: space-between;
    gap: 8px;
    align-items: baseline;
  }

  .latest-title strong {
    color: #0f172a;
    font-size: 13px;
  }

  .latest-title small {
    color: #94a3b8;
    font-size: 11px;
  }

  .latest-meta {
    margin-top: 6px;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .latest-meta span {
    color: #64748b;
    font-size: 12px;
  }

  .dashboard-tip {
    margin: 0;
    color: #64748b;
    font-size: 12px;
  }

  @media (max-width: 980px) {
    .kpi-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .dashboard-main-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
