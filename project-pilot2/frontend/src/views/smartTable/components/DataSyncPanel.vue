<template>
  <Teleport to="body">
    <transition name="slide-right">
      <div v-if="visible" class="st-sync-panel" @click.self="$emit('close')">
        <div class="st-sync-inner">
          <header class="st-sync-header">
            <div class="st-sync-head-copy">
              <h3 class="st-sync-title">数据汇总</h3>
              <p class="st-sync-desc">选择汇总来源，并设置是否自动更新。</p>
            </div>
            <button class="st-sync-close" @click="$emit('close')">
              <i class="fas fa-times"></i>
            </button>
          </header>

          <div class="st-sync-body">
            <section class="st-sync-card">
              <div class="st-sync-row st-sync-row--switch">
                <div class="st-sync-row-copy">
                  <strong>自动更新</strong>
                  <p>开启后，活动/项目/线索/客户/产品/报价有新增或改动时会自动同步。</p>
                </div>
                <button
                  type="button"
                  class="st-sync-toggle"
                  :class="{ 'st-sync-toggle--on': form.autoUpdate }"
                  @click="form.autoUpdate = !form.autoUpdate"
                >
                  <span class="st-sync-toggle-handle"></span>
                </button>
              </div>
            </section>

            <section class="st-sync-card">
              <div class="st-sync-section-head">
                <strong>汇总来源</strong>
                <span>{{ selectedCount }} 项</span>
              </div>
              <div class="st-sync-source-list">
                <label
                  v-for="source in sourceOptions"
                  :key="source.key"
                  class="st-sync-source-item"
                >
                  <input
                    v-model="form.enabledSources"
                    :value="source.key"
                    type="checkbox"
                    class="st-sync-checkbox"
                  />
                  <span class="st-sync-source-copy">
                    <strong>{{ source.label }}</strong>
                    <small>{{ sourceHint(source.key) }}</small>
                  </span>
                </label>
              </div>
            </section>

            <section class="st-sync-card st-sync-card--actions">
              <button
                type="button"
                class="st-sync-btn st-sync-btn--primary"
                :disabled="saving"
                @click="saveConfig"
              >
                {{ saving ? '保存中...' : '保存设置' }}
              </button>
              <button type="button" class="st-sync-btn" :disabled="running" @click="runFullSync">
                {{ running ? '同步中...' : '立即同步历史数据' }}
              </button>
              <p v-if="statusText" class="st-sync-status">{{ statusText }}</p>
            </section>
          </div>
        </div>
      </div>
    </transition>
  </Teleport>
</template>

<script setup>
  import { computed, reactive, ref, watch } from 'vue'
  import {
    getTableDataSyncConfig,
    runTableDataSyncNow,
    updateTableDataSyncConfig,
  } from '@/api/smartTable'

  const props = defineProps({
    visible: Boolean,
    tableId: {
      type: [Number, String],
      default: null,
    },
  })

  defineEmits(['close'])

  const sourceOptions = ref([])
  const saving = ref(false)
  const running = ref(false)
  const statusText = ref('')
  const form = reactive({
    enabledSources: [],
    autoUpdate: true,
  })

  const selectedCount = computed(() => form.enabledSources.length)
  const resolvedTableId = computed(() => {
    const id = Number(props.tableId)
    return Number.isFinite(id) && id > 0 ? id : null
  })

  watch(
    () => [props.visible, resolvedTableId.value],
    async ([visible, tableId]) => {
      if (!visible || !tableId) return
      await loadConfig()
    },
    { immediate: true }
  )

  async function loadConfig() {
    const tableId = resolvedTableId.value
    if (!tableId) return
    statusText.value = ''
    try {
      const config = await getTableDataSyncConfig(tableId)
      sourceOptions.value = config?.sourceOptions || []
      form.enabledSources = Array.isArray(config?.enabledSources) ? [...config.enabledSources] : []
      form.autoUpdate = config?.autoUpdate !== false
    } catch (error) {
      console.error('加载数据汇总配置失败:', error)
      statusText.value = '加载失败：当前表格可能不存在或无权限'
    }
  }

  async function saveConfig() {
    const tableId = resolvedTableId.value
    if (!tableId || saving.value) return
    saving.value = true
    statusText.value = ''
    try {
      const config = await updateTableDataSyncConfig(tableId, {
        enabledSources: form.enabledSources,
        autoUpdate: form.autoUpdate,
      })
      sourceOptions.value = config?.sourceOptions || sourceOptions.value
      form.enabledSources = Array.isArray(config?.enabledSources) ? [...config.enabledSources] : []
      form.autoUpdate = config?.autoUpdate !== false
      statusText.value = '设置已保存'
    } catch (error) {
      console.error('保存数据汇总配置失败:', error)
      statusText.value = '保存失败，请稍后重试'
    } finally {
      saving.value = false
    }
  }

  async function runFullSync() {
    const tableId = resolvedTableId.value
    if (!tableId || running.value) return
    running.value = true
    statusText.value = ''
    try {
      const result = await runTableDataSyncNow(tableId)
      const synced = Number(result?.synced || 0)
      statusText.value = `已同步 ${synced} 条历史数据`
      window.emitter?.emit('ai-data-refresh', `smart_table:${tableId}`)
    } catch (error) {
      console.error('同步历史数据失败:', error)
      statusText.value = '同步失败，请稍后重试'
    } finally {
      running.value = false
    }
  }

  function sourceHint(sourceKey) {
    const hints = {
      activities: '日程、待办和活动记录',
      projects: '项目名称、状态和预算信息',
      leads: '线索阶段、价值和预计日期',
      clients: '客户名称和经营状态信息',
      products: '产品、库存和价格信息',
      quotes: '报价主题、金额和有效期',
    }
    return hints[sourceKey] || '业务数据'
  }
