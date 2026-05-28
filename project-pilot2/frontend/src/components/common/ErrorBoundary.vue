<script setup>
  /**
   * ErrorBoundary.vue
   *
   * Catches render/lifecycle errors in child components and displays
   * a fallback UI instead of crashing the entire application.
   *
   * Usage:
   *   <ErrorBoundary>
   *     <SomeComponent />
   *   </ErrorBoundary>
   */
  import { ref, onErrorCaptured } from 'vue'

  const hasError = ref(false)
  const errorInfo = ref('')

  function handleRetry() {
    hasError.value = false
    errorInfo.value = ''
  }

  onErrorCaptured((err, instance, info) => {
    hasError.value = true
    errorInfo.value = info || ''
    console.error(
      '[ErrorBoundary]',
      err,
      '\nComponent:',
      instance?.$options?.name || 'unknown',
      '\nInfo:',
      info
    )
    return false // prevent propagation
  })
</script>

<template>
  <slot v-if="!hasError" />
  <div v-else class="flex flex-col items-center justify-center p-8 text-center min-h-[200px]">
    <div
      class="w-12 h-12 mb-4 rounded-xl bg-red-50 dark:bg-red-500/10 flex items-center justify-center"
    >
      <svg
        class="w-6 h-6 text-red-500"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="2"
      >
        <circle cx="12" cy="12" r="10" />
        <path d="M12 8v4M12 16h.01" />
      </svg>
    </div>
    <h3 class="text-sm font-semibold text-slate-800 dark:text-slate-200 mb-1">组件渲染出错</h3>
    <p class="text-xs text-slate-500 dark:text-slate-400 mb-4">
      {{ errorInfo || '页面部分内容无法显示' }}
    </p>
    <button
      class="px-4 py-1.5 text-xs font-medium text-white bg-[var(--color-brandColor,#6366f1)] rounded-lg hover:opacity-90 transition-opacity"
      @click="handleRetry"
    >
      重试
    </button>
  </div>
</template>
