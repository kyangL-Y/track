<template>
  <Teleport to="body">
    <div class="fixed top-4 right-4 z-[10004] flex flex-col gap-2">
      <TransitionGroup
        enter-active-class="transition ease-out duration-300"
        enter-from-class="transform translate-x-full opacity-0"
        enter-to-class="transform translate-x-0 opacity-100"
        leave-active-class="transition ease-in duration-200"
        leave-from-class="transform translate-x-0 opacity-100"
        leave-to-class="transform translate-x-full opacity-0"
      >
        <div
          v-for="toast in toasts"
          :key="toast.id"
          class="flex items-center gap-3 rounded-lg border px-4 py-3 shadow-lg"
          :class="toastClasses(toast.type)"
        >
          <span class="text-2xl" :class="toastIcon(toast.type)"></span>
          <div class="flex-1">
            <p class="font-semibold">{{ toast.title }}</p>
            <p v-if="toast.message" class="text-sm">{{ toast.message }}</p>
          </div>
          <span
            class="icon-cross-large cursor-pointer text-xl hover:opacity-70"
            @click="removeToast(toast.id)"
          ></span>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<script setup>
  import { ref } from 'vue'

  const toasts = ref([])
  let toastId = 0

  function toastClasses(type) {
    return (
      {
        success:
          'bg-emerald-50 border-emerald-200 text-emerald-900 dark:bg-emerald-900 dark:border-emerald-700 dark:text-emerald-100',
        error:
          'bg-red-50 border-red-200 text-red-900 dark:bg-red-900 dark:border-red-700 dark:text-red-100',
        warning:
          'bg-yellow-50 border-yellow-200 text-yellow-900 dark:bg-yellow-900 dark:border-yellow-700 dark:text-yellow-100',
        info: 'bg-blue-50 border-blue-200 text-blue-900 dark:bg-blue-900 dark:border-blue-700 dark:text-blue-100',
      }[type] ||
      'bg-gray-50 border-gray-200 text-gray-900 dark:bg-gray-800 dark:border-gray-700 dark:text-gray-100'
    )
  }

  function toastIcon(type) {
    return (
      {
        success: 'icon-success text-emerald-600',
        error: 'icon-error text-red-600',
        warning: 'icon-warning text-yellow-600',
        info: 'icon-info text-blue-600',
      }[type] || 'icon-info text-gray-600'
    )
  }

  function addToast({ type = 'info', title, message, duration = 3000 }) {
    const id = toastId++
    toasts.value.push({ id, type, title, message })

    if (duration > 0) {
      setTimeout(() => {
        removeToast(id)
      }, duration)
    }

    return id
  }

  function removeToast(id) {
    const index = toasts.value.findIndex(t => t.id === id)
    if (index > -1) {
      toasts.value.splice(index, 1)
    }
  }

  function success(titleOrMessage, message, duration) {
    // 支持单参数调用：success('消息') 或双参数调用：success('标题', '消息')
    if (message === undefined) {
      return addToast({ type: 'success', title: '成功', message: titleOrMessage, duration })
    }
    return addToast({ type: 'success', title: titleOrMessage, message, duration })
  }

  function error(titleOrMessage, message, duration) {
    if (message === undefined) {
      return addToast({ type: 'error', title: '错误', message: titleOrMessage, duration })
    }
    return addToast({ type: 'error', title: titleOrMessage, message, duration })
  }

  function warning(titleOrMessage, message, duration) {
    if (message === undefined) {
      return addToast({ type: 'warning', title: '警告', message: titleOrMessage, duration })
    }
    return addToast({ type: 'warning', title: titleOrMessage, message, duration })
  }

  function info(titleOrMessage, message, duration) {
    if (message === undefined) {
      return addToast({ type: 'info', title: '提示', message: titleOrMessage, duration })
    }
    return addToast({ type: 'info', title: titleOrMessage, message, duration })
  }

  defineExpose({
    addToast,
    removeToast,
    success,
    error,
    warning,
    info,
  })
</script>
