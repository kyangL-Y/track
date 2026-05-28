import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import '@fortawesome/fontawesome-free/css/all.min.css'
import '@fortawesome/fontawesome-free/css/v4-shims.min.css'
import 'driver.js/dist/driver.css'

// 引入现代化主题系统
import './assets/theme.css'
import './assets/smart-table-theme.css'
import './assets/css/app.css'
import './assets/css/onboarding.css'

// 引入所有 ProjectPilot 插件
import Admin from './plugins/admin'
import Axios from './plugins/axios'
import Emitter from './plugins/emitter'
import CreateElement from './plugins/createElement'
import Toast from './plugins/toast'

// 引入所有 ProjectPilot 指令
import Debounce from './directives/debounce'
import DOMPurify from './directives/dompurify'
import ToolTip from './directives/tooltip'

const app = createApp(App)

// 全局错误处理 — 防止未捕获的渲染错误导致白屏
app.config.errorHandler = (err, instance, info) => {
  console.error('[GlobalError]', err, '\nComponent:', instance?.$options?.name || 'unknown', '\nInfo:', info)
  window.$toast?.error?.('页面发生异常，请刷新重试')
}

// 注册插件
app.use(createPinia())
app.use(router)
app.use(Admin)
app.use(Axios)
app.use(Emitter)
app.use(CreateElement)
app.use(Toast)

// 注册指令
app.directive('debounce', Debounce)
app.directive('safe-html', DOMPurify)
app.directive('tooltip', ToolTip)

app.mount('#app')
