import { defineComponent, h } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import List from '../List.vue'
import { batchDeleteUsers } from '@/api/user'

const refresh = vi.fn(() => Promise.resolve())
const clearSelection = vi.fn()

vi.mock('@/api/user', () => ({
  batchDeleteUsers: vi.fn(),
}))

const DataGridStub = defineComponent({
  name: 'DataGrid',
  emits: ['batch-action'],
  setup(_props, { emit, expose }) {
    expose({
      refresh,
      clearSelection,
    })

    return () =>
      h(
        'button',
        {
          'data-testid': 'emit-batch-delete',
          onClick: () => emit('batch-action', { action: 'delete', ids: [1, 2, 3] }),
        },
        'emit'
      )
  },
})

describe('settings users list', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    refresh.mockClear()
    clearSelection.mockClear()
    window.$toast = {
      success: vi.fn(),
      error: vi.fn(),
      warning: vi.fn(),
    }
    window.confirm = vi.fn(() => true)
  })

  it('handles batch delete through user api and refreshes grid', async () => {
    batchDeleteUsers.mockResolvedValue(undefined)

    const wrapper = mount(List, {
      global: {
        stubs: {
          DataGrid: DataGridStub,
          RouterLink: true,
        },
      },
    })

    await wrapper.get('[data-testid="emit-batch-delete"]').trigger('click')

    expect(batchDeleteUsers).toHaveBeenCalledWith([1, 2, 3])
    expect(clearSelection).toHaveBeenCalledTimes(1)
    expect(refresh).toHaveBeenCalledTimes(1)
    expect(window.$toast.success).toHaveBeenCalledWith('成功删除 3 个用户')
  })
})
