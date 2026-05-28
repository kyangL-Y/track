<template>
  <div class="help-tip-wrapper" @mouseenter="show = true" @mouseleave="show = false">
    <span class="help-tip-icon">
      <svg
        xmlns="http://www.w3.org/2000/svg"
        viewBox="0 0 20 20"
        fill="currentColor"
        width="16"
        height="16"
      >
        <path
          fill-rule="evenodd"
          d="M18 10a8 8 0 11-16 0 8 8 0 0116 0zM8.94 6.94a.75.75 0 11-1.061-1.061 3 3 0 112.871 5.026v.345a.75.75 0 01-1.5 0v-.5c0-.72.57-1.172 1.081-1.287A1.5 1.5 0 108.94 6.94zM10 15a1 1 0 100-2 1 1 0 000 2z"
          clip-rule="evenodd"
        />
      </svg>
    </span>
    <Transition name="fade">
      <div v-if="show" class="help-tip-tooltip">
        {{ text }}
        <div class="help-tip-arrow"></div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
  import { ref } from 'vue'

  defineProps({
    text: { type: String, required: true },
  })

  const show = ref(false)
</script>

<style scoped>
  .help-tip-wrapper {
    display: inline-flex;
    align-items: center;
    position: relative;
    margin-left: 6px;
    cursor: help;
  }

  .help-tip-icon {
    color: #9ca3af;
    transition: color 0.2s;
    display: inline-flex;
    align-items: center;
  }

  .help-tip-wrapper:hover .help-tip-icon {
    color: #6b7280;
  }

  :root.dark .help-tip-icon {
    color: #6b7280;
  }

  :root.dark .help-tip-wrapper:hover .help-tip-icon {
    color: #9ca3af;
  }

  .help-tip-tooltip {
    position: absolute;
    bottom: calc(100% + 8px);
    left: 50%;
    transform: translateX(-50%);
    background: #1f2937;
    color: #f9fafb;
    font-size: 13px;
    font-weight: 400;
    line-height: 1.5;
    padding: 8px 12px;
    border-radius: 6px;
    white-space: nowrap;
    max-width: 320px;
    white-space: normal;
    z-index: 50;
    box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
    pointer-events: none;
  }

  .help-tip-arrow {
    position: absolute;
    top: 100%;
    left: 50%;
    transform: translateX(-50%);
    border: 5px solid transparent;
    border-top-color: #1f2937;
  }

  .fade-enter-active,
  .fade-leave-active {
    transition: opacity 0.15s ease;
  }

  .fade-enter-from,
  .fade-leave-to {
    opacity: 0;
  }
</style>
