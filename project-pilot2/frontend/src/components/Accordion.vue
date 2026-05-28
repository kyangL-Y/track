<template>
  <div
    class="accordion rounded-2xl border border-gray-100 bg-white p-4 shadow-lg shadow-gray-200/50 dark:border-gray-800 dark:bg-gray-900 dark:shadow-gray-900/30"
  >
    <div
      class="accordion-header flex cursor-pointer items-center justify-between rounded-xl px-2 py-3 transition-colors duration-200 hover:bg-gray-50 dark:hover:bg-gray-800"
      @click="toggle"
    >
      <slot name="header">
        <h4 class="text-base font-semibold text-gray-900 dark:text-white">{{ title }}</h4>
      </slot>
      <span
        class="icon-down-arrow flex h-8 w-8 items-center justify-center rounded-xl text-lg text-gray-400 transition-all duration-200"
        :class="{ 'rotate-180 bg-gray-100 dark:bg-gray-800': isOpen }"
      ></span>
    </div>

    <Transition name="accordion" @enter="onEnter" @after-enter="onAfterEnter" @leave="onLeave">
      <div v-show="isOpen" class="accordion-content overflow-hidden">
        <div class="px-2 pb-2 pt-3">
          <slot name="content">
            <slot></slot>
          </slot>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
  import { ref, watch } from 'vue'

  const props = defineProps({
    title: {
      type: String,
      default: '',
    },
    defaultOpen: {
      type: Boolean,
      default: true,
    },
    isOpen: {
      type: Boolean,
      default: undefined,
    },
  })

  const isOpen = ref(typeof props.isOpen === 'boolean' ? props.isOpen : props.defaultOpen)

  watch(
    () => props.isOpen,
    value => {
      if (typeof value === 'boolean') {
        isOpen.value = value
      }
    }
  )

  function toggle() {
    isOpen.value = !isOpen.value
  }

  // 动画钩子
  function onEnter(el) {
    el.style.height = '0'
    requestAnimationFrame(() => {
      el.style.height = el.scrollHeight + 'px'
    })
  }

  function onAfterEnter(el) {
    el.style.height = 'auto'
  }

  function onLeave(el) {
    el.style.height = el.scrollHeight + 'px'
    // 强制重绘
    el.offsetHeight
    el.style.height = '0'
  }

  defineExpose({
    toggle,
    isOpen,
  })
</script>

<style scoped>
  .accordion-content {
    transition: height 0.3s ease;
  }

  .accordion-enter-active,
  .accordion-leave-active {
    transition: height 0.3s ease;
  }
</style>
