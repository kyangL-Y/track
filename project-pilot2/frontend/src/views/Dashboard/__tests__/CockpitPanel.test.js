import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import CockpitPanel from '../CockpitPanel.vue'
import { buildDashboardCockpitModel } from '../composables/cockpit.js'

const routerPush = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush }),
}))

describe('CockpitPanel', () => {
  beforeEach(() => {
    routerPush.mockReset()
  })

  it('shows partial-error banner while still rendering available cockpit sections and actions', async () => {
    const model = buildDashboardCockpitModel({
      clients: [{ id: 7, name: '华住集团', healthScore: 58 }],
      projects: [
        { id: 21, name: '年度合作项目', status: '已完成', clientId: 7, clientName: '华住集团' },
      ],
      tasks: [],
    })

    const wrapper = mount(CockpitPanel, {
      props: {
        model,
        error: '部分经营数据加载失败，当前展示可用数据。',
      },
    })

    expect(wrapper.text()).toContain('部分经营数据加载失败')
    expect(wrapper.text()).toContain('续约提醒')
    expect(wrapper.find('[data-testid="dashboard-cockpit-action"]').exists()).toBe(true)

    await wrapper.find('[data-testid="dashboard-cockpit-action"]').trigger('click')
    expect(routerPush).toHaveBeenCalled()
  })

  it('emits retry when retry button is clicked', async () => {
    const wrapper = mount(CockpitPanel, {
      props: {
        model: buildDashboardCockpitModel(),
        error: '经营驾驶舱加载失败，请稍后重试。',
      },
    })

    await wrapper.find('[data-testid="dashboard-cockpit-retry"]').trigger('click')
    expect(wrapper.emitted('retry')).toHaveLength(1)
  })

  it('keeps cockpit badges and actions readable on narrow layouts', () => {
    const wrapper = mount(CockpitPanel, {
      props: {
        model: {
          renewal: { title: '续约提醒', summary: '暂无高优先续约提醒', items: [] },
          taskFlow: {
            title: '任务联动',
            summary: '优先处理逾期和待审核项。',
            items: [
              {
                key: 'task-1',
                title: '合同补充确认',
                summary: '项目：华智酒店年度合作 · 客户：Alibaba Group · 截止：2026/03/18',
                badge: '已逾期',
                tone: 'danger',
                primaryAction: { label: '查看任务', to: '/tasks/1' },
                secondaryAction: { label: '查看客户', to: '/clients/1' },
              },
            ],
          },
          priorities: { title: '客户经营优先级', summary: '按健康分排序', items: [] },
        },
      },
    })

    const badges = wrapper.findAll('.whitespace-nowrap')
    expect(badges.some(badge => badge.text().includes('已逾期'))).toBe(true)

    const actions = wrapper.findAll('[data-testid="dashboard-cockpit-action"]')
    expect(actions).toHaveLength(2)
    actions.forEach(action => {
      expect(action.classes()).toContain('w-full')
      expect(action.classes()).toContain('sm:w-auto')
    })
  })
})
