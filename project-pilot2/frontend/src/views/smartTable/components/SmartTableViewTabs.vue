<template>
  <div class="st-view-tabs" role="tablist" aria-label="数据视图切换">
    <div class="st-view-tabs-track">
      <div
        v-for="view in views"
        :key="view.id"
        class="st-view-tab"
        :class="{ 'is-active': isActiveView(view.id) }"
        role="tab"
        :tabindex="isActiveView(view.id) ? 0 : -1"
        :aria-selected="isActiveView(view.id)"
        :aria-label="'切换到 ' + view.name"
        @click="$emit('activate-view', view.id, $event)"
        @keydown.enter.prevent="$emit('activate-view', view.id, $event)"
        @keydown.space.prevent="$emit('activate-view', view.id, $event)"
        @dblclick="startRenameView(view)"
        @contextmenu.prevent="$emit('view-context-menu', $event, view)"
      >
        <StIcon
          :name="viewTypeIconMap[view.viewType] || 'view-grid'"
          :size="14"
          class="st-view-tab-icon"
        />
        <input
          v-if="renamingViewId === view.id"
          ref="renameViewInput"
          v-model="renameViewName"
          class="st-view-tab-input"
          @blur="finishRenameView"
          @keyup.enter="finishRenameView"
          @keyup.escape="cancelRenameView"
          @click.stop
        />
        <span v-else class="st-view-tab-name" :title="view.name">{{ view.name }}</span>
        <button
          v-if="canManage"
          type="button"
          class="st-view-tab-more"
          :aria-label="'管理视图 ' + view.name"
          aria-haspopup="menu"
          @click.stop="$emit('view-context-menu', $event, view)"
        >
          <StIcon name="more" :size="12" />
        </button>
      </div>
    </div>

    <button
      v-if="canManage"
      ref="addViewButton"
      type="button"
      class="st-view-add-btn"
      title="添加视图"
      aria-label="添加视图"
      @click.stop="$emit('add-view-click')"
    >
      <StIcon name="plus" :size="14" />
    </button>
  </div>
</template>

<script setup lang="ts">
  import { nextTick, ref, watch } from 'vue'
  import StIcon from '../icons/StIcon.vue'

  interface View {
    id: string | number
    name: string
    viewType: 'grid' | 'kanban' | 'form' | 'grouped' | 'gallery' | 'calendar' | 'statistics'
  }

  interface Props {
    views: View[]
    currentViewId?: string | number | null
    canManage?: boolean
    renameRequest?: { id: string | number | null; token: number } | null
  }

  interface Emits {
    (e: 'activate-view', viewId: string | number, event: Event): void
    (e: 'view-context-menu', event: Event, view: View): void
    (e: 'add-view-click'): void
    (e: 'rename-view', viewId: string | number, newName: string): void
  }

  const props = defineProps<Props>()
  const emit = defineEmits<Emits>()

  const viewTypeIconMap: Record<View['viewType'], string> = {
    grid: 'view-grid',
    kanban: 'view-kanban',
    form: 'view-form',
    grouped: 'view-grid',
    gallery: 'view-gallery',
    calendar: 'view-calendar',
    statistics: 'view-stats',
  }

  const renamingViewId = ref<string | number | null>(null)
  const renameViewName = ref('')
  const renameViewInput = ref<any>(null)

  function isActiveView(viewId: string | number) {
    return String(viewId) === String(props.currentViewId || props.views[0]?.id)
  }

  async function startRenameView(view: View) {
    renamingViewId.value = view.id
    renameViewName.value = view.name
    await nextTick()
    renameViewInput.value?.focus()
    renameViewInput.value?.select()
  }

  function finishRenameView() {
    if (renamingViewId.value && renameViewName.value.trim()) {
      emit('rename-view', renamingViewId.value, renameViewName.value.trim())
    }
    cancelRenameView()
  }

  function cancelRenameView() {
    renamingViewId.value = null
    renameViewName.value = ''
  }

  watch(
    () => props.renameRequest?.token,
    async token => {
      if (!token || !props.renameRequest?.id) return
      const target = props.views.find(view => String(view.id) === String(props.renameRequest?.id))
      if (!target) return
      await startRenameView(target)
    }
  )
</script>

<style scoped>
  .st-view-tabs {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    min-height: 46px;
    padding: 8px 12px 6px;
    background: var(--st-bg-surface);
    border-bottom: 1px solid var(--st-border-light);
  }

  .st-view-tabs-track {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
    flex: 1;
    overflow-x: auto;
    scrollbar-width: none;
  }

  .st-view-tabs-track::-webkit-scrollbar {
    display: none;
  }

  .st-view-tab {
    position: relative;
    display: inline-flex;
    align-items: center;
    gap: 6px;
    min-height: 30px;
    padding: 0 10px;
    border: 1px solid transparent;
    border-radius: 10px;
    background: transparent;
    color: var(--st-text-secondary);
    font-size: 13px;
    font-weight: 600;
    white-space: nowrap;
    cursor: pointer;
    flex-shrink: 0;
    transition:
      border-color 0.18s ease,
      background-color 0.18s ease,
      color 0.18s ease;
  }

  .st-view-tab:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .st-view-tab.is-active {
    border-color: var(--st-brand-light);
    background: var(--st-bg-active);
    color: var(--st-text-primary);
  }

  .st-view-tab.is-active::after {
    content: '';
    position: absolute;
    left: 10px;
    right: 10px;
    bottom: -7px;
    height: 2px;
    border-radius: 999px;
    background: var(--st-brand);
  }

  .st-view-tab-icon {
    color: var(--st-text-muted);
    flex-shrink: 0;
  }

  .st-view-tab.is-active .st-view-tab-icon {
    color: var(--st-brand);
  }

  .st-view-tab-name {
    max-width: 140px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .st-view-tab-input {
    width: 100px;
    min-width: 72px;
    height: 24px;
    padding: 0 8px;
    border: 1px solid rgba(51, 112, 255, 0.22);
    border-radius: 8px;
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
    font-size: 13px;
    outline: none;
  }

  .st-view-tab-more,
  .st-view-add-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: var(--st-text-muted);
    cursor: pointer;
    flex-shrink: 0;
    transition:
      background-color 0.18s ease,
      color 0.18s ease;
  }

  .st-view-tab-more {
    opacity: 0;
  }

  .st-view-tab:hover .st-view-tab-more,
  .st-view-tab.is-active .st-view-tab-more {
    opacity: 1;
  }

  .st-view-tab-more:hover,
  .st-view-add-btn:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .st-view-add-btn {
    border: 1px dashed var(--st-border-strong);
  }

  @media (max-width: 768px) {
    .st-view-tabs {
      padding: 8px 10px 6px;
    }

    .st-view-tab {
      min-height: 28px;
      padding: 0 9px;
      font-size: 12px;
    }

    .st-view-tab-name {
      max-width: 108px;
    }
  }
</style>
