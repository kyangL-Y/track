import axios from 'axios'
import { useUserStore } from '@/stores/user'
import router from '@/router'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
})

const AUTH_WHITELIST = ['/auth/login', '/auth/refresh-token', '/auth/register']
let isRefreshing = false
let requestsQueue = []

function onTokenRefreshed(newToken) {
  requestsQueue.forEach(({ resolve }) => resolve(newToken))
  requestsQueue = []
}

function onTokenRefreshFailed(err) {
  requestsQueue.forEach(({ reject }) => reject(err))
  requestsQueue = []
}

const pendingGetRequests = new Map()

function getDedupeKey(config) {
  if (!config || config.method !== 'get') return null
  const params = config.params ? JSON.stringify(config.params) : ''
  return `${config.url || ''}?${params}`
}

function isCancelledRequest(error) {
  if (typeof axios.isCancel === 'function') {
    return axios.isCancel(error)
  }
  return error?.code === 'ERR_CANCELED' || error?.name === 'CanceledError'
}

function forceLogout() {
  const userStore = useUserStore()
  userStore.logout()
  if (router.currentRoute.value.path !== '/login') {
    router.replace({ path: '/login' })
  }
}

request.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

request.interceptors.response.use(
  response => {
    const key = getDedupeKey(response?.config)
    if (key) pendingGetRequests.delete(key)

    const responseType = response?.config?.responseType
    if (responseType === 'blob' || responseType === 'arraybuffer') {
      return response.data
    }

    const res = response.data
    const isEnvelope =
      res !== null && typeof res === 'object' && Object.prototype.hasOwnProperty.call(res, 'code')

    if (!isEnvelope) {
      return res
    }

    if (res.code !== 200) {
      const msg = res.message || '请求失败'
      if (window.$toast) window.$toast.error(msg)
      return Promise.reject(new Error(msg))
    }
    return res.data
  },
  error => {
    if (error.config) {
      const key = getDedupeKey(error.config)
      if (key) pendingGetRequests.delete(key)
    }

    if (isCancelledRequest(error)) {
      return Promise.reject(error)
    }

    if (error.response) {
      const { status, data, config } = error.response
      const originalConfig = error.config || config

      if (status === 401) {
        const requestUrl = originalConfig?.url || ''
        if (!originalConfig || AUTH_WHITELIST.some(path => requestUrl.includes(path))) {
          forceLogout()
          return Promise.reject(error)
        }

        if (!isRefreshing) {
          isRefreshing = true

          import('@/api/authSession')
            .then(({ refreshToken }) => refreshToken())
            .then(tokenData => {
              const newToken = tokenData?.token || tokenData
              localStorage.setItem('token', newToken)
              onTokenRefreshed(newToken)
            })
            .catch(err => {
              onTokenRefreshFailed(err)
              forceLogout()
            })
            .finally(() => {
              isRefreshing = false
            })
        }

        return new Promise((resolve, reject) => {
          requestsQueue.push({
            resolve: newToken => {
              const replayConfig = {
                ...originalConfig,
                headers: {
                  ...(originalConfig?.headers || {}),
                  Authorization: `Bearer ${newToken}`,
                },
              }
              resolve(request(replayConfig))
            },
            reject: err => reject(err),
          })
        })
      }

      const msg = data?.message || '请求失败'
      if (window.$toast) window.$toast.error(msg)
    } else if (window.$toast) {
      window.$toast.error('网络错误，请检查网络连接')
    }
    return Promise.reject(error)
  }
)

request.dedupeGet = function (url, config) {
  const mergedConfig = { ...config, method: 'get', url }
  const key = getDedupeKey(mergedConfig)
  if (key && pendingGetRequests.has(key)) {
    return pendingGetRequests.get(key)
  }
  const promise = request.get(url, config).finally(() => {
    if (key) pendingGetRequests.delete(key)
  })
  if (key) pendingGetRequests.set(key, promise)
  return promise
}

request.cancellable = function (method, url, dataOrConfig, config) {
  const controller = new AbortController()
  const mergedConfig = {
    ...(config || (method === 'get' ? dataOrConfig : {})),
    signal: controller.signal,
  }
  let promise
  if (method === 'get' || method === 'delete') {
    promise = request[method](url, mergedConfig)
  } else {
    promise = request[method](url, dataOrConfig, mergedConfig)
  }
  return { request: promise, cancel: () => controller.abort() }
}

export default request
