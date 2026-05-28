import { describe, expect, it } from 'vitest'
import { hydrateProjectFormFromQuery } from '../useProjectForm'

describe('hydrateProjectFormFromQuery', () => {
  it('hydrates client context and recommended fields from query', () => {
    const form = {
      name: '',
      type: '',
      clientId: '',
      description: '',
    }

    hydrateProjectFormFromQuery(form, {
      clientId: '18',
      type: '大客户合作',
      name: '华住集团 - 大客户合作项目',
      description: '来源阶段：商机推进',
    })

    expect(form.clientId).toBe('18')
    expect(form.type).toBe('大客户合作')
    expect(form.name).toBe('华住集团 - 大客户合作项目')
    expect(form.description).toBe('来源阶段：商机推进')
  })

  it('falls back to enterprise project type when only clientId is provided', () => {
    const form = {
      name: '',
      type: '',
      clientId: '',
      description: '',
    }

    hydrateProjectFormFromQuery(form, {
      clientId: '8',
    })

    expect(form.clientId).toBe('8')
    expect(form.type).toBe('大客户合作')
  })
})
