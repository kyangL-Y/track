import { reactive, ref } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Detail from '../Detail.vue'
import { buildCommunicationDraftFromQuery } from '../composables/useClientCommunications.js'
import { getDetail as getClientDetail, getInsights as getClientInsights } from '@/api/client'

let routeMock
let routerPush
let routerReplace
let openCommunicationDraft
let loadCommunications
let loadActivities
let loadNotes
let communicationsState

vi.mock('vue-router', () => ({
  useRoute: () => routeMock,
  useRouter: () => ({
    push: routerPush,
    replace: routerReplace,
  }),
}))

vi.mock('@/api/person', () => ({
  getPerson: vi.fn(async id => ({
    id,
    name: '华住集团',
    tags: [],
    healthScore: 88,
  })),
  addPersonTag: vi.fn(),
  removePersonTag: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  getDetail: vi.fn(),
  getInsights: vi.fn(),
}))

vi.mock('../composables/useClientActivities.js', () => ({
  useClientActivities: () => ({
    activities: ref([]),
    notes: ref([]),
    activitiesLoading: ref(false),
    filteredActivities: ref([]),
    loadActivities,
    loadNotes,
    showNoteDialog: ref(false),
    noteForm: ref({ content: '' }),
    handleAddNote: vi.fn(),
    submitNote: vi.fn(),
    showActivityDialog: ref(false),
    activityForm: ref({}),
    activityTypes: [],
    handleAddActivity: vi.fn(),
    submitActivity: vi.fn(),
  }),
  getActivityIcon: vi.fn(),
  getActivityTitle: vi.fn(),
}))

vi.mock('../composables/useClientCommunications.js', () => ({
  useClientCommunications: vi.fn(() => ({
    communications: ref(communicationsState),
    communicationsLoading: ref(false),
    communicationsTotal: ref(communicationsState.length),
    communicationsPage: ref(1),
    showCommDialog: ref(false),
    editingComm: ref(null),
    commForm: ref({}),
    loadCommunications,
    openCommunicationDraft,
    handleAddComm: vi.fn(),
    handleEditComm: vi.fn(),
    submitComm: vi.fn(),
    handleDeleteComm: vi.fn(),
  })),
  buildCommunicationDraftFromQuery: vi.fn(query => ({
    summary: query.summary,
    content: query.content,
    commMethod: query.commMethod,
    projectId: Number(query.projectId),
  })),
  getCommMethodLabel: vi.fn(() => '电话'),
  getCommMethodIcon: vi.fn(() => 'icon-phone'),
  commMethodOptions: [{ value: 'phone', label: '电话' }],
}))

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
}

