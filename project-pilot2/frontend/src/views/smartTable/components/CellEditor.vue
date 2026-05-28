<template>
  <div class="st-editor" @click.stop @keydown.stop>
    <input
      v-if="isTextLike"
      ref="inputRef"
      :type="inputType"
      :value="localValue"
      class="st-editor-input"
      @input="updateValue($event.target.value)"
      @blur="emitSave()"
      @keyup.enter="emitSave()"
      @keyup.escape="emit('cancel')"
    />

    <textarea
      v-else-if="field.fieldType === 'textarea'"
      ref="inputRef"
      :value="localValue"
      rows="3"
      class="st-editor-input st-editor-input--textarea"
      @input="updateValue($event.target.value)"
      @blur="emitSave()"
      @keyup.escape="emit('cancel')"
    ></textarea>

    <input
      v-else-if="isNumericLike"
      ref="inputRef"
      type="number"
      :value="localValue"
      class="st-editor-input st-editor-input--numeric"
      :step="field.fieldType === 'percent' || field.fieldType === 'progress' ? 1 : 'any'"
      @input="updateValue(normalizeNumber($event.target.value))"
      @blur="emitSave()"
      @keyup.enter="emitSave()"
      @keyup.escape="emit('cancel')"
    />

    <select
      v-else-if="field.fieldType === 'select'"
      ref="inputRef"
      :value="localValue"
      class="st-editor-input st-editor-input--select"
      @change="handleSelectChange($event)"
      @keyup.escape="emit('cancel')"
    >
      <option value="">未选择</option>
      <option v-for="option in field.options?.options || []" :key="option.id" :value="option.id">
        {{ option.name }}
      </option>
    </select>

    <div v-else-if="field.fieldType === 'multi_select'" class="st-editor-tag-picker">
      <button
        v-for="option in field.options?.options || []"
        :key="option.id"
        type="button"
        class="st-editor-tag"
        :class="{ 'st-editor-tag--active': isMultiSelected(option.id) }"
        :style="buildTagStyle(option)"
        @click="toggleMultiSelect(option.id)"
      >
        {{ option.name }}
      </button>
    </div>

    <button
      v-else-if="field.fieldType === 'checkbox'"
      type="button"
      class="st-editor-toggle"
      :class="{ 'st-editor-toggle--active': Boolean(localValue) }"
      @click="toggleCheckbox()"
    >
      {{ localValue ? '已勾选' : '未勾选' }}
    </button>

    <input
      v-else-if="field.fieldType === 'date'"
      ref="inputRef"
      type="date"
      :value="localValue"
      class="st-editor-input"
      @change="handleDateChange($event)"
      @keyup.escape="emit('cancel')"
    />

    <input
      v-else-if="field.fieldType === 'datetime'"
      ref="inputRef"
      type="datetime-local"
      :value="localValue"
      class="st-editor-input"
      @change="handleDateChange($event)"
      @keyup.escape="emit('cancel')"
    />

    <div v-else-if="field.fieldType === 'rating'" class="st-editor-rating">
      <button
        v-for="index in 5"
        :key="index"
        type="button"
        class="st-editor-rating-star"
        :class="{ 'st-editor-rating-star--active': index <= (Number(localValue) || 0) }"
        @click="setRating(index)"
      >
        ★
      </button>
    </div>

    <div v-else-if="field.fieldType === 'progress'" class="st-editor-progress">
      <input
        type="range"
        :value="localValue || 0"
        min="0"
        max="100"
        class="st-editor-range"
        @input="updateValue(Number($event.target.value))"
        @change="emitSave()"
      />
      <span class="st-editor-progress-value">{{ localValue || 0 }}%</span>
    </div>

    <input
      v-else-if="field.fieldType === 'person'"
      ref="inputRef"
      type="text"
      :value="localValue"
      class="st-editor-input"
      placeholder="输入成员名称"
      @input="updateValue($event.target.value)"
      @blur="emitSave()"
      @keyup.enter="emitSave()"
      @keyup.escape="emit('cancel')"
    />

    <div v-else-if="field.fieldType === 'formula'" class="st-editor-readonly">
      <span class="st-editor-readonly-badge">fx</span>
      <span class="st-editor-readonly-text">公式字段自动计算</span>
    </div>

    <input
      v-else
      ref="inputRef"
      type="text"
      :value="localValue"
      class="st-editor-input"
      @input="updateValue($event.target.value)"
      @blur="emitSave()"
      @keyup.enter="emitSave()"
      @keyup.escape="emit('cancel')"
    />
  </div>
</template>

