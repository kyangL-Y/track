<template>
  <Teleport to="body">
    <div v-if="visible" class="lrp-backdrop" @click.self="$emit('close')">
      <div class="lrp-dialog">
        <div class="lrp-header">
          <h3 class="lrp-title">选择关联记录</h3>
          <button class="lrp-close" @click="$emit('close')">
            <svg class="w-4 h-4" viewBox="0 0 16 16" fill="none">
              <path
                d="M4 4l8 8M12 4l-8 8"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
              />
            </svg>
          </button>
        </div>

        <div class="lrp-search-wrap">
          <div class="lrp-search-inner">
            <input v-model="searchQuery" type="text" placeholder="搜索记录..." class="lrp-search" />
            <svg class="lrp-search-icon" viewBox="0 0 16 16" fill="none">
              <circle cx="7" cy="7" r="5" stroke="currentColor" stroke-width="1.3" />
              <path
                d="M11 11l3.5 3.5"
                stroke="currentColor"
                stroke-width="1.3"
                stroke-linecap="round"
              />
            </svg>
          </div>
        </div>

        <div class="lrp-list">
          <div v-if="loading" class="lrp-state">
            <span class="lrp-spinner"></span>
            加载中...
          </div>
          <div v-else-if="!filteredRecords.length" class="lrp-state">暂无记录</div>
          <div v-else>
            <div
              v-for="record in filteredRecords"
              :key="record.id"
              class="lrp-item"
              :class="isSelected(record.id) ? 'lrp-item--selected' : ''"
              @click="toggleRecord(record)"
            >
              <span
                class="lrp-checkbox"
                :class="isSelected(record.id) ? 'lrp-checkbox--checked' : ''"
              >
                <svg
                  v-if="isSelected(record.id)"
                  class="w-3 h-3 text-white"
                  viewBox="0 0 12 12"
                  fill="none"
                >
                  <path
                    d="M2.5 6L5 8.5L9.5 3.5"
                    stroke="currentColor"
                    stroke-width="1.5"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  />
                </svg>
              </span>
              <div class="lrp-item-info">
                <div class="lrp-item-title">{{ getRecordTitle(record) }}</div>
                <div class="lrp-item-id">ID: {{ record.id }}</div>
              </div>
            </div>
          </div>
        </div>

        <div class="lrp-footer">
          <span class="lrp-count">已选 {{ selectedIds.length }} 条</span>
          <div class="lrp-actions">
            <button class="lrp-btn lrp-btn--secondary" @click="$emit('close')">取消</button>
            <button class="lrp-btn lrp-btn--primary" @click="confirm">确定</button>
          </div>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
  import { ref, computed, watch } from 'vue'
  import { getSmartTable } from '@/api/smartTable'

  const props = defineProps({
    visible: Boolean,
    relatedTableId: { type: [Number, String], default: null },
    value: { type: Array, default: () => [] },
    multiple: { type: Boolean, default: true },
  })

  const emit = defineEmits(['close', 'confirm'])

  const searchQuery = ref('')
  const loading = ref(false)
  const relatedRecords = ref([])
  const relatedFields = ref([])
  const selectedIds = ref([...props.value])

  watch(
    () => props.visible,
    async val => {
      if (val && props.relatedTableId) {
        loading.value = true
        try {
          const res = await getSmartTable(props.relatedTableId)
          relatedRecords.value = res?.data?.records || res?.records || []
          relatedFields.value = res?.data?.fields || res?.fields || []
        } catch {
          relatedRecords.value = []
        } finally {
          loading.value = false
        }
        selectedIds.value = [...props.value]
      }
    }
  )

  const filteredRecords = computed(() => {
    if (!searchQuery.value) return relatedRecords.value
    const q = searchQuery.value.toLowerCase()
    return relatedRecords.value.filter(r => {
      return Object.values(r.data || {}).some(v => v != null && String(v).toLowerCase().includes(q))
    })
  })

  function getRecordTitle(record) {
    const titleField =
      relatedFields.value.find(f => f.fieldKey === 'field_title') || relatedFields.value[0]
    return record.data?.[titleField?.fieldKey] || `记录 #${record.id}`
  }

  function isSelected(id) {
    return selectedIds.value.includes(id)
  }

  function toggleRecord(record) {
    if (props.multiple) {
      const idx = selectedIds.value.indexOf(record.id)
      if (idx >= 0) selectedIds.value.splice(idx, 1)
      else selectedIds.value.push(record.id)
    } else {
      selectedIds.value = [record.id]
    }
  }

  function confirm() {
    emit('confirm', selectedIds.value)
    emit('close')
  }