describe('clients Detail insight flow', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerPush = vi.fn()
    routerReplace = vi.fn()
    openCommunicationDraft = vi.fn()
    loadCommunications = vi.fn()
    loadActivities = vi.fn()
    loadNotes = vi.fn()
    communicationsState = []
    routeMock = reactive({
      params: { id: '101' },
      path: '/clients/101',
      query: {
        from: 'client-insights',
        returnTo: '/clients/101/insights',
        tab: 'communications',
        action: 'new-communication',
        summary: '推进年度框架协议',
        content: '建议先确认预算和签约窗口',
        commMethod: 'meeting',
        projectId: '18',
      },
    })
    window.$toast = {
      success: vi.fn(),
      error: vi.fn(),
      info: vi.fn(),
    }
  })

  it('opens communication draft from insight query and clears one-shot params', async () => {
    getClientDetail.mockResolvedValue({
      client: {
        id: 101,
        name: '华住集团',
        strategicLevel: 'S',
        healthScore: 88,
      },
      projectStats: {
        total: 1,
        inProgress: 1,
        completed: 0,
        delayed: 0,
      },
      projects: [
        {
          id: 18,
          name: '年度合作项目',
          status: '进行中',
        },
      ],
    })
    getClientInsights.mockResolvedValue({
      risks: [{ content: '交付里程碑存在延期风险' }],
      opportunities: [],
      communicationTips: ['尽快确认阶段验收与负责团队'],
      projectPattern: {},
    })

    const wrapper = mount(Detail, {
      global: {
        stubs: {
          LoadingSpinner: true,
          Tags: true,
          Accordion: true,
        },
      },
    })

    await flushPromises()
    await flushPromises()

    expect(buildCommunicationDraftFromQuery).toHaveBeenCalledWith(routeMock.query)
    expect(openCommunicationDraft).toHaveBeenCalledWith({
      summary: '推进年度框架协议',
      content: '建议先确认预算和签约窗口',
      commMethod: 'meeting',
      projectId: 18,
    })
    expect(routerReplace).toHaveBeenCalledWith({
      path: '/clients/101',
      query: {
        from: 'client-insights',
        returnTo: '/clients/101/insights',
        tab: 'communications',
      },
    })
    expect(wrapper.text()).toContain('客户洞察')
    expect(wrapper.find('[data-testid="client-tracking-panel"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('项目交付')

    routerPush.mockClear()
    await wrapper
      .findAll('[data-testid="client-tracking-action"]')
      .find(button => button.text().includes('查看执行中项目'))
      .trigger('click')

    expect(routerPush).toHaveBeenCalledWith(
      '/projects/18?from=client-insights&returnTo=%2Fclients%2F101%2Finsights'
    )

    routerPush.mockClear()
    await wrapper.find('[data-testid="client-return-insights"]').trigger('click')

    expect(routerPush).toHaveBeenCalledWith('/clients/101/insights')
  })

  it('renders renewal panel actions, reminders and communication follow-up shortcuts', async () => {
    communicationsState = [
      {
        id: 8,
        commTime: '2026-02-20T09:00:00Z',
        commMethod: 'meeting',
        summary: '华住集团续约复盘沟通',
        content: '客户反馈整体满意，待确认预算审批',
        projectId: 18,
        projectName: '年度合作项目',
        followUpUserName: '张三',
      },
    ]
    routeMock = reactive({
      params: { id: '101' },
      path: '/clients/101',
      query: {
        from: 'client-insights',
        returnTo: '/clients/101/insights',
        tab: 'communications',
      },
    })

    getClientDetail.mockResolvedValue({
      client: {
        id: 101,
        name: '华住集团',
        strategicLevel: 'S',
        healthScore: 88,
      },
      projectStats: {
        total: 1,
        inProgress: 0,
        completed: 1,
        delayed: 0,
      },
      projects: [
        {
          id: 18,
          name: '年度合作项目',
          status: '已完成',
        },
      ],
    })
    getClientInsights.mockResolvedValue({
      risks: [],
      opportunities: [],
      communicationTips: ['准备复盘材料并确认预算审批节点'],
      projectPattern: {},
    })

    const wrapper = mount(Detail, {
      global: {
        stubs: {
          LoadingSpinner: true,
          Tags: true,
          Accordion: true,
        },
      },
    })

    await flushPromises()
    await flushPromises()

    expect(wrapper.find('[data-testid="client-renewal-panel"]').exists()).toBe(true)
    expect(wrapper.text()).toContain('待回访')
    expect(wrapper.text()).toContain('华住集团续约复盘沟通')
    expect(wrapper.text()).toContain('续约收口')
    expect(wrapper.text()).toContain('待处理提醒')

    const renewalActions = wrapper.findAll('[data-testid="client-renewal-action"]')
    const renewalReminder = wrapper
      .findAll('[data-testid="client-renewal-reminder"]')
      .find(button => button.text().includes('尽快补一次回访'))

    openCommunicationDraft.mockClear()
    await renewalActions.find(button => button.text().includes('发起回访沟通')).trigger('click')

    expect(openCommunicationDraft).toHaveBeenCalledWith(
      expect.objectContaining({
        summary: '华住集团续约回访跟进',
        commMethod: 'phone',
        projectId: 18,
      })
    )

    openCommunicationDraft.mockClear()
    await renewalReminder.trigger('click')

    expect(openCommunicationDraft).toHaveBeenCalledWith(
      expect.objectContaining({
        summary: '华住集团续约收口确认',
        projectId: 18,
      })
    )

    const followUpButton = wrapper.find('[data-testid="client-communication-followup"]')
    expect(followUpButton.exists()).toBe(true)
    expect(followUpButton.text()).toContain('继续收口')

    openCommunicationDraft.mockClear()
    await followUpButton.trigger('click')

    expect(openCommunicationDraft).toHaveBeenCalledWith(
      expect.objectContaining({
        summary: '华住集团续约收口确认',
        projectId: 18,
      })
    )

    routerPush.mockClear()
    await renewalActions.find(button => button.text().includes('创建续约任务')).trigger('click')

    expect(decodeURIComponent(routerPush.mock.calls[0][0])).toContain(
      '/tasks/create?from=client-insights'
    )
    expect(decodeURIComponent(routerPush.mock.calls[0][0])).toContain('title=华住集团续约推进')
  })
})
