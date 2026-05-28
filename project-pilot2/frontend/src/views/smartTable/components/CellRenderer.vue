<template>
  <div class="st-cell" :class="rootClass">
    <span v-if="isEmpty" class="st-cell-empty">空</span>

    <span
      v-else-if="isTextField"
      class="st-cell-text"
      :class="{ 'st-cell-text--primary': isPrimary }"
      :title="String(displayText)"
    >
      {{ displayText }}
    </span>

    <span v-else-if="field.fieldType === 'number'" class="st-cell-number">
      {{ formatNumber(value) }}
    </span>

    <span
      v-else-if="field.fieldType === 'currency'"
      class="st-cell-number st-cell-number--currency"
    >
      <span class="st-cell-number-prefix">¥</span>
      {{ formatCurrency(value) }}
    </span>

    <div v-else-if="field.fieldType === 'percent'" class="st-cell-progress-shell">
      <div class="st-cell-progress-track">
        <span
          class="st-cell-progress-fill"
          :class="pctColorClass"
          :style="{ width: `${boundedPercent}%` }"
        ></span>
      </div>
      <span class="st-cell-progress-value">{{ boundedPercent }}%</span>
    </div>

    <span
      v-else-if="field.fieldType === 'select' && selectOption"
      class="st-cell-pill"
      :style="selectPillStyle"
    >
      <span
        class="st-cell-pill-dot"
        :style="{ backgroundColor: selectOption.color || '#64748b' }"
      ></span>
      {{ selectOption.name }}
    </span>

    <div v-else-if="field.fieldType === 'multi_select'" class="st-cell-tag-list">
      <span
        v-for="tag in visibleMultiSelectValues"
        :key="tag.id || tag.name"
        class="st-cell-pill"
        :style="multiTagStyle(tag)"
      >
        <span class="st-cell-pill-dot" :style="{ backgroundColor: tag.color || '#64748b' }"></span>
        {{ tag.name || tag }}
      </span>
      <span v-if="hiddenMultiSelectCount > 0" class="st-cell-overflow-tag">
        +{{ hiddenMultiSelectCount }}
      </span>
    </div>

    <button
      v-else-if="field.fieldType === 'checkbox'"
      type="button"
      class="st-checkbox"
      :class="{ 'st-checkbox--checked': Boolean(value) }"
      tabindex="-1"
    >
      <svg v-if="value" width="12" height="12" viewBox="0 0 12 12" fill="none">
        <path
          d="M2.5 6L5 8.5L9.5 3.5"
          stroke="currentColor"
          stroke-width="1.8"
          stroke-linecap="round"
          stroke-linejoin="round"
        />
      </svg>
    </button>

    <span
      v-else-if="field.fieldType === 'date' || field.fieldType === 'datetime'"
      class="st-cell-token"
    >
      <span class="st-cell-token-mark"></span>
      {{ formatDate(value) }}
    </span>

    <a
      v-else-if="field.fieldType === 'url'"
      :href="resolvedUrl"
      target="_blank"
      class="st-cell-link"
      :title="String(value)"
      @click.stop
    >
      <span class="st-cell-link-mark"></span>
      <span class="st-cell-link-text">{{ extractDomain(value) }}</span>
    </a>

    <a
      v-else-if="field.fieldType === 'email'"
      :href="`mailto:${value}`"
      class="st-cell-link"
      @click.stop
    >
      <span class="st-cell-link-mark"></span>
      <span class="st-cell-link-text">{{ value }}</span>
    </a>

    <a
      v-else-if="field.fieldType === 'phone'"
      :href="`tel:${value}`"
      class="st-cell-link"
      @click.stop
    >
      <span class="st-cell-link-mark"></span>
      <span class="st-cell-link-text">{{ value }}</span>
    </a>

    <div v-else-if="field.fieldType === 'rating'" class="st-rating">
      <span
        v-for="index in 5"
        :key="index"
        class="st-rating-star"
        :class="{ 'st-rating-star--active': index <= ratingValue }"
      >
        ★
      </span>
    </div>

    <div v-else-if="field.fieldType === 'progress'" class="st-cell-progress-shell">
      <div class="st-cell-progress-track st-cell-progress-track--wide">
        <span
          class="st-cell-progress-fill"
          :class="progressColorClass"
          :style="{ width: `${progressPct}%` }"
        ></span>
      </div>
      <span class="st-cell-progress-value">{{ progressPct }}%</span>
    </div>

    <div v-else-if="field.fieldType === 'person'" class="st-person">
      <span class="st-person-avatar" :style="avatarStyle">
        {{ personInitial }}
      </span>
      <span class="st-person-name">{{ value }}</span>
    </div>

    <div v-else-if="field.fieldType === 'formula'" class="st-formula">
      <span class="st-formula-badge">ƒx</span>
      <span class="st-formula-value">{{ formatFormulaValue(value) }}</span>
    </div>

    <div v-else-if="field.fieldType === 'ai_autofill'" class="st-ai">
      <span v-if="value" class="st-cell-text">{{ value }}</span>
      <span v-else class="st-ai-placeholder">
        <span class="st-ai-placeholder-mark"></span>
        AI 生成
      </span>
      <button
        v-if="value"
        type="button"
        class="st-ai-action"
        title="重新生成"
        @click.stop="$emit('ai-regenerate')"
      >
        ↻
      </button>
    </div>

    <span
      v-else-if="field.fieldType === 'created_time' || field.fieldType === 'modified_time'"
      class="st-cell-token st-cell-token--quiet"
    >
      <span class="st-cell-token-mark st-cell-token-mark--quiet"></span>
      {{ formatDate(value) }}
    </span>

    <span v-else-if="field.fieldType === 'auto_number'" class="st-auto-number">#{{ value }}</span>

    <span v-else class="st-cell-text" :title="String(value)">
      {{ String(value) }}
    </span>
  </div>