</script>

<style scoped>
  .lrp-backdrop {
    position: fixed;
    inset: 0;
    z-index: 50;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(4px);
  }

  .lrp-dialog {
    width: min(520px, calc(100vw - 32px));
    max-height: 70vh;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    border-radius: var(--st-dialog-radius);
    background: var(--st-dialog-bg);
    box-shadow: var(--st-dialog-shadow);
  }

  .lrp-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-4) var(--st-space-5);
    border-bottom: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .lrp-title {
    font-size: 14px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .lrp-close {
    display: inline-flex;
    width: 28px;
    height: 28px;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-md);
    color: var(--st-text-muted);
    transition: all var(--st-transition-fast);
  }

  .lrp-close:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .lrp-search-wrap {
    padding: var(--st-space-3) var(--st-space-5);
    border-bottom: 1px solid var(--st-border-light);
    flex-shrink: 0;
  }

  .lrp-search-inner {
    position: relative;
  }

  .lrp-search {
    width: 100%;
    padding: var(--st-space-2) var(--st-space-3) var(--st-space-2) 32px;
    font-size: 13px;
    border: 1px solid var(--st-border);
    border-radius: var(--st-radius-md);
    background: var(--st-bg-surface);
    color: var(--st-text-primary);
    outline: none;
    transition:
      border-color var(--st-transition-fast),
      box-shadow var(--st-transition-fast);
  }

  .lrp-search:focus {
    border-color: var(--st-border-brand);
    box-shadow: 0 0 0 3px var(--st-brand-light);
  }

  .lrp-search-icon {
    position: absolute;
    left: 10px;
    top: 50%;
    transform: translateY(-50%);
    width: 14px;
    height: 14px;
    color: var(--st-text-muted);
    pointer-events: none;
  }

  .lrp-list {
    flex: 1;
    overflow-y: auto;
    padding: var(--st-space-2) var(--st-space-5);
  }

  .lrp-state {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-2);
    padding: var(--st-space-8) 0;
    font-size: 13px;
    color: var(--st-text-muted);
  }

  .lrp-spinner {
    width: 16px;
    height: 16px;
    border-radius: 50%;
    border: 2px solid var(--st-brand);
    border-top-color: transparent;
    animation: lrp-spin 0.7s linear infinite;
    flex-shrink: 0;
  }

  @keyframes lrp-spin {
    to {
      transform: rotate(360deg);
    }
  }

  .lrp-item {
    display: flex;
    align-items: center;
    gap: var(--st-space-3);
    padding: var(--st-space-2) var(--st-space-3);
    border-radius: var(--st-radius-md);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .lrp-item:hover {
    background: var(--st-bg-hover);
  }

  .lrp-item--selected {
    background: var(--st-brand-light);
  }

  .lrp-checkbox {
    width: 18px;
    height: 18px;
    border-radius: var(--st-radius-sm);
    border: 1.5px solid var(--st-border-strong);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    transition: all var(--st-transition-fast);
  }

  .lrp-checkbox--checked {
    background: var(--st-brand);
    border-color: var(--st-brand);
  }

  .lrp-item-info {
    flex: 1;
    min-width: 0;
  }

  .lrp-item-title {
    font-size: 13px;
    font-weight: 500;
    color: var(--st-text-primary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .lrp-item-id {
    font-size: 11px;
    color: var(--st-text-muted);
  }

  .lrp-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-3) var(--st-space-5);
    border-top: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .lrp-count {
    font-size: 12px;
    color: var(--st-text-muted);
  }

  .lrp-actions {
    display: flex;
    gap: var(--st-space-2);
  }

  .lrp-btn {
    display: inline-flex;
    height: 34px;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-md);
    padding: 0 var(--st-space-4);
    font-size: 13px;
    font-weight: 600;
    transition: all var(--st-transition-fast);
  }

  .lrp-btn--secondary {
    border: 1px solid var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .lrp-btn--secondary:hover {
    background: var(--st-bg-hover);
  }

  .lrp-btn--primary {
    background: var(--st-brand-gradient);
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-brand);
  }

  .lrp-btn--primary:hover {
    opacity: 0.92;
  }
</style>
