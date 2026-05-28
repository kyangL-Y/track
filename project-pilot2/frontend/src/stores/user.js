import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, getCurrentUser } from '@/api/auth'
import { useLeaderHeartbeat } from '@/composables/useLeaderHeartbeat'
import { armOnboardingAutoStart } from '@/composables/onboardingState'

const MAX_LOGIN_RETRIES = 2
const LOGIN_RETRY_DELAY_MS = import.meta.env.MODE === 'test' ? 0 : 300

function wait(ms) {
  if (ms <= 0) return Promise.resolve()
  return new Promise(resolve => setTimeout(resolve, ms))
}

function shouldRetryLogin(error) {
  const status = error?.response?.status
  if (typeof status === 'number') return status >= 500 && status < 600
  return error?.code === 'ERR_NETWORK' || error?.code === 'ECONNABORTED'
}

export const useUserStore = defineStore('user', () => {
  const normalizeUserInfo = (raw = {}) => ({
    userId: raw.userId ?? raw.id ?? '',
    username: raw.username ?? '',
    nickname: raw.nickname ?? raw.name ?? '',
    roleId: raw.roleId ?? raw.role_id ?? '',
    isAdmin: Boolean(
      raw.isAdmin ?? raw.is_admin ?? raw.isSuperAdmin ?? raw.is_super_admin ?? false
    ),
    isSuperAdmin: Boolean(raw.isSuperAdmin ?? raw.is_super_admin ?? false),
  })

  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(normalizeUserInfo(JSON.parse(localStorage.getItem('userInfo') || '{}')))
  const tokenVerified = ref(false)
  let _verifyPromise = null

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => Boolean(userInfo.value?.isAdmin || userInfo.value?.isSuperAdmin))

  // Shared helper: fetch current user and persist info
  function applyUserData(user) {
    if (!user) return
    userInfo.value = normalizeUserInfo({
      userId: user.id || user.userId,
      username: user.username,
      nickname: user.nickname || user.name,
      roleId: user.roleId ?? user.role_id,
      isAdmin: user.isAdmin ?? user.is_admin ?? false,
      isSuperAdmin: user.isSuperAdmin ?? user.is_super_admin ?? false,
    })
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  // --- Leader-elected heartbeat ---
  const heartbeat = useLeaderHeartbeat(token, async () => {
    const user = await getCurrentUser()
    applyUserData(user)
  })

  async function login(username, password, remember = false) {
    heartbeat.stop()
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    token.value = ''
    userInfo.value = normalizeUserInfo({})
    tokenVerified.value = false

    let res = null
    let lastError = null
    for (let attempt = 0; attempt <= MAX_LOGIN_RETRIES; attempt += 1) {
      try {
        res = await loginApi({ username, password, remember })
        break
      } catch (error) {
        lastError = error
        if (attempt < MAX_LOGIN_RETRIES && shouldRetryLogin(error)) {
          await wait(LOGIN_RETRY_DELAY_MS * (attempt + 1))
        } else {
          throw error
        }
      }
    }
    if (lastError && !res) throw lastError

    token.value = res?.token || ''
    userInfo.value = normalizeUserInfo({
      userId: res?.userId ?? '',
      username: res?.username ?? '',
      nickname: res?.nickname ?? '',
      roleId: res?.roleId ?? '',
      isAdmin: res?.isAdmin ?? false,
      isSuperAdmin: res?.isSuperAdmin ?? false,
    })
    localStorage.setItem('token', token.value)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    tokenVerified.value = true
    armOnboardingAutoStart()
    heartbeat.start()
    return res
  }

  function logout() {
    heartbeat.stop()
    token.value = ''
    userInfo.value = normalizeUserInfo({})
    tokenVerified.value = false
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  function setUserInfo(info) {
    userInfo.value = normalizeUserInfo({ ...userInfo.value, ...info })
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  async function verifyToken() {
    if (!token.value) {
      heartbeat.stop()
      return false
    }
    if (tokenVerified.value) {
      heartbeat.start()
      return true
    }
    if (_verifyPromise) return _verifyPromise
    _verifyPromise = _doVerify()
    return _verifyPromise
  }

  async function _doVerify() {
    try {
      const user = await getCurrentUser()
      if (user) {
        applyUserData(user)
        tokenVerified.value = true
        heartbeat.start()
        return true
      }
      return false
    } catch {
      logout()
      return false
    } finally {
      _verifyPromise = null
    }
  }

  // Auto-verify on store creation if token exists
  if (token.value && !tokenVerified.value) {
    verifyToken()
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    isAdmin,
    tokenVerified,
    login,
    logout,
    setUserInfo,
    verifyToken,
    startHeartbeat: () => heartbeat.start(),
    stopHeartbeat: () => heartbeat.stop(),
  }
})
