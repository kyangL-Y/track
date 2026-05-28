import { defineComponent, h, reactive } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import List from '../List.vue'

let routerPush

vi.mock('vue-router', async importOriginal => {
  const actual = await importOriginal()
  return {
    ...actual,
    useRouter: () => ({ push: routerPush }),
  }
})

vi.mock('@/api/person', () => ({
  exportPersons: vi.fn(),
  batchDeletePersons: vi.fn(),
}))

const sampleRecords = [
  {
    id: 101,
    name: '华住集团',
    emails: 'contact@huazhu.com',
    contact_numbers: '13800000000',
    organization: '华住集团',
    health_score: 55,
    actions: [],
  },
]

const DataGridStub = defineComponent({
  name: 'DataGrid',
  setup(_props, { slots, expose }) {
    const available = reactive({
      columns: [
        { index: 'id', label: 'ID', sortable: true },
        { index: 'name', label: '客户名称', sortable: true },
        { index: 'emails', label: '邮箱', sortable: false },
        { index: 'contact_numbers', label: '联系电话', sortable: false },
        { index: 'organization', label: '公司', sortable: false },
        { index: 'health_score', label: '健康分', sortable: true },
      ],
      records: sampleRecords,
    })
    const applied = reactive({
      massActions: {
        meta: { mode: 'none' },
        indices: [],
      },
      sort: {
        column: null,
        order: null,
      },
    })

    expose({
      getAppliedParams: () => ({}),
      refresh: vi.fn(),
    })

    return () =>
      h('div', [
        slots.header?.({
          isLoading: false,
          available,
          applied,
          selectAll: vi.fn(),
          sort: vi.fn(),
        }),
        slots.body?.({
          isLoading: false,
          available,
          applied,
          performAction: vi.fn(),
        }),
      ])
  },
})

const DropdownStub = defineComponent({
  name: 'Dropdown',
  template: '<div><slot name="toggle" /><slot name="menu" /></div>',
})

describe('clients list tracking flow', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerPush = vi.fn()
    window.$toast = {
      success: vi.fn(),
      error: vi.fn(),
      warning: vi.fn(),
      info: vi.fn(),
    }
  })

  it('renders tracking CTA and opens insight/detail routes from client list', async () => {
    const wrapper = mount(List, {
      global: {
        stubs: {
          DataGrid: DataGridStub,
          Dropdown: DropdownStub,
          RouterLink: true,
        },
      },
    })

    expect(wrapper.find('[data-testid="client-list-tracking"]').text()).toContain('优先跟进')
    expect(wrapper.find('[data-testid="client-list-tracking"]').text()).toContain(
      '华住集团 当前健康分偏低'
    )

    const primaryButtons = wrapper.findAll('[data-testid="client-list-track-primary"]')
    const secondaryButtons = wrapper.findAll('[data-testid="client-list-track-secondary"]')

    await primaryButtons[0].trigger('click')
    expect(routerPush).toHaveBeenCalledWith('/clients/101/insights')

    routerPush.mockClear()
    await secondaryButtons[0].trigger('click')
    expect(routerPush).toHaveBeenCalledWith('/clients/101')
  })
})
