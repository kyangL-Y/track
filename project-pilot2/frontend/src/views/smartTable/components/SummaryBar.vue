<template>
  <div v-if="enabled" class="st-summary-root">
    <div class="st-summary-rail">
      <span class="st-summary-rail-kicker">汇总</span>
      <span class="st-summary-rail-count">{{ activeSummaryCount }}</span>
    </div>
    <div
      v-for="field in fields"
      :key="field.id"
      class="st-summary-col"
      :style="{ width: (field.width || 150) + 'px', minWidth: (field.width || 150) + 'px' }"
    >
      <template v-if="isNumericField(field)">
        <div
          class="st-summary-cell group"
          :class="{ 'st-summary-cell--active': config[field.fieldKey] }"
          @click="toggleMenu(field.fieldKey)"
        >
          <div class="st-summary-cell-copy">
            <span class="st-summary-cell-label">
              {{ config[field.fieldKey] || 'Σ 汇总' }}
            </span>
            <strong v-if="config[field.fieldKey]" class="st-summary-cell-value">
              {{ computeValue(field) }}
            </strong>
            <span v-else class="st-summary-cell-hint">点击选择聚合方式</span>
          </div>
          <div v-if="openMenu === field.fieldKey" ref="menuRef" class="st-summary-menu">
            <button
              v-for="fn in functions"
              :key="fn"
              class="st-summary-menu-item"
              :class="{ 'st-summary-menu-item--active': config[field.fieldKey] === fn }"
              @click.stop="setFunction(field.fieldKey, fn)"
            >
              {{ fn }}
            </button>
            <button
              v-if="config[field.fieldKey]"
              class="st-summary-menu-item st-summary-menu-item--muted"
              @click.stop="setFunction(field.fieldKey, null)"
            >
              清除
            </button>
          </div>
        </div>
      </template>
    </div>
    <div class="st-summary-rail st-summary-rail--end"></div>
  </div>
</template>

<script setup>
  import { computed, ref, onMounted, onBeforeUnmount } from 'vue'

  const props = defineProps({
    fields: { type: Array, default: () => [] },
    records: { type: Array, default: () => [] },
    enabled: { type: Boolean, default: true },
  })

  const functions = ['SUM', 'AVG', 'COUNT', 'MIN', 'MAX']
  const config = ref({})
  const openMenu = ref(null)
  const menuRef = ref(null)
  const numericTypes = ['number', 'currency', 'percent', 'rating', 'progress', 'formula']
  const activeSummaryCount = computed(() => Object.keys(config.value).length)

  function isNumericField(field) {
    return numericTypes.includes(field.fieldType)
  }

  function toggleMenu(key) {
    openMenu.value = openMenu.value === key ? null : key
  }

  function setFunction(key, fn) {
    if (fn) {
      config.value[key] = fn
    } else {
      delete config.value[key]
    }
    config.value = { ...config.value }
    openMenu.value = null
  }

  function handleClickOutside(event) {
    if (openMenu.value && menuRef.value && !menuRef.value.contains(event.target)) {
      openMenu.value = null
    }
  }

  onMounted(() => {
    document.addEventListener('click', handleClickOutside)
  })

  onBeforeUnmount(() => {
    document.removeEventListener('click', handleClickOutside)
  })

  function getValues(field) {
    return props.records
      .map(r => r[field.fieldKey])
      .filter(v => v !== null && v !== undefined && v !== '')
      .map(Number)
      .filter(n => !isNaN(n))
  }

  function formatNum(n) {
    return Number.isInteger(n) ? n.toString() : n.toFixed(2)
  }

  function computeValue(field) {
    const fn = config.value[field.fieldKey]
    if (!fn) return ''
    const vals = getValues(field)
    if (vals.length === 0) return '-'
    switch (fn) {
      case 'SUM':
        return formatNum(vals.reduce((a, b) => a + b, 0))
      case 'AVG':
        return formatNum(vals.reduce((a, b) => a + b, 0) / vals.length)
      case 'COUNT':
        return vals.length
      case 'MIN':
        return formatNum(Math.min(...vals))
      case 'MAX':
        return formatNum(Math.max(...vals))
      default:
        return ''
    }
  }
</script>

<style scoped>
  .st-summary-root {
    display: flex;
    align-items: stretch;
    border-top: 1px solid var(--st-border-light);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: var(--st-text-xs);
  }

  .st-summary-rail {
    width: 40px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 4px;
    padding: 6px 4px;
  }

  .st-summary-rail-kicker {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
    writing-mode: vertical-rl;
    transform: rotate(180deg);
  }

  .st-summary-rail-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 24px;
    min-height: 24px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-summary-rail--end {
    opacity: 0;
  }

  .st-summary-col {
    padding: 6px 8px;
  }

  .st-summary-cell {
    position: relative;
    display: flex;
    min-height: 44px;
    align-items: center;
    border: 1px solid transparent;
    border-radius: var(--st-radius-md);
    padding: 8px 10px;
    cursor: pointer;
    transition:
      border-color var(--st-transition-base),
      background var(--st-transition-base),
      box-shadow var(--st-transition-base);
  }

  .st-summary-cell:hover {
    border-color: var(--st-border-brand);
    background: var(--st-bg-surface);
    box-shadow: var(--st-shadow-sm);
  }

  .st-summary-cell--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    box-shadow: var(--st-shadow-sm);
  }

  .st-summary-cell-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 3px;
  }

  .st-summary-cell-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-brand);
    background: var(--st-brand-light);
    display: inline-block;
    padding: 0 4px;
    border-radius: var(--st-radius-xs);
  }

  .st-summary-cell-value {
    color: var(--st-text-primary);
    font-family: var(--st-font-mono);
    font-size: 13px;
    font-weight: 700;
    line-height: 1.2;
  }

  .st-summary-cell-hint {
    color: var(--st-text-muted);
    font-size: 11px;
    line-height: 1.3;
    opacity: 0.72;
  }

  .st-summary-cell:hover .st-summary-cell-hint {
    opacity: 1;
  }

  .st-summary-menu {
    position: absolute;
    left: 0;
    bottom: calc(100% + 8px);
    z-index: 20;
    width: 128px;
    border: 1px solid var(--st-border);
    border-radius: var(--st-radius-md);
    background: var(--st-bg-elevated);
    padding: 6px;
    box-shadow: var(--st-shadow-md);
    backdrop-filter: blur(12px);
  }

  .st-summary-menu-item {
    width: 100%;
    border-radius: var(--st-radius-sm);
    padding: 8px 10px;
    text-align: left;
    font-size: 12px;
    color: var(--st-text-secondary);
    transition: background var(--st-transition-base);
  }

  .st-summary-menu-item:hover {
    background: var(--st-bg-hover);
  }

  .st-summary-menu-item--active {
    background: var(--st-bg-selected);
    color: var(--st-brand);
    font-weight: 700;
  }

  .st-summary-menu-item--muted {
    margin-top: 4px;
    border-top: 1px solid var(--st-border-light);
    color: var(--st-text-muted);
  }

  :global(.st-summary-bar) {
    border-radius: var(--st-radius-md);
    background: var(--st-bg-sunken);
    border: 1px solid var(--st-border-light);
    padding: 4px 8px;
  }
</style>
