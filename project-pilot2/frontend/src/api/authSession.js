import axios from 'axios'

const authSessionRequest = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
  headers: {
    'Cache-Control': 'no-cache',
    Pragma: 'no-cache',
  },
})

/**
 * 刷新 Token
 * 使用独立 authSessionRequest 实例，避免触发 request.js 的拦截器死循环
 */
export function refreshToken() {
  const token = localStorage.getItem('token')
  return authSessionRequest
    .post('/auth/refresh-token', {}, { headers: { Authorization: `Bearer ${token}` } })
    .then(response => {
      const res = response?.data
      if (res?.code !== 200) {
        throw new Error(res?.message || 'Token 刷新失败')
      }
      return res.data
    })
}
