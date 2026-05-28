<template>
  <Teleport to="body">
    <div v-if="modelValue" class="st-group-backdrop" @click.self="close">
      <div class="st-group-shell">
        <header class="st-group-head">
          <div class="st-group-head-main">
            <div class="st-group-title-row">
              <h3 class="st-group-title">选择当前视图的分组维度</h3>
              <span class="st-group-badge">{{ groupableFields.length }} 个可用字段</span>
            </div>
          </div>
          <button type="button" class="st-group-close" aria-label="关闭分组面板" @click="close">
            <span class="icon-close text-xl"></span>
          </button>
        </header>

        <div class="st-group-body">
          <section class="st-group-main">
            <div class="st-group-card">
              <div class="st-group-card-head">
                <div>
                  <div class="st-group-card-title">分组选项</div>
                </div>
                <span class="st-group-card-badge">{{ recommendedGroupCount }} 个推荐字段</span>
              </div>

              <div class="st-group-option-list">
                <button
                  type="button"
                  class="st-group-option"
                  :class="{ 'st-group-option--active': !draftGroupByField }"
                  @click="draftGroupByField = null"
                >
                  <span class="st-group-option-mark"></span>
                  <span class="st-group-option-copy">
                    <span class="st-group-option-badges">
                      <span class="st-group-option-badge">默认视图</span>
                      <span
                        v-if="!draftGroupByField"
                        class="st-group-option-badge st-group-option-badge--active"
                      >
                        当前选择
                      </span>
                    </span>
                  </span>
                  <span class="st-group-option-content">
                    <strong>不分组</strong>
                    <span>保持当前记录顺序和普通表格浏览方式。</span>
                  </span>
                </button>

                <button
                  v-for="field in groupableFields"
                  :key="field.id || field.fieldKey"
                  type="button"
                  class="st-group-option"
                  :class="{ 'st-group-option--active': draftGroupByField === field.fieldKey }"
                  @click="draftGroupByField = field.fieldKey"
                >
                  <span class="st-group-option-mark"></span>
                  <span class="st-group-option-icon" :class="getFieldIcon(field.fieldType)"></span>
                  <span class="st-group-option-copy">
                    <span class="st-group-option-badges">
                      <span class="st-group-option-badge">
                        {{ getFieldTypeLabel(field.fieldType) }}
                      </span>
                      <span
                        v-if="isRecommendedGroupField(field)"
                        class="st-group-option-badge st-group-option-badge--success"
                      >
                        推荐
                      </span>
                      <span
                        v-if="draftGroupByField === field.fieldKey"
                        class="st-group-option-badge st-group-option-badge--active"
                      >
                        当前选择
                      </span>
                    </span>
                  </span>
                  <span class="st-group-option-content">
                    <strong>{{ field.name }}</strong>
                    <span>{{ getGroupingHint(field) }}</span>
                  </span>
                </button>
              </div>
            </div>
          </section>
        </div>

        <footer class="st-group-foot">
          <button type="button" class="st-secondary-btn" @click="draftGroupByField = null">
            清空选择
          </button>
          <div class="st-group-foot-actions">
            <button type="button" class="st-secondary-btn" @click="close">取消</button>
            <button type="button" class="st-primary-btn" @click="apply">应用分组</button>
          </div>
        </footer>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
  import { computed, ref, watch } from 'vue'
  import { getFieldIcon, getFieldTypeLabel } from '../composables/helpers.js'

  const props = defineProps({
    modelValue: Boolean,
    fields: { type: Array, default: () => [] },
    selectedField: { type: String, default: null },
  })

  const emit = defineEmits(['update:modelValue', 'apply'])

  const draftGroupByField = ref(null)

  const groupableFields = computed(() => (Array.isArray(props.fields) ? props.fields : []))

  const selectedFieldMeta = computed(
    () => groupableFields.value.find(field => field.fieldKey === draftGroupByField.value) || null
  )

  const selectedFieldLabel = computed(() => selectedFieldMeta.value?.name || '不分组')
  const selectedScenario = computed(() =>
    selectedFieldMeta.value
      ? `${getFieldTypeLabel(selectedFieldMeta.value.fieldType)} 分组`
      : '普通顺序浏览'
  )
  const recommendedGroupCount = computed(
    () => groupableFields.value.filter(field => isRecommendedGroupField(field)).length
  )
  const selectedFieldDescription = computed(() =>
    selectedFieldMeta.value
      ? getGroupingHint(selectedFieldMeta.value)
      : '恢复普通表格浏览方式，不再按字段聚合成组。'
  )
  const contextPills = computed(() => [
    {
      label: draftGroupByField.value
        ? `当前分组 · ${selectedFieldLabel.value}`
        : '当前为普通顺序浏览',
      tone: draftGroupByField.value ? 'accent' : 'soft',
    },
    {
      label: `${groupableFields.value.length} 个可选字段`,
      tone: groupableFields.value.length ? 'neutral' : 'soft',
    },
    {
      label: recommendedGroupCount.value
        ? `${recommendedGroupCount.value} 个推荐维度`
        : '未识别推荐维度',
      tone: recommendedGroupCount.value ? 'success' : 'warn',
    },
  ])
  const summaryCards = computed(() => [
    {
      label: '当前模式',
      value: selectedFieldLabel.value,
      hint: selectedFieldDescription.value,
    },
    {
      label: '可选字段',
      value: groupableFields.value.length,
      hint: groupableFields.value.length
        ? '会根据字段重新组织表格中的记录组'
        : '当前没有可用于分组的字段',
    },
    {
      label: '推荐维度',
      value: recommendedGroupCount.value,
      hint: recommendedGroupCount.value
        ? '优先尝试状态、负责人、阶段等离散字段'
        : '可按业务字段名自行判断',
    },
  ])

  watch(
    () => props.modelValue,
    isVisible => {
      if (!isVisible) return
      draftGroupByField.value = props.selectedField || null
    }
  )

  function close() {
    emit('update:modelValue', false)
  }

  function apply() {
    emit('apply', draftGroupByField.value || null)
    close()
  }

  function isRecommendedGroupField(field) {
    if (!field) return false

    const type = String(field.fieldType || '').toLowerCase()
    const name = String(field.name || field.fieldKey || '').toLowerCase()

    return (
      ['select', 'single_select', 'multi_select', 'status', 'member', 'user'].includes(type) ||
      ['状态', '负责人', '阶段', '部门', '优先级', 'status', 'owner', 'stage', 'team'].some(
        keyword => name.includes(keyword.toLowerCase())
      )
    )
  }

  function getGroupingHint(field) {
    if (!field) {
      return '恢复普通列表浏览，不做分组聚合。'
    }

    if (isRecommendedGroupField(field)) {
      return `${getFieldTypeLabel(field.fieldType)} · 适合做清晰的分组导航与批量浏览。`
    }

    return `${getFieldTypeLabel(field.fieldType)} · 可用于自定义聚合浏览，适合特定业务场景。`
  }
