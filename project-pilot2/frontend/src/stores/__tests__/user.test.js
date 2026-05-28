import { describe, it, expect, vi, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'

// 取消 setup.ts 中的全局 mock
vi.unmock('@/stores/user')

// Mock auth API
const mockLoginApi = vi.fn()
const mockGetCurrentUser = vi.fn()
vi.mock('@/api/auth', () => ({
  login: (...args) => mockLoginApi(...args),
  getCurrentUser: (...args) => mockGetCurrentUser(...args),
}))

import { useUserStore } from '@/stores/user'

describe('useUserStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
  })

  it('initial state - not logged in', () => {
    const store = useUserStore()
    expect(store.isLoggedIn).toBe(false)
    expect(store.token).toBe('')
  })

  it('login sets token and userInfo', async () => {
    localStorage.setItem('token', 'stale_token')
    localStorage.setItem('userInfo', JSON.stringify({ username: 'legacy' }))
    mockLoginApi.mockResolvedValue({
      token: 'jwt123',
      userId: 1,
      username: 'admin',
      nickname: 'Admin',
      roleId: 1,
      isSuperAdmin: true,
    })
    const store = useUserStore()
    await store.login('admin', 'password')

    expect(store.token).toBe('jwt123')
    expect(store.isLoggedIn).toBe(true)
    expect(store.userInfo.username).toBe('admin')
    expect(localStorage.getItem('token')).toBe('jwt123')
  })

  it('login clears stale auth state before requesting', async () => {
    localStorage.setItem('token', 'stale_token')
    localStorage.setItem('userInfo', JSON.stringify({ username: 'legacy' }))
    mockLoginApi.mockResolvedValue({
      token: 'fresh_token',
      userId: 1,
      username: 'admin',
    })

    const store = useUserStore()
    await store.login('admin', 'password')

    expect(localStorage.getItem('token')).toBe('fresh_token')
    expect(JSON.parse(localStorage.getItem('userInfo')).username).toBe('admin')
  })

  it('login handles null response', async () => {
    mockLoginApi.mockResolvedValue(null)
    const store = useUserStore()
    await store.login('user', 'pwd')
    expect(store.token).toBe('')
  })

  it('login retries on network and timeout errors, then succeeds', async () => {
    const networkError = Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' })
    const timeoutError = Object.assign(new Error('Timeout'), { code: 'ECONNABORTED' })
    mockLoginApi
      .mockRejectedValueOnce(networkError)
      .mockRejectedValueOnce(timeoutError)
      .mockResolvedValueOnce({
        token: 'jwt-retried',
        userId: 7,
        username: 'retry-user',
      })

    const store = useUserStore()
    await store.login('retry-user', 'pwd')

    expect(mockLoginApi).toHaveBeenCalledTimes(3)
    expect(store.token).toBe('jwt-retried')
    expect(store.userInfo.username).toBe('retry-user')
  })

  it('login retries on 5xx response and then succeeds', async () => {
    const serverError = Object.assign(new Error('Server Error'), { response: { status: 503 } })
    mockLoginApi.mockRejectedValueOnce(serverError).mockResolvedValueOnce({
      token: 'jwt-5xx',
      userId: 8,
      username: 'server-retry-user',
    })

    const store = useUserStore()
    await store.login('server-retry-user', 'pwd')

    expect(mockLoginApi).toHaveBeenCalledTimes(2)
    expect(store.token).toBe('jwt-5xx')
  })

  it('login does not retry on 429 rate limit', async () => {
    const rateLimitError = Object.assign(new Error('Too Many Requests'), {
      response: { status: 429 },
    })
    mockLoginApi.mockRejectedValue(rateLimitError)
    const store = useUserStore()

    await expect(store.login('user', 'pwd')).rejects.toThrow('Too Many Requests')
    expect(mockLoginApi).toHaveBeenCalledTimes(1)
  })

  it('login does not retry on 4xx auth/business errors', async () => {
    const authError = Object.assign(new Error('Unauthorized'), { response: { status: 401 } })
    mockLoginApi.mockRejectedValue(authError)
    const store = useUserStore()

    await expect(store.login('user', 'bad-pwd')).rejects.toThrow('Unauthorized')
    expect(mockLoginApi).toHaveBeenCalledTimes(1)
  })

  it('login fails after max retries on retryable errors', async () => {
    const networkError = Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' })
    mockLoginApi
      .mockRejectedValueOnce(networkError)
      .mockRejectedValueOnce(networkError)
      .mockRejectedValueOnce(networkError)
    const store = useUserStore()

    await expect(store.login('user', 'pwd')).rejects.toThrow('Network Error')
    expect(mockLoginApi).toHaveBeenCalledTimes(3)
  })

  it('logout clears state', async () => {
    mockLoginApi.mockResolvedValue({ token: 'jwt', userId: 1, username: 'u' })
    const store = useUserStore()
    await store.login('u', 'p')

    store.logout()
    expect(store.token).toBe('')
    expect(store.isLoggedIn).toBe(false)
    expect(localStorage.getItem('token')).toBeNull()
  })

  it('isAdmin true for super admin', async () => {
    mockLoginApi.mockResolvedValue({ token: 't', username: 'u', roleId: 2, isSuperAdmin: true })
    const store = useUserStore()
    await store.login('u', 'p')
    expect(store.isAdmin).toBe(true)
  })

  it('isAdmin true for role-based admin', async () => {
    mockLoginApi.mockResolvedValue({
      token: 't',
      username: 'user',
      roleId: 1,
      isAdmin: true,
      isSuperAdmin: false,
    })
    const store = useUserStore()
    await store.login('user', 'p')
    expect(store.isAdmin).toBe(true)
  })

  it('isAdmin false for normal user', async () => {
    mockLoginApi.mockResolvedValue({ token: 't', username: 'user', roleId: 2, isSuperAdmin: false })
    const store = useUserStore()
    await store.login('user', 'p')
    expect(store.isAdmin).toBe(false)
  })
  it('setUserInfo merges and persists', async () => {
    mockLoginApi.mockResolvedValue({ token: 't', username: 'u', nickname: 'Old' })
    const store = useUserStore()
    await store.login('u', 'p')

    store.setUserInfo({ nickname: 'New' })
    expect(store.userInfo.nickname).toBe('New')
    expect(store.userInfo.username).toBe('u')
    const saved = JSON.parse(localStorage.getItem('userInfo'))
    expect(saved.nickname).toBe('New')
  })

  it('verifyToken returns false when no token', async () => {
    const store = useUserStore()
    const result = await store.verifyToken()
    expect(result).toBe(false)
  })

  it('verifyToken returns true when already verified', async () => {
    mockLoginApi.mockResolvedValue({ token: 'jwt', username: 'u' })
    const store = useUserStore()
    await store.login('u', 'p')
    // tokenVerified is set to true after login
    const result = await store.verifyToken()
    expect(result).toBe(true)
    expect(mockGetCurrentUser).not.toHaveBeenCalled()
  })

  it('verifyToken calls API and updates userInfo', async () => {
    localStorage.setItem('token', 'existing_jwt')
    mockGetCurrentUser.mockResolvedValue({
      id: 5,
      username: 'fetched',
      nickname: 'Fetched',
      isAdmin: true,
      isSuperAdmin: false,
    })

    const store = useUserStore()
    // token is loaded from localStorage but tokenVerified is false
    const result = await store.verifyToken()
    expect(result).toBe(true)
    expect(store.userInfo.username).toBe('fetched')
    expect(store.isAdmin).toBe(true)
  })

  it('verifyToken logs out on API error', async () => {
    localStorage.setItem('token', 'bad_jwt')
    mockGetCurrentUser.mockRejectedValue(new Error('401'))

    const store = useUserStore()
    const result = await store.verifyToken()
    expect(result).toBe(false)
    expect(store.token).toBe('')
  })

  it('startHeartbeat acquires leader lease', async () => {
    vi.useFakeTimers()
    mockGetCurrentUser.mockResolvedValue({ id: 1, username: 'leader' })

    const store = useUserStore()
    store.token = 'jwt'
    localStorage.setItem('token', 'jwt')

    store.startHeartbeat()
    expect(localStorage.getItem('project_pilot_heartbeat_leader')).not.toBeNull()

    store.stopHeartbeat()
    vi.useRealTimers()
  })

  it('steps down when lease belongs to another tab', async () => {
    vi.useFakeTimers()
    mockGetCurrentUser.mockResolvedValue({ id: 1, username: 'leader' })

    const store = useUserStore()
    store.token = 'jwt'
    localStorage.setItem('token', 'jwt')

    store.startHeartbeat()
    localStorage.setItem(
      'project_pilot_heartbeat_leader',
      JSON.stringify({ ownerId: 'other', expiresAt: Date.now() + 30 * 60 * 1000 })
    )

    await vi.advanceTimersByTimeAsync(60 * 1000)
    await vi.advanceTimersByTimeAsync(10 * 60 * 1000)

    expect(mockGetCurrentUser).not.toHaveBeenCalled()
    store.stopHeartbeat()
    vi.useRealTimers()
  })

  it('startHeartbeat triggers periodic verification', async () => {
    vi.useFakeTimers()
    mockGetCurrentUser.mockResolvedValue({ id: 1, username: 'heartbeat' })

    const store = useUserStore()
    store.token = 'jwt'
    localStorage.setItem('token', 'jwt')

    store.startHeartbeat()
    await vi.advanceTimersByTimeAsync(10 * 60 * 1000)

    expect(mockGetCurrentUser).toHaveBeenCalled()
    store.stopHeartbeat()
    vi.useRealTimers()
  })

  it('falls back to storage messaging when BroadcastChannel is unavailable', async () => {
    const originalBroadcastChannel = globalThis.BroadcastChannel
    globalThis.BroadcastChannel = undefined
    mockGetCurrentUser.mockResolvedValue({ id: 1, username: 'leader' })

    const store = useUserStore()
    store.token = 'jwt'
    localStorage.setItem('token', 'jwt')

    store.startHeartbeat()

    expect(localStorage.getItem('project_pilot_heartbeat_message')).not.toBeNull()

    const otherLease = JSON.stringify({
      ownerId: 'other',
      expiresAt: Date.now() + 5 * 60 * 1000,
    })
    localStorage.setItem('project_pilot_heartbeat_leader', otherLease)
    window.dispatchEvent(
      new StorageEvent('storage', {
        key: 'project_pilot_heartbeat_leader',
        newValue: otherLease,
      })
    )

    localStorage.removeItem('project_pilot_heartbeat_leader')
    window.dispatchEvent(
      new StorageEvent('storage', {
        key: 'project_pilot_heartbeat_message',
        newValue: JSON.stringify({
          type: 'leader-release',
          ownerId: 'other',
          ts: Date.now(),
        }),
      })
    )

    const lease = JSON.parse(localStorage.getItem('project_pilot_heartbeat_leader'))
    expect(lease?.ownerId).not.toBe('other')

    store.stopHeartbeat()
    globalThis.BroadcastChannel = originalBroadcastChannel
  })

  it('heartbeat failure toast is throttled', async () => {
    vi.useFakeTimers()
    mockGetCurrentUser.mockRejectedValue(new Error('Network'))

    const store = useUserStore()
    store.token = 'jwt'
    localStorage.setItem('token', 'jwt')

    const originalToast = window.$toast
    const toast = { warning: vi.fn() }
    window.$toast = toast

    store.startHeartbeat()
    await vi.advanceTimersByTimeAsync(10 * 60 * 1000)
    await vi.advanceTimersByTimeAsync(10 * 60 * 1000)

    expect(toast.warning).toHaveBeenCalledTimes(1)
    store.stopHeartbeat()
    window.$toast = originalToast
    vi.useRealTimers()
  })

  it('normalizeUserInfo handles legacy field names via verifyToken', async () => {
    localStorage.setItem('token', 'jwt')
    mockGetCurrentUser.mockResolvedValue({
      id: 99,
      username: 'legacy',
      name: 'Legacy',
      role_id: 3,
      is_super_admin: false,
    })

    const store = useUserStore()
    await store.verifyToken()
    // verifyToken uses id fallback for userId, name fallback for nickname
    expect(store.userInfo.userId).toBe(99)
    expect(store.userInfo.nickname).toBe('Legacy')
  })
})
