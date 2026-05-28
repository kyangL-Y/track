<template>
  <div :class="sidebarClasses">
    <div class="st-sidebar-frame">
      <header class="st-sidebar-head">
        <div class="st-sidebar-head-copy">
          <span class="st-sidebar-kicker">Workspace</span>
          <div class="st-sidebar-title-row">
            <h2 class="st-sidebar-title">智能表格</h2>
            <span class="st-sidebar-count">{{ tables.length }}</span>
          </div>
        </div>
        <div class="st-sidebar-head-actions">
          <button
            type="button"
            class="st-sidebar-create-btn"
            data-tour="smart-table-create"
            aria-label="新建表格"
            title="新建表格"
            @click="handleCreateTable"
          >
            <i class="fas fa-plus"></i>
            <span class="st-sidebar-create-btn-text">新建表格</span>
          </button>
          <button
            type="button"
            class="st-sidebar-collapse-btn"
            aria-label="折叠侧边栏"
            @click="emit('toggle-collapse')"
          >
            <i class="fas fa-chevron-left"></i>
          </button>
          <button
            v-if="isMobileLayout && mobileVisible"
            type="button"
            class="st-sidebar-close"
            aria-label="关闭表格列表"
            @click="emit('close-mobile')"
          >
            <i class="fas fa-times"></i>
          </button>
        </div>
      </header>

      <div class="st-sidebar-search">
        <span class="st-sidebar-search-icon"><i class="fas fa-layer-group"></i></span>
        <span class="st-sidebar-search-text">
          系统会记住你上次打开的表格和视图，继续接上次的工作流。
        </span>
      </div>

      <div class="st-sidebar-scroll">
        <div v-if="loading" class="st-sidebar-loading">
          <span class="st-sidebar-spinner"></span>
          加载中
        </div>

        <div v-else-if="tables.length === 0" class="st-sidebar-empty" aria-live="polite">
          <div class="st-sidebar-empty-icon">
            <i class="fas fa-table"></i>
          </div>
          <p class="st-sidebar-empty-title">还没有表格</p>
          <p class="st-sidebar-empty-subtitle">创建第一张表后，这里会变成你的业务工作区导航。</p>
          <button class="st-sidebar-empty-btn" @click="handleCreateTable">新建第一张表</button>
        </div>

        <div v-else class="st-sidebar-list">
          <SmartTableSidebarItem
            v-for="table in tables"
            :key="table.id"
            :table="table"
            :active="currentTableId === table.id"
            @select="handleSelectTable(table.id)"
            @context-menu="openTableContextMenu($event, table)"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { computed } from 'vue'
  import SmartTableSidebarItem from './SmartTableSidebarItem.vue'

  const props = defineProps({
    tables: {
      type: Array,
      default: () => [],
    },
    currentTableId: {
      type: [String, Number],
      default: null,
    },
    loading: {
      type: Boolean,
      default: false,
    },
    mobileMode: {
      type: Boolean,
      default: false,
    },
    mobileVisible: {
      type: Boolean,
      default: false,
    },
  })

  const emit = defineEmits([
    'create-table',
    'select-table',
    'table-context-menu',
    'close-mobile',
    'toggle-collapse',
  ])

  const isMobileLayout = computed(() => props.mobileMode || props.mobileVisible)
  const sidebarClasses = computed(() => ({
    'st-sidebar': true,
    'st-sidebar--desktop': !isMobileLayout.value,
    'st-sidebar--mobile': isMobileLayout.value,
    'max-lg:hidden': !isMobileLayout.value,
  }))

  function handleCreateTable() {
    emit('create-table')
    if (isMobileLayout.value) {
      emit('close-mobile')
    }
  }

  function handleSelectTable(tableId) {
    emit('select-table', tableId)
    if (isMobileLayout.value) {
      emit('close-mobile')
    }
  }

  function openTableContextMenu(event, table) {
    emit('table-context-menu', event, table)
  }
