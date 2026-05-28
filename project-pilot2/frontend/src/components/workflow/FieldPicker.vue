<template>
  <div class="w-full">
    <select
      :value="modelValue"
      :disabled="disabled || !entityType"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus:outline-none disabled:bg-gray-100 disabled:cursor-not-allowed dark:border-gray-700 dark:bg-gray-800 dark:text-white dark:disabled:bg-gray-900 custom-select"
      :class="error ? 'border-red-500 focus:border-red-500' : ''"
      @change="handleChange"
    >
      <option value="" disabled>{{ !entityType ? '请先选择触发事件' : '请选择字段' }}</option>
      <option v-for="field in fields" :key="field.value" :value="field.value">
        {{ field.label }}
      </option>
    </select>
    <p v-if="error" class="mt-1 text-sm text-red-500">{{ error }}</p>
  </div>
</template>

<script setup>
  import { computed } from 'vue'
  import { getFieldsForEntity } from './fieldMeta'

  const props = defineProps({
    modelValue: { type: String, default: '' },
    entityType: { type: String, default: '' },
    disabled: { type: Boolean, default: false },
    error: { type: String, default: '' },
  })

  const emit = defineEmits(['update:modelValue', 'change'])

  const fields = computed(() => getFieldsForEntity(props.entityType))

  function handleChange(event) {
    emit('update:modelValue', event.target.value)
    emit('change', event.target.value)
  }
</script>
