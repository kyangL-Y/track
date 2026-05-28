import { createApp, h } from 'vue'
import Toast from '@/components/Toast.vue'

let toastInstance = null

export default {
  install(app) {
    // 创建 Toast 实例
    if (!toastInstance) {
      const toastContainer = document.createElement('div')
      document.body.appendChild(toastContainer)

      const toastApp = createApp({
        render() {
          return h(Toast, { ref: 'toast' })
        },
      })

      const instance = toastApp.mount(toastContainer)
      toastInstance = instance.$refs.toast
    }

    // 添加全局方法
    const toast = {
      success: (title, message, duration) => toastInstance.success(title, message, duration),
      error: (title, message, duration) => toastInstance.error(title, message, duration),
      warning: (title, message, duration) => toastInstance.warning(title, message, duration),
      info: (title, message, duration) => toastInstance.info(title, message, duration),
    }

    app.config.globalProperties.$toast = toast
    window.$toast = toast
  },
}
