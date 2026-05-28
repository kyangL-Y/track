import { describe, it, expect, vi, beforeEach } from 'vitest'

const authPostMock = vi.fn()
const requestPostMock = vi.fn()

vi.mock('axios', () => ({
  default: {
    create: vi.fn(() => ({
      post: authPostMock,
    })),
  },
}))

vi.mock('@/utils/request', () => ({
  default: {
    post: requestPostMock,
  },
}))

describe('auth api', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('uses isolated axios client for login', async () => {
    authPostMock.mockResolvedValue({
      data: {
        code: 200,
        data: {
          token: 'jwt123',
          username: 'admin',
        },
      },
    })

    const { login } = await import('@/api/auth')
    const result = await login({ username: 'admin', password: 'admin123' })

    expect(authPostMock).toHaveBeenCalledWith('/auth/login', {
      username: 'admin',
      password: 'admin123',
    })
    expect(requestPostMock).not.toHaveBeenCalled()
    expect(result).toEqual({ token: 'jwt123', username: 'admin' })
  })

  it('throws response message when login envelope is non-200', async () => {
    authPostMock.mockResolvedValue({
      data: {
        code: 403,
        message: '无权限访问',
        data: null,
      },
    })

    const { login } = await import('@/api/auth')
    await expect(login({ username: 'admin', password: 'admin123' })).rejects.toThrow('无权限访问')
  })

  it('uses shared request client for register', async () => {
    requestPostMock.mockResolvedValue({ success: true })

    const { register } = await import('@/api/auth')
    const payload = {
      username: 'new_user',
      nickname: '新用户',
      email: 'new_user@example.com',
      password: 'secret123',
    }

    const result = await register(payload)

    expect(requestPostMock).toHaveBeenCalledWith('/auth/register', payload)
    expect(result).toEqual({ success: true })
  })
})
