import { describe, expect, it } from 'vitest'
import { buildLeadPersonPayload } from '../useLeadForm'

describe('buildLeadPersonPayload', () => {
  it('normalizes single email and phone inputs into string arrays', () => {
    expect(
      buildLeadPersonPayload({
        name: '李四',
        email: 'lisi@example.com',
        phone: '13800138000',
      })
    ).toEqual({
      name: '李四',
      emails: ['lisi@example.com'],
      contactNumbers: ['13800138000'],
    })
  })

  it('trims whitespace and omits empty contact values', () => {
    expect(
      buildLeadPersonPayload({
        name: ' 王五 ',
        email: '   ',
        phone: '  010-88886666  ',
      })
    ).toEqual({
      name: '王五',
      emails: [],
      contactNumbers: ['010-88886666'],
    })
  })
})
