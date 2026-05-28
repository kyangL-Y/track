<template>
  <div v-if="modelValue" class="st-record-modal-backdrop" @click.self="close">
    <div class="st-record-modal">
      <div class="st-record-modal-header">
        <div class="st-record-modal-title-wrap">
          <span class="st-record-modal-kicker">智能表格记录工作台</span>
          <div class="st-record-modal-title-row">
            <h3 class="st-record-modal-title">
              {{ dialogTitle }}
            </h3>
            <span
              class="st-record-modal-badge"
              :class="readonly ? 'st-record-modal-badge--viewer' : ''"
            >
              {{ readonly ? '只读' : '可编辑' }}
            </span>
          </div>
          <p class="st-record-modal-desc">
            {{ dialogDescription }}
          </p>
          <div class="st-record-modal-meta">
            <span class="st-record-modal-meta-chip">字段 {{ fields.length }}</span>
            <span v-if="requiredFieldCount" class="st-record-modal-meta-chip">
              必填 {{ requiredFieldCount }}
            </span>
            <span class="st-record-modal-meta-chip">
              {{ readonly ? '只读模式' : record?.id ? `记录 #${record.id}` : '新建记录' }}
            </span>
          </div>
        </div>
        <button
          class="st-record-modal-close"
          type="button"
          aria-label="关闭新增记录面板"
          @click="close"
        >
          <svg viewBox="0 0 16 16" fill="none" aria-hidden="true">
            <path
              d="M4 4l8 8M12 4l-8 8"
              stroke="currentColor"
              stroke-width="1.6"
              stroke-linecap="round"
            />
          </svg>
        </button>
      </div>

      <div class="st-record-modal-body">
        <fieldset :disabled="readonly" class="st-record-field-grid">
          <div
            v-for="field in fields"
            :key="field.id"
            class="st-record-field-card"
            :class="{ 'st-record-field-card--wide': isWideField(field) }"
          >
            <div class="st-record-field-head">
              <label class="st-record-field-label">
                {{ field.name }}
                <span v-if="field.required" class="text-red-500">*</span>
              </label>
              <span class="st-record-field-type">
                {{ fieldTypeLabel(field.fieldType) }}
              </span>
            </div>

            <input
              v-if="field.fieldType === 'text'"
              v-model="formData[field.fieldKey]"
              type="text"
              :placeholder="`请输入${field.name}`"
              class="st-record-input"
            />

            <textarea
              v-else-if="field.fieldType === 'textarea'"
              v-model="formData[field.fieldKey]"
              :placeholder="`请输入${field.name}`"
              rows="4"
              class="st-record-input st-record-input--textarea"
            ></textarea>

            <input
              v-else-if="
                field.fieldType === 'number' ||
                field.fieldType === 'currency' ||
                field.fieldType === 'percent'
              "
              v-model.number="formData[field.fieldKey]"
              type="number"
              :placeholder="`请输入${field.name}`"
              class="st-record-input"
            />

            <select
              v-else-if="field.fieldType === 'select'"
              v-model="formData[field.fieldKey]"
              class="st-record-input"
            >
              <option value="">请选择</option>
              <option
                v-for="option in field.options?.options || []"
                :key="option.id"
                :value="option.id"
              >
                {{ option.name }}
              </option>
            </select>

            <input
              v-else-if="field.fieldType === 'date'"
              v-model="formData[field.fieldKey]"
              type="date"
              class="st-record-input"
            />

            <label v-else-if="field.fieldType === 'checkbox'" class="st-record-checkbox">
              <input
                v-model="formData[field.fieldKey]"
                type="checkbox"
                class="w-4 h-4 text-brandColor border-gray-300 rounded focus:ring-brandColor"
              />
              <span>启用该字段值</span>
            </label>

            <input
              v-else-if="field.fieldType === 'url'"
              v-model="formData[field.fieldKey]"
              type="url"
              :placeholder="`请输入${field.name}`"
              class="st-record-input"
            />

            <input
              v-else-if="field.fieldType === 'email'"
              v-model="formData[field.fieldKey]"
              type="email"
              :placeholder="`请输入${field.name}`"
              class="st-record-input"
            />

            <input
              v-else-if="field.fieldType === 'phone'"
              v-model="formData[field.fieldKey]"
              type="tel"
              :placeholder="`请输入${field.name}`"
              class="st-record-input"
            />

            <div v-else-if="field.fieldType === 'multi_select'" class="st-record-chip-wrap">
              <label
                v-for="option in field.options?.options || []"
                :key="option.id"
                class="st-record-chip"
                :class="isMultiSelected(field.fieldKey, option.id) ? 'st-record-chip--active' : ''"
                :style="{
                  '--chip-color': option.color || '#909399',
                }"
              >
                <input
                  type="checkbox"
                  :checked="isMultiSelected(field.fieldKey, option.id)"
                  class="w-3.5 h-3.5 rounded"
                  @change="toggleMultiSelect(field.fieldKey, option.id)"
                />
                {{ option.name }}
              </label>
            </div>

            <input
              v-else-if="field.fieldType === 'datetime'"
              v-model="formData[field.fieldKey]"
              type="datetime-local"
              class="st-record-input"
            />

            <input
              v-else-if="field.fieldType === 'person'"
              v-model="formData[field.fieldKey]"
              type="text"
              :placeholder="`请输入${field.name}`"
              class="st-record-input"
            />

            <div v-else-if="field.fieldType === 'rating'" class="st-record-rating">
              <button
                v-for="i in 5"
                :key="i"
                type="button"
                class="st-record-rating-star"
                :class="i <= (formData[field.fieldKey] || 0) ? 'st-record-rating-star--active' : ''"
                @click="formData[field.fieldKey] = i === formData[field.fieldKey] ? 0 : i"
              >
                ★
              </button>
            </div>

            <div v-else-if="field.fieldType === 'progress'" class="st-record-progress">
              <input
                v-model.number="formData[field.fieldKey]"
                type="range"
                min="0"
                max="100"
                class="st-record-progress-range"
              />
              <span class="st-record-progress-value">{{ formData[field.fieldKey] || 0 }}%</span>
            </div>

            <div v-else-if="field.fieldType === 'formula'" class="st-record-formula">
              <span class="st-record-formula-tag">fx</span>
              <span>{{ formData[field.fieldKey] || '（将在保存后自动计算）' }}</span>
            </div>

            <input
              v-else
              v-model="formData[field.fieldKey]"
              type="text"
              :placeholder="`请输入${field.name}`"
              class="st-record-input"
            />
          </div>
        </fieldset>
      </div>

      <div class="st-record-modal-footer">
        <button
          type="button"
          class="st-record-footer-btn st-record-footer-btn--secondary"
          @click="close"
        >
          {{ readonly ? '关闭' : '取消' }}
        </button>
        <button
          v-if="!readonly"
          type="button"
          :disabled="loading"
          class="st-record-footer-btn st-record-footer-btn--primary"
          @click="submit"
        >
          {{ loading ? '保存中...' : '保存记录' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { computed, ref, watch } from 'vue'

  const props = defineProps({
    modelValue: Boolean,
    record: { type: Object, default: null },
    fields: { type: Array, default: () => [] },
    readonly: { type: Boolean, default: false },
  })

  const emit = defineEmits(['update:modelValue', 'submit'])

  const formData = ref({})
  const loading = ref(false)

  const fieldTypeLabelMap = {
    text: '单行文本',
    textarea: '多行文本',
    number: '数字',
    currency: '货币',
    percent: '百分比',
    select: '单选',
    multi_select: '多选',
    date: '日期',
    datetime: '日期时间',
    checkbox: '复选',
    url: '链接',
    email: '邮箱',
    phone: '电话',
    person: '人员',
    rating: '评分',
    progress: '进度',
    formula: '公式',
  }

  const dialogTitle = computed(() => {
    if (props.readonly) return '查看记录'
    return props.record ? '编辑记录' : '新建记录'
  })

  const dialogDescription = computed(() =>
    props.readonly
      ? '快速查看当前记录字段值。'
      : '直接填写字段并保存，不再把注意力浪费在说明卡片上。'
  )

  const requiredFieldCount = computed(() => props.fields.filter(field => field.required).length)

  watch(
    () => props.modelValue,
    val => {
      if (!val) return
      if (props.record) {
        formData.value = { ...props.record.data }
        return
      }

      formData.value = {}
      props.fields?.forEach(field => {
        if (field.fieldType === 'checkbox') {
          formData.value[field.fieldKey] = false
        }
      })
    }
  )

  function close() {
    emit('update:modelValue', false)
  }

  function fieldTypeLabel(type) {
    return fieldTypeLabelMap[type] || '字段'
  }

  function isWideField(field) {
    return ['textarea', 'formula'].includes(field.fieldType)
  }

  function isMultiSelected(fieldKey, optionId) {
    const val = formData.value[fieldKey]
    if (!val) return false
    const ids = Array.isArray(val) ? val : String(val).split(',').filter(Boolean)
    return ids.includes(optionId)
  }

  function toggleMultiSelect(fieldKey, optionId) {
    const val = formData.value[fieldKey]
    let ids = val ? (Array.isArray(val) ? [...val] : String(val).split(',').filter(Boolean)) : []
    const idx = ids.indexOf(optionId)
    if (idx >= 0) ids.splice(idx, 1)
    else ids.push(optionId)
    formData.value[fieldKey] = ids.join(',')
  }

  async function submit() {
    if (props.readonly) {
      close()
      return
    }

    if (loading.value) return

    loading.value = true
    try {
      await emit('submit', { ...formData.value })
      close()
    } finally {
      loading.value = false
    }
  }
</script>

<style scoped>
  .st-record-modal-backdrop {
    position: fixed;
    inset: 0;
    z-index: 50;
    display: flex;
    align-items: stretch;
    justify-content: flex-end;
    background: var(--st-bg-overlay);
  }

  .st-record-modal {
    display: flex;
    width: min(560px, 100vw);
    max-width: 100%;
    height: 100%;
    flex-direction: column;
    overflow: hidden;
    border-left: 1px solid var(--st-border);
    border-radius: 0;
    background: var(--st-bg-surface);
    box-shadow: var(--st-shadow-lg);
    animation: st-drawer-in 0.2s ease;
  }

  .st-record-modal-header,
  .st-record-modal-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--st-space-3);
    padding: 0 var(--st-space-4);
    height: 48px;
    flex-shrink: 0;
    background: var(--st-bg-surface);
  }

  .st-record-modal-header {
    border-bottom: 1px solid var(--st-border);
  }

  .st-record-modal-footer {
    justify-content: flex-end;
    border-top: 1px solid var(--st-border);
  }

  .st-record-modal-kicker {
    display: none;
  }

  .st-record-modal-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--st-space-2);
  }

  .st-record-modal-title {
    font-size: 14px;
    font-weight: 600;
    line-height: 1.4;
    color: var(--st-text-primary);
  }

  .st-record-modal-badge {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    background: var(--st-bg-sunken);
    padding: 2px var(--st-space-2);
    font-size: 11px;
    font-weight: 600;
    color: var(--st-text-muted);
  }

  .st-record-modal-badge--viewer {
    background: var(--st-warning-light);
    color: var(--st-warning);
  }

  .st-record-modal-desc {
    display: none;
  }

  .st-record-modal-meta {
    display: none;
  }

  .st-record-modal-close {
    display: inline-flex;
    height: 32px;
    width: 32px;
    align-items: center;
    justify-content: center;
    border: 1px solid var(--st-border-light);
    border-radius: var(--st-radius-md);
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
    transition:
      background var(--st-transition),
      color var(--st-transition),
      border-color var(--st-transition);
  }

  .st-record-modal-close svg {
    width: 14px;
    height: 14px;
  }

  .st-record-modal-close:hover {
    background: var(--st-bg-hover);
    border-color: var(--st-border);
    color: var(--st-text-primary);
  }

  .st-record-modal-body {
    flex: 1;
    overflow-y: auto;
    padding: var(--st-space-4);
    overscroll-behavior: contain;
  }

  .st-record-field-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--st-space-3);
    min-width: 0;
  }

  .st-record-field-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: var(--st-space-1);
    border: none;
    border-radius: 0;
    background: transparent;
    padding: 0;
  }

  .st-record-field-card--wide {
    grid-column: 1 / -1;
  }

  .st-record-field-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--st-space-2);
  }

  .st-record-field-label {
    font-size: 12px;
    font-weight: 500;
    color: var(--st-text-secondary);
  }

  .st-record-field-type {
    display: none;
  }

  .st-record-input {
    width: 100%;
    min-height: 32px;
    border: 1px solid var(--st-border);
    border-radius: var(--st-radius-sm);
    background: var(--st-bg-surface);
    padding: var(--st-space-1) var(--st-space-2);
    font-size: 13px;
    color: var(--st-text-primary);
    outline: none;
    transition:
      border-color var(--st-transition),
      box-shadow var(--st-transition);
  }

  .st-record-input--textarea {
    min-height: 80px;
    resize: vertical;
  }

  .st-record-input:focus {
    border-color: var(--st-border-focus);
    box-shadow: 0 0 0 2px rgba(20, 86, 240, 0.12);
    background: var(--st-bg-surface);
  }

  .st-record-checkbox {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-2);
    min-height: 32px;
    border: 1px solid var(--st-border);
    border-radius: var(--st-radius-sm);
    padding: 0 var(--st-space-2);
    font-size: 13px;
    color: var(--st-text-secondary);
  }

  .st-record-chip-wrap {
    display: flex;
    flex-wrap: wrap;
    gap: var(--st-space-2);
  }

  .st-record-chip {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-2);
    border: 1px solid var(--st-border);
    border-radius: 999px;
    background: var(--st-bg-surface);
    padding: var(--st-space-1) var(--st-space-3);
    font-size: 13px;
    color: var(--chip-color);
    transition: all var(--st-transition-fast);
  }

  .st-record-chip--active {
    border-color: color-mix(in srgb, var(--chip-color) 55%, transparent);
    background: color-mix(in srgb, var(--chip-color) 12%, var(--st-bg-surface));
  }

  .st-record-rating {
    display: flex;
    align-items: center;
    gap: var(--st-space-1);
  }

  .st-record-rating-star {
    font-size: 24px;
    line-height: 1;
    color: var(--st-border-strong);
    transition: color var(--st-transition-fast);
  }

  .st-record-rating-star--active,
  .st-record-rating-star:hover {
    color: var(--st-warning);
  }

  .st-record-progress {
    display: flex;
    align-items: center;
    gap: var(--st-space-3);
  }

  .st-record-progress-range {
    flex: 1;
    height: 6px;
    appearance: none;
    border-radius: 999px;
    background: var(--st-bg-elevated);
    cursor: pointer;
  }

  .st-record-progress-value {
    width: 40px;
    text-align: right;
    font-size: 13px;
    font-weight: 600;
    color: var(--st-text-secondary);
  }

  .st-record-formula {
    display: inline-flex;
    min-height: 40px;
    align-items: center;
    gap: var(--st-space-2);
    border-radius: var(--st-radius-md);
    background: var(--st-bg-sunken);
    padding: 0 var(--st-space-3);
    font-size: 13px;
    color: var(--st-text-secondary);
  }

  .st-record-formula-tag {
    border-radius: var(--st-radius-sm);
    background: var(--st-bg-elevated);
    padding: 2px var(--st-space-2);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    color: var(--st-text-muted);
  }

  .st-record-footer-btn {
    display: inline-flex;
    height: 40px;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-md);
    padding: 0 var(--st-space-4);
    font-size: 14px;
    font-weight: 600;
    transition: all var(--st-transition-fast);
  }

  .st-record-footer-btn--secondary {
    border: 1px solid var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .st-record-footer-btn--secondary:hover {
    background: var(--st-bg-hover);
  }

  .st-record-footer-btn--primary {
    background: var(--st-brand-gradient);
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-brand);
  }

  .st-record-footer-btn--primary:hover {
    opacity: 0.92;
  }

  .st-record-footer-btn--primary:disabled {
    cursor: not-allowed;
    opacity: 0.5;
    box-shadow: none;
  }

  /* 滑入动画 */
  .st-panel-enter-active,
  .st-panel-leave-active {
    transition: transform var(--st-transition-base);
  }

  .st-panel-enter-from,
  .st-panel-leave-to {
    transform: translateX(100%);
  }

  @media (max-width: 768px) {
    .st-record-modal {
      width: 100%;
      border-radius: var(--st-radius-xl) var(--st-radius-xl) 0 0;
      border-left: none;
      border-top: 1px solid var(--st-border);
    }

    .st-record-modal-backdrop {
      align-items: flex-end;
      justify-content: stretch;
    }

    .st-record-field-grid {
      grid-template-columns: 1fr;
    }

    .st-record-modal-footer {
      flex-wrap: wrap;
      gap: var(--st-space-2);
      padding-bottom: calc(var(--st-space-3) + env(safe-area-inset-bottom));
    }

    .st-record-footer-btn {
      flex: 1 1 calc(50% - var(--st-space-1));
    }
  }
</style>
