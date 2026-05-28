import { defineComponent, reactive } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import List from '../List.vue'
import { getProjects } from '@/api/project'

let routeMock
let routerPush
let dataGridProps

vi.mock('vue-router', async importOriginal => {
  const actual = await importOriginal()
  return {
    ...actual,
    useRoute: () => routeMock,
    useRouter: () => ({ push: routerPush }),
  }
})

vi.mock('@/api/project', () => ({
  getProjects: vi.fn(),
}))

const DataGridStub = defineComponent({
  name: 'DataGrid',
  props: {
    requestParams: {
      type: Object,
      default: () => ({}),
    },
    recordFilter: {
      type: Function,
      default: null,
    },
    detailRouteBuilder: {
      type: Function,
      default: null,
    },
    editRouteBuilder: {
      type: Function,
      default: null,
    },
  },
  setup(props, { expose }) {
    dataGridProps = props
    expose({
      refresh: vi.fn(),
    })
    return {
      pushDetail: () => routerPush(props.detailRouteBuilder?.(88)),
      pushEdit: () => routerPush(props.editRouteBuilder?.(88)),
    }
  },
  template: `
    <div data-testid="projects-datagrid">
      <button type="button" data-testid="project-grid-view" @click="pushDetail">查看项目</button>
      <button type="button" data-testid="project-grid-edit" @click="pushEdit">编辑项目</button>
    </div>
  `,
})

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
}

describe('projects list closure flow', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerPush = vi.fn()
    dataGridProps = null
    routeMock = reactive({
      path: '/projects',
      params: {},
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })
    window.$toast = {
      success: vi.fn(),
      error: vi.fn(),
      info: vi.fn(),
    }
  })

  it('shows project tracking overview for current client and routes to risk, renewal and return actions', async () => {
    getProjects.mockResolvedValue({
      records: [
        {
          id: 88,
          name: '华住年度合作',
          status: '进行中',
          healthScore: 72,
          riskCount: 2,
          clientId: 7,
          clientName: '华住集团',
        },
        {
          id: 89,
          name: '华住交付项目',
          status: '已完成',
          healthScore: 92,
          riskCount: 0,
          clientId: 7,
          clientName: '华住集团',
        },
        {
          id: 90,
          name: '其他客户项目',
          status: '已完成',
          healthScore: 95,
          riskCount: 0,
          clientId: 9,
          clientName: '其他客户',
        },
      ],
    })

    const wrapper = mount(List, {
      global: {
        stubs: {
          DataGrid: DataGridStub,
        },
      },
    })

    await flushPromises()

    expect(getProjects).toHaveBeenCalledWith({ size: 100, clientId: '7', clientName: '华住集团' })
    expect(dataGridProps.requestParams).toEqual({ clientId: '7', clientName: '华住集团' })
    expect(dataGridProps.recordFilter({ clientId: 7, clientName: '华住集团' })).toBe(true)
    expect(dataGridProps.recordFilter({ clientId: 9, clientName: '其他客户' })).toBe(false)
    expect(wrapper.text()).toContain('项目列表承接')
    expect(wrapper.text()).toContain('客户洞察')
    expect(wrapper.find('[data-testid="project-list-tracking-panel"]').text()).toContain('风险排查')
    expect(wrapper.find('[data-testid="project-list-tracking-panel"]').text()).toContain('风险项目')
    expect(wrapper.text()).not.toContain('其他客户项目')

    const riskButton = wrapper
      .findAll('[data-testid="project-list-action"]')
      .find(button => button.text().includes('查看风险项目'))
    await riskButton.trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toMatchObject({
      path: '/projects/88',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })

    const renewalButton = wrapper
      .findAll('[data-testid="project-list-action"]')
      .find(button => button.text().includes('发起续约任务'))
    await renewalButton.trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toMatchObject({
      path: '/tasks/create',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
        projectId: 89,
        type: 'feature',
        priority: 'P1',
        title: '华住交付项目续约复盘',
      },
    })

    await wrapper.find('[data-testid="project-grid-view"]').trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toEqual({
      path: '/projects/88',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })

    await wrapper.find('[data-testid="project-grid-edit"]').trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toEqual({
      path: '/projects/88/edit',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('返回洞察'))
      .trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toBe('/clients/7/insights')
  })
})
