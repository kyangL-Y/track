import axios from 'axios'
import request from '@/utils/request'

const authRequest = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
})

/**
 * 用户登录
 * @param {Object} data - { username, password }
 */
export function login(data) {
  return authRequest
    .post('/auth/login', {
      username: data.username || data.email,
      password: data.password,
    })
    .then(response => {
      const res = response?.data
      if (res?.code !== 200) {
        const error = new Error(res?.message || '登录失败')
        error.response = response
        throw error
      }
      return res.data
    })
}

/**
 * 用户注册
 * @param {Object} data - { name, email, password, password_confirmation }
 */
export function register(data) {
  return request.post('/auth/register', data)
}

/**
 * 发送密码重置邮件
 * @param {Object} data - { email }
 */
export function forgotPassword(data) {
  return request.post('/auth/forgot-password', data)
}

/**
 * 重置密码
 * @param {Object} data - { token, email, password, password_confirmation }
 */
export function resetPassword(data) {
  return request.post('/auth/reset-password', data)
}

/**
 * 退出登录
 */
export function logout() {
  return request.post('/auth/logout')
}

/**
 * 刷新 Token
 * 使用独立 authRequest 实例，避免触发 request.js 的拦截器死循环
 */
export function refreshToken() {
  const token = localStorage.getItem('token')
  return authRequest
    .post('/auth/refresh-token', {}, { headers: { Authorization: `Bearer ${token}` } })
    .then(response => {
      const res = response?.data
      if (res?.code !== 200) {
        throw new Error(res?.message || 'Token 刷新失败')
      }
      return res.data
    })
}

/**
 * 获取当前用户信息
 */
export function getCurrentUser() {
  return request.dedupeGet('/auth/me')
}
