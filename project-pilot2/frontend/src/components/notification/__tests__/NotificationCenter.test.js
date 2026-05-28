import { mount } from '@vue/test-utils'
import { ref } from 'vue'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import NotificationCenter from '../NotificationCenter.vue'
import { notificationApi } from '@/api'

const routerPush = vi.fn()
const connect = vi.fn()
const subscribe = vi.fn()
const unsubscribe = vi.fn()
const disconnect = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush }),
}))

vi.mock('@/stores/user', () => ({
  useUserStore: () => ({
    token: 'jwt-token',
    userInfo: { userId: 3 },
  }),
}))

vi.mock('@/composables/useWebSocket', () => ({
  useWebSocket: () => ({
    connected: ref(false),
    connect,
    subscribe,
    unsubscribe,
    disconnect,
  }),
}))

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
}

describe('NotificationCenter', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    notificationApi.getNotifications.mockResolvedValue([])
    notificationApi.getPreferences.mockResolvedValue({
      email: false,
      push: true,
      frequency: 'daily',
    })
    notificationApi.updatePreferences.mockResolvedValue({})
  })

  it('closes panel when opening settings and loads preferences', async () => {
    const wrapper = mount(NotificationCenter)
    await flushPromises()

    await wrapper.get('button[aria-label="打开通知中心"]').trigger('click')
    expect(wrapper.text()).toContain('通知')

    await wrapper.get('button[aria-label="打开通知设置"]').trigger('click')
    await flushPromises()

    expect(notificationApi.getPreferences).toHaveBeenCalledWith(3)
    expect(wrapper.text()).toContain('通知设置')
    expect(wrapper.find('button[aria-label="打开通知设置"]').exists()).toBe(false)

    const checkboxes = wrapper.findAll('input[type="checkbox"]')
    expect(checkboxes[1].element.checked).toBe(false)

    await wrapper.get('button[aria-label="关闭通知设置"]').trigger('click')
    expect(wrapper.text()).not.toContain('通知设置')
  })
})
