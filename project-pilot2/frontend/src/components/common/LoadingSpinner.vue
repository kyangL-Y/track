<template>
  <div class="flex justify-center py-12">
    <div
      class="animate-spin rounded-full border-4 border-gray-200 border-t-brandColor"
      :class="sizeClass"
    ></div>
  </div>
</template>

<script setup>
  const props = defineProps({
    size: { type: String, default: 'md' },
  })

  const sizeClass = props.size === 'sm' ? 'h-5 w-5' : props.size === 'lg' ? 'h-12 w-12' : 'h-8 w-8'
</script>
