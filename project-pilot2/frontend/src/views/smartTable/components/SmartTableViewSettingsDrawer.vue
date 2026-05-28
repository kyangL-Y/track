<template>
  <Teleport to="body">
    <div v-if="visible" class="view-settings-backdrop" @click.self="$emit('close')">
      <section class="view-settings-panel" :class="panelSizeClass">
        <header class="view-settings-header">
          <div>
            <p class="view-settings-title">视图设置</p>
            <p class="view-settings-subtitle">在一个面板中集中管理筛选、排序、分组与格式。</p>
          </div>
          <button
            type="button"
            class="view-settings-close"
            aria-label="关闭视图设置"
            @click="$emit('close')"
          >
            <span class="icon-close text-xs" aria-hidden="true"></span>
          </button>
        </header>

        <div class="view-settings-body">
          <article
            class="view-settings-section"
            :class="{
              'view-settings-section--active': hasFilters,
            }"
          >
            <div>
              <p class="view-settings-section-title">筛选</p>
              <p class="view-settings-section-meta">
                {{ hasFilters ? `${activeFilters} 条筛选` : '暂无筛选条件' }}
              </p>
            </div>
            <button type="button" class="st-tool-pill" @click="handleAction('show-filter-panel')">
              管理
            </button>
          </article>

          <article
            class="view-settings-section"
            :class="{
              'view-settings-section--active': hasSorts,
            }"
          >
            <div>
              <p class="view-settings-section-title">排序</p>
              <p class="view-settings-section-meta">
                {{ hasSorts ? `${activeSorts} 条排序` : '按照字段优先级展示' }}
              </p>
            </div>
            <button type="button" class="st-tool-pill" @click="handleAction('show-sort-panel')">
              管理
            </button>
          </article>

          <article
            class="view-settings-section"
            :class="{
              'view-settings-section--active': Boolean(groupByField),
            }"
          >
            <div>
              <p class="view-settings-section-title">分组</p>
              <p class="view-settings-section-meta">
                {{ groupByField ? `按 ${groupByField} 分组` : '无分组字段' }}
              </p>
            </div>
            <button type="button" class="st-tool-pill" @click="handleAction('toggle-group-panel')">
              管理
            </button>
          </article>

          <article
            class="view-settings-section"
            :class="{
              'view-settings-section--active': condFormatActive,
            }"
          >
            <div>
              <p class="view-settings-section-title">条件格式</p>
              <p class="view-settings-section-meta">
                {{ condFormatActive ? '条件格式开启中' : '暂无条件格式' }}
              </p>
            </div>
            <button
              type="button"
              class="st-tool-pill"
              @click="handleAction('toggle-cond-format-panel')"
            >
              管理
            </button>
          </article>
        </div>
      </section>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
  import { computed } from 'vue'

  const props = defineProps({
    visible: { type: Boolean, default: false },
    activeFilters: { type: Number, default: 0 },
    activeSorts: { type: Number, default: 0 },
    groupByField: { type: String, default: null },
    condFormatActive: { type: Boolean, default: false },
    isMobile: { type: Boolean, default: false },
  })

  const emit = defineEmits<{
    (e: 'close'): void
    (e: 'show-filter-panel'): void
    (e: 'show-sort-panel'): void
    (e: 'toggle-group-panel'): void
    (e: 'toggle-cond-format-panel'): void
  }>()

  const panelSizeClass = computed(() =>
    props.isMobile ? 'view-settings-panel--mobile' : 'view-settings-panel--desktop'
  )

  const hasFilters = computed(() => props.activeFilters > 0)
  const hasSorts = computed(() => props.activeSorts > 0)

  function handleAction(
    action:
      | 'show-filter-panel'
      | 'show-sort-panel'
      | 'toggle-group-panel'
      | 'toggle-cond-format-panel'
  ) {
    emit(action)
    emit('close')
  }
</script>

<style scoped>
  .view-settings-backdrop {
    position: fixed;
    inset: 0;
    z-index: 320;
    background: var(--st-bg-overlay);
    display: flex;
    align-items: flex-end;
    justify-content: center;
    padding: 20px 12px 0;
    backdrop-filter: blur(6px);
  }

  .view-settings-panel {
    width: min(480px, 100%);
    border-radius: 24px 24px 14px 14px;
    background: var(--st-bg-elevated);
    box-shadow: 0 -18px 44px rgba(15, 23, 42, 0.2);
    transition: transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    overflow: hidden;
  }

  .view-settings-panel--desktop {
    border-radius: 16px;
    margin-top: auto;
  }

  .view-settings-panel--mobile {
    border-radius: 22px;
    width: min(100%, 520px);
    margin-top: auto;
  }

  .view-settings-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    padding: 18px 22px 12px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.9);
  }

  .view-settings-title {
    margin: 0;
    font-size: 18px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .view-settings-subtitle {
    margin: 2px 0 0;
    font-size: 12px;
    color: var(--st-text-muted);
  }

  .view-settings-close {
    appearance: none;
    border: none;
    background: var(--st-bg-hover);
    width: 32px;
    height: 32px;
    border-radius: 10px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: var(--st-text-secondary);
  }

  .view-settings-body {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 16px 18px 20px;
  }

  .view-settings-section {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    padding: 12px 14px;
    border-radius: 16px;
    border: 1px solid rgba(226, 232, 240, 0.9);
    background: var(--st-bg-sunken);
    transition:
      border-color 0.2s ease,
      background 0.2s ease;
  }

  .view-settings-section--active {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
  }

  .view-settings-section-title {
    margin: 0;
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .view-settings-section-meta {
    margin: 4px 0 0;
    font-size: 11px;
    color: var(--st-text-secondary);
  }

  .view-settings-section .st-tool-pill {
    min-width: 70px;
    padding: 6px 14px;
    font-size: 12px;
  }

  :global(.dark) .view-settings-panel {
    background: var(--st-bg-surface);
    border: 1px solid rgba(51, 65, 85, 0.9);
  }

  :global(.dark) .view-settings-header {
    border-color: var(--st-border);
  }

  :global(.dark) .view-settings-section {
    background: var(--st-bg-elevated);
    border-color: var(--st-border);
  }

  :global(.dark) .view-settings-section--active {
    border-color: var(--st-indigo-border);
    background: var(--st-indigo-light);
  }

  :global(.dark) .view-settings-section-title,
  :global(.dark) .view-settings-section-meta {
    color: var(--st-text-primary);
  }
</style>
