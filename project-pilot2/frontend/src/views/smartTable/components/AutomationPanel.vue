<template>
  <Teleport to="body">
    <transition name="slide-right">
      <div v-if="visible" class="st-auto-panel" @click.self="$emit('close')">
        <div class="st-auto-inner">
          <header class="st-auto-header">
            <div class="st-auto-head-copy">
              <div class="st-auto-head-topline">
                <span class="st-auto-state-pill" :class="`st-auto-state-pill--${workspaceState}`">
                  {{ workspaceStateLabel }}
                </span>
              </div>
              <div class="st-auto-title-row">
                <div>
                  <h3 class="st-auto-title">自动化规则</h3>
                </div>
              </div>
            </div>
            <button class="st-auto-close" @click="$emit('close')">
              <svg class="w-4 h-4" viewBox="0 0 16 16" fill="none">
                <path
                  d="M4 4l8 8M12 4l-8 8"
                  stroke="currentColor"
                  stroke-width="1.5"
                  stroke-linecap="round"
                />
              </svg>
            </button>
          </header>

          <div class="st-auto-body">
            <section class="st-auto-builder-card">
              <div class="st-auto-section-head">
                <div></div>
                <button
                  v-if="!showCreateForm"
                  class="st-auto-primary-btn"
                  @click="showCreateForm = true"
                >
                  新建规则
                </button>
              </div>

              <div v-if="!showCreateForm" class="st-auto-starters">
                <button
                  v-for="starter in starterTemplates"
                  :key="starter.key"
                  type="button"
                  class="st-auto-starter"
                  @click="applyStarter(starter)"
                >
                  <span class="st-auto-badge st-auto-badge--trigger">
                    {{ starter.triggerLabel }}
                  </span>
                  <strong class="st-auto-starter-title">{{ starter.title }}</strong>
                </button>
              </div>

              <div v-else class="st-auto-form">
                <div class="st-auto-form-grid">
                  <label class="st-auto-field st-auto-field--wide">
                    <span class="st-auto-label">规则名称</span>
                    <input
                      v-model="newRule.name"
                      type="text"
                      class="st-auto-input"
                      placeholder="例如：创建记录后通知负责人"
                    />
                  </label>
                  <label class="st-auto-field">
                    <span class="st-auto-label">触发器</span>
                    <select v-model="newRule.triggerType" class="st-auto-input">
                      <option value="record_created">记录创建时</option>
                      <option value="record_updated">记录修改时</option>
                      <option value="field_changed">字段变化时</option>
                      <option value="button">按钮触发</option>
                    </select>
                  </label>
                  <label class="st-auto-field">
                    <span class="st-auto-label">动作</span>
                    <select v-model="newRule.actionType" class="st-auto-input">
                      <option value="send_notification">发送通知</option>
                      <option value="update_record">更新记录</option>
                      <option value="call_ai">调用 AI</option>
                      <option value="webhook">Webhook</option>
                    </select>
                  </label>
                </div>
                <div class="st-auto-preview">
                  <span class="st-auto-preview-label">规则预览</span>
                  <strong class="st-auto-preview-title">{{ draftPreviewTitle }}</strong>
                </div>
                <div class="st-auto-actions">
                  <button class="st-auto-secondary-btn" @click="cancelCreate">取消</button>
                  <button class="st-auto-primary-btn" @click="createRule">创建规则</button>
                </div>
              </div>
            </section>

            <section class="st-auto-rules-card">
              <div class="st-auto-section-head">
                <div></div>
                <span class="st-auto-count-pill">{{ automations.length }} 条规则</span>
              </div>

              <div v-if="!automations.length" class="st-auto-empty">
                <div class="st-auto-empty-icon">
                  <svg class="w-8 h-8" viewBox="0 0 24 24" fill="none">
                    <path
                      d="M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4z"
                      stroke="currentColor"
                      stroke-width="1.5"
                      stroke-linejoin="round"
                    />
                    <path
                      d="M17 14v6M14 17h6"
                      stroke="currentColor"
                      stroke-width="1.5"
                      stroke-linecap="round"
                    />
                  </svg>
                </div>
                <strong class="st-auto-empty-title">暂无自动化规则</strong>
              </div>

              <div v-else class="st-auto-rule-list">
                <article
                  v-for="rule in automations"
                  :key="rule.id"
                  class="st-auto-rule"
                  :class="{ 'st-auto-rule--disabled': !rule.enabled }"
                >
                  <div class="st-auto-rule-head">
                    <div class="st-auto-rule-copy">
                      <div class="st-auto-rule-badges">
                        <span class="st-auto-badge st-auto-badge--trigger">
                          {{ triggerLabel(rule.triggerType) }}
                        </span>
                        <span class="st-auto-arrow">→</span>
                        <span class="st-auto-badge st-auto-badge--action">
                          {{ actionLabel(rule.actionType) }}
                        </span>
                        <span
                          class="st-auto-badge"
                          :class="rule.enabled ? 'st-auto-badge--success' : 'st-auto-badge--muted'"
                        >
                          {{ rule.enabled ? '已启用' : '已暂停' }}
                        </span>
                      </div>
                      <strong class="st-auto-rule-title">{{ rule.name || '未命名规则' }}</strong>
                    </div>
                    <button
                      class="st-auto-toggle"
                      :class="{ 'st-auto-toggle--on': rule.enabled }"
                      @click="toggleRule(rule)"
                    >
                      <span class="st-auto-toggle-handle"></span>
                    </button>
                  </div>

                  <div class="st-auto-actions">
                    <button class="st-auto-secondary-btn" @click="triggerManually(rule)">
                      手动触发
                    </button>
                    <button class="st-auto-ghost-btn" @click="deleteRule(rule)">删除规则</button>
                  </div>
                </article>
              </div>
            </section>
          </div>
        </div>
      </div>
    </transition>
  </Teleport>
