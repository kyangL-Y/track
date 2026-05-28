<template>
  <Teleport to="body">
    <div v-if="visible" class="st-view-settings-backdrop" @click.self="$emit('close')">
      <div class="st-view-settings-panel" role="dialog" aria-modal="true" aria-label="视图设置">
        <div class="workspace-config-shell">
          <header class="st-view-settings-head workspace-config-head">
            <div class="st-view-settings-head-copy">
              <h3 class="st-view-settings-title">视图设置</h3>
            </div>
            <button
              type="button"
              class="st-view-settings-close"
              aria-label="关闭视图设置"
              @click="$emit('close')"
            >
              <span class="icon-close text-sm"></span>
            </button>
          </header>

          <section class="workspace-config-card-region">
            <div class="workspace-config-card-region-head">
              <div>
                <p class="workspace-config-card-region-title">功能</p>
              </div>
            </div>
            <div class="st-view-settings-grid">
              <button type="button" class="st-view-settings-card" @click="$emit('open-filter')">
                <span class="st-view-settings-card-icon icon-filter"></span>
                <span class="st-view-settings-card-copy">
                  <strong>筛选</strong>
                  <span>
                    {{ activeFilterCount > 0 ? `${activeFilterCount} 项` : '未配置' }}
                  </span>
                </span>
              </button>

              <button type="button" class="st-view-settings-card" @click="$emit('open-sort')">
                <span class="st-view-settings-card-icon icon-sort"></span>
                <span class="st-view-settings-card-copy">
                  <strong>排序</strong>
                  <span>
                    {{ activeSortCount > 0 ? `${activeSortCount} 项` : '未配置' }}
                  </span>
                </span>
              </button>

              <button type="button" class="st-view-settings-card" @click="$emit('open-group')">
                <span class="st-view-settings-card-icon icon-list"></span>
                <span class="st-view-settings-card-copy">
                  <strong>分组</strong>
                  <span>{{ groupByField ? '已启用' : '未启用' }}</span>
                </span>
              </button>

              <button
                type="button"
                class="st-view-settings-card"
                @click="$emit('open-cond-format')"
              >
                <span class="st-view-settings-card-icon icon-format"></span>
                <span class="st-view-settings-card-copy">
                  <strong>条件格式</strong>
                  <span>{{ condFormatActive ? '已启用' : '未启用' }}</span>
                </span>
              </button>

              <button
                v-if="canManage"
                type="button"
                class="st-view-settings-card"
                @click="$emit('open-fields')"
              >
                <span class="st-view-settings-card-icon icon-settings"></span>
                <span class="st-view-settings-card-copy">
                  <strong>字段管理</strong>
                  <span>{{ fieldManagerActive ? '已打开' : '未打开' }}</span>
                </span>
              </button>
            </div>
          </section>

          <section class="workspace-config-row-height-block">
            <div class="workspace-config-row-height-head">
              <div>
                <span class="st-view-settings-section-label">行高</span>
                <p class="workspace-config-row-height-title">调整表格密度</p>
              </div>
              <p class="workspace-config-row-height-caption">当前 {{ currentRowHeightLabel }}</p>
            </div>
            <div class="workspace-config-density">
              <div class="st-view-settings-density-group">
                <button
                  v-for="option in rowHeightOptions"
                  :key="option.value"
                  type="button"
                  class="st-view-settings-density-btn"
                  :class="rowHeight === option.value ? 'st-view-settings-density-btn--active' : ''"
                  @click="$emit('set-row-height', option.value)"
                >
                  {{ option.label }}
                </button>
              </div>
            </div>
          </section>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
  import { computed, onUnmounted, watch } from 'vue'

  const props = withDefaults(
    defineProps<{
      visible?: boolean
      canManage?: boolean
      activeFilterCount?: number
      activeSortCount?: number
      groupByField?: string | null
      condFormatActive?: boolean
      fieldManagerActive?: boolean
      rowHeight?: 'compact' | 'standard' | 'comfortable'
    }>(),
    {
      visible: false,
      canManage: false,
      activeFilterCount: 0,
      activeSortCount: 0,
      groupByField: null,
      condFormatActive: false,
      fieldManagerActive: false,
      rowHeight: 'standard',
    }
  )

  defineEmits<{
    (e: 'close'): void
    (e: 'open-filter'): void
    (e: 'open-sort'): void
    (e: 'open-group'): void
    (e: 'open-cond-format'): void
    (e: 'open-fields'): void
    (e: 'set-row-height', value: 'compact' | 'standard' | 'comfortable'): void
  }>()

  const rowHeightOptions = [
    { value: 'compact', label: '紧凑' },
    { value: 'standard', label: '标准' },
    { value: 'comfortable', label: '宽松' },
  ] as const

  const workspaceTitle = computed(() => '当前工作区')

  const workspaceStatusLabel = computed(() => {
    if (props.groupByField) return '分组中'
    if (props.condFormatActive) return '条件格式进行中'
    if ((props.activeFilterCount ?? 0) > 0 || (props.activeSortCount ?? 0) > 0) return '自定义视图'
    return '默认视图'
  })

  const currentRowHeightLabel = computed(() => {
    const active = rowHeightOptions.find(option => option.value === props.rowHeight)
    return active?.label ?? '标准'
  })

  const workspaceProgressTotal = computed(() => (props.canManage ? 5 : 4))
  const workspaceProgressCompleted = computed(() => {
    let completed = 0
    if ((props.activeFilterCount ?? 0) > 0) completed += 1
    if ((props.activeSortCount ?? 0) > 0) completed += 1
    if (props.groupByField) completed += 1
    if (props.condFormatActive) completed += 1
    if (props.canManage && props.fieldManagerActive) completed += 1
    return completed
  })
  const workspaceProgressPercent = computed(() =>
    Math.min(
      100,
      Math.round((workspaceProgressCompleted.value / workspaceProgressTotal.value) * 100)
    )
  )

  let restoreScrollLock: null | {
    bodyOverflow: string
    bodyOverscrollBehavior: string
    htmlOverflow: string
    htmlOverscrollBehavior: string
  } = null

  function setBodyScrollLock(locked: boolean) {
    if (typeof document === 'undefined') return
    const body = document.body
    const html = document.documentElement

    if (locked) {
      if (restoreScrollLock) return
      restoreScrollLock = {
        bodyOverflow: body.style.overflow,
        bodyOverscrollBehavior: body.style.overscrollBehavior,
        htmlOverflow: html.style.overflow,
        htmlOverscrollBehavior: html.style.overscrollBehavior,
      }
      body.style.overflow = 'hidden'
      body.style.overscrollBehavior = 'none'
      html.style.overflow = 'hidden'
      html.style.overscrollBehavior = 'none'
      return
    }

    if (!restoreScrollLock) return
    body.style.overflow = restoreScrollLock.bodyOverflow
    body.style.overscrollBehavior = restoreScrollLock.bodyOverscrollBehavior
    html.style.overflow = restoreScrollLock.htmlOverflow
    html.style.overscrollBehavior = restoreScrollLock.htmlOverscrollBehavior
    restoreScrollLock = null
  }

  watch(
    () => props.visible,
    visible => {
      setBodyScrollLock(Boolean(visible))
    },
    { immediate: true }
  )

  onUnmounted(() => {
    setBodyScrollLock(false)
  })
