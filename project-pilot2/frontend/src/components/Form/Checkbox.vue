<template>
  <div class="flex items-center gap-2">
    <input
      :id="id"
      type="checkbox"
      :checked="modelValue"
      :disabled="disabled"
      :required="required"
      class="peer hidden"
      @change="handleChange"
    />
    <label
      :for="id"
      class="icon-checkbox-outline peer-checked:icon-checkbox-select cursor-pointer rounded-md text-2xl text-gray-600 peer-checked:text-brandColor dark:text-gray-300"
      :class="disabled ? 'cursor-not-allowed opacity-50' : ''"
    ></label>
    <label
      v-if="label"
      :for="id"
      class="cursor-pointer text-sm text-gray-700 dark:text-gray-300"
      :class="disabled ? 'cursor-not-allowed opacity-50' : ''"
    >
      {{ label }}
    </label>
  </div>
</template>

<script setup>
  defineProps({
    modelValue: {
      type: Boolean,
      default: false,
    },
    label: {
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
    id: {
      type: String,
      default: () => `checkbox-${Math.random().toString(36).substring(2, 9)}`,
    },
  })

  const emit = defineEmits(['update:modelValue', 'change'])

  function handleChange(event) {
    emit('update:modelValue', event.target.checked)
    emit('change', event.target.checked)
  }
</script>
