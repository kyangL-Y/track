import { describe, expect, it } from 'vitest'
import { buildClientLifecycleJourney } from '../helpers.js'

describe('buildClientLifecycleJourney', () => {
  it('keeps customer in account stage when no opportunity or project signal exists', () => {
    const result = buildClientLifecycleJourney(
      {
        client: { id: 101, name: '华住集团', strategicLevel: 'A', healthScore: 88 },
        projectStats: { total: 0, inProgress: 0, completed: 0, delayed: 0 },
      },
      {},
      { clientId: 101 }
    )

    expect(result.currentStage.key).toBe('account')
    expect(result.phases.find(phase => phase.key === 'account')?.status).toBe('current')
    expect(result.nextActions[0]).toContain('补齐关键联系人')
    expect(decodeURIComponent(result.actionLinks[0]?.to || '')).toContain(
      '/clients/101?from=client-insights'
    )
    expect(decodeURIComponent(result.actionLinks[1]?.to || '')).toContain(
      'action=new-communication'
    )
    expect(decodeURIComponent(result.actionLinks[1]?.to || '')).toContain(
      'returnTo=/clients/101/insights'
    )
  })

  it('moves client to opportunity stage when opportunities appear before projects start', () => {
    const result = buildClientLifecycleJourney(
      {
        client: { id: 102, name: '锦江酒店', strategicLevel: 'B', healthScore: 75 },
        projectStats: { total: 0, inProgress: 0, completed: 0, delayed: 0 },
      },
      {
        opportunities: [{ content: '建议尽快推进年度框架协议', confidence: 0.86 }],
        communicationTips: ['约 CFO 做预算确认会'],
        projectPattern: { avgDecisionDays: 18 },
      },
      { clientId: 102 }
    )

    expect(result.currentStage.key).toBe('opportunity')
    expect(result.summary.opportunityCount).toBe(1)
    expect(result.nextActions.join(' ')).toContain('年度框架协议')
    expect(result.actionLinks[0]?.ctaLabel).toBe('去立项')
    expect(decodeURIComponent(result.actionLinks[0]?.to || '')).toContain(
      '/projects/create?from=client-insights'
    )
    expect(decodeURIComponent(result.actionLinks[0]?.to || '')).toContain('clientId=102')
    expect(decodeURIComponent(result.actionLinks[0]?.to || '')).toContain(
      'name=锦江酒店 - 大客户合作项目'
    )
    expect(decodeURIComponent(result.actionLinks[1]?.to || '')).toContain(
      'summary=推进锦江酒店合作立项'
    )
  })

  it('moves client to delivery stage when there are in-progress projects', () => {
    const result = buildClientLifecycleJourney(
      {
        client: { id: 103, name: '华住酒店', strategicLevel: 'S', healthScore: 82 },
        projects: [
          { id: 11, name: '华住年度合作', status: '进行中' },
          { id: 12, name: '门店升级项目', status: '已完成' },
        ],
        projectStats: { total: 3, inProgress: 2, completed: 1, delayed: 1 },
      },
      {
        risks: [{ content: '里程碑偏差已超过 10%', confidence: 0.9 }],
      },
      { clientId: 103 }
    )

    expect(result.currentStage.key).toBe('delivery')
    expect(result.summary.inProgressProjects).toBe(2)
    expect(result.nextActions.join(' ')).toContain('延期项目')
    expect(decodeURIComponent(result.actionLinks[0]?.to || '')).toContain(
      '/projects/11?from=client-insights'
    )
    expect(decodeURIComponent(result.actionLinks[1]?.to || '')).toContain(
      '/tasks?from=client-insights&returnTo=/clients/103/insights&projectId=11'
    )
    expect(decodeURIComponent(result.actionLinks[2]?.to || '')).toContain(
      '/tasks/create?from=client-insights'
    )
    expect(decodeURIComponent(result.actionLinks[2]?.to || '')).toContain('type=milestone')
    expect(decodeURIComponent(result.actionLinks[2]?.to || '')).toContain('priority=P1')
  })

  it('moves client to renewal stage when delivery is complete', () => {
    const result = buildClientLifecycleJourney(
      {
        client: {
          id: 104,
          name: '首旅酒店',
          strategicLevel: 'S',
          strategicLevelLabel: '战略级',
          healthScore: 91,
        },
        projects: [{ id: 21, name: '年度框架项目', status: '已完成' }],
        projectStats: { total: 4, inProgress: 0, completed: 4, delayed: 0 },
      },
      {
        communicationTips: ['准备复盘材料并预约续约会议'],
      },
      { clientId: 104 }
    )

    expect(result.currentStage.key).toBe('renewal')
    expect(result.phases.find(phase => phase.key === 'delivery')?.status).toBe('done')
    expect(result.nextActions.join(' ')).toContain('续约')
    expect(decodeURIComponent(result.actionLinks[0]?.to || '')).toContain(
      'summary=首旅酒店续约复盘沟通'
    )
    expect(decodeURIComponent(result.actionLinks[1]?.to || '')).toContain(
      '/tasks/create?from=client-insights'
    )
    expect(decodeURIComponent(result.actionLinks[1]?.to || '')).toContain('title=首旅酒店续约推进')
    expect(decodeURIComponent(result.actionLinks[2]?.to || '')).toContain(
      '/projects/21?from=client-insights'
    )
  })
})
