<template>
  <Teleport to="body">
    <div v-if="modelValue" class="st-sort-backdrop" @click.self="close">
      <div class="st-sort-shell">
        <header class="st-sort-head">
          <h3 class="st-sort-title">排序</h3>
          <button type="button" class="st-sort-close" aria-label="关闭排序面板" @click="close">
            <span class="icon-close text-lg"></span>
          </button>
        </header>

        <div class="st-sort-body">
          <div class="st-sort-toolbar">
            <span class="st-sort-count">已生效 {{ validSortCount }} 条</span>
            <button type="button" class="st-secondary-btn" @click="addSort">
              <span class="icon-add"></span>
              添加排序
            </button>
          </div>

          <div class="st-sort-rule-list">
            <article v-for="(sort, index) in sorts" :key="sort.draftKey" class="st-sort-rule">
              <div class="st-sort-rule-head">
                <span class="st-sort-rule-index">规则 {{ index + 1 }}</span>
                <div class="st-sort-rule-actions">
                  <button
                    type="button"
                    class="st-icon-btn"
                    :disabled="index === 0"
                    aria-label="上移排序规则"
                    @click="moveSort(index, -1)"
                  >
                    <span class="icon-arrow-up"></span>
                  </button>
                  <button
                    type="button"
                    class="st-icon-btn"
                    :disabled="index === sorts.length - 1"
                    aria-label="下移排序规则"
                    @click="moveSort(index, 1)"
                  >
                    <span class="icon-arrow-down"></span>
                  </button>
                  <button
                    type="button"
                    class="st-icon-btn st-icon-btn--danger"
                    aria-label="删除排序规则"
                    @click="removeSort(index)"
                  >
                    <span class="icon-delete"></span>
                  </button>
                </div>
              </div>

              <div class="st-sort-rule-grid">
                <label class="st-field">
                  <span class="st-label">字段</span>
                  <select v-model="sort.field" class="st-input">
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

                <div class="st-field">
                  <span class="st-label">方向</span>
                  <div class="st-segment-wrap">
                    <button
                      type="button"
                      class="st-segment-btn"
                      :class="{ 'st-segment-btn--active': sort.direction === 'asc' }"
                      @click="sort.direction = 'asc'"
                    >
                      升序
                    </button>
                    <button
                      type="button"
                      class="st-segment-btn"
                      :class="{ 'st-segment-btn--active': sort.direction === 'desc' }"
                      @click="sort.direction = 'desc'"
                    >
                      降序
                    </button>
                  </div>
                </div>
              </div>
            </article>
          </div>
        </div>

        <footer class="st-sort-foot">
          <button type="button" class="st-secondary-btn" @click="clearSorts">重置全部</button>
          <div class="st-sort-foot-actions">
            <button type="button" class="st-secondary-btn" @click="close">取消</button>
            <button type="button" class="st-primary-btn" @click="apply">应用排序</button>
          </div>
        </footer>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
  import { computed, ref, watch } from 'vue'

  const props = defineProps({
    modelValue: Boolean,
    fields: { type: Array, default: () => [] },
    initialSorts: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['update:modelValue', 'apply'])
  const sorts = ref([])
  let draftKeySeed = 0

  const normalizedFields = computed(() => (Array.isArray(props.fields) ? props.fields : []))
  const validSorts = computed(() =>
    sorts.value.filter(
      sort =>
        sort &&
        typeof sort.field === 'string' &&
        sort.field.trim() !== '' &&
        ['asc', 'desc'].includes(sort.direction)
    )
  )
  const validSortCount = computed(() => validSorts.value.length)

  watch(
    () => props.modelValue,
    isVisible => {
      if (!isVisible) return
      sorts.value =
        Array.isArray(props.initialSorts) && props.initialSorts.length > 0
          ? props.initialSorts.map(sort => ({
              field: sort.field || '',
              direction: sort.direction === 'desc' ? 'desc' : 'asc',
              draftKey: createDraftKey(),
            }))
          : [createEmptySort()]
    }
  )

  function createEmptySort() {
    return { field: '', direction: 'asc', draftKey: createDraftKey() }
  }

  function createDraftKey() {
    draftKeySeed += 1
    return `sort-draft-${draftKeySeed}`
  }

  function addSort() {
    sorts.value.push(createEmptySort())
  }

  function removeSort(index) {
    sorts.value.splice(index, 1)
    if (!sorts.value.length) {
      sorts.value = [createEmptySort()]
    }
  }

  function moveSort(index, delta) {
    const targetIndex = index + delta
    if (targetIndex < 0 || targetIndex >= sorts.value.length) return
    const nextSorts = [...sorts.value]
    const [targetSort] = nextSorts.splice(index, 1)
    nextSorts.splice(targetIndex, 0, targetSort)
    sorts.value = nextSorts
  }

  function clearSorts() {
    sorts.value = [createEmptySort()]
  }

  function close() {
    emit('update:modelValue', false)
  }

  function apply() {
    emit(
      'apply',
      validSorts.value.map(sort => ({
        field: sort.field,
        direction: sort.direction,
      }))
    )
    close()
  }
</script>

<style scoped>
  .st-sort-backdrop {
    position: fixed;
    inset: 0;
    z-index: 140;
    display: flex;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }

  .st-sort-shell {
    width: clamp(280px, 16.5vw, 360px);
    height: 100%;
    display: flex;
    flex-direction: column;
    border-left: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    animation: st-drawer-in 0.18s ease;
  }

  .st-sort-foot {
    height: 48px;
    padding: 0 12px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-bottom: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .st-sort-foot {
    border-top: 1px solid var(--st-border);
    border-bottom: none;
  }

  .st-sort-title {
    margin: 0;
    font-size: 14px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .st-sort-close,
  .st-icon-btn {
    width: 30px;
    height: 30px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    border: 1px solid var(--st-border);
    border-radius: 6px;
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
    cursor: pointer;
  }

  .st-sort-close:hover,
  .st-icon-btn:hover:not(:disabled),
  .st-secondary-btn:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .st-icon-btn:disabled {
    opacity: 0.42;
    cursor: not-allowed;
  }

  .st-icon-btn--danger {
    color: var(--st-error);
  }

  .st-sort-body {
    flex: 1;
    overflow-y: auto;
    padding: 10px 12px 12px;
  }

  .st-sort-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 10px;
  }

  .st-sort-count {
    font-size: 12px;
    color: var(--st-text-secondary);
    white-space: nowrap;
  }

  .st-sort-rule-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .st-sort-rule {
    border: 1px solid var(--st-border);
    border-radius: 8px;
    background: var(--st-bg-elevated);
    padding: 8px;
  }

  .st-sort-rule-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }

  .st-sort-rule-index {
    font-size: 12px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .st-sort-rule-actions {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }

  .st-sort-rule-grid {
    display: grid;
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .st-field {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .st-label {
    font-size: 12px;
    color: var(--st-text-muted);
  }

  .st-input,
  .st-segment-btn,
  .st-secondary-btn,
  .st-primary-btn {
    min-height: 32px;
    border-radius: 6px;
    font-size: 12px;
    font-weight: 600;
  }

  .st-input {
    width: 100%;
    border: 1px solid var(--st-border);
    padding: 0 10px;
    color: var(--st-text-primary);
    outline: none;
    background: var(--st-bg-elevated);
  }

  .st-input:focus {
    border-color: var(--st-border-brand);
  }

  .st-segment-wrap {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 6px;
  }

  .st-segment-btn,
  .st-secondary-btn,
  .st-primary-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    padding: 0 10px;
    cursor: pointer;
  }

  .st-segment-btn,
  .st-secondary-btn {
    border: 1px solid var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-secondary);
  }

  .st-segment-btn--active {
    border-color: var(--st-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-primary-btn {
    border: 1px solid var(--st-brand);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
  }

  .st-primary-btn:hover {
    filter: brightness(0.95);
  }

  .st-sort-foot-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  @media (max-width: 768px) {
    .st-sort-shell {
      width: 100%;
    }
  }
</style>
