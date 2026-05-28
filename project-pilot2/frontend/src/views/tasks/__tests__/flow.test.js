import { defineComponent, reactive } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Create from '../Create.vue'
import Detail from '../Detail.vue'
import Edit from '../Edit.vue'
import {
  createTask,
  getTask,
  getTaskSubtasks,
  getTaskComments,
  getTaskLogs,
  updateTask,
} from '@/api/task'
import { useTaskForm, hydrateTaskFormFromQuery } from '../composables/useTaskForm'

let routeMock
let routerPush

vi.mock('vue-router', () => ({
  useRoute: () => routeMock,
  useRouter: () => ({ push: routerPush }),
}))

vi.mock('@/api/task', () => ({
  createTask: vi.fn(),
  getTask: vi.fn(),
  getTaskSubtasks: vi.fn(),
  getTaskComments: vi.fn(),
  getTaskLogs: vi.fn(),
  addTaskComment: vi.fn(),
  deleteTask: vi.fn(),
  updateTask: vi.fn(),
}))

vi.mock('../composables/useTaskForm', () => ({
  useTaskForm: vi.fn(),
  hydrateTaskFormFromQuery: vi.fn(),
}))

const RouterLinkStub = defineComponent({
  name: 'RouterLink',
  props: {
    to: {
      type: [String, Object],
      default: undefined,
    },
  },
  template: '<a><slot /></a>',
})

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
}

