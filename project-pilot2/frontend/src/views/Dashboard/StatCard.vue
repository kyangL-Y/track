<template>
  <div
    class="group flex flex-col gap-4 rounded-3xl bg-white p-6 shadow-lg shadow-gray-200/50 transition-shadow duration-300 hover:shadow-xl focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 dark:bg-gray-900 dark:shadow-none dark:hover:shadow-gray-950/50"
    role="group"
    tabindex="0"
    :aria-label="`${title}：${value}，较上期${progress >= 0 ? '上升' : '下降'}${Math.abs(progress).toFixed(2)}%`"
  >
    <p class="text-sm font-medium uppercase tracking-wider text-gray-500 dark:text-gray-400">
      {{ title }}
    </p>

    <div class="flex items-end justify-between gap-3">
      <p class="text-3xl font-bold text-gray-900 dark:text-white">
        {{ value }}
      </p>

      <div
        class="flex items-center gap-1 rounded-full px-2.5 py-1"
        :class="progress >= 0 ? 'bg-green-50 dark:bg-green-900/20' : 'bg-red-50 dark:bg-red-900/20'"
      >
        <span
          class="text-sm font-semibold"
          :class="
            progress >= 0
              ? 'icon-stats-up text-green-600 dark:text-green-400'
              : 'icon-stats-down text-red-600 dark:text-red-400'
          "
        ></span>
        <p
          class="text-sm font-semibold"
          :class="
            progress >= 0 ? 'text-green-600 dark:text-green-400' : 'text-red-600 dark:text-red-400'
          "
        >
          {{ Math.abs(progress).toFixed(2) }}%
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
  defineProps({
    title: {
      type: String,
      required: true,
    },
    value: {
      type: [String, Number],
      required: true,
    },
    progress: {
      type: Number,
      default: 0,
    },
  })
</script>
