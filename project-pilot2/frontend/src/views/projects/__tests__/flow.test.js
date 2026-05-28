import { defineComponent, reactive } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Create from '../Create.vue'
import Detail from '../Detail.vue'
import {
  createProject,
  getProject,
  getProjectAISuggestion,
  getProjectTaskStats,
  getProjectTrackingOverview,
} from '@/api/project'
import { getTasks } from '@/api/task'
import { fileApi } from '@/api'
import { useProjectForm, hydrateProjectFormFromQuery } from '../composables/useProjectForm'

let routeMock
let routerPush

vi.mock('vue-router', () => ({
  useRoute: () => routeMock,
  useRouter: () => ({ push: routerPush }),
}))

vi.mock('@/api/project', () => ({
  createProject: vi.fn(),
  getProject: vi.fn(),
  getProjectAISuggestion: vi.fn(),
  getProjectTaskStats: vi.fn(),
  getProjectTrackingOverview: vi.fn(),
  updateProjectStatus: vi.fn(),
}))

vi.mock('@/api/task', () => ({
  getTasks: vi.fn(),
}))

vi.mock('@/api', () => ({
  fileApi: {
    list: vi.fn(),
  },
}))

vi.mock('@/utils/formatters', async importOriginal => {
  const actual = await importOriginal()
  return {
    ...actual,
    showApiError: vi.fn(),
  }
})

vi.mock('../composables/useProjectForm', () => ({
  useProjectForm: vi.fn(),
  hydrateProjectFormFromQuery: vi.fn(),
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

describe('projects insight flow', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerPush = vi.fn()
    window.$toast = {
      success: vi.fn(),
      error: vi.fn(),
      info: vi.fn(),
    }
  })

  it('keeps insight context when project is created from client insight', async () => {
    const form = reactive({
      name: '华住集团 - 大客户合作项目',
      type: '大客户合作',
      clientId: '7',
      description: '来源阶段：商机推进',
    })
    const validate = vi.fn(() => true)
    const buildPayload = vi.fn(() => ({ name: form.name }))
    const loadClients = vi.fn()

    routeMock = reactive({
      path: '/projects/create',
      params: {},
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
      },
    })

    useProjectForm.mockReturnValue({
      form,
      errors: {},
      typeOptions: [],
      clientOptions: [],
      loadClients,
      validate,
      buildPayload,
    })
    createProject.mockResolvedValue({ id: 88 })

    const wrapper = mount(Create, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
          Input: true,
          Select: true,
          Textarea: true,
          FileUpload: true,
        },
      },
    })

    await flushPromises()

    expect(hydrateProjectFormFromQuery).toHaveBeenCalledWith(form, routeMock.query)
    expect(loadClients).toHaveBeenCalled()
    expect(wrapper.text()).toContain('已根据客户洞察自动带入客户、项目类型和建议说明')

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('保存项目'))
      .trigger('click')
    await flushPromises()

    expect(validate).toHaveBeenCalled()
    expect(createProject).toHaveBeenCalledWith({ name: form.name })
    expect(routerPush).toHaveBeenCalledWith({
      path: '/projects/88',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
      },
    })
  })

  it('shows project action panel with insight context on detail page', async () => {
    routeMock = reactive({
      path: '/projects/88',
      params: { id: '88' },
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
      },
    })

    getProject.mockResolvedValue({
      id: 88,
      name: '华住年度合作',
      status: '进行中',
      type: '大客户合作',
      healthScore: 92,
      startDate: '2026-03-01',
      endDate: '2026-06-30',
      budget: 100000,
      description: '年度合作项目',
      linkedDocuments: [],
    })
    getProjectAISuggestion.mockResolvedValue(null)
    getProjectTaskStats.mockResolvedValue({
      total: 1,
      todoCount: 1,
      inProgressCount: 0,
      inReviewCount: 0,
      doneCount: 0,
      completionRate: 0,
    })
    getProjectTrackingOverview.mockResolvedValue({
      overdueTasks: 2,
      dueIn7DaysTasks: 1,
      highPriorityOpenTasks: 1,
      expectedRate: 50,
      progressGap: -10,
      milestones: [
        {
          name: '一期交付',
          targetRate: 60,
          currentRate: 30,
          plannedDate: '2026-03-20',
          status: 'delayed',
        },
      ],
      riskItems: [
        {
          kind: 'risk',
          severity: 'high',
          title: '关键节点延期',
          description: '一期交付节点晚于计划',
          action: '请优先补齐里程碑纠偏任务',
        },
      ],
    })
    getTasks.mockResolvedValue([
      { id: 900, title: '推进合同确认', status: 'todo', assigneeName: '张三' },
    ])
    fileApi.list.mockResolvedValue([])

    const wrapper = mount(Detail, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
          LoadingSpinner: true,
          FileUpload: true,
        },
        directives: {
          safeHtml: (el, binding) => {
            el.innerHTML = binding.value || ''
          },
        },
      },
    })

    await flushPromises()
    await flushPromises()

    expect(wrapper.text()).toContain('当前项目来自客户洞察')
    expect(wrapper.find('[data-testid="project-action-panel"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('风险纠偏')
    expect(wrapper.findAll('[data-testid="project-action-button"]').length).toBeGreaterThan(0)
  })
})
