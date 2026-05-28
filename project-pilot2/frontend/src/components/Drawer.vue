<template>
  <div>
    <!-- Toggle Slot -->
    <div @click="open">
      <slot name="toggle"></slot>
    </div>

    <!-- Overlay -->
    <Transition
      name="drawer-overlay"
      enter-active-class="ease-out duration-300"
      enter-from-class="opacity-0"
      enter-to-class="opacity-100"
      leave-active-class="ease-in duration-200"
      leave-from-class="opacity-100"
      leave-to-class="opacity-0"
    >
      <div
        v-show="isOpen"
        class="fixed inset-0 z-[10002] bg-gray-500 bg-opacity-50 transition-opacity"
        @click="close"
      ></div>
    </Transition>

    <!-- Drawer Content -->
    <Transition
      name="drawer"
      :enter-from-class="enterFromLeaveToClasses"
      enter-active-class="transform transition duration-200 ease-in-out"
      enter-to-class="translate-x-0"
      leave-from-class="translate-x-0"
      leave-active-class="transform transition duration-200 ease-in-out"
      :leave-to-class="enterFromLeaveToClasses"
    >
      <div
        v-if="isOpen"
        class="fixed z-[10003] m-4 rounded-3xl bg-white shadow-2xl shadow-gray-300/50 dark:bg-gray-900 dark:shadow-gray-900/50 max-sm:!w-[calc(100%-32px)]"
        :class="positionClasses"
        :style="{ width: width }"
      >
        <div
          class="pointer-events-auto h-full w-full overflow-auto rounded-3xl bg-white dark:bg-gray-900"
        >
          <div class="flex h-full w-full flex-col">
            <div class="min-h-0 min-w-0 flex-1 overflow-auto">
              <div class="flex h-full flex-col">
                <!-- Header -->
                <slot name="header" :close="close">
                  <div
                    class="flex justify-between items-center gap-4 border-b border-gray-100 p-6 dark:border-gray-800 max-sm:px-5"
                  >
                    <h3 class="text-xl font-bold text-gray-900 dark:text-white">{{ title }}</h3>
                    <div class="flex-shrink-0">
                      <button
                        type="button"
                        aria-label="关闭"
                        class="icon-cross-large flex h-10 w-10 cursor-pointer items-center justify-center rounded-2xl text-2xl text-gray-400 transition-colors duration-200 hover:bg-gray-100 hover:text-gray-600 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/50 dark:hover:bg-gray-800 dark:hover:text-gray-300"
                        @click="close"
                      ></button>
                    </div>
                  </div>
                </slot>

                <!-- Content -->
                <slot name="content">
                  <div class="flex-1 overflow-auto p-6 max-sm:px-5">
                    <slot></slot>
                  </div>
                </slot>

                <!-- Footer -->
                <slot name="footer"></slot>
              </div>
            </div>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
  import { ref, computed, watch, onUnmounted } from 'vue'

  const props = defineProps({
    isActive: {
      type: Boolean,
      default: false,
    },
    position: {
      type: String,
      default: 'right',
      validator: value => ['top', 'bottom', 'left', 'right'].includes(value),
    },
    width: {
      type: String,
      default: '520px',
    },
    title: {
      type: String,
      default: '',
    },
  })

  const emit = defineEmits(['toggle', 'open', 'close'])

  const isOpen = ref(props.isActive)

  watch(
    () => props.isActive,
    newVal => {
      isOpen.value = newVal
      if (newVal) {
        document.body.style.overflow = 'hidden'
      } else {
        document.body.style.overflow = 'auto'
      }
    }
  )

  const positionClasses = computed(() => {
    return {
      top: 'inset-x-0 top-0',
      bottom: 'inset-x-0 bottom-0',
      right: 'inset-y-0 ltr:right-0 rtl:left-0',
      left: 'inset-y-0 ltr:left-0 rtl:right-0',
    }[props.position]
  })

  const enterFromLeaveToClasses = computed(() => {
    if (props.position === 'top') {
      return '-translate-y-full'
    } else if (props.position === 'bottom') {
      return 'translate-y-full'
    } else if (props.position === 'left') {
      return 'ltr:-translate-x-full rtl:translate-x-full'
    } else if (props.position === 'right') {
      return 'ltr:translate-x-full rtl:-translate-x-full'
    }

    return ''
  })

  function toggle() {
    isOpen.value = !isOpen.value

    if (isOpen.value) {
      document.body.style.overflow = 'hidden'
    } else {
      document.body.style.overflow = 'auto'
    }

    emit('toggle', { isActive: isOpen.value })
  }

  function open() {
    isOpen.value = true
    document.body.style.overflow = 'hidden'
    emit('open', { isActive: isOpen.value })
  }

  function close() {
    isOpen.value = false
    document.body.style.overflow = 'auto'
    emit('close', { isActive: isOpen.value })
  }

  onUnmounted(() => {
    document.body.style.overflow = 'auto'
  })

  defineExpose({
    open,
    close,
    toggle,
  })
</script>
