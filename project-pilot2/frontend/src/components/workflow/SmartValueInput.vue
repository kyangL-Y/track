<template>
  <div class="w-full">
    <!-- user_picker -->
    <UserPicker
      v-if="fieldType === 'user_picker'"
      :model-value="modelValue"
      :error="error"
      @update:model-value="val => emit('update:modelValue', val)"
    />
    <!-- select with predefined options -->
    <select
      v-else-if="fieldType === 'select' && fieldOptions.length"
      :value="modelValue"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white custom-select"
      :class="error ? 'border-red-500 focus:border-red-500' : ''"
      @change="e => emit('update:modelValue', e.target.value)"
    >
      <option value="" disabled>请选择</option>
      <option v-for="opt in fieldOptions" :key="opt.value" :value="opt.value">
        {{ opt.label }}
      </option>
    </select>
    <!-- number input -->
    <input
      v-else-if="fieldType === 'number'"
      type="number"
      :value="modelValue"
      placeholder="请输入数值"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
      :class="error ? 'border-red-500 focus:border-red-500' : ''"
      @input="e => emit('update:modelValue', e.target.value)"
    />
    <!-- default: text input -->
    <input
      v-else
      type="text"
      :value="modelValue"
      :placeholder="placeholder || '请输入'"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
      :class="error ? 'border-red-500 focus:border-red-500' : ''"
      @input="e => emit('update:modelValue', e.target.value)"
    />
    <p v-if="error" class="mt-1 text-sm text-red-500">{{ error }}</p>
  </div>
</template>

<script setup>
  import UserPicker from './UserPicker.vue'

  defineProps({
    modelValue: { type: [String, Number], default: '' },
    fieldType: { type: String, default: 'text' },
    fieldOptions: { type: Array, default: () => [] },
    placeholder: { type: String, default: '' },
    error: { type: String, default: '' },
  })

  const emit = defineEmits(['update:modelValue'])
</script>
