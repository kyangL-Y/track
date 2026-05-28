<template>
  <div
    v-if="loading"
    class="absolute inset-0 z-50 flex flex-col bg-white/80 dark:bg-gray-900/80 backdrop-blur-sm"
  >
    <!-- skeleton toolbar -->
    <div class="flex items-center gap-3 px-4 py-3 border-b border-gray-100 dark:border-gray-800">
      <div class="st-skel h-4 w-20 rounded"></div>
      <div class="st-skel h-4 w-16 rounded"></div>
      <div class="st-skel h-4 w-16 rounded"></div>
      <div class="flex-1"></div>
      <div class="st-skel h-7 w-48 rounded-lg"></div>
    </div>

    <!-- skeleton rows -->
    <div class="flex-1 px-4 pt-2 space-y-0">
      <div
        v-for="n in rowCount"
        :key="n"
        class="flex items-center gap-4 py-3 border-b border-gray-50 dark:border-gray-800/50"
      >
        <div class="st-skel h-3.5 w-3.5 rounded"></div>
        <div class="st-skel h-3.5 rounded" :style="{ width: 100 + (n % 3) * 40 + 'px' }"></div>
        <div class="st-skel h-3.5 w-24 rounded"></div>
        <div class="st-skel h-3.5 w-16 rounded"></div>
        <div class="st-skel h-5 w-14 rounded-full"></div>
        <div class="flex-1"></div>
        <div class="st-skel h-3.5 w-20 rounded"></div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  interface Props {
    loading?: boolean
    rowCount?: number
  }

  withDefaults(defineProps<Props>(), {
    loading: false,
    rowCount: 8,
  })
</script>

<style scoped>
  .st-skel {
    @apply bg-gradient-to-r from-slate-200 via-slate-100 to-slate-200 dark:from-slate-700 dark:via-slate-600 dark:to-slate-700;
    background-size: 200% 100%;
    animation: skeleton-loading 1.5s ease-in-out infinite;
  }

  @keyframes skeleton-loading {
    0% {
      background-position: 200% 0;
    }
    100% {
      background-position: -200% 0;
    }
  }
</style>