<script setup>
  import { computed, nextTick, onMounted, ref, watch } from 'vue'

  const props = defineProps({
    field: { type: Object, required: true },
    value: { type: [String, Number, Boolean, Object, Array], default: null },
  })

  const emit = defineEmits(['save', 'cancel'])

  const inputRef = ref(null)
  const localValue = ref(props.value)

  const isTextLike = computed(() =>
    ['text', 'url', 'email', 'phone'].includes(props.field.fieldType)
  )
  const isNumericLike = computed(() =>
    ['number', 'currency', 'percent'].includes(props.field.fieldType)
  )
  const inputType = computed(() => {
    const typeMap = {
      url: 'url',
      email: 'email',
      phone: 'tel',
    }
    return typeMap[props.field.fieldType] || 'text'
  })

  watch(
    () => props.value,
    value => {
      localValue.value = value
    }
  )

  function updateValue(nextValue) {
    localValue.value = nextValue
  }

  function emitSave() {
    emit('save', localValue.value)
  }

  function normalizeNumber(value) {
    if (value === '') return null
    const num = Number(value)
    return Number.isFinite(num) ? num : value
  }

  function handleSelectChange(event) {
    updateValue(event.target.value)
    emitSave()
  }

  function handleDateChange(event) {
    updateValue(event.target.value)
    emitSave()
  }

  function toggleCheckbox() {
    updateValue(!localValue.value)
    emitSave()
  }

  function setRating(index) {
    updateValue(index === Number(localValue.value) ? 0 : index)
    emitSave()
  }

  function isMultiSelected(optionId) {
    if (!localValue.value) return false
    const ids = Array.isArray(localValue.value)
      ? localValue.value
      : String(localValue.value)
          .split(',')
          .map(item => item.trim())
          .filter(Boolean)

    return ids.includes(optionId)
  }

  function toggleMultiSelect(optionId) {
    const ids = localValue.value
      ? Array.isArray(localValue.value)
        ? [...localValue.value]
        : String(localValue.value)
            .split(',')
            .map(item => item.trim())
            .filter(Boolean)
      : []

    const index = ids.indexOf(optionId)
    if (index >= 0) ids.splice(index, 1)
    else ids.push(optionId)

    updateValue(ids.join(','))
    emitSave()
  }

  function buildTagStyle(option) {
    const color = option.color || '#64748b'
    return {
      color,
      borderColor: `${color}30`,
      backgroundColor: `${color}12`,
    }
  }

  onMounted(() => {
    nextTick(() => {
      if (!inputRef.value) return
      inputRef.value.focus()
      if (typeof inputRef.value.select === 'function') {
        inputRef.value.select()
      }
    })
  })
</script>

<style scoped>
  .st-editor {
    display: flex;
    align-items: center;
    width: 100%;
    min-height: 36px;
  }

  .st-editor-input,
  .st-editor-toggle,
  .st-editor-readonly {
    width: 100%;
    min-height: 34px;
    border: 1px solid rgba(96, 165, 250, 0.34);
    border-radius: 10px;
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.99), rgba(239, 246, 255, 0.94));
    color: var(--st-text-primary);
    font-size: 12.5px;
    outline: none;
    box-shadow:
      0 8px 16px rgba(59, 130, 246, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.76);
  }

  .st-editor-input {
    padding: 0 10px;
  }

  .st-editor-input--textarea {
    padding-top: 8px;
    padding-bottom: 8px;
    resize: vertical;
  }

  .st-editor-input--numeric {
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  .st-editor-input--select {
    appearance: none;
  }

  .st-editor-tag-picker {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    width: 100%;
  }

  .st-editor-tag {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 10px;
    border: 1px solid rgba(203, 213, 225, 0.82);
    border-radius: 999px;
    font-size: 11px;
    font-weight: 600;
    transition:
      transform 0.12s ease,
      box-shadow 0.12s ease,
      opacity 0.12s ease;
    opacity: 0.56;
  }

  .st-editor-tag--active {
    opacity: 1;
    transform: translateY(-1px);
    box-shadow: 0 8px 16px rgba(15, 23, 42, 0.06);
  }

  .st-editor-toggle {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-weight: 700;
  }

  .st-editor-toggle--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-editor-rating {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    width: 100%;
  }

  .st-editor-rating-star {
    color: var(--st-border-strong);
    font-size: 18px;
    line-height: 1;
  }

  .st-editor-rating-star--active {
    color: var(--st-warning);
  }

  .st-editor-progress {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
  }

  .st-editor-range {
    flex: 1;
    accent-color: var(--st-brand);
  }

  .st-editor-progress-value {
    width: 40px;
    text-align: right;
    font-size: 11px;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    color: var(--st-text-muted);
  }

  .st-editor-readonly {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 0 10px;
    color: var(--st-text-secondary);
  }

  .st-editor-readonly-badge {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 18px;
    border-radius: 6px;
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
    font-size: 10px;
    font-weight: 700;
    font-style: italic;
  }

  .st-editor-readonly-text {
    font-size: 12px;
  }
</style>