</template>

<script setup>
  import { computed, ref, watch } from 'vue'
  import request from '@/utils/request'

  const props = defineProps({
    visible: Boolean,
    tableId: { type: [Number, String], default: null },
  })

  defineEmits(['close'])

  const automations = ref([])
  const showCreateForm = ref(false)
  const newRule = ref({
    name: '',
    triggerType: 'record_created',
    actionType: 'send_notification',
  })

  const starterTemplates = [
    {
      key: 'notify-owner',
      title: '通知负责人',
      description: '新记录进入表格后自动通知负责人跟进。',
      triggerType: 'record_created',
      triggerLabel: '创建',
      actionType: 'send_notification',
      actionLabel: '发送通知',
      name: '创建记录后通知负责人',
    },
    {
      key: 'sync-status',
      title: '同步状态',
      description: '字段变化时自动回写状态或更新时间。',
      triggerType: 'field_changed',
      triggerLabel: '字段变化',
      actionType: 'update_record',
      actionLabel: '更新记录',
      name: '字段变化后同步状态',
    },
    {
      key: 'ai-enrich',
      title: 'AI 补全',
      description: '记录更新后自动调用 AI 补齐摘要或标签。',
      triggerType: 'record_updated',
      triggerLabel: '修改',
      actionType: 'call_ai',
      actionLabel: '调用 AI',
      name: '记录更新后执行 AI 处理',
    },
  ]

  const enabledCount = computed(() => automations.value.filter(rule => rule.enabled).length)
  const disabledCount = computed(() => Math.max(automations.value.length - enabledCount.value, 0))
  const totalExecutions = computed(() =>
    automations.value.reduce((sum, rule) => sum + Number(rule.executionCount || 0), 0)
  )
  const workspaceState = computed(() => {
    if (!automations.value.length) return 'idle'
    if (disabledCount.value && enabledCount.value) return 'mixed'
    return enabledCount.value ? 'ready' : 'paused'
  })
  const workspaceStateLabel = computed(
    () =>
      ({
        idle: '未配置',
        mixed: '部分启用',
        ready: '运行中',
        paused: '已暂停',
      })[workspaceState.value] || '未配置'
  )
  const workspacePills = computed(() => {
    const pills = [{ label: workspaceStateLabel.value }]
    if (enabledCount.value) pills.push({ label: `${enabledCount.value} 条启用` })
    if (totalExecutions.value) pills.push({ label: `累计执行 ${totalExecutions.value} 次` })
    return pills
  })
  const automationProgressPercent = computed(() => {
    if (!automations.value.length) return 0
    return Math.min(100, Math.round((enabledCount.value / automations.value.length) * 100))
  })
  const summaryCards = computed(() => [
    {
      label: '启用规则',
      value: String(enabledCount.value),
      hint: enabledCount.value ? '当前会自动响应触发器' : '还没有运行中的规则',
    },
    {
      label: '暂停规则',
      value: String(disabledCount.value),
      hint: disabledCount.value ? '可随时恢复继续监听' : '当前没有暂停项',
    },
    {
      label: '累计执行',
      value: String(totalExecutions.value),
      hint: totalExecutions.value ? '衡量规则活跃度的直接指标' : '规则执行后会在这里累计',
    },
  ])
  const draftPreviewTitle = computed(
    () =>
      newRule.value.name ||
      `${triggerLabel(newRule.value.triggerType)}后${actionLabel(newRule.value.actionType)}`
  )
  const draftPreviewDescription = computed(
    () =>
      `当${triggerLabel(newRule.value.triggerType)}发生时，系统会自动${actionLabel(newRule.value.actionType)}，帮助你减少重复操作。`
  )

  watch(
    () => props.visible,
    visible => {
      if (visible) loadAutomations()
    },
    { immediate: true }
  )

  function resetDraft() {
    newRule.value = {
      name: '',
      triggerType: 'record_created',
      actionType: 'send_notification',
    }
  }

  async function loadAutomations() {
    if (!props.tableId) return
    try {
      const res = await request.get(`/smart-tables/${props.tableId}/automations`)
      automations.value = res?.data || res || []
    } catch {
      automations.value = []
    }
  }

  function applyStarter(starter) {
    newRule.value = {
      name: starter.name,
      triggerType: starter.triggerType,
      actionType: starter.actionType,
    }
    showCreateForm.value = true
  }

  function cancelCreate() {
    showCreateForm.value = false
    resetDraft()
  }

  async function createRule() {
    try {
      await request.post(`/smart-tables/${props.tableId}/automations`, {
        name: newRule.value.name || '新规则',
        triggerType: newRule.value.triggerType,
        actionType: newRule.value.actionType,
        triggerConfig: {},
        actionConfig: {},
        enabled: true,
      })
      showCreateForm.value = false
      resetDraft()
      await loadAutomations()
    } catch (e) {
      console.error(e)
    }
  }

  async function toggleRule(rule) {
    try {
      await request.put(`/smart-tables/${props.tableId}/automations/${rule.id}/toggle`)
      rule.enabled = !rule.enabled
    } catch (e) {
      console.error(e)
    }
  }

  async function deleteRule(rule) {
    try {
      await request.delete(`/smart-tables/${props.tableId}/automations/${rule.id}`)
      automations.value = automations.value.filter(item => item.id !== rule.id)
    } catch (e) {
      console.error(e)
    }
  }

  async function triggerManually(rule) {
    try {
      await request.post(`/smart-tables/${props.tableId}/automations/${rule.id}/trigger`, {})
      rule.executionCount = (rule.executionCount || 0) + 1
    } catch (e) {
      console.error(e)
    }
  }

  function triggerLabel(type) {
    const map = {
      record_created: '记录创建',
      record_updated: '记录修改',
      field_changed: '字段变化',
      scheduled: '定时触发',
      button: '按钮触发',
    }
    return map[type] || type
  }

  function actionLabel(type) {
    const map = {
      update_record: '更新记录',
      create_record: '创建记录',
      send_notification: '发送通知',
      call_ai: '调用 AI',
      webhook: '发送 Webhook',
    }
    return map[type] || type
  }

  function buildRuleDescription(rule) {
    return `当${triggerLabel(rule.triggerType)}发生时，系统会自动${actionLabel(rule.actionType)}，帮助你减少重复操作并保持记录链路连贯。`
  }
