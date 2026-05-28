import { describe, expect, it, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import SmartTableSidebar from '../components/SmartTableSidebar.vue'

describe('SmartTableSidebar', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('renders upgraded empty-state guidance with memory hint', () => {
    const wrapper = mount(SmartTableSidebar, {
      props: {
        tables: [],
        loading: false,
        currentTableId: null,
      },
      global: {
        stubs: {
          SmartTableSidebarItem: true,
        },
      },
    })

    const text = wrapper.text()
    expect(text).toContain('还没有表格')
    expect(text).toContain('系统会记住你上次打开的表格和视图')
  })

  it('keeps create button as smart-table onboarding anchor', () => {
    const wrapper = mount(SmartTableSidebar, {
      props: {
        tables: [],
        loading: false,
        currentTableId: null,
      },
      global: {
        stubs: {
          SmartTableSidebarItem: true,
        },
      },
    })

    const createButton = wrapper.get('[data-tour="smart-table-create"]')
    expect(createButton.text()).toContain('新建表格')

    createButton.trigger('click')
    expect(wrapper.emitted('create-table')).toHaveLength(1)
  })
})