</script>

<style scoped>
  .st-group-backdrop {
    position: fixed;
    inset: 0;
    z-index: 140;
    display: flex;
    align-items: stretch;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }

  .st-group-shell {
    width: min(42vw, 620px);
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

  .st-group-head,
  .st-group-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 0 16px;
    height: 44px;
    border-bottom: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .st-group-foot {
    border-bottom: none;
    border-top: 1px solid var(--st-border);
  }

  .st-group-kicker {
    display: none;
  }

  .st-group-title-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .st-group-title {
    margin: 0;
    font-size: 14px;
    line-height: 1.3;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .st-group-badge {
    display: inline-flex;
    align-items: center;
    min-height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 600;
  }

  .st-group-context-pill,
  .st-group-option-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 600;
  }

  .st-group-context-pill {
    border: 1px solid var(--st-border-light);
    color: var(--st-text-secondary);
    background: var(--st-bg-surface);
  }

  .st-group-context-pill--accent {
    border-color: var(--st-success-light);
    color: var(--st-success);
    background: var(--st-success-light);
  }

  .st-group-context-pill--success {
    border-color: var(--st-success-light);
    color: var(--st-success);
    background: var(--st-success-light);
  }

  .st-group-context-pill--warn {
    border-color: var(--st-warning-light);
    color: var(--st-warning);
    background: var(--st-warning-light);
  }

  .st-group-context-pill--soft,
  .st-group-context-pill--neutral {
    border-color: var(--st-border-light);
    color: var(--st-text-muted);
    background: var(--st-bg-sunken);
  }

  .st-group-close,
  .st-secondary-btn,
  .st-primary-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-height: 36px;
    padding: 0 12px;
    border-radius: 10px;
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
    transition:
      background var(--st-transition-fast),
      color var(--st-transition-fast),
      border-color var(--st-transition-fast),
      transform var(--st-transition-fast),
      box-shadow var(--st-transition-fast);
  }

  .st-group-close {
    width: 32px;
    height: 32px;
    padding: 0;
  }

  .st-group-close,
  .st-secondary-btn {
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
  }

  .st-group-close:hover,
  .st-secondary-btn:hover {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
    transform: translateY(-1px);
  }

  .st-primary-btn {
    border: 1px solid transparent;
    background: var(--st-brand-gradient);
    color: var(--st-text-on-brand);
  }

  .st-primary-btn:hover {
    transform: translateY(-1px);
    box-shadow: var(--st-shadow-lg);
  }

  .st-group-body {
    flex: 1;
    overflow-y: auto;
    display: block;
    padding: 12px;
  }

  .st-group-main {
    padding-top: 0;
  }

  .st-group-card,
  .st-aside-card,
  .st-note-card {
    border: 1px solid var(--st-border);
    border-radius: 12px;
    background: var(--st-bg-elevated);
    box-shadow: none;
  }

  .st-group-card {
    padding: 12px;
  }

  .st-group-summary-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 14px;
    margin-bottom: 18px;
  }

  .st-group-summary-card {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 18px 18px 20px;
    border-radius: 22px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-sm);
  }

  .st-group-summary-label {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.04em;
    color: var(--st-text-secondary);
    text-transform: uppercase;
  }

  .st-group-summary-value {
    color: var(--st-text-primary);
    font-size: 28px;
    font-weight: 700;
    line-height: 1.1;
  }

  .st-group-summary-hint {
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.6;
  }

  .st-group-card-head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .st-group-card-badge {
    display: inline-flex;
    align-items: center;
    min-height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-success-light);
    color: var(--st-success);
    font-size: 11px;
    font-weight: 700;
  }

  .st-group-card-title,
  .st-note-title {
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 700;
  }

  .st-group-card-desc {
    margin: 6px 0 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.6;
  }

  .st-group-preview-card {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-top: 18px;
    padding: 18px 20px;
    border-radius: 20px;
    background: var(--st-success-light);
  }

  .st-group-preview-label {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.04em;
    color: var(--st-success);
    text-transform: uppercase;
  }

  .st-group-preview-title {
    color: var(--st-text-primary);
    font-size: 18px;
    font-weight: 700;
  }

  .st-group-preview-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.65;
  }

  .st-group-option-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
    margin-top: 10px;
  }

  .st-group-option {
    display: grid;
    grid-template-columns: 18px 20px minmax(0, auto) minmax(0, 1fr);
    align-items: flex-start;
    gap: 8px;
    padding: 10px 12px;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    background: var(--st-bg-sunken);
    text-align: left;
    cursor: pointer;
    transition:
      border-color var(--st-transition-fast),
      transform var(--st-transition-fast),
      box-shadow var(--st-transition-fast),
      background var(--st-transition-fast);
  }

  .st-group-option:hover {
    border-color: var(--st-border-brand);
    transform: none;
    box-shadow: none;
  }

  .st-group-option--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    box-shadow: none;
  }

  .st-group-option-mark {
    width: 18px;
    height: 18px;
    border-radius: 999px;
    border: 2px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
  }

  .st-group-option--active .st-group-option-mark {
    border-color: var(--st-brand);
    background: radial-gradient(circle, var(--st-brand) 0 45%, var(--st-bg-elevated) 46% 100%);
  }

  .st-group-option-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    color: var(--st-brand);
    font-size: 14px;
    margin-top: 4px;
  }

  .st-group-option-copy {
    grid-column: 3;
    min-width: 0;
    display: none;
  }

  .st-group-option-badges {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-group-option-badge {
    color: var(--st-text-secondary);
    border: 1px solid var(--st-border-light);
    background: var(--st-bg-elevated);
  }

  .st-group-option-badge--success {
    color: var(--st-success);
    border-color: var(--st-success-light);
    background: var(--st-success-light);
  }

  .st-group-option-badge--active {
    color: var(--st-text-on-brand);
    border-color: transparent;
    background: var(--st-brand-gradient);
  }

  .st-group-option-content {
    grid-column: 4;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .st-group-option-content strong {
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 700;
  }

  .st-group-option-content span {
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.4;
  }

  .st-group-aside {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .st-aside-card,
  .st-note-card {
    padding: 20px;
  }

  .st-aside-card {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .st-aside-label {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.03em;
    color: var(--st-text-muted);
    text-transform: uppercase;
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

  .st-group-foot-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 8px;
  }

  @media (max-width: 1024px) {
    .st-group-body {
      display: block;
    }

    .st-group-summary-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .st-group-aside {
      order: 0;
      padding-top: 16px;
    }

    .st-group-main {
      padding-top: 16px;
    }
  }

  @media (max-width: 768px) {
    .st-group-backdrop {
      padding: max(12px, env(safe-area-inset-top)) 12px max(12px, env(safe-area-inset-bottom));
    }

    .st-group-shell {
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

    .st-group-head,
    .st-group-foot,
    .st-group-body {
      padding-left: 12px;
      padding-right: 12px;
    }

    .st-group-foot {
      flex-wrap: wrap;
      align-items: stretch;
      gap: 8px;
      padding-bottom: calc(12px + env(safe-area-inset-bottom));
    }

    .st-group-head {
      padding-top: calc(10px + env(safe-area-inset-top));
    }

    .st-group-option {
      grid-template-columns: 18px minmax(0, auto) minmax(0, 1fr);
    }

    .st-group-option-icon {
      display: none;
    }

    .st-group-option-content {
      grid-column: 3;
    }

    .st-group-summary-grid {
      grid-template-columns: 1fr;
    }

    .st-group-foot-actions {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      width: 100%;
      gap: 10px;
    }

    .st-group-foot-actions > button,
    .st-group-foot > button {
      min-height: 44px;
      width: 100%;
    }

    .st-group-foot > button {
      flex: 0 0 100%;
    }
  }
</style>
