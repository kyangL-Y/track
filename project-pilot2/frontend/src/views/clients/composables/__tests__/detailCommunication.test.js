import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  buildRenewalCommunicationDraft,
  buildRenewalFollowUpDraft,
  buildRenewalCommunicationPanel,
  getRenewalCommunicationRecordMeta,
} from '../detailCommunication.js'

describe('buildRenewalCommunicationPanel', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-03-16T08:00:00Z'))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('marks completed projects without renewal communication as start stage', () => {
    const result = buildRenewalCommunicationPanel({
      clientName: '华住集团',
      projects: [{ id: 18, name: '年度合作项目', status: '已完成' }],
      communications: [
        {
          id: 1,
          commTime: '2026-03-15T10:00:00Z',
          summary: '同步交付验收',
          content: '客户确认当前项目已验收通过',
          projectId: 18,
        },
      ],
      routeQueryBase: {
        from: 'client-insights',
        returnTo: '/clients/101/insights',
      },
    })

    expect(result.currentStage.key).toBe('start')
    expect(result.metrics.reminderCount).toBeGreaterThan(0)
    expect(result.actions[0]).toMatchObject({
      type: 'draft',
      label: '发起续约沟通',
    })
    expect(result.actions[0].draft.summary).toContain('华住集团续约复盘沟通')
    expect(decodeURIComponent(result.actions[1].to)).toContain('/tasks/create?from=client-insights')
    expect(decodeURIComponent(result.actions[1].to)).toContain('title=华住集团续约推进')
  })

  it('moves panel to callback stage when latest renewal communication is stale', () => {
    const result = buildRenewalCommunicationPanel({
      clientName: '首旅酒店',
      projects: [{ id: 21, name: '门店升级项目', status: '已完成' }],
      communications: [
        {
          id: 2,
          commTime: '2026-02-20T09:00:00Z',
          summary: '首旅酒店续约复盘沟通',
          content: '已同步复盘结果，待客户确认预算',
          projectId: 21,
          projectName: '门店升级项目',
        },
      ],
      routeQueryBase: {
        from: 'client-insights',
        returnTo: '/clients/104/insights',
      },
    })

    expect(result.currentStage.key).toBe('callback')
    expect(result.metrics.lastRenewalLabel).toBe('23 天前')
    expect(result.metrics.reminderCount).toBeGreaterThan(0)
    expect(result.actions[0]).toMatchObject({
      type: 'draft',
      label: '发起回访沟通',
    })
  })

  it('keeps panel in delivery stage before any completed project exists', () => {
    const result = buildRenewalCommunicationPanel({
      clientName: '锦江酒店',
      projects: [{ id: 11, name: '年度合作项目', status: '进行中' }],
      communications: [
        {
          id: 3,
          commTime: '2026-03-15T12:00:00Z',
          summary: '锦江酒店续约意向沟通',
          content: '客户先要求完成当前交付，再讨论下一轮合作',
          projectId: 11,
        },
      ],
      routeQueryBase: {
        from: 'client-insights',
        returnTo: '/clients/102/insights',
      },
    })

    expect(result.currentStage.key).toBe('delivery')
    expect(result.metrics.completedProjects).toBe(0)
    expect(result.metrics.reminderCount).toBe(1)
    expect(result.actions[0]).toMatchObject({
      type: 'draft',
      label: '记录交付跟进',
    })
  })
})

describe('buildRenewalCommunicationDraft', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-03-16T08:00:00Z'))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('uses callback summary and phone method for callback stage', () => {
    const result = buildRenewalCommunicationDraft({
      clientName: '华住集团',
      project: { id: 18, name: '年度合作项目' },
      stageKey: 'callback',
      recommendation: '确认预算审批和拜访时间',
    })

    expect(result).toMatchObject({
      commMethod: 'phone',
      summary: '华住集团续约回访跟进',
      projectId: 18,
    })
    expect(result.content).toContain('确认预算审批和拜访时间')
  })

  it('builds renewal follow-up draft from existing renewal communication', () => {
    const result = buildRenewalFollowUpDraft({
      clientName: '华住集团',
      project: { id: 18, name: '年度合作项目' },
      communication: {
        summary: '华住集团续约复盘沟通',
        content: '客户反馈满意，待确认预算审批',
      },
    })

    expect(result.summary).toBe('华住集团续约收口确认')
    expect(result.content).toContain('承接上一轮沟通：华住集团续约复盘沟通')
    expect(result.content).toContain('上轮要点：客户反馈满意，待确认预算审批')
  })
})

describe('getRenewalCommunicationRecordMeta', () => {
  it('marks renewal communication and exposes follow-up draft', () => {
    const result = getRenewalCommunicationRecordMeta({
      clientName: '华住集团',
      projects: [{ id: 18, name: '年度合作项目', status: '已完成' }],
      comm: {
        projectId: 18,
        projectName: '年度合作项目',
        summary: '华住集团续约复盘沟通',
        content: '待确认预算审批',
      },
    })

    expect(result.isRenewal).toBe(true)
    expect(result.isClosing).toBe(true)
    expect(result.badgeLabel).toBe('续约收口')
    expect(result.followUpLabel).toBe('继续收口')
    expect(result.followUpDraft.summary).toBe('华住集团续约收口确认')
  })
})