</script>

<style scoped>
  .st-view-settings-backdrop {
    position: fixed;
    inset: 0;
    z-index: 245;
    display: flex;
    align-items: stretch;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }

  .st-view-settings-panel {
    width: clamp(220px, 14.5vw, 320px);
    height: 100%;
    border-radius: 0;
    border: none;
    border-left: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    box-shadow: var(--st-shadow-lg);
    overflow: hidden;
    display: flex;
    flex-direction: column;
    animation: st-drawer-in 0.2s ease;
  }

  .workspace-config-shell {
    display: flex;
    flex: 1;
    min-height: 0;
    flex-direction: column;
    gap: 8px;
    overflow-y: auto;
  }

  .workspace-config-head {
    padding-bottom: 0;
    border-bottom: 1px solid var(--st-border);
  }

  .workspace-config-summary {
    padding: 0 0 0;
  }

  .workspace-config-summary-head {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 12px;
    padding: 14px 20px 8px;
  }

  .workspace-config-progress {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 0 20px 12px;
  }

  .workspace-config-progress-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
  }

  .workspace-config-progress-track {
    width: 100%;
    height: 8px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    overflow: hidden;
  }

  .workspace-config-progress-bar {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: var(--st-brand-gradient);
    transition: width var(--st-transition-fast);
  }

  .workspace-config-summary-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .workspace-config-summary-kicker {
    font-size: 10px;
    letter-spacing: 0.2em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .workspace-config-summary-title {
    margin: 0;
    font-size: 13px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .workspace-config-active {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 6px;
  }

  .workspace-config-active-title {
    font-weight: 600;
    color: var(--st-text-primary);
    font-size: 13px;
  }

  .workspace-config-active-pill {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.18em;
    text-transform: uppercase;
    color: var(--st-brand);
    border: 1px solid var(--st-border-brand);
    background: var(--st-brand-light);
    padding: 4px 10px;
    border-radius: 999px;
  }

  .workspace-config-card-region {
    padding: 0;
  }

  .workspace-config-card-region-head {
    display: flex;
    justify-content: space-between;
    gap: 12px;
    align-items: flex-start;
    margin-bottom: 4px;
    padding: 0 12px;
  }

  .workspace-config-card-region-kicker {
    font-size: 10px;
    letter-spacing: 0.2em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .workspace-config-card-region-title {
    margin: 0;
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .workspace-config-card-region-note {
    margin: 0;
    font-size: 12px;
    color: var(--st-text-secondary);
    max-width: 220px;
  }

  .workspace-config-row-height-block {
    padding: 0 12px 12px;
  }

  .workspace-config-row-height-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 8px;
    padding-bottom: 4px;
    border-bottom: none;
  }

  .workspace-config-row-height-title {
    margin: 0;
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .workspace-config-row-height-caption {
    margin: 0;
    font-size: 11px;
    color: var(--st-text-secondary);
  }

  .workspace-config-density {
    margin-top: 4px;
    padding: 0;
    border-radius: 0;
    border: none;
    background: transparent;
  }

  .workspace-config-row-height-description {
    margin: 0;
    font-size: 12px;
    color: var(--st-text-secondary);
    display: none;
  }

  .st-view-settings-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 8px 12px;
  }

  .st-view-settings-head-copy {
    min-width: 0;
    flex: 1;
  }

  .st-view-settings-kicker,
  .st-view-settings-section-label,
  .st-view-settings-metric-label {
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-view-settings-title {
    margin: 0;
    font-size: 14px;
    line-height: 1.3;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .st-view-settings-desc {
    display: none;
  }

  .st-view-settings-close {
    width: 30px;
    height: 30px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border-radius: 8px;
    color: var(--st-text-secondary);
    background: var(--st-bg-sunken);
  }

  .st-view-settings-summary {
    display: grid;
    grid-template-columns: 1fr;
    gap: 10px;
    padding: 0 20px 16px;
  }

  .st-view-settings-metric {
    display: flex;
    flex-direction: column;
    gap: 6px;
    min-height: 72px;
    padding: 13px 14px;
    border-radius: 18px;
    border: 1px solid var(--st-border-brand);
    background: var(--st-bg-elevated);
  }

  .st-view-settings-metric strong {
    font-size: 15px;
    color: var(--st-text-primary);
  }

  .st-view-settings-grid {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 0 12px 8px;
  }

  .st-view-settings-card {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 36px;
    border-radius: 8px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    padding: 6px 8px;
    text-align: left;
    transition:
      border-color var(--st-transition-fast),
      background var(--st-transition-fast);
  }

  .st-view-settings-card:hover {
    border-color: var(--st-border-brand);
    background: var(--st-bg-elevated);
  }

  .st-view-settings-card-icon {
    width: 16px;
    height: 16px;
    border-radius: 0;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: var(--st-brand);
    background: transparent;
    flex-shrink: 0;
    font-size: 12px;
  }

  .st-view-settings-card-copy {
    display: flex;
    flex-direction: row;
    justify-content: space-between;
    align-items: center;
    gap: 8px;
    min-width: 0;
    width: 100%;
  }

  .st-view-settings-card-copy strong {
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .st-view-settings-card-copy span {
    font-size: 11px;
    line-height: 1.2;
    color: var(--st-text-secondary);
    white-space: nowrap;
  }

  .st-view-settings-density {
    padding: 0;
  }

  .st-view-settings-density-group {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    margin-top: 0;
    padding: 4px;
    border-radius: 8px;
    background: var(--st-bg-sunken);
    width: 100%;
  }

  .st-view-settings-density-btn {
    min-height: 30px;
    padding: 0 10px;
    border-radius: 6px;
    font-size: 11px;
    color: var(--st-text-secondary);
    flex: 1;
  }

  .st-view-settings-density-btn--active {
    color: var(--st-text-on-brand);
    background: var(--st-brand-gradient);
    box-shadow: none;
  }

  @media (max-width: 768px) {
    .st-view-settings-backdrop {
      align-items: flex-end;
      padding: 0;
    }

    .st-view-settings-panel {
      width: 100%;
      max-height: calc(100dvh - 12px);
      border-radius: 24px 24px 0 0;
      border-bottom: none;
      overflow-y: auto;
    }

    .workspace-config-summary-head,
    .workspace-config-card-region-head,
    .workspace-config-row-height-head {
      flex-direction: column;
    }
  }
</style>
