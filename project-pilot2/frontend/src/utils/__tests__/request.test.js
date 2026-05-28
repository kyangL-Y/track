import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'

const routerReplace = vi.fn()

vi.mock('@/router', () => ({
  default: {
    currentRoute: { value: { path: '/' } },
    replace: routerReplace,
  },
}))

vi.mock('@/stores/user', () => ({
  useUserStore: () => ({
    logout: () => {
      localStorage.removeItem('token')
    },
  }),
}))

vi.mock('axios', () => {
  const instance = {
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
    get: vi.fn(),
    post: vi.fn(),
  }
  return {
    default: {
      create: vi.fn(() => instance),
      isCancel: vi.fn(() => false),
    },
  }
})

describe('request util', () => {
  let requestInterceptor
  let responseSuccessInterceptor
  let responseErrorInterceptor

  beforeEach(async () => {
    vi.resetModules()
    routerReplace.mockReset()
    localStorage.clear()

    const axiosMod = await import('axios')
    const instance = axiosMod.default.create()

    await import('@/utils/request')

    requestInterceptor = instance.interceptors.request.use.mock.calls[0][0]
    responseSuccessInterceptor = instance.interceptors.response.use.mock.calls[0][0]
    responseErrorInterceptor = instance.interceptors.response.use.mock.calls[0][1]
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('adds Bearer token to request headers', () => {
    localStorage.setItem('token', 'test_jwt')
    const config = { headers: {} }
    const result = requestInterceptor(config)
    expect(result.headers.Authorization).toBe('Bearer test_jwt')
  })

  it('skips auth header when no token', () => {
    const config = { headers: {} }
    const result = requestInterceptor(config)
    expect(result.headers.Authorization).toBeUndefined()
  })

  it('unwraps successful response data', () => {
    const response = {
      config: { method: 'get', url: '/demo' },
      data: { code: 200, data: { id: 1 }, message: 'ok' },
    }
    const result = responseSuccessInterceptor(response)
    expect(result).toEqual({ id: 1 })
  })

  it('rejects non-200 code response', async () => {
    const response = {
      config: { method: 'get', url: '/demo' },
      data: { code: 500, message: '服务器错误' },
    }
    await expect(responseSuccessInterceptor(response)).rejects.toThrow('服务器错误')
  })

  it('handles 401 error by clearing token when request config is missing', async () => {
    localStorage.setItem('token', 'old_token')
    const error = { response: { status: 401, data: {} } }

    await expect(responseErrorInterceptor(error)).rejects.toBe(error)
    expect(localStorage.getItem('token')).toBeNull()
    expect(routerReplace).toHaveBeenCalledWith({ path: '/login' })
  })

  it('handles network error', async () => {
    const error = { message: 'Network Error' }
    await expect(responseErrorInterceptor(error)).rejects.toBe(error)
  })
})
