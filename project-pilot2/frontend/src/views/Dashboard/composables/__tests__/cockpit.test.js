import { describe, expect, it } from 'vitest'
import { buildDashboardCockpitModel } from '../cockpit.js'

describe('buildDashboardCockpitModel', () => {
  it('builds renewal, task linkage and client priority sections with dashboard context routes', () => {
    const result = buildDashboardCockpitModel({
      clients: [
        { id: 7, name: '华住集团', healthScore: 58 },
        { id: 8, name: '首旅酒店', healthScore: 88 },
      ],
      projects: [
        {
          id: 21,
          name: '年度合作项目',
          status: '已完成',
          clientId: 7,
          clientName: '华住集团',
          riskCount: 0,
        },
        {
          id: 22,
          name: '门店升级项目',
          status: '进行中',
          clientId: 7,
          clientName: '华住集团',
          riskCount: 2,
        },
      ],
      tasks: [
        {
          id: 301,
          title: '合同确认',
          status: 'todo',
          priority: 'P1',
          dueDate: '2026-03-10',
          projectId: 22,
          clientId: 7,
          clientName: '华住集团',
        },
        {
          id: 302,
          title: '年度合作项目续约复盘',
          status: 'in_review',
          priority: 'P1',
          dueDate: '2026-03-18',
          projectId: 21,
          clientId: 7,
          clientName: '华住集团',
        },
      ],
    })

    expect(result.renewal.items[0].title).toContain('华住集团')
    expect(result.renewal.items[0].primaryAction.to).toMatchObject({
      path: '/clients/7',
      query: {
        from: 'dashboard-cockpit',
        returnTo: '/dashboard',
        clientId: '7',
        clientName: '华住集团',
        focus: 'renewal',
        tab: 'communications',
      },
    })

    expect(result.taskFlow.items[0].primaryAction.to.path).toBe('/tasks/301')
    expect(result.taskFlow.items[0].secondaryAction.to.path).toBe('/clients/7')

    expect(result.priorities.items[0].title).toBe('华住集团')
    expect(result.priorities.items[0].primaryAction.to.path).toBe('/clients/7')
  })
})
