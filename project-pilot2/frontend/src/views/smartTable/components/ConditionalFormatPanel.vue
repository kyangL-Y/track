<template>
  <Teleport to="body">
    <div v-if="modelValue" class="st-format-backdrop" @click.self="close">
      <div class="st-format-shell">
        <header class="st-format-head">
          <div class="st-format-head-main">
            <div class="st-format-title-row">
              <h3 class="st-format-title">条件格式</h3>
              <span class="st-format-badge">{{ validRuleCount }} 条生效规则</span>
            </div>
          </div>
          <button
            type="button"
            class="st-format-close"
            aria-label="关闭条件格式面板"
            @click="close"
          >
            <span class="icon-close text-xl"></span>
          </button>
        </header>

        <div class="st-format-body">
          <section class="st-format-main">
            <div class="st-format-card">
              <div class="st-format-card-head">
                <div>
                  <div class="st-format-card-title">样式规则</div>
                </div>
                <button type="button" class="st-secondary-btn" @click="addRule">
                  <span class="icon-add"></span>
                  添加规则
                </button>
              </div>

              <div class="st-format-rule-list">
                <article
                  v-for="(rule, index) in draftRules"
                  :key="`format-${index}`"
                  class="st-format-rule"
                >
                  <div class="st-format-rule-head">
                    <div class="st-format-rule-copy">
                      <span class="st-format-rule-index">规则 {{ formatIndex(index) }}</span>
                      <span class="st-format-rule-meta">
                        {{ resolveFieldName(rule.fieldKey) || '未选择字段' }}
                      </span>
                    </div>
                    <div class="st-format-rule-actions">
                      <button
                        type="button"
                        class="st-icon-btn"
                        aria-label="上移格式规则"
                        :disabled="index === 0"
                        @click="moveRule(index, -1)"
                      >
                        <span class="icon-arrow-up"></span>
                      </button>
                      <button
                        type="button"
                        class="st-icon-btn"
                        aria-label="下移格式规则"
                        :disabled="index === draftRules.length - 1"
                        @click="moveRule(index, 1)"
                      >
                        <span class="icon-arrow-down"></span>
                      </button>
                      <button
                        type="button"
                        class="st-icon-btn st-icon-btn--danger"
                        aria-label="删除格式规则"
                        @click="removeRule(index)"
                      >
                        <span class="icon-delete"></span>
                      </button>
                    </div>
                  </div>

                  <div class="st-format-grid">
                    <label class="st-field">
                      <span class="st-label">字段</span>
                      <select v-model="rule.fieldKey" class="st-input">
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
                      <select v-model="rule.operator" class="st-input">
                        <option
                          v-for="operator in operatorOptions"
                          :key="operator.value"
                          :value="operator.value"
                        >
                          {{ operator.label }}
                        </option>
                      </select>
                    </label>

                    <label class="st-field">
                      <span class="st-label">匹配值</span>
                      <input
                        v-if="needsValue(rule.operator)"
                        v-model="rule.conditionValue"
                        type="text"
                        class="st-input"
                        placeholder="输入条件值"
                      />
                      <div v-else class="st-static-hint">当前条件无需输入值</div>
                    </label>
                  </div>

                  <div class="st-style-grid">
                    <label class="st-field">
                      <span class="st-label">背景色</span>
                      <div class="st-color-wrap">
                        <input v-model="rule.bgColor" type="color" class="st-color-input" />
                        <input v-model="rule.bgColor" type="text" class="st-input" />
                      </div>
                    </label>

                    <label class="st-field">
                      <span class="st-label">文字色</span>
                      <div class="st-color-wrap">
                        <input v-model="rule.textColor" type="color" class="st-color-input" />
                        <input v-model="rule.textColor" type="text" class="st-input" />
                      </div>
                    </label>

                    <label class="st-toggle">
                      <span class="st-label">强调方式</span>
                      <button
                        type="button"
                        class="st-toggle-btn"
                        :class="{ 'st-toggle-btn--active': rule.bold }"
                        @click="rule.bold = !rule.bold"
                      >
                        <span>{{ rule.bold ? '已加粗' : '普通字重' }}</span>
                      </button>
                    </label>
                  </div>

                  <div class="st-preview-row">
                    <span class="st-preview-label">预览</span>
                    <span
                      class="st-preview-chip"
                      :style="{
                        backgroundColor: rule.bgColor,
                        color: rule.textColor,
                        fontWeight: rule.bold ? 700 : 500,
                      }"
                    >
                      {{ buildPreviewText(rule) }}
                    </span>
                  </div>
                </article>
              </div>
            </div>
          </section>
        </div>

        <footer class="st-format-foot">
          <button type="button" class="st-secondary-btn" @click="clearRules">重置全部</button>
          <div class="st-format-foot-actions">
            <button type="button" class="st-secondary-btn" @click="close">取消</button>
            <button type="button" class="st-primary-btn" @click="apply">应用规则</button>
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
    { value: 'greater_than', label: '大于' },
    { value: 'less_than', label: '小于' },
    { value: 'is_empty', label: '为空' },
    { value: 'is_not_empty', label: '不为空' },
  ]

  const props = defineProps({
    modelValue: Boolean,
    fields: { type: Array, default: () => [] },
    rules: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['update:modelValue', 'apply'])

  const draftRules = ref([])

  const normalizedFields = computed(() => (Array.isArray(props.fields) ? props.fields : []))

  const validRules = computed(() =>
    draftRules.value.filter(
      rule =>
        rule.fieldKey &&
        rule.operator &&
        (!needsValue(rule.operator) || String(rule.conditionValue ?? '').trim() !== '')
    )
  )

  const validRuleCount = computed(() => validRules.value.length)
  const boldRuleCount = computed(() => validRules.value.filter(rule => rule.bold).length)

  const activeFieldNames = computed(() =>
    Array.from(new Set(validRules.value.map(rule => resolveFieldName(rule.fieldKey))))
  )

  const activeFieldCount = computed(() => activeFieldNames.value.length)
  const progressBaseCount = computed(() => Math.max(draftRules.value.length, 1))
  const progressPercent = computed(() =>
    Math.min(100, Math.round((validRuleCount.value / progressBaseCount.value) * 100))
  )

  watch(
    () => props.modelValue,
    isVisible => {
      if (!isVisible) return

      draftRules.value =
        Array.isArray(props.rules) && props.rules.length > 0
          ? props.rules.map(rule => normalizeRule(rule))
          : [createEmptyRule()]
    }
  )

  function createEmptyRule() {
    return {
      fieldKey: normalizedFields.value[0]?.fieldKey || '',
      operator: 'equals',
      conditionValue: '',
      bgColor: '#fef3c7',
      textColor: '#92400e',
      bold: false,
    }
  }

  function normalizeRule(rule) {
    return {
      fieldKey: rule?.fieldKey || '',
      operator: rule?.operator || 'equals',
      conditionValue: rule?.conditionValue ?? '',
      bgColor: rule?.bgColor || '#fef3c7',
      textColor: rule?.textColor || '#92400e',
      bold: Boolean(rule?.bold),
    }
  }

  function formatIndex(index) {
    return String(index + 1).padStart(2, '0')
  }

  function needsValue(operator) {
    return !['is_empty', 'is_not_empty'].includes(operator)
  }

  function resolveFieldName(fieldKey) {
    const matchedField = normalizedFields.value.find(field => field.fieldKey === fieldKey)
    return matchedField?.name || fieldKey
  }

  function buildPreviewText(rule) {
    const fieldName = resolveFieldName(rule.fieldKey) || '字段'
    if (!needsValue(rule.operator)) return `${fieldName} · ${rule.operator}`
    return `${fieldName} · ${rule.conditionValue || '示例值'}`
  }

  function addRule() {
    draftRules.value.push(createEmptyRule())
  }

  function removeRule(index) {
    draftRules.value.splice(index, 1)
    if (!draftRules.value.length) {
      draftRules.value = [createEmptyRule()]
    }
  }

  function moveRule(index, delta) {
    const targetIndex = index + delta
    if (targetIndex < 0 || targetIndex >= draftRules.value.length) return

    const nextRules = [...draftRules.value]
    const [targetRule] = nextRules.splice(index, 1)
    nextRules.splice(targetIndex, 0, targetRule)
    draftRules.value = nextRules
  }

  function clearRules() {
    draftRules.value = [createEmptyRule()]
  }

  function close() {
    emit('update:modelValue', false)
  }

  function apply() {
    emit(
      'apply',
      validRules.value.map(rule => normalizeRule(rule))
    )
    close()
  }
</script>

<style scoped>
  .st-format-backdrop {
    position: fixed;
    inset: 0;
    z-index: 140;
    display: flex;
    align-items: stretch;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }

  .st-format-shell {
    width: clamp(220px, 14.5vw, 320px);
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

  .st-format-head,
  .st-format-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 0 16px;
    min-height: 48px;
    border-bottom: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .st-format-foot {
    border-bottom: none;
    border-top: 1px solid var(--st-border);
  }

  .st-format-kicker {
    display: inline-flex;
    margin-bottom: 6px;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
    color: var(--st-brand);
  }

  .st-format-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
    margin-top: 0;
  }

  .st-format-title {
    margin: 0;
    font-size: 14px;
    line-height: 1.1;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .st-format-badge {
    display: inline-flex;
    align-items: center;
    min-height: 20px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 600;
  }

  .st-format-desc {
    margin: 8px 0 0;
    max-width: 420px;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.6;
  }

  .st-format-progress {
    margin-top: 10px;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .st-format-progress-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .st-format-progress-track {
    width: 100%;
    height: 8px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    overflow: hidden;
  }

  .st-format-progress-bar {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: var(--st-brand-gradient);
    transition: width 0.2s ease;
  }

  .st-format-close,
  .st-secondary-btn,
  .st-primary-btn,
  .st-icon-btn,
  .st-toggle-btn {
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

  .st-format-close,
  .st-secondary-btn,
  .st-icon-btn,
  .st-toggle-btn {
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
  }

  .st-format-close:hover,
  .st-secondary-btn:hover,
  .st-icon-btn:hover:not(:disabled),
  .st-toggle-btn:hover {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
    transform: translateY(-1px);
  }

  .st-primary-btn {
    border: 1px solid transparent;
    background: var(--st-brand-gradient);
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-md);
  }

  .st-primary-btn:hover {
    transform: translateY(-1px);
    box-shadow: var(--st-shadow-lg);
  }

  .st-icon-btn {
    width: 44px;
    padding: 0;
  }

  .st-format-close {
    width: 44px;
    padding: 0;
  }

  .st-icon-btn:disabled {
    cursor: not-allowed;
    opacity: 0.45;
  }

  .st-icon-btn--danger {
    color: var(--st-error);
    background: var(--st-error-light);
  }

  .st-icon-btn--danger:hover:not(:disabled) {
    background: var(--st-error-light);
    color: var(--st-error);
  }

  .st-toggle-btn--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-format-body {
    flex: 1;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 8px 12px;
  }

  .st-format-summary-grid {
    display: grid;
    grid-template-columns: 1fr;
    gap: 10px;
  }

  .st-format-summary-card,
  .st-format-card,
  .st-note-card {
    border: 1px solid var(--st-border);
    border-radius: 20px;
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-sm);
  }

  .st-format-summary-card,
  .st-note-card {
    padding: 16px;
  }

  .st-format-card {
    padding: 0;
    border: none;
    border-radius: 0;
    background: transparent;
  }

  .st-format-card-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .st-format-card-title,
  .st-note-title {
    color: var(--st-text-primary);
    font-size: 16px;
    font-weight: 700;
  }

  .st-format-card-desc {
    margin: 6px 0 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.6;
  }

  .st-format-rule-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-top: 8px;
  }

  .st-format-rule {
    padding: 8px;
    border-radius: 8px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
  }

  .st-format-rule-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }

  .st-format-rule-copy {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-format-rule-index {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--st-error-light);
    color: var(--st-error);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.04em;
  }

  .st-format-rule-meta {
    color: var(--st-text-secondary);
    font-size: 13px;
    font-weight: 500;
  }

  .st-format-rule-actions {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  .st-format-grid,
  .st-style-grid {
    display: grid;
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .st-style-grid {
    margin-top: 8px;
  }

  .st-field,
  .st-toggle {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .st-label,
  .st-aside-label {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.03em;
    color: var(--st-text-muted);
    text-transform: uppercase;
  }

  .st-input,
  .st-static-hint,
  .st-color-wrap {
    width: 100%;
    min-height: 32px;
    border: 1px solid var(--st-border);
    border-radius: 6px;
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
    transition:
      border-color var(--st-transition-fast),
      box-shadow var(--st-transition-fast),
      background var(--st-transition-fast);
  }

  .st-input {
    padding: 0 10px;
    font-size: 13px;
    outline: none;
  }

  .st-input:focus {
    border-color: var(--st-border-brand);
    box-shadow: 0 0 0 4px var(--st-brand-light);
    background: var(--st-bg-elevated);
  }

  .st-static-hint {
    display: flex;
    align-items: center;
    padding: 0 10px;
    color: var(--st-text-disabled);
    font-size: 13px;
  }

  .st-color-wrap {
    display: grid;
    grid-template-columns: 52px minmax(0, 1fr);
    align-items: center;
    gap: 8px;
    padding: 4px;
  }

  .st-color-input {
    width: 100%;
    height: 34px;
    border: none;
    background: transparent;
    cursor: pointer;
  }

  .st-preview-row {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 8px;
    padding-top: 8px;
    border-top: 1px solid var(--st-border-light);
  }

  .st-preview-label {
    color: var(--st-text-muted);
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.03em;
    text-transform: uppercase;
  }

  .st-preview-chip {
    display: inline-flex;
    align-items: center;
    min-height: 32px;
    padding: 0 12px;
    border-radius: 999px;
    font-size: 13px;
    max-width: 100%;
    white-space: normal;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .st-aside-value {
    color: var(--st-text-primary);
    font-size: 20px;
    font-weight: 700;
  }

  .st-aside-hint,
  .st-note-list {
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.7;
  }

  .st-note-list {
    margin: 12px 0 0;
    padding-left: 18px;
  }

  .st-format-foot-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 8px;
  }

  .st-secondary-btn,
  .st-primary-btn,
  .st-icon-btn,
  .st-toggle-btn,
  .st-format-close {
    min-height: 32px;
    padding: 0 10px;
    border-radius: 8px;
    font-size: 12px;
  }

  .st-icon-btn,
  .st-format-close {
    width: 32px;
    padding: 0;
  }

  @media (max-width: 1024px) {
    .st-format-body {
      gap: 14px;
    }

    .st-style-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .st-format-summary-grid {
      grid-template-columns: 1fr;
    }
  }

  @media (max-width: 768px) {
    .st-format-backdrop {
      padding: max(12px, env(safe-area-inset-top)) 12px max(12px, env(safe-area-inset-bottom));
    }

    .st-format-shell {
      width: 100%;
      max-height: calc(
        100vh - max(12px, env(safe-area-inset-top)) - max(12px, env(safe-area-inset-bottom))
      );
      max-height: calc(
        100svh - max(12px, env(safe-area-inset-top)) - max(12px, env(safe-area-inset-bottom))
      );
      max-height: calc(
        100dvh - max(12px, env(safe-area-inset-top)) - max(12px, env(safe-area-inset-bottom))
      );
      border-radius: 24px;
    }

    .st-format-head,
    .st-format-foot,
    .st-format-body {
      padding-left: 18px;
      padding-right: 18px;
    }

    .st-format-foot {
      flex-wrap: wrap;
      align-items: stretch;
      gap: 10px;
      padding-bottom: calc(18px + env(safe-area-inset-bottom));
    }

    .st-format-head {
      padding-top: calc(18px + env(safe-area-inset-top));
    }

    .st-format-rule-head {
      flex-wrap: wrap;
      align-items: flex-start;
      margin-bottom: 12px;
    }

    .st-format-rule-copy {
      flex: 1 1 100%;
      min-width: 0;
    }

    .st-format-rule-meta {
      overflow-wrap: anywhere;
      word-break: break-word;
    }

    .st-format-rule-actions {
      width: 100%;
      justify-content: flex-end;
      flex-wrap: wrap;
    }

    .st-format-grid,
    .st-style-grid {
      grid-template-columns: 1fr;
    }

    .st-color-wrap {
      grid-template-columns: minmax(0, 1fr);
      gap: 8px;
      padding: 8px 10px;
    }

    .st-color-input {
      width: 100%;
      max-width: 100%;
    }

    .st-format-foot-actions {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      width: 100%;
      gap: 10px;
    }

    .st-format-foot-actions > button,
    .st-format-foot > button {
      min-height: 44px;
      width: 100%;
    }

    .st-format-foot > button {
      flex: 0 0 100%;
    }
  }
</style>