</script>

<style scoped>
  .st-sidebar {
    width: var(--st-sidebar-width, 244px);
    flex-shrink: 0;
    background: var(--st-bg-sidebar);
  }

  .st-sidebar-frame {
    display: flex;
    flex-direction: column;
    height: 100%;
    background: var(--st-bg-sidebar);
    border-right: 1px solid var(--st-border-light);
    overflow: hidden;
  }

  .st-sidebar-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
    padding: 16px 14px 10px;
  }

  .st-sidebar-head-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 6px;
  }

  .st-sidebar-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-sidebar-title-row {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .st-sidebar-title {
    margin: 0;
    color: var(--st-text-primary);
    font-size: 18px;
    font-weight: 700;
    line-height: 1.2;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .st-sidebar-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 22px;
    height: 22px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
    flex-shrink: 0;
  }

  .st-sidebar-head-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-shrink: 0;
  }

  .st-sidebar-head-actions .st-sidebar-create-btn {
    width: 32px;
    padding: 0;
    gap: 0;
  }

  .st-sidebar-create-btn-text {
    display: none;
  }

  .st-sidebar-create-btn,
  .st-sidebar-collapse-btn,
  .st-sidebar-close,
  .st-sidebar-empty-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    min-height: 32px;
    padding: 0 10px;
    border: 1px solid var(--st-border);
    border-radius: 10px;
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
    transition:
      background-color 0.18s ease,
      border-color 0.18s ease,
      color 0.18s ease;
  }

  .st-sidebar-create-btn:hover,
  .st-sidebar-collapse-btn:hover,
  .st-sidebar-close:hover,
  .st-sidebar-empty-btn:hover {
    background: var(--st-bg-hover);
    border-color: var(--st-border-strong);
    color: var(--st-text-primary);
  }

  .st-sidebar-search {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    margin: 0 14px 10px;
    padding: 10px 12px;
    border-radius: 12px;
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.55;
  }

  .st-sidebar-search-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 18px;
    height: 18px;
    color: var(--st-brand);
    flex-shrink: 0;
  }

  .st-sidebar-scroll {
    flex: 1;
    overflow-y: auto;
    padding: 4px 0 12px;
  }

  .st-sidebar-list {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .st-sidebar-loading {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 40px 16px;
    width: 100%;
    color: var(--st-text-muted);
    font-size: 12px;
  }

  .st-sidebar-spinner {
    width: 14px;
    height: 14px;
    border-radius: 999px;
    border: 2px solid var(--color-brandColor, #3370ff);
    border-top-color: transparent;
    animation: st-spin 0.7s linear infinite;
  }

  @keyframes st-spin {
    to {
      transform: rotate(360deg);
    }
  }

  .st-sidebar-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
    padding: 36px 18px;
    text-align: center;
  }

  .st-sidebar-empty-icon {
    width: 44px;
    height: 44px;
    border-radius: 14px;
    background: var(--st-bg-sunken);
    color: var(--st-text-disabled);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 18px;
  }

  .st-sidebar-empty-title {
    margin: 0;
    color: var(--st-text-primary);
    font-size: 14px;
    font-weight: 700;
  }

  .st-sidebar-empty-subtitle {
    margin: 0;
    color: var(--st-text-muted);
    font-size: 12px;
    line-height: 1.6;
  }

  .st-sidebar-empty-btn {
    color: var(--color-brandColor, #3370ff);
  }

  .st-sidebar--mobile {
    width: 100%;
    border-right: none;
  }

  .st-sidebar--mobile .st-sidebar-frame {
    border-right: none;
  }

  @media (max-width: 768px) {
    .st-sidebar-head {
      padding: 14px 12px 8px;
    }

    .st-sidebar-search {
      margin-left: 12px;
      margin-right: 12px;
    }

    .st-sidebar-title {
      font-size: 17px;
    }

    .st-sidebar-create-btn span {
      display: none;
    }
  }
</style>
