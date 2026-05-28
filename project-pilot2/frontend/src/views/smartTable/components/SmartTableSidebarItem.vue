<template>
  <div
    class="st-sidebar-item"
    :class="{ 'st-sidebar-item--active': active }"
    role="button"
    tabindex="0"
    :aria-current="active ? 'true' : undefined"
    :aria-label="'打开表格 ' + table.name"
    @click="$emit('select')"
    @keydown.enter.prevent="$emit('select')"
    @keydown.space.prevent="$emit('select')"
    @contextmenu.prevent="$emit('context-menu', $event)"
  >
    <span class="st-sidebar-item__rail"></span>
    <span class="st-sidebar-item__icon" aria-hidden="true">
      <i class="fas fa-table"></i>
    </span>
    <span class="st-sidebar-item__content">
      <span class="st-sidebar-item__name" :title="table.name">{{ table.name }}</span>
      <span class="st-sidebar-item__meta">{{ metaLabel }}</span>
    </span>
    <button
      class="st-sidebar-item__more"
      aria-label="更多操作"
      @click.stop="$emit('context-menu', $event)"
    >
      <i class="fas fa-ellipsis-h"></i>
    </button>
  </div>
</template>

<script setup>
  import { computed } from 'vue'

  const props = defineProps({
    table: {
      type: Object,
      required: true,
    },
    active: {
      type: Boolean,
      default: false,
    },
  })

  defineEmits(['select', 'context-menu'])

  const metaLabel = computed(() => {
    if (typeof props.table?.recordCount === 'number') {
      return `${props.table.recordCount} 条记录`
    }
    if (props.table?.updatedAt) {
      return `更新于 ${props.table.updatedAt}`
    }
    return '智能表格'
  })
</script>

<style scoped>
  .st-sidebar-item {
    position: relative;
    display: flex;
    align-items: center;
    gap: 10px;
    min-height: 48px;
    margin: 0 8px;
    padding: 0 10px;
    border-radius: 12px;
    background: transparent;
    cursor: pointer;
    transition:
      background-color 0.18s ease,
      border-color 0.18s ease;
  }

  .st-sidebar-item:hover {
    background: var(--st-bg-hover);
  }

  .st-sidebar-item:focus-visible {
    outline: 2px solid rgba(20, 86, 240, 0.32);
    outline-offset: -2px;
  }

  .st-sidebar-item--active {
    background: var(--st-bg-active);
  }

  .st-sidebar-item__rail {
    position: absolute;
    left: 0;
    top: 10px;
    bottom: 10px;
    width: 3px;
    border-radius: 999px;
    background: transparent;
  }

  .st-sidebar-item--active .st-sidebar-item__rail {
    background: var(--st-brand);
  }

  .st-sidebar-item__icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    flex-shrink: 0;
    border-radius: 10px;
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
    font-size: 12px;
  }

  .st-sidebar-item--active .st-sidebar-item__icon {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-sidebar-item__content {
    min-width: 0;
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .st-sidebar-item__name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 600;
    line-height: 1.3;
  }

  .st-sidebar-item__meta {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: var(--st-text-muted);
    font-size: 11px;
    line-height: 1.3;
  }

  .st-sidebar-item__more {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: var(--st-text-muted);
    font-size: 12px;
    cursor: pointer;
    opacity: 0;
    transition:
      opacity 0.18s ease,
      background-color 0.18s ease,
      color 0.18s ease;
  }

  .st-sidebar-item:hover .st-sidebar-item__more,
  .st-sidebar-item--active .st-sidebar-item__more {
    opacity: 1;
  }

  .st-sidebar-item__more:hover {
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
  }
</style>
