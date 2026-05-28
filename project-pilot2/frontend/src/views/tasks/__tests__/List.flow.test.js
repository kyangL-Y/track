import { reactive } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import List from '../List.vue'
import { getProjects } from '@/api/project'
import { getUsers } from '@/api/user'
import { getCurrentUser } from '@/api/auth'
import { getTasks, getTaskKanban, deleteTask, moveTask } from '@/api/task'

let routeMock
let routerPush

vi.mock('vue-router', () => ({
  useRoute: () => routeMock,
  useRouter: () => ({ push: routerPush }),
}))

vi.mock('@tanstack/vue-virtual', () => ({
  useVirtualizer: ({ count }) => ({
    getTotalSize: () => (count?.value || 0) * 48,
    getVirtualItems: () =>
      Array.from({ length: count?.value || 0 }, (_, index) => ({
        index,
        key: index,
        start: index * 48,
      })),
  }),
}))

vi.mock('@/api/project', () => ({
  getProjects: vi.fn(),
}))

vi.mock('@/api/user', () => ({
  getUsers: vi.fn(),
}))

vi.mock('@/api/auth', () => ({
  getCurrentUser: vi.fn(),
}))

vi.mock('@/api/task', () => ({
  getTasks: vi.fn(),
  getTaskKanban: vi.fn(),
  deleteTask: vi.fn(),
  moveTask: vi.fn(),
}))

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
}

describe('tasks list closure flow', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerPush = vi.fn()
    routeMock = reactive({
      path: '/tasks',
      params: {},
      query: {
        projectId: '21',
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
    getProjects.mockResolvedValue({
      records: [
        { id: 21, name: '年度合作项目', clientId: 7, clientName: '华住集团' },
        { id: 99, name: '其他客户项目', clientId: 9, clientName: '其他客户' },
      ],
    })
    getUsers.mockResolvedValue([{ id: 9, name: '李四' }])
    getCurrentUser.mockResolvedValue({ id: 9, username: 'lisi', nickname: '李四' })
    deleteTask.mockResolvedValue({})
    moveTask.mockResolvedValue({})
    getTaskKanban.mockResolvedValue({
      todo: [
        {
          id: 301,
          title: '合同确认',
          status: 'todo',
          priority: 'P1',
          type: 'task',
          dueDate: '2026-03-10',
          projectName: '年度合作项目',
          clientId: 7,
          clientName: '华住集团',
        },
      ],
      in_progress: [
        {
          id: 302,
          title: '交付排期',
          status: 'in_progress',
          priority: 'P2',
          type: 'milestone',
          dueDate: '2026-03-20',
          projectName: '年度合作项目',
          clientId: 7,
          clientName: '华住集团',
        },
      ],
      in_review: [],
      done: [
        {
          id: 303,
          title: '一期验收',
          status: 'done',
          priority: 'P2',
          type: 'feature',
          projectName: '年度合作项目',
          clientId: 7,
          clientName: '华住集团',
        },
        {
          id: 399,
          title: '其他客户任务',
          status: 'done',
          priority: 'P1',
          type: 'task',
          projectName: '其他项目',
          clientId: 9,
          clientName: '其他客户',
        },
      ],
    })
    getTasks.mockResolvedValue({
      records: [
        {
          id: 301,
          title: '合同确认',
          status: 'todo',
          priority: 'P1',
          type: 'task',
          dueDate: '2026-03-10',
          assigneeName: '李四',
          clientId: 7,
          clientName: '华住集团',
        },
        {
          id: 302,
          title: '交付排期',
          status: 'in_progress',
          priority: 'P2',
          type: 'milestone',
          dueDate: '2026-03-20',
          assigneeName: '李四',
          clientId: 7,
          clientName: '华住集团',
        },
        {
          id: 499,
          title: '其他客户任务',
          status: 'todo',
          priority: 'P1',
          type: 'task',
          dueDate: '2026-03-25',
          assigneeName: '王五',
          clientId: 9,
          clientName: '其他客户',
        },
      ],
      total: 3,
    })
  })

  it('renders task closure panel, filters by client context and preserves context for create/detail/edit routes', async () => {
    const wrapper = mount(List, {
      global: {
        stubs: {
          RouterLink: true,
          LoadingSpinner: true,
        },
      },
    })

    await flushPromises()
    await flushPromises()

    expect(getProjects).toHaveBeenCalledWith({ size: 100, clientId: '7', clientName: '华住集团' })
    expect(getTaskKanban).toHaveBeenCalledWith({
      projectId: '21',
      clientId: '7',
      clientName: '华住集团',
    })
    expect(wrapper.find('[data-testid="task-list-context-banner"]').text()).toContain(
      '年度合作项目'
    )
    expect(wrapper.find('[data-testid="task-list-closure-panel"]').text()).toContain('风险纠偏')
    expect(wrapper.find('[data-testid="task-list-closure-panel"]').text()).toContain('任务总数')
    expect(wrapper.text()).not.toContain('其他客户任务')
    expect(wrapper.findAll('option').map(option => option.text())).not.toContain('其他客户项目')

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('创建任务'))
      .trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toMatchObject({
      path: '/tasks/create',
      query: {
        projectId: '21',
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
        type: 'task',
        priority: 'P2',
        title: '年度合作项目跟进任务',
      },
    })

    await wrapper.find('.task-card').trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toEqual({
      path: '/tasks/301',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })

    await wrapper
      .findAll('[data-testid="task-list-action"]')
      .find(button => button.text().includes('查看项目详情'))
      .trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toEqual({
      path: '/projects/21',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('列表'))
      .trigger('click')
    await flushPromises()

    await wrapper
      .findAll('button')
      .find(button => button.attributes('aria-label')?.includes('编辑任务 合同确认'))
      .trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toEqual({
      path: '/tasks/301/edit',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })
  })

  it('does not request /users for non-admin task list visitors', async () => {
    getCurrentUser.mockResolvedValue({
      id: 9,
      username: 'lisi',
      nickname: '李四',
      isAdmin: false,
    })
    getUsers.mockImplementation(() => {
      throw new Error('非管理员不应请求 /api/users')
    })

    const wrapper = mount(List, {
      global: {
        stubs: {
          RouterLink: true,
          LoadingSpinner: true,
        },
      },
    })

    await flushPromises()
    await flushPromises()

    expect(getUsers).not.toHaveBeenCalled()
    expect(window.$toast.error).not.toHaveBeenCalled()
    expect(wrapper.findAll('option').map(option => option.text())).toContain('李四')
  })
})
