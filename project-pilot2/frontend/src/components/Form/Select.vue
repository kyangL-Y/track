<template>
  <div class="w-full">
    <select
      :id="id"
      :name="name"
      :value="modelValue"
      :disabled="disabled"
      :required="required"
      :aria-invalid="error ? 'true' : 'false'"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/30 disabled:bg-gray-100 disabled:cursor-not-allowed dark:border-gray-700 dark:bg-gray-800 dark:text-white dark:disabled:bg-gray-900 custom-select"
      :class="[
        error
          ? 'border-red-500 focus:border-red-500 focus-visible:ring-red-200 dark:focus-visible:ring-red-900/60'
          : '',
        selectClass,
      ]"
      @change="handleChange"
      @blur="handleBlur"
    >
      <option v-if="placeholder" value="" disabled>{{ placeholder }}</option>
      <option v-for="option in options" :key="option.value" :value="option.value">
        {{ option.label }}
      </option>
    </select>
    <p v-if="error" class="mt-1 text-sm text-red-500">{{ error }}</p>
    <p v-if="hint && !error" class="mt-1 text-sm text-gray-500">{{ hint }}</p>
  </div>
</template>

<script setup>
  defineProps({
    modelValue: {
      type: [String, Number],
      default: '',
    },
    options: {
      type: Array,
      default: () => [],
    },
    id: {
      type: String,
      default: '',
    },
    name: {
      type: String,
      default: '',
    },
    placeholder: {
      type: String,
      default: '',
    },
    disabled: {
      type: Boolean,
      default: false,
    },
    required: {
      type: Boolean,
      default: false,
    },
    error: {
      type: String,
      default: '',
    },
    hint: {
      type: String,
      default: '',
    },
    selectClass: {
      type: String,
      default: '',
    },
  })

  const emit = defineEmits(['update:modelValue', 'blur', 'change'])

  function handleChange(event) {
    emit('update:modelValue', event.target.value)
    emit('change', event.target.value)
  }

  function handleBlur(event) {
    emit('blur', event.target.value)
  }
</script>