</script>

<style scoped>
  .st-sync-panel {
    position: fixed;
    inset: 0;
    z-index: 211;
    display: flex;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }

  .st-sync-inner {
    width: clamp(360px, 24vw, 520px);
    height: 100%;
    display: flex;
    flex-direction: column;
    border-left: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    box-shadow: var(--st-shadow-lg);
  }

  .st-sync-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
    padding: 14px 14px 12px;
    border-bottom: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
  }

  .st-sync-head-copy {
    display: flex;
    flex-direction: column;
    gap: 6px;
    min-width: 0;
    flex: 1;
  }

  .st-sync-kicker {
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-sync-title {
    margin: 0;
    color: var(--st-text-primary);
    font-size: 18px;
    font-weight: 700;
  }

  .st-sync-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.6;
  }

  .st-sync-close {
    width: 32px;
    height: 32px;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    cursor: pointer;
  }

  .st-sync-close:hover {
    color: var(--st-text-primary);
    background: var(--st-bg-hover);
  }

  .st-sync-progress {
    display: flex;
    flex-direction: column;
    gap: 6px;
    margin-top: 4px;
  }

  .st-sync-progress-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .st-sync-progress-track {
    height: 8px;
    border-radius: 999px;
    background: var(--st-border-strong);
    overflow: hidden;
  }

  .st-sync-progress-bar {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: var(--st-brand-gradient);
    transition: width 0.2s ease;
  }

  .st-sync-body {
    min-height: 0;
    flex: 1;
    overflow-y: auto;
    padding: 12px;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .st-sync-card {
    display: flex;
    flex-direction: column;
    gap: 8px;
    border: 1px solid var(--st-border);
    border-radius: 12px;
    background: var(--st-bg-elevated);
    padding: 12px;
  }

  .st-sync-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .st-sync-row-copy {
    min-width: 0;
  }

  .st-sync-row-copy strong {
    color: var(--st-text-primary);
    font-size: 14px;
  }

  .st-sync-row-copy p {
    margin: 4px 0 0;
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.5;
  }

  .st-sync-toggle {
    position: relative;
    width: 44px;
    height: 24px;
    border-radius: 999px;
    border: none;
    background: var(--st-border-strong);
    cursor: pointer;
    flex-shrink: 0;
  }

  .st-sync-toggle--on {
    background: var(--st-brand);
  }

  .st-sync-toggle-handle {
    position: absolute;
    top: 3px;
    left: 3px;
    width: 18px;
    height: 18px;
    border-radius: 999px;
    background: var(--st-bg-elevated);
    transition: transform 0.18s ease;
  }

  .st-sync-toggle--on .st-sync-toggle-handle {
    transform: translateX(20px);
  }

  .st-sync-section-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .st-sync-source-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .st-sync-source-item {
    display: flex;
    align-items: center;
    gap: 10px;
    min-height: 44px;
    padding: 0 10px;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    cursor: pointer;
  }

  .st-sync-source-item:hover {
    border-color: var(--st-border-brand);
    background: var(--st-bg-selected);
  }

  .st-sync-checkbox {
    width: 16px;
    height: 16px;
    accent-color: var(--st-brand);
  }

  .st-sync-source-copy {
    display: flex;
    min-width: 0;
    flex: 1;
    flex-direction: column;
    gap: 2px;
  }

  .st-sync-source-copy strong {
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 600;
  }

  .st-sync-source-copy small {
    color: var(--st-text-secondary);
    font-size: 12px;
  }

  .st-sync-card--actions {
    margin-top: auto;
  }

  .st-sync-btn {
    min-height: 38px;
    border: 1px solid var(--st-border-strong);
    border-radius: 10px;
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
  }

  .st-sync-btn:disabled {
    opacity: 0.56;
    cursor: not-allowed;
  }

  .st-sync-btn--primary {
    border-color: var(--st-brand-light);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
  }

  .st-sync-status {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 12px;
  }

  .slide-right-enter-active,
  .slide-right-leave-active {
    transition: opacity 0.25s ease;
  }

  .slide-right-enter-active .st-sync-inner,
  .slide-right-leave-active .st-sync-inner {
    transition: transform 0.25s ease;
  }

  .slide-right-enter-from,
  .slide-right-leave-to {
    opacity: 0;
  }

  .slide-right-enter-from .st-sync-inner,
  .slide-right-leave-to .st-sync-inner {
    transform: translateX(40px);
  }

  @media (max-width: 768px) {
    .st-sync-inner {
      width: 100%;
    }
  }
</style>