describe('tasks insight flow', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerPush = vi.fn()
    window.$toast = {
      success: vi.fn(),
      error: vi.fn(),
      info: vi.fn(),
    }
  })

  it('keeps insight and parent task context when a subtask is created from client insight', async () => {
    const form = reactive({
      title: '华住续约推进 - 子任务',
      description: '准备续约沟通与复盘材料',
      type: 'feature',
      priority: 'P1',
      projectId: '21',
      parentTaskId: '300',
      parentTaskTitle: '华住续约推进',
    })
    const validate = vi.fn(() => true)
    const buildPayload = vi.fn(() => ({ title: form.title, parentTaskId: 300 }))
    const loadOptions = vi.fn()

    routeMock = reactive({
      path: '/tasks/create',
      params: {},
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        projectId: '21',
        parentTaskId: '300',
        parentTaskTitle: '华住续约推进',
      },
    })

    useTaskForm.mockReturnValue({
      form,
      errors: {},
      projects: [],
      users: [],
      loadOptions,
      validate,
      buildPayload,
    })
    createTask.mockResolvedValue({ id: 401 })

    const wrapper = mount(Create, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
        },
      },
    })

    await flushPromises()

    expect(hydrateTaskFormFromQuery).toHaveBeenCalledWith(form, routeMock.query)
    expect(loadOptions).toHaveBeenCalled()
    expect(wrapper.text()).toContain('已根据客户洞察自动带入任务草稿')
    expect(wrapper.find('[data-testid="task-parent-context"]').text()).toContain('华住续约推进')

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('保存任务'))
      .trigger('click')
    await flushPromises()

    expect(validate).toHaveBeenCalled()
    expect(createTask).toHaveBeenCalledWith({ title: form.title, parentTaskId: 300 })
    expect(routerPush).toHaveBeenCalledWith({
      path: '/tasks/401',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
      },
    })
  })

  it('shows execution panel and preserves insight context for subtask routing from task detail', async () => {
    routeMock = reactive({
      path: '/tasks/301',
      params: { id: '301' },
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
      },
    })

    getTask.mockResolvedValue({
      id: 301,
      projectId: 21,
      title: '华住续约推进',
      type: 'feature',
      priority: 'P1',
      status: 'todo',
      projectName: '年度合作项目',
      assigneeName: '李四',
      reporterName: '王五',
      dueDate: '2026-03-20',
      estimatedHours: 8,
      labels: [],
      createdAt: '2026-03-14T10:00:00',
      updatedAt: '2026-03-14T10:30:00',
      description: '准备复盘材料',
    })
    getTaskSubtasks.mockResolvedValue([
      { id: 302, title: '准备续约方案', status: 'todo', priority: 'P1', assigneeName: '张三' },
    ])
    getTaskComments.mockResolvedValue([])
    getTaskLogs.mockResolvedValue([])

    const wrapper = mount(Detail, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
          LoadingSpinner: true,
        },
      },
    })

    await flushPromises()

    expect(wrapper.text()).toContain('当前任务来自客户洞察')
    expect(wrapper.find('[data-testid="task-execution-panel"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="task-execution-stage"]').text()).toContain('待启动')

    routerPush.mockClear()
    await wrapper
      .findAll('[data-testid="task-execution-action"]')
      .find(button => button.text().includes('创建子任务'))
      .trigger('click')

    const createSubtaskRoute = routerPush.mock.calls[0][0]
    expect(typeof createSubtaskRoute).toBe('string')
    expect(decodeURIComponent(createSubtaskRoute)).toContain('/tasks/create?from=client-insights')
    expect(decodeURIComponent(createSubtaskRoute)).toContain('returnTo=/clients/7/insights')
    expect(decodeURIComponent(createSubtaskRoute)).toContain('projectId=21')
    expect(decodeURIComponent(createSubtaskRoute)).toContain('parentTaskId=301')
    expect(decodeURIComponent(createSubtaskRoute)).toContain('parentTaskTitle=华住续约推进')

    routerPush.mockClear()
    await wrapper
      .findAll('button')
      .find(button => button.text().includes('返回洞察'))
      .trigger('click')
    expect(routerPush).toHaveBeenCalledWith('/clients/7/insights')

    routerPush.mockClear()
    await wrapper
      .findAll('button')
      .find(button => button.text().trim().startsWith('子任务'))
      .trigger('click')
    await flushPromises()

    const subtaskRow = wrapper
      .findAll('.cursor-pointer')
      .find(node => node.text().includes('准备续约方案'))
    await subtaskRow.trigger('click')

    expect(routerPush).toHaveBeenCalledWith({
      path: '/tasks/302',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
      },
    })
  })

  it('returns to parent task when subtask draft has no returnTo query', async () => {
    const form = reactive({
      title: '子任务草稿',
      description: '',
      type: 'task',
      priority: 'P2',
      projectId: '21',
      parentTaskId: '300',
      parentTaskTitle: '父任务',
    })

    routeMock = reactive({
      path: '/tasks/create',
      params: {},
      query: {
        parentTaskId: '300',
        parentTaskTitle: '父任务',
      },
    })

    useTaskForm.mockReturnValue({
      form,
      errors: {},
      projects: [],
      users: [],
      loadOptions: vi.fn(),
      validate: vi.fn(() => true),
      buildPayload: vi.fn(() => ({ title: form.title })),
    })

    const wrapper = mount(Create, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
        },
      },
    })

    await flushPromises()
    await wrapper
      .findAll('button')
      .find(button => button.text().includes('返回父任务'))
      .trigger('click')

    expect(routerPush).toHaveBeenCalledWith('/tasks/300')
  })

  it('returns to task detail with preserved source context after edit', async () => {
    const form = reactive({
      title: '',
      description: '',
      type: 'task',
      priority: 'P2',
      status: 'todo',
      projectId: '',
      assigneeId: '',
      dueDate: '',
      estimatedHours: '',
      parentTaskId: '',
      parentTaskTitle: '',
    })
    const loadOptions = vi.fn(async () => {})
    const validate = vi.fn(() => true)
    const buildPayload = vi.fn(() => ({
      title: form.title,
      description: form.description,
      type: form.type,
      priority: form.priority,
      status: form.status,
      projectId: Number(form.projectId),
      assigneeId: Number(form.assigneeId),
      dueDate: form.dueDate,
      estimatedHours: Number(form.estimatedHours),
    }))

    routeMock = reactive({
      path: '/tasks/301/edit',
      params: { id: '301' },
      query: {
        from: 'dashboard-cockpit',
        returnTo: '/dashboard',
        clientId: '7',
        clientName: '华住集团',
        focus: 'renewal',
      },
    })

    useTaskForm.mockReturnValue({
      form,
      errors: {},
      projects: [{ id: 21, name: '年度合作项目' }],
      users: [{ id: 9, name: '李四' }],
      loadOptions,
      validate,
      buildPayload,
    })
    getTask.mockResolvedValue({
      id: 301,
      title: '华住续约推进',
      description: '准备复盘材料',
      type: 'feature',
      priority: 'P1',
      status: 'in_progress',
      projectId: 21,
      assigneeId: 9,
      dueDate: '2026-03-20',
      estimatedHours: 8,
    })
    updateTask.mockResolvedValue({})

    const wrapper = mount(Edit, {
      global: {
        stubs: {
          LoadingSpinner: true,
        },
      },
    })

    await flushPromises()
    await flushPromises()

    expect(loadOptions).toHaveBeenCalled()
    expect(wrapper.find('[data-testid="task-edit-source-banner"]').text()).toContain('经营驾驶舱')
    expect(wrapper.find('[data-testid="task-edit-source-banner"]').text()).toContain('华住集团')

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('保存任务'))
      .trigger('click')
    await flushPromises()

    expect(updateTask).toHaveBeenCalledWith('301', {
      title: '华住续约推进',
      description: '准备复盘材料',
      type: 'feature',
      priority: 'P1',
      status: 'in_progress',
      projectId: 21,
      assigneeId: 9,
      dueDate: '2026-03-20',
      estimatedHours: 8,
    })
    expect(routerPush).toHaveBeenCalledWith({
      path: '/tasks/301',
      query: {
        from: 'dashboard-cockpit',
        returnTo: '/dashboard',
        clientId: '7',
        clientName: '华住集团',
        focus: 'renewal',
      },
    })
  })
})
