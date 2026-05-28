import { describe, expect, it } from 'vitest'
import { resolveGroupField } from '../helpers.js'

describe('resolveGroupField', () => {
  const fields = [
    { fieldKey: 'field_title', fieldType: 'text', name: '标题' },
    {
      fieldKey: 'field_status',
      fieldType: 'select',
      name: '状态',
      options: { options: [{ id: 'todo', name: '待处理' }] },
    },
    {
      fieldKey: 'priority',
      fieldType: 'select',
      name: '优先级',
      options: { options: [{ id: 'high', name: '高' }] },
    },
  ]

  it('returns preferred field when it exists', () => {
    expect(resolveGroupField(fields, 'priority')?.fieldKey).toBe('priority')
  })

  it('falls back to field_status when preferred field is missing', () => {
    expect(resolveGroupField(fields, 'not_exists')?.fieldKey).toBe('field_status')
  })

  it('falls back to first compatible option field for kanban grouping', () => {
    const compatibleFields = [
      { fieldKey: 'field_title', fieldType: 'text', name: '标题' },
      {
        fieldKey: 'category',
        fieldType: 'select',
        name: '分类',
        options: { options: [{ id: 'a', name: 'A' }] },
      },
    ]

    expect(resolveGroupField(compatibleFields, 'missing', { requireOptions: true })?.fieldKey).toBe(
      'category'
    )
  })

  it('returns null when no compatible option field exists', () => {
    const incompatibleFields = [
      { fieldKey: 'field_title', fieldType: 'text', name: '标题' },
      { fieldKey: 'owner', fieldType: 'text', name: '负责人' },
    ]

    expect(resolveGroupField(incompatibleFields, 'missing', { requireOptions: true })).toBeNull()
  })
})
