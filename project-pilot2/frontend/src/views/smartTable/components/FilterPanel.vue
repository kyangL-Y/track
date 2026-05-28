<template>
  <Teleport to="body">
    <div v-if="modelValue" class="st-sheet-backdrop" @click.self="close">
      <div class="st-sheet">
        <header class="st-sheet-head">
          <div class="st-sheet-head-main">
            <div class="st-sheet-title-row">
              <h3 class="st-sheet-title">筛选当前数据视图</h3>
              <span class="st-sheet-badge">{{ validFilterCount }} 条生效规则</span>
            </div>
          </div>
          <button type="button" class="st-sheet-close" aria-label="关闭筛选面板" @click="close">
            <span class="icon-close text-xl"></span>
          </button>
        </header>

        <div class="st-sheet-body">
          <section class="st-sheet-main">
            <div class="st-panel-card">
              <div class="st-panel-section-head">
                <div>
                  <div class="st-panel-section-title">规则组合</div>
                </div>
                <button type="button" class="st-secondary-btn" @click="addFilter">
                  <span class="icon-add"></span>
                  添加规则
                </button>
              </div>

              <div class="st-logic-switcher">
                <div class="st-logic-copy">
                  <span class="st-logic-label">匹配方式</span>
                  <strong>{{ logicLabel }}</strong>
                  <span>{{ logicDescription }}</span>
                </div>
                <div class="st-logic-actions">
                  <button
                    v-for="item in logicOptions"
                    :key="item.value"
                    type="button"
                    class="st-segment-btn"
                    :class="{ 'st-segment-btn--active': logic === item.value }"
                    @click="logic = item.value"
                  >
                    {{ item.label }}
                  </button>
                </div>
              </div>

              <div class="st-rule-list">
                <article
                  v-for="(filter, index) in filters"
                  :key="filter.draftKey"
                  class="st-rule-card"
                  :class="{
                    'st-rule-card--complete': isFilterComplete(filter),
                    'st-rule-card--draft': !isFilterComplete(filter),
                  }"
                >
                  <div class="st-rule-head">
                    <div class="st-rule-copy">
                      <div class="st-rule-heading-row">
                        <span class="st-rule-index">规则 {{ formatIndex(index) }}</span>
                        <span
                          class="st-rule-state"
                          :class="{
                            'st-rule-state--complete': isFilterComplete(filter),
                            'st-rule-state--draft': !isFilterComplete(filter),
                          }"
                        >
                          {{ isFilterComplete(filter) ? '已就绪' : '待补充' }}
                        </span>
                      </div>
                      <strong class="st-rule-title">{{ getFilterTitle(filter, index) }}</strong>
                    </div>
                    <button
                      type="button"
                      class="st-icon-btn st-icon-btn--danger"
                      aria-label="删除规则"
                      @click="removeFilter(index)"
                    >
                      <span class="icon-delete"></span>
                    </button>
                  </div>

                  <div class="st-rule-grid">
                    <label class="st-field">
                      <span class="st-label">字段</span>
                      <select v-model="filter.field" class="st-input">
                        <option value="">选择字段</option>
                        <option
                          v-for="field in normalizedFields"
                          :key="field.fieldKey"
                          :value="field.fieldKey"
                        >
                          {{ field.name }}
                        </option>
                      </select>
                    </label>

                    <label class="st-field">
                      <span class="st-label">条件</span>
                      <select v-model="filter.operator" class="st-input">
                        <option
                          v-for="operator in operatorOptions"
                          :key="operator.value"
                          :value="operator.value"
                        >
                          {{ operator.label }}
                        </option>
                      </select>
                    </label>

                    <label class="st-field st-field--wide">
                      <span class="st-label">匹配值</span>
                      <input
                        v-if="needsFilterValue(filter.operator)"
                        v-model="filter.value"
                        type="text"
                        class="st-input"
                        placeholder="输入筛选值"
                      />
                      <div v-else class="st-static-hint">当前条件无需输入值</div>
                    </label>
                  </div>
                </article>
              </div>
            </div>
          </section>
        </div>

        <footer class="st-sheet-foot">
          <button type="button" class="st-secondary-btn" @click="clearFilters">重置全部</button>
          <div class="st-foot-actions">
            <button type="button" class="st-secondary-btn" @click="close">取消</button>
            <button type="button" class="st-primary-btn" @click="apply">
              应用筛选
              <span v-if="validFilterCount" class="st-primary-count">{{ validFilterCount }}</span>
            </button>
          </div>
        </footer>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
  import { computed, ref, watch } from 'vue'

  const operatorOptions = [
    { value: 'equals', label: '等于' },
    { value: 'not_equals', label: '不等于' },
    { value: 'contains', label: '包含' },
    { value: 'not_contains', label: '不包含' },
    { value: 'starts_with', label: '开头是' },
    { value: 'ends_with', label: '结尾是' },
    { value: 'is_empty', label: '为空' },
    { value: 'is_not_empty', label: '不为空' },
    { value: 'greater_than', label: '大于' },
    { value: 'less_than', label: '小于' },
  ]

  const logicOptions = [
    { value: 'AND', label: '全部满足' },
    { value: 'OR', label: '任一满足' },
  ]

  const props = defineProps({
    modelValue: Boolean,
    fields: { type: Array, default: () => [] },
    initialFilters: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['update:modelValue', 'apply'])

  const filters = ref([])
  const logic = ref('AND')
  let draftKeySeed = 0

  const normalizedFields = computed(() => (Array.isArray(props.fields) ? props.fields : []))

  const validFilters = computed(() =>
    filters.value.filter(
      filter =>
        filter.field &&
        filter.operator &&
        (!needsFilterValue(filter.operator) || String(filter.value ?? '').trim() !== '')
    )
  )

  const validFilterCount = computed(() => validFilters.value.length)
  const incompleteFilterCount = computed(() => filters.value.length - validFilterCount.value)

  const activeFieldNames = computed(() => {
    const fieldMap = new Map(
      normalizedFields.value.map(field => [field.fieldKey, field.name || field.fieldKey])
    )

    return Array.from(
      new Set(validFilters.value.map(filter => fieldMap.get(filter.field) || filter.field))
    )
  })

  const activeFieldCount = computed(() => activeFieldNames.value.length)
  const logicLabel = computed(() => (logic.value === 'OR' ? '任一满足' : '全部满足'))
  const logicDescription = computed(() =>
    logic.value === 'OR' ? '只要命中任意一条规则就会保留记录。' : '仅保留同时满足全部规则的记录。'
  )
  const contextPills = computed(() => [
    {
      label: `${logicLabel.value} · ${logic.value}`,
      tone: logic.value === 'OR' ? 'warn' : 'accent',
    },
    {
      label: activeFieldCount.value ? `涉及 ${activeFieldCount.value} 个字段` : '等待选择字段',
      tone: activeFieldCount.value ? 'neutral' : 'soft',
    },
    {
      label: incompleteFilterCount.value ? `${incompleteFilterCount.value} 条待补全` : '规则已完整',
      tone: incompleteFilterCount.value ? 'soft' : 'success',
    },
  ])
  const summaryCards = computed(() => [
    {
      label: '有效规则',
      value: validFilterCount.value,
      hint: validFilterCount.value ? '会写入当前视图筛选条件' : '还没有生效中的规则',
    },
    {
      label: '待补全',
      value: incompleteFilterCount.value,
      hint: incompleteFilterCount.value
        ? '缺字段或匹配值，当前不会参与过滤'
        : '每条规则都可以正常工作',
    },
    {
      label: '逻辑模式',
      value: logicLabel.value,
      hint: logicDescription.value,
    },
  ])

  watch(
    () => props.modelValue,
    isVisible => {
      if (!isVisible) return

      const clonedFilters =
        Array.isArray(props.initialFilters) && props.initialFilters.length > 0
          ? props.initialFilters.map(filter => ({
              field: filter.field || '',
              operator: filter.operator || 'equals',
              value: filter.value ?? '',
              draftKey: createDraftKey(),
            }))
          : [createEmptyFilter()]

      logic.value = clonedFilters[0]?.logic === 'OR' ? 'OR' : 'AND'
      filters.value = clonedFilters
    }
  )

  function createEmptyFilter() {
    return { field: '', operator: 'equals', value: '', draftKey: createDraftKey() }
  }

  function createDraftKey() {
    draftKeySeed += 1
    return `filter-draft-${draftKeySeed}`
  }

  function formatIndex(index) {
    return String(index + 1).padStart(2, '0')
  }

  function needsFilterValue(operator) {
    return !['is_empty', 'is_not_empty'].includes(operator)
  }

  function resolveFieldName(fieldKey) {
    if (!fieldKey) return ''
    const matchedField = normalizedFields.value.find(field => field.fieldKey === fieldKey)
    return matchedField?.name || fieldKey
  }

  function resolveOperatorLabel(operator) {
    return operatorOptions.find(item => item.value === operator)?.label || '未选择条件'
  }

  function isFilterComplete(filter) {
    return (
      !!filter.field &&
      !!filter.operator &&
      (!needsFilterValue(filter.operator) || String(filter.value ?? '').trim() !== '')
    )
  }

  function getFilterTitle(filter, index) {
    if (filter.field) {
      return `${resolveFieldName(filter.field)} · ${resolveOperatorLabel(filter.operator)}`
    }

    return `配置第 ${index + 1} 条视图条件`
  }

  function getFilterDescription(filter) {
    if (!filter.field) {
      return '先选择字段，再决定匹配方式和值。'
    }

    if (!needsFilterValue(filter.operator)) {
      return `${resolveFieldName(filter.field)} 将按“${resolveOperatorLabel(filter.operator)}”直接判断，无需额外输入值。`
    }

    if (String(filter.value ?? '').trim() === '') {
      return `${resolveFieldName(filter.field)} 已选择条件，还需要补充匹配值。`
    }

    return `当 ${resolveFieldName(filter.field)} ${resolveOperatorLabel(filter.operator)} “${String(filter.value).trim()}” 时命中该规则。`
  }

  function renderFilterValue(filter) {
    if (!needsFilterValue(filter.operator)) {
      return '自动判断'
    }

    const value = String(filter.value ?? '').trim()
    return value || '待输入'
  }

  function addFilter() {
    filters.value.push(createEmptyFilter())
  }

  function removeFilter(index) {
    filters.value.splice(index, 1)
    if (!filters.value.length) {
      filters.value = [createEmptyFilter()]
    }
  }

  function clearFilters() {
    filters.value = [createEmptyFilter()]
    logic.value = 'AND'
  }

  function close() {
    emit('update:modelValue', false)
  }

  function apply() {
    emit('apply', {
      filters: validFilters.value.map(filter => ({
        field: filter.field,
        operator: filter.operator,
        value: filter.value,
      })),
      logic: logic.value,
    })
    close()
  }
</script>

<style scoped>
  .st-sheet-backdrop {
    position: fixed;
    inset: 0;
    z-index: 140;
    display: flex;
    align-items: stretch;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }

  .st-sheet {
    width: min(50vw, 760px);
    height: 100%;
    overflow: hidden;
    display: flex;
    flex-direction: column;
    border-radius: 0;
    border: none;
    border-left: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    box-shadow: var(--st-shadow-lg);
    animation: st-drawer-in 0.2s ease;
  }

  @keyframes st-drawer-in {
    from {
      transform: translateX(100%);
      opacity: 0;
    }
    to {
      transform: translateX(0);
      opacity: 1;
    }
  }

  .st-sheet-head,
  .st-sheet-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 0 16px;
    height: 48px;
    border-bottom: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .st-sheet-foot {
    border-bottom: none;
    border-top: 1px solid var(--st-border);
  }

  .st-sheet-head-main {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .st-sheet-kicker {
    display: none;
  }

  .st-sheet-title-row {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 0;
  }

  .st-sheet-title {
    margin: 0;
    font-size: 14px;
    line-height: 1.4;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .st-sheet-badge {
    display: inline-flex;
    align-items: center;
    min-height: 20px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .st-sheet-desc {
    display: none;
  }

  .st-context-pills {
    display: none;
  }

  .st-context-pill,
  .st-rule-state,
  .st-rule-meta-chip {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 600;
  }

  .st-context-pill {
    border: 1px solid var(--st-border-light);
    color: var(--st-text-secondary);
    background: var(--st-bg-surface);
  }

  .st-context-pill--accent {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
    background: var(--st-brand-light);
  }

  .st-context-pill--warn {
    border-color: var(--st-warning-light);
    color: var(--st-warning);
    background: var(--st-warning-light);
  }

  .st-context-pill--success {
    border-color: var(--st-success-light);
    color: var(--st-success);
    background: var(--st-success-light);
  }

  .st-context-pill--soft {
    border-color: var(--st-border-light);
    color: var(--st-text-muted);
    background: var(--st-bg-sunken);
  }

  .st-context-pill--neutral {
    border-color: var(--st-border-light);
    color: var(--st-text-secondary);
    background: var(--st-bg-surface);
  }

  .st-sheet-close,
  .st-icon-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border: none;
    border-radius: var(--st-radius-sm);
    background: transparent;
    color: var(--st-text-muted);
    cursor: pointer;
    transition:
      background 0.2s ease,
      color 0.2s ease,
      transform 0.2s ease;
  }

  .st-sheet-close:hover,
  .st-icon-btn:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
    transform: translateY(-1px);
  }

  .st-icon-btn--danger {
    color: var(--st-error);
    background: var(--st-error-light);
  }

  .st-icon-btn--danger:hover {
    background: var(--st-error-light);
    color: var(--st-error);
  }

  .st-sheet-body {
    flex: 1;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    padding: 0;
  }

  .st-sheet-main,
  .st-sheet-aside {
    padding-top: 0;
  }

  /* 飞书：隐藏 aside 统计区 */
  .st-sheet-aside {
    display: none;
  }

  .st-panel-card,
  .st-aside-card,
  .st-note-card {
    border: none;
    border-radius: 0;
    background: var(--st-bg-surface);
    box-shadow: none;
  }

  .st-panel-card {
    padding: 8px 12px;
  }

  /* 飞书：隐藏 summary 统计卡片 */
  .st-summary-grid {
    display: none;
  }

  .st-panel-section-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }

  .st-panel-section-title,
  .st-note-title {
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 600;
  }

  .st-panel-section-desc {
    display: none;
  }

  .st-logic-switcher {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-top: 8px;
    padding: 8px 10px;
    border-radius: var(--st-radius-md);
    background: var(--st-bg-sunken);
  }

  .st-logic-copy {
    display: flex;
    flex-direction: column;
    gap: 4px;
    color: var(--st-text-secondary);
    font-size: 13px;
  }

  .st-logic-label,
  .st-label,
  .st-aside-label {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.03em;
    color: var(--st-text-muted);
    text-transform: uppercase;
  }

  .st-logic-copy strong,
  .st-aside-value {
    color: var(--st-text-primary);
    font-size: 20px;
    font-weight: 700;
  }

  .st-logic-actions {
    display: inline-flex;
    gap: 8px;
    padding: 6px;
    border-radius: 16px;
    background: var(--st-bg-elevated);
  }

  .st-segment-btn,
  .st-secondary-btn,
  .st-primary-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-height: 44px;
    padding: 0 16px;
    border-radius: 14px;
    font-size: 14px;
    font-weight: 600;
    cursor: pointer;
    transition:
      background var(--st-transition-fast),
      color var(--st-transition-fast),
      border-color var(--st-transition-fast),
      transform var(--st-transition-fast),
      box-shadow var(--st-transition-fast);
  }

  .st-segment-btn,
  .st-secondary-btn {
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
  }

  .st-segment-btn:hover,
  .st-secondary-btn:hover {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
    transform: none;
  }

  .st-segment-btn--active,
  .st-primary-btn {
    border: 1px solid var(--st-brand);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    box-shadow: none;
  }

  .st-primary-btn:hover {
    transform: none;
    box-shadow: none;
    background: var(--st-brand-hover);
  }

  .st-primary-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 18px;
    height: 18px;
    padding: 0 4px;
    border-radius: 999px;
    background: var(--st-badge-on-brand);
    font-size: 11px;
  }

  .st-rule-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-top: 8px;
  }

  .st-rule-card {
    padding: 8px;
    border-radius: 8px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    box-shadow: none;
  }

  .st-rule-card--complete {
    border-color: var(--st-border);
    background: var(--st-bg-surface);
  }

  .st-rule-card--draft {
    border-style: dashed;
    border-color: var(--st-border-strong);
  }

  .st-rule-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }

  .st-rule-index {
    display: inline-flex;
    align-items: center;
    min-height: 20px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 0;
  }

  .st-rule-copy {
    min-width: 0;
  }

  .st-rule-heading-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-rule-title {
    display: block;
    margin-top: 4px;
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 600;
    line-height: 1.4;
  }

  .st-rule-desc {
    margin: 6px 0 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.65;
  }

  .st-rule-state--complete {
    color: var(--st-success);
    background: var(--st-success-light);
  }

  .st-rule-state--draft {
    color: var(--st-warning);
    background: var(--st-warning-light);
  }

  .st-rule-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;
  }

  .st-field {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .st-field--wide {
    grid-column: 1 / -1;
  }

  .st-input,
  .st-static-hint {
    width: 100%;
    min-height: 32px;
    border: 1px solid var(--st-border);
    border-radius: var(--st-radius-sm);
    background: var(--st-bg-surface);
    padding: 0 10px;
    color: var(--st-text-primary);
    font-size: 13px;
    outline: none;
    transition:
      border-color var(--st-transition),
      box-shadow var(--st-transition);
  }

  .st-input:focus {
    border-color: var(--st-border-focus);
    box-shadow: 0 0 0 2px rgba(20, 86, 240, 0.12);
    background: var(--st-bg-surface);
  }

  .st-static-hint {
    display: flex;
    align-items: center;
    color: var(--st-text-disabled);
  }

  .st-rule-meta-list {
    display: none;
  }

  .st-sheet-aside {
    display: none;
  }

  .st-foot-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 12px;
  }

  @media (max-width: 1024px) {
    .st-sheet-body {
      flex-direction: column;
    }
  }

  @media (max-width: 768px) {
    .st-sheet-backdrop {
      align-items: flex-end;
      justify-content: stretch;
    }

    .st-sheet {
      width: 100%;
      height: 85vh;
      border-left: none;
      border-top: 1px solid var(--st-border);
      border-radius: var(--st-radius-xl) var(--st-radius-xl) 0 0;
      animation: st-sheet-up 0.2s ease;
    }

    @keyframes st-sheet-up {
      from {
        transform: translateY(100%);
      }
      to {
        transform: translateY(0);
      }
    }

    .st-sheet-head {
      padding-top: calc(18px + env(safe-area-inset-top));
    }

    .st-rule-grid {
      grid-template-columns: 1fr;
    }

    .st-summary-grid {
      grid-template-columns: 1fr;
    }

    .st-rule-head {
      align-items: flex-start;
    }

    .st-foot-actions {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      width: 100%;
      gap: 10px;
    }

    .st-foot-actions > button,
    .st-sheet-foot > button {
      min-height: 44px;
      width: 100%;
    }

    .st-sheet-foot > button {
      flex: 0 0 100%;
    }
  }
</style>
