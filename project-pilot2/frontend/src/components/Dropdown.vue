<template>
  <div ref="dropdownRef" class="relative">
    <!-- Toggle -->
    <div @click="toggle">
      <slot name="toggle"></slot>
    </div>

    <!-- Dropdown Menu -->
    <Transition
      enter-active-class="transition ease-out duration-100"
      enter-from-class="transform opacity-0 scale-95"
      enter-to-class="transform opacity-100 scale-100"
      leave-active-class="transition ease-in duration-75"
      leave-from-class="transform opacity-100 scale-100"
      leave-to-class="transform opacity-0 scale-95"
    >
      <div
        v-if="isOpen"
        class="absolute z-[10001] mt-2 rounded-lg border border-gray-200 bg-white shadow-lg dark:border-gray-800 dark:bg-gray-900"
        :class="[positionClasses, widthClass]"
      >
        <slot name="menu" :close="close">
          <slot></slot>
        </slot>
      </div>
    </Transition>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, onUnmounted } from 'vue'

  const props = defineProps({
    position: {
      type: String,
      default: 'bottom-left',
      validator: value => ['bottom-left', 'bottom-right', 'top-left', 'top-right'].includes(value),
    },
    width: {
      type: String,
      default: 'auto',
    },
  })

  const emit = defineEmits(['open', 'close'])

  const isOpen = ref(false)
  const dropdownRef = ref(null)

  const positionClasses = computed(() => {
    return {
      'bottom-left': 'left-0 top-full',
      'bottom-right': 'right-0 top-full',
      'top-left': 'left-0 bottom-full mb-2',
      'top-right': 'right-0 bottom-full mb-2',
    }[props.position]
  })

  const widthClass = computed(() => {
    if (props.width === 'auto') {
      return 'min-w-[200px]'
    }
    return ''
  })

  function toggle() {
    isOpen.value = !isOpen.value
    if (isOpen.value) {
      emit('open')
    } else {
      emit('close')
    }
  }

  function open() {
    isOpen.value = true
    emit('open')
  }

  function close() {
    isOpen.value = false
    emit('close')
  }

  function handleClickOutside(event) {
    if (dropdownRef.value && !dropdownRef.value.contains(event.target)) {
      close()
    }
  }

  onMounted(() => {
    document.addEventListener('click', handleClickOutside)
  })

  onUnmounted(() => {
    document.removeEventListener('click', handleClickOutside)
  })

  defineExpose({
    open,
    close,
    toggle,
  })
</script>
