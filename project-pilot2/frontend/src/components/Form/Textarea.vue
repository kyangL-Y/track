<template>
  <div class="w-full">
    <textarea
      :id="id"
      :name="name"
      :value="modelValue"
      :placeholder="placeholder"
      :disabled="disabled"
      :readonly="readonly"
      :required="required"
      :rows="rows"
      :aria-invalid="error ? 'true' : 'false'"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/30 disabled:bg-gray-100 disabled:cursor-not-allowed dark:border-gray-700 dark:bg-gray-800 dark:text-white dark:disabled:bg-gray-900"
      :class="[
        error
          ? 'border-red-500 focus:border-red-500 focus-visible:ring-red-200 dark:focus-visible:ring-red-900/60'
          : '',
        textareaClass,
      ]"
      @input="handleInput"
      @blur="handleBlur"
    ></textarea>
    <p v-if="error" class="mt-1 text-sm text-red-500">{{ error }}</p>
    <p v-if="hint && !error" class="mt-1 text-sm text-gray-500">{{ hint }}</p>
  </div>
</template>

<script setup>
  defineProps({
    modelValue: {
      type: String,
      default: '',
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
    readonly: {
      type: Boolean,
      default: false,
    },
    required: {
      type: Boolean,
      default: false,
    },
    rows: {
      type: Number,
      default: 4,
    },
    error: {
      type: String,
      default: '',
    },
    hint: {
      type: String,
      default: '',
    },
    textareaClass: {
      type: String,
      default: '',
    },
  })

  const emit = defineEmits(['update:modelValue', 'blur'])

  function handleInput(event) {
    emit('update:modelValue', event.target.value)
  }

  function handleBlur(event) {
    emit('blur', event.target.value)
  }
</script>