</template>

<script setup>
  import { computed } from 'vue'

  const props = defineProps({
    field: { type: Object, required: true },
    value: { type: [String, Number, Boolean, Object, Array], default: null },
    isPrimary: { type: Boolean, default: false },
    isFocused: { type: Boolean, default: false },
  })

  defineEmits(['ai-regenerate'])

  const isEmpty = computed(() => {
    return props.value === null || props.value === undefined || props.value === ''
  })

  const isTextField = computed(() => ['text', 'textarea'].includes(props.field.fieldType))

  const displayText = computed(() => stripHtml(props.value))

  const ratingValue = computed(() => Number(props.value) || 0)

  const boundedPercent = computed(() => Math.min(Math.max(Number(props.value) || 0, 0), 100))

  const progressPct = computed(() => Math.min(Math.max(Number(props.value) || 0, 0), 100))

  const progressColorClass = computed(() => {
    if (progressPct.value >= 100) return 'st-cell-progress-fill--done'
    if (progressPct.value >= 60) return 'st-cell-progress-fill--mid'
    if (progressPct.value >= 30) return 'st-cell-progress-fill--low'
    return 'st-cell-progress-fill--start'
  })

  const pctColorClass = computed(() => {
    if (boundedPercent.value >= 80) return 'st-cell-progress-fill--done'
    if (boundedPercent.value >= 50) return 'st-cell-progress-fill--mid'
    if (boundedPercent.value >= 20) return 'st-cell-progress-fill--low'
    return 'st-cell-progress-fill--start'
  })

  const selectOption = computed(() => {
    if (props.field.fieldType !== 'select') return null
    return (props.field.options?.options || []).find(option => option.id === props.value) || null
  })

  const selectPillStyle = computed(() => buildTagStyle(selectOption.value))

  const multiSelectValues = computed(() => {
    if (!props.value) return []
    const options = props.field.options?.options || []
    const ids = Array.isArray(props.value)
      ? props.value
      : String(props.value)
          .split(',')
          .map(item => item.trim())
          .filter(Boolean)

    return ids.map(id => options.find(option => option.id === id) || { name: id, color: '#64748b' })
  })

  const visibleMultiSelectValues = computed(() => multiSelectValues.value.slice(0, 2))

  const hiddenMultiSelectCount = computed(() => Math.max(multiSelectValues.value.length - 2, 0))

  const avatarPalette = ['#3370FF', '#0F766E', '#7C3AED', '#EA580C', '#DC2626', '#0891B2']

  const avatarStyle = computed(() => {
    const label = String(props.value || '?')
    const index = label.charCodeAt(0) % avatarPalette.length
    return { background: avatarPalette[index] }
  })

  const personInitial = computed(() =>
    String(props.value || '?')
      .charAt(0)
      .toUpperCase()
  )

  const rootClass = computed(() => ({
    'st-cell--primary': props.isPrimary,
    'st-cell--focused': props.isFocused,
    'st-cell--numeric': [
      'number',
      'currency',
      'percent',
      'progress',
      'rating',
      'auto_number',
    ].includes(props.field.fieldType),
  }))

  const resolvedUrl = computed(() => {
    if (!props.value) return '#'
    const text = String(props.value)
    return /^https?:\/\//i.test(text) ? text : `https://${text}`
  })

  function buildTagStyle(option) {
    if (!option) return {}
    const color = option.color || '#64748b'
    return {
      color,
      borderColor: `${color}30`,
      backgroundColor: `${color}12`,
    }
  }

  function multiTagStyle(tag) {
    return buildTagStyle(tag)
  }

  function stripHtml(value) {
    if (value === null || value === undefined) return ''
    return String(value)
      .replace(/<[^>]*>/g, '')
      .trim()
  }

  function formatNumber(value) {
    const num = Number(value)
    return Number.isFinite(num) ? num.toLocaleString('zh-CN') : String(value)
  }

  function formatCurrency(value) {
    const num = Number(value)
    if (!Number.isFinite(num)) return String(value)
    return num.toLocaleString('zh-CN', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })
  }

  function formatDate(value) {
    if (!value) return ''

    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return String(value)

    const now = new Date()
    const diffMs = date.getTime() - now.getTime()
    const diffDays = Math.round(diffMs / 86400000)

    if (diffDays === 0) return '今天'
    if (diffDays === 1) return '明天'
    if (diffDays === -1) return '昨天'
    if (diffDays > 1 && diffDays <= 6) return `${diffDays} 天后`
    if (diffDays < -1 && diffDays >= -6) return `${Math.abs(diffDays)} 天前`

    const year = date.getFullYear()
    const month = `${date.getMonth() + 1}`.padStart(2, '0')
    const day = `${date.getDate()}`.padStart(2, '0')
    const hours = `${date.getHours()}`.padStart(2, '0')
    const minutes = `${date.getMinutes()}`.padStart(2, '0')

    if (
      props.field.fieldType === 'datetime' ||
      ['created_time', 'modified_time'].includes(props.field.fieldType)
    ) {
      if (year === now.getFullYear()) return `${month}-${day} ${hours}:${minutes}`
      return `${year}-${month}-${day} ${hours}:${minutes}`
    }

    if (year === now.getFullYear()) return `${month}-${day}`
    return `${year}-${month}-${day}`
  }

  function extractDomain(value) {
    if (!value) return ''
    try {
      const url = new URL(/^https?:\/\//i.test(String(value)) ? String(value) : `https://${value}`)
      return url.hostname.replace(/^www\./, '') + (url.pathname !== '/' ? url.pathname : '')
    } catch {
      return String(value)
    }
  }

  function formatFormulaValue(value) {
    if (value === null || value === undefined) return ''
    if (typeof value === 'number') {
      return Number.isInteger(value) ? value.toLocaleString('zh-CN') : value.toFixed(2)
    }
    if (typeof value === 'boolean') return value ? '是' : '否'
    return String(value)
  }
</script>

<style scoped>
  .st-cell {
    display: flex;
    align-items: center;
    width: 100%;
    min-width: 0;
    gap: 6px;
    overflow: hidden;
    color: var(--st-text-primary);
    line-height: 1.35;
  }

  .st-cell--numeric {
    justify-content: flex-end;
    text-align: right;
  }

  .st-cell--primary .st-cell-text,
  .st-cell--primary .st-person-name {
    font-weight: 600;
  }

  .st-cell-empty {
    color: var(--st-text-disabled);
    font-size: 11px;
    font-weight: 500;
  }

  .st-cell-text {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 12.5px;
  }

  .st-cell-number {
    font-variant-numeric: tabular-nums;
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .st-cell-number--currency {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }

  .st-cell-number-prefix {
    color: var(--st-text-muted);
    font-size: 11px;
    font-weight: 500;
  }

  .st-cell-progress-shell {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    min-width: 0;
  }

  .st-cell-progress-track {
    position: relative;
    flex: 1;
    min-width: 52px;
    height: 5px;
    overflow: hidden;
    border-radius: 999px;
    background: var(--st-border);
  }

  .st-cell-progress-track--wide {
    min-width: 68px;
  }

  .st-cell-progress-fill {
    display: block;
    height: 100%;
    border-radius: inherit;
  }

  .st-cell-progress-fill--done {
    background: var(--st-success);
  }

  .st-cell-progress-fill--mid {
    background: var(--st-brand);
  }

  .st-cell-progress-fill--low {
    background: var(--st-warning);
  }

  .st-cell-progress-fill--start {
    background: var(--st-text-disabled);
  }

  .st-cell-progress-value {
    width: 38px;
    flex-shrink: 0;
    text-align: right;
    font-size: 11px;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    color: var(--st-text-muted);
  }

  .st-cell-pill,
  .st-cell-token,
  .st-cell-overflow-tag {
    display: inline-flex;
    align-items: center;
    min-height: 20px;
    max-width: 100%;
    padding: 0 6px;
    border-radius: 6px;
    font-size: 11px;
    font-weight: 500;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .st-cell-pill {
    border: 1px solid transparent;
    background: var(--st-bg-sunken);
  }

  .st-cell-pill-dot {
    width: 5px;
    height: 5px;
    border-radius: 999px;
    flex-shrink: 0;
    margin-right: 4px;
  }

  .st-cell-tag-list {
    display: flex;
    align-items: center;
    gap: 4px;
    min-width: 0;
    overflow: hidden;
  }

  .st-cell-overflow-tag {
    border: none;
    background: var(--st-bg-hover);
    color: var(--st-text-muted);
  }

  .st-checkbox {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    border-radius: 4px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-surface);
    color: white;
    flex-shrink: 0;
  }

  .st-checkbox--checked {
    border-color: var(--st-brand);
    background: var(--st-brand);
  }

  .st-cell-token {
    gap: 6px;
    border: none;
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .st-cell-token--quiet {
    color: var(--st-text-muted);
  }

  .st-cell-token-mark,
  .st-cell-link-mark,
  .st-ai-placeholder-mark {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    flex-shrink: 0;
  }

  .st-cell-token-mark {
    background: var(--st-brand);
  }

  .st-cell-token-mark--quiet {
    background: var(--st-text-disabled);
  }

  .st-cell-link-mark {
    background: var(--st-info);
  }

  .st-cell-link {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-width: 0;
    color: var(--st-brand);
    font-size: 12px;
    text-decoration: none;
  }

  .st-cell-link:hover {
    opacity: 0.84;
  }

  .st-cell-link-text {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .st-rating {
    display: inline-flex;
    align-items: center;
    gap: 1px;
    color: var(--st-border-strong);
  }

  .st-rating-star {
    font-size: 12px;
    line-height: 1;
  }

  .st-rating-star--active {
    color: var(--st-warning);
  }

  .st-person {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  .st-person-avatar {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    border-radius: 999px;
    color: white;
    font-size: 10px;
    font-weight: 700;
    flex-shrink: 0;
  }

  .st-person-name {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 12.5px;
  }

  .st-formula {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  .st-formula-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 20px;
    height: 16px;
    border-radius: 4px;
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
    font-size: 10px;
    font-weight: 700;
    font-style: italic;
  }

  .st-formula-value {
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 12.5px;
    font-variant-numeric: tabular-nums;
  }

  .st-ai {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
    width: 100%;
  }

  .st-ai-placeholder {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 20px;
    padding: 0 6px;
    border-radius: 6px;
    border: 1px dashed var(--st-border-brand);
    background: var(--st-bg-sunken);
    color: var(--st-brand);
    font-size: 10px;
    font-weight: 600;
  }

  .st-ai-placeholder-mark {
    background: var(--st-brand);
  }

  .st-ai-action {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 22px;
    height: 22px;
    border-radius: 999px;
    color: var(--st-text-muted);
    flex-shrink: 0;
  }

  .st-ai-action:hover {
    background: var(--st-bg-sunken);
    color: var(--st-brand);
  }

  .st-auto-number {
    font-size: 11px;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    color: var(--st-text-muted);
  }
</style>
