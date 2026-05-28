import { beforeEach, describe, expect, it, vi } from 'vitest'

async function loadRouter(options = {}) {
  const {
    token = '',
    tokenVerified = true,
    verifyResult = true,
    verifyError = null,
    isAdmin = false,
  } = options

  vi.resetModules()
  localStorage.clear()
  document.title = ''

  if (token) {
    localStorage.setItem('token', token)
  }

  let guard
  const routerMock = {
    currentRoute: { value: { path: '/' } },
    push: vi.fn(),
    replace: vi.fn(),
    go: vi.fn(),
    beforeEach: vi.fn(fn => {
      guard = fn
    }),
    afterEach: vi.fn(),
  }

  const store = {
    tokenVerified,
    verifyToken: vi.fn(),
    logout: vi.fn(),
    isAdmin,
  }

  if (verifyError) {
    store.verifyToken.mockRejectedValue(verifyError)
  } else {
    store.verifyToken.mockResolvedValue(verifyResult)
  }

  vi.doMock('vue-router', () => ({
    createWebHistory: vi.fn(() => ({})),
    createRouter: vi.fn(() => routerMock),
  }))

  vi.doMock('@/stores/user', () => ({
    useUserStore: () => store,
  }))

  await import('../index.js')

  return { guard, store }
}

describe('router guards', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('redirects unauthenticated protected route to login with redirect', async () => {
    const { guard } = await loadRouter()
    const next = vi.fn()

    await guard(
      {
        path: '/projects',
        fullPath: '/projects?tab=active',
        meta: { title: '项目管理' },
        query: { tab: 'active' },
      },
      { path: '/' },
      next
    )

    expect(next).toHaveBeenCalledWith({
      path: '/login',
      query: { redirect: '/projects?tab=active' },
    })
  })

  it('redirects authenticated user away from login page', async () => {
    const { guard } = await loadRouter({ token: 'jwt-token' })
    const next = vi.fn()

    await guard(
      {
        path: '/login',
        fullPath: '/login',
        meta: { title: '登录', layout: 'anonymous' },
        query: {},
      },
      { path: '/' },
      next
    )

    expect(next).toHaveBeenCalledWith('/dashboard')
  })

  it('redirects to login when token verification fails', async () => {
    const { guard, store } = await loadRouter({
      token: 'expired',
      tokenVerified: false,
      verifyResult: false,
    })
    const next = vi.fn()

    await guard(
      { path: '/dashboard', fullPath: '/dashboard', meta: { title: '总览' }, query: {} },
      { path: '/' },
      next
    )

    expect(store.verifyToken).toHaveBeenCalledTimes(1)
    expect(next).toHaveBeenCalledWith({
      path: '/login',
      query: { redirect: '/dashboard' },
    })
  })

  it('logs out and redirects to login when token verification throws', async () => {
    const { guard, store } = await loadRouter({
      token: 'expired',
      tokenVerified: false,
      verifyError: new Error('boom'),
    })
    const next = vi.fn()

    await guard(
      { path: '/dashboard', fullPath: '/dashboard', meta: { title: '总览' }, query: {} },
      { path: '/' },
      next
    )

    expect(store.verifyToken).toHaveBeenCalledTimes(1)
    expect(store.logout).toHaveBeenCalledTimes(1)
    expect(next).toHaveBeenCalledTimes(1)
    expect(next).toHaveBeenCalledWith({
      path: '/login',
      query: { redirect: '/dashboard' },
    })
  })

  it('redirects non-admin users away from admin routes', async () => {
    const { guard } = await loadRouter({ token: 'jwt-token', tokenVerified: true, isAdmin: false })
    const next = vi.fn()

    await guard(
      {
        path: '/admin/system/users/1/edit',
        fullPath: '/admin/system/users/1/edit',
        meta: { title: '编辑用户' },
        query: {},
      },
      { path: '/' },
      next
    )

    expect(next).toHaveBeenCalledWith('/settings/profile')
  })

  it('migrates legacy settings path and preserves query/hash', async () => {
    const { guard } = await loadRouter()
    const next = vi.fn()

    await guard(
      {
        path: '/settings/users/1/edit',
        fullPath: '/settings/users/1/edit?tab=base#info',
        meta: { title: '编辑用户' },
        query: { tab: 'base' },
        hash: '#info',
      },
      { path: '/' },
      next
    )

    expect(next).toHaveBeenCalledWith({
      path: '/admin/system/users/1/edit',
      query: { tab: 'base' },
      hash: '#info',
      replace: true,
    })
  })

  it('migrates role management settings path and preserves query/hash', async () => {
    const { guard } = await loadRouter({ token: 'jwt-token', tokenVerified: true, isAdmin: true })
    const next = vi.fn()

    await guard(
      {
        path: '/settings/roles',
        fullPath: '/settings/roles?tab=members#top',
        meta: { title: '角色管理' },
        query: { tab: 'members' },
        hash: '#top',
      },
      { path: '/' },
      next
    )

    expect(next).toHaveBeenCalledWith({
      path: '/admin/system/roles',
      query: { tab: 'members' },
      hash: '#top',
      replace: true,
    })
  })

  it('does not treat login-prefixed path as anonymous whitelist route', async () => {
    const { guard } = await loadRouter()
    const next = vi.fn()

    await guard(
      { path: '/login-xxx', fullPath: '/login-xxx', meta: { title: '页面不存在' }, query: {} },
      { path: '/' },
      next
    )

    expect(next).toHaveBeenCalledWith({
      path: '/login',
      query: { redirect: '/login-xxx' },
    })
  })

  it('keeps public form token route accessible anonymously', async () => {
    const { guard } = await loadRouter()
    const next = vi.fn()

    await guard(
      {
        path: '/public/form/test-token',
        fullPath: '/public/form/test-token',
        meta: { title: '表单' },
        query: {},
      },
      { path: '/' },
      next
    )

    expect(next).toHaveBeenCalledWith()
  })
})
