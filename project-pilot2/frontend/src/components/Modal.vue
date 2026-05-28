<template>
  <div>
    <!-- Toggle Slot -->
    <div @click="toggle">
      <slot name="toggle"></slot>
    </div>

    <!-- Overlay -->
    <Transition
      name="modal-overlay"
      enter-active-class="duration-300 ease-[cubic-bezier(.4,0,.2,1)]"
      enter-from-class="opacity-0"
      enter-to-class="opacity-100"
      leave-active-class="duration-200 ease-[cubic-bezier(.4,0,.2,1)]"
      leave-from-class="opacity-100"
      leave-to-class="opacity-0"
    >
      <div
        v-show="isOpen"
        class="fixed inset-0 z-[10002] bg-gray-500 bg-opacity-50 transition-opacity"
        @click="close"
      ></div>
    </Transition>

    <!-- Modal Content -->
    <Transition
      name="modal-content"
      enter-active-class="duration-300 ease-[cubic-bezier(.4,0,.2,1)]"
      :enter-from-class="enterFromLeaveToClasses"
      enter-to-class="translate-y-0 opacity-100"
      leave-active-class="duration-300 ease-[cubic-bezier(.4,0,.2,1)]"
      leave-from-class="translate-y-0 opacity-100"
      :leave-to-class="enterFromLeaveToClasses"
    >
      <div v-if="isOpen" class="fixed inset-0 z-[10003] transform overflow-y-auto transition">
        <div class="flex min-h-full items-center justify-center max-md:p-4">
          <div
            class="z-[999] w-full overflow-hidden rounded-3xl bg-white shadow-2xl shadow-gray-300/40 dark:bg-gray-900 dark:shadow-gray-900/50 sm:absolute"
            :class="[finalPositionClass, sizeClass]"
            @click.stop
          >
            <!-- Header -->
            <slot name="header" :toggle="toggle" :is-open="isOpen">
              <div
                class="flex items-center justify-between gap-4 border-b border-gray-100 px-6 py-5 dark:border-gray-800"
              >
                <h3 class="text-xl font-bold text-gray-900 dark:text-white">{{ title }}</h3>
                <button
                  type="button"
                  aria-label="关闭"
                  class="icon-cross-large flex h-10 w-10 cursor-pointer items-center justify-center rounded-2xl text-2xl text-gray-400 transition-colors duration-200 hover:bg-gray-100 hover:text-gray-600 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/50 dark:hover:bg-gray-800 dark:hover:text-gray-300"
                  @click="close"
                ></button>
              </div>
            </slot>

            <!-- Content -->
            <slot name="content">
              <div class="border-b border-gray-100 px-6 py-5 dark:border-gray-800">
                <slot></slot>
              </div>
            </slot>

            <!-- Footer -->
            <slot name="footer">
              <div class="flex justify-end gap-3 px-6 py-5">
                <button
                  class="transparent-button rounded-xl px-5 py-2.5 transition-colors duration-200"
                  @click="close"
                >
                  取消
                </button>
                <button
                  class="primary-button rounded-xl px-5 py-2.5 transition-shadow duration-200 shadow-lg shadow-brandColor/25 hover:shadow-xl hover:shadow-brandColor/30"
                  @click="handleConfirm"
                >
                  确定
                </button>
              </div>
            </slot>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
  import { ref, computed, watch, onMounted, onUnmounted } from 'vue'

  const props = defineProps({
    isActive: {
      type: Boolean,
      default: false,
    },
    position: {
      type: String,
      default: 'center',
      validator: value =>
        [
          'center',
          'top-center',
          'bottom-center',
          'bottom-right',
          'bottom-left',
          'top-right',
          'top-left',
        ].includes(value),
    },
    size: {
      type: String,
      default: 'normal',
      validator: value => ['normal', 'medium', 'large'].includes(value),
    },
    title: {
      type: String,
      default: '',
    },
  })

  const emit = defineEmits(['toggle', 'open', 'close', 'confirm'])

  const isOpen = ref(props.isActive)
  const isMobile = ref(window.innerWidth < 640)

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

  const positionClass = computed(() => {
    return {
      center: 'items-center justify-center',
      'top-center': 'top-4',
      'bottom-center': 'bottom-4',
      'bottom-right': 'bottom-4 right-4',
      'bottom-left': 'bottom-4 left-4',
      'top-right': 'top-4 right-4',
      'top-left': 'top-4 left-4',
    }[props.position]
  })

  const finalPositionClass = computed(() => {
    return isMobile.value ? 'items-center justify-center' : positionClass.value
  })

  const sizeClass = computed(() => {
    return (
      {
        normal: 'max-w-[525px]',
        medium: 'max-w-[768px]',
        large: 'max-w-[950px]',
      }[props.size] || 'max-w-[525px]'
    )
  })

  const enterFromLeaveToClasses = computed(() => {
    const effectivePosition = isMobile.value ? 'center' : props.position

    return {
      center: '-translate-y-4 opacity-0',
      'top-center': '-translate-y-4 opacity-0',
      'bottom-center': 'translate-y-4 opacity-0',
      'bottom-right': 'translate-y-4 opacity-0',
      'bottom-left': 'translate-y-4 opacity-0',
      'top-right': '-translate-y-4 opacity-0',
      'top-left': '-translate-y-4 opacity-0',
    }[effectivePosition]
  })

  function checkScreenSize() {
    isMobile.value = window.innerWidth < 640
  }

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

  function handleConfirm() {
    emit('confirm')
    close()
  }

  onMounted(() => {
    window.addEventListener('resize', checkScreenSize)
  })

  onUnmounted(() => {
    window.removeEventListener('resize', checkScreenSize)
    document.body.style.overflow = 'auto'
  })

  defineExpose({
    open,
    close,
    toggle,
  })
</script>