</script>

<style scoped>
  .st-auto-panel {
    position: fixed;
    inset: 0;
    z-index: 210;
    display: flex;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }
  .st-auto-inner {
    width: clamp(320px, 20vw, 420px);
    height: 100%;
    display: flex;
    flex-direction: column;
    border-left: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-lg);
  }
  .st-auto-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 8px 10px;
    border-bottom: 1px solid var(--st-border-light);
    background: var(--st-bg-surface);
  }
  .st-auto-head-copy,
  .st-auto-body,
  .st-auto-builder-card,
  .st-auto-rules-card,
  .st-auto-rule,
  .st-auto-form,
  .st-auto-field,
  .st-auto-empty,
  .st-auto-summary-card {
    display: flex;
    flex-direction: column;
  }
  .st-auto-head-copy,
  .st-auto-builder-card,
  .st-auto-rules-card,
  .st-auto-rule,
  .st-auto-form,
  .st-auto-body,
  .st-auto-empty {
    gap: 12px;
  }
  .st-auto-head-copy {
    min-width: 0;
    flex: 1;
  }

  .st-auto-progress {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .st-auto-progress-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .st-auto-progress-track {
    width: 100%;
    height: 8px;
    border-radius: 999px;
    background: var(--st-border-strong);
    overflow: hidden;
  }

  .st-auto-progress-bar {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: var(--st-brand);
    transition: width 0.2s ease;
  }
  .st-auto-header,
  .st-auto-head-topline,
  .st-auto-title-row,
  .st-auto-pills,
  .st-auto-section-head,
  .st-auto-rule-head,
  .st-auto-rule-badges,
  .st-auto-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }
  .st-auto-head-topline,
  .st-auto-section-head {
    justify-content: space-between;
  }
  .st-auto-title-row {
    align-items: flex-start;
  }
  .st-auto-kicker,
  .st-auto-section-kicker,
  .st-auto-summary-label,
  .st-auto-preview-label {
    font-size: 11px;
    font-weight: 600;
    color: var(--st-text-secondary);
  }
  .st-auto-state-pill,
  .st-auto-pill,
  .st-auto-count-pill,
  .st-auto-badge {
    display: inline-flex;
    align-items: center;
    min-height: 26px;
    padding: 0 11px;
    border-radius: 999px;
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }
  .st-auto-state-pill--ready,
  .st-auto-badge--success {
    border-color: var(--st-success-light);
    background: var(--st-success-light);
    color: var(--st-success);
  }
  .st-auto-state-pill--mixed {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }
  .st-auto-logo {
    display: inline-flex;
    width: 38px;
    height: 38px;
    flex-shrink: 0;
    align-items: center;
    justify-content: center;
    border-radius: 10px;
    background: var(--st-brand);
  }
  .st-auto-title,
  .st-auto-summary-value,
  .st-auto-starter-title,
  .st-auto-preview-title,
  .st-auto-rule-title,
  .st-auto-empty-title {
    color: var(--st-text-primary);
  }
  .st-auto-title {
    font-size: 18px;
    font-weight: 700;
    line-height: 1.2;
  }
  .st-auto-desc,
  .st-auto-section-desc,
  .st-auto-summary-hint,
  .st-auto-starter-desc,
  .st-auto-starter-action,
  .st-auto-preview-desc,
  .st-auto-rule-desc,
  .st-auto-empty-desc {
    margin: 0;
    font-size: 13px;
    line-height: 1.65;
    color: var(--st-text-secondary);
  }
  .st-auto-close,
  .st-auto-toggle {
    flex-shrink: 0;
  }
  .st-auto-close {
    display: inline-flex;
    width: 42px;
    height: 42px;
    align-items: center;
    justify-content: center;
    border-radius: 999px;
    color: var(--st-text-secondary);
  }
  .st-auto-close:hover {
    background: var(--st-bg-active);
    color: var(--st-text-primary);
  }
  .st-auto-body {
    min-height: 0;
    flex: 1;
    padding: 8px 10px;
    overflow-y: auto;
  }
  .st-auto-summary-grid,
  .st-auto-starters,
  .st-auto-form-grid {
    display: grid;
    gap: 10px;
  }
  .st-auto-summary-grid,
  .st-auto-starters {
    grid-template-columns: 1fr;
  }
  .st-auto-starters {
    grid-template-columns: 1fr;
  }
  .st-auto-form-grid {
    grid-template-columns: 1fr;
  }
  .st-auto-summary-card,
  .st-auto-builder-card,
  .st-auto-rules-card,
  .st-auto-rule,
  .st-auto-empty {
    border: none;
    border-radius: 0;
    background: transparent;
    box-shadow: none;
    padding: 0;
  }
  .st-auto-summary-value {
    font-size: 22px;
    font-weight: 700;
    line-height: 1.05;
    letter-spacing: -0.04em;
    font-variant-numeric: tabular-nums;
  }
  .st-auto-primary-btn,
  .st-auto-secondary-btn,
  .st-auto-ghost-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 32px;
    padding: 0 10px;
    border-radius: 8px;
    font-size: 12px;
    font-weight: 700;
  }
  .st-auto-primary-btn {
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    box-shadow: none;
  }
  .st-auto-primary-btn:hover {
    background: var(--st-brand-hover);
  }
  .st-auto-secondary-btn,
  .st-auto-ghost-btn,
  .st-auto-input {
    border: 1px solid var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }
  .st-auto-secondary-btn:hover,
  .st-auto-ghost-btn:hover {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .st-auto-starter {
    display: flex;
    min-height: 56px;
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
    padding: 8px;
    border: 1px solid var(--st-border);
    border-radius: 8px;
    background: var(--st-bg-elevated);
    text-align: left;
  }
  .st-auto-starter:hover {
    border-color: var(--st-border-brand);
  }
  .st-auto-badge--trigger {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }
  .st-auto-badge--action {
    border-color: var(--st-success-light);
    background: var(--st-success-light);
    color: var(--st-success);
  }
  .st-auto-badge--muted {
    color: var(--st-text-secondary);
    background: var(--st-bg-sunken);
  }
  .st-auto-starter-action {
    margin-top: auto;
    font-weight: 700;
    color: var(--st-brand);
  }
  .st-auto-field {
    gap: 8px;
  }
  .st-auto-field--wide {
    grid-column: 1 / -1;
  }
  .st-auto-label {
    font-size: 12px;
    font-weight: 700;
    color: var(--st-text-secondary);
  }
  .st-auto-input {
    min-height: 32px;
    border-radius: 6px;
    padding: 0 10px;
    font-size: 13px;
    outline: none;
  }
  .st-auto-preview {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 8px;
    border-radius: 8px;
    background: var(--st-bg-sunken);
    border: 1px solid var(--st-border);
  }
  .st-auto-preview-title,
  .st-auto-rule-title {
    font-size: 15px;
    font-weight: 700;
  }
  .st-auto-rule-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .st-auto-rule-head {
    justify-content: space-between;
  }
  .st-auto-rule-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 6px;
  }
  .st-auto-arrow {
    color: var(--st-text-muted);
    font-size: 11px;
    font-weight: 700;
  }
  .st-auto-toggle {
    position: relative;
    width: 48px;
    height: 28px;
    border-radius: 999px;
    background: var(--st-border-strong);
  }
  .st-auto-toggle--on {
    background: var(--st-success);
  }
  .st-auto-toggle-handle {
    position: absolute;
    top: 4px;
    left: 4px;
    width: 20px;
    height: 20px;
    border-radius: 999px;
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-sm);
    transition: transform 0.18s ease;
  }
  .st-auto-toggle--on .st-auto-toggle-handle {
    transform: translateX(20px);
  }
  .st-auto-rule--disabled {
    opacity: 0.72;
  }
  .st-auto-empty {
    align-items: center;
    justify-content: center;
    min-height: 120px;
    text-align: center;
  }
  .st-auto-empty-icon {
    display: inline-flex;
    width: 62px;
    height: 62px;
    align-items: center;
    justify-content: center;
    border-radius: 12px;
    background: var(--st-bg-sunken);
    color: var(--st-brand);
    box-shadow: none;
  }
  .dark .st-auto-inner {
    border-left-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-lg);
  }
  .dark .st-auto-header {
    border-bottom-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
  }
  .dark .st-auto-title,
  .dark .st-auto-summary-value,
  .dark .st-auto-starter-title,
  .dark .st-auto-preview-title,
  .dark .st-auto-rule-title,
  .dark .st-auto-empty-title {
    color: var(--st-text-primary);
  }
  .dark .st-auto-desc,
  .dark .st-auto-section-desc,
  .dark .st-auto-summary-hint,
  .dark .st-auto-starter-desc,
  .dark .st-auto-starter-action,
  .dark .st-auto-preview-desc,
  .dark .st-auto-rule-desc,
  .dark .st-auto-empty-desc {
    color: var(--st-text-muted);
  }
  .dark .st-auto-summary-card,
  .dark .st-auto-builder-card,
  .dark .st-auto-rules-card,
  .dark .st-auto-rule,
  .dark .st-auto-empty {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
    box-shadow: none;
  }
  .dark .st-auto-close {
    color: var(--st-text-muted);
  }
  .dark .st-auto-close:hover {
    background: var(--st-bg-active);
    color: var(--st-text-primary);
  }
  .dark .st-auto-pill,
  .dark .st-auto-count-pill,
  .dark .st-auto-badge,
  .dark .st-auto-state-pill,
  .dark .st-auto-secondary-btn,
  .dark .st-auto-ghost-btn,
  .dark .st-auto-input {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }
  .dark .st-auto-primary-btn {
    box-shadow: none;
  }
  .dark .st-auto-preview {
    border-color: var(--st-border-strong);
    background: var(--st-bg-elevated);
  }
  .dark .st-auto-empty-icon {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }
  .slide-right-enter-active,
  .slide-right-leave-active {
    transition: opacity 0.25s ease;
  }
  .slide-right-enter-active .st-auto-inner,
  .slide-right-leave-active .st-auto-inner {
    transition: transform 0.25s ease;
  }
  .slide-right-enter-from,
  .slide-right-leave-to {
    opacity: 0;
  }
  .slide-right-enter-from .st-auto-inner,
  .slide-right-leave-to .st-auto-inner {
    transform: translateX(40px);
  }
  @media (max-width: 768px) {
    .st-auto-inner {
      width: 100%;
    }
    .st-auto-header,
    .st-auto-body {
      padding-left: 12px;
      padding-right: 12px;
    }
    .st-auto-summary-grid,
    .st-auto-starters,
    .st-auto-form-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
