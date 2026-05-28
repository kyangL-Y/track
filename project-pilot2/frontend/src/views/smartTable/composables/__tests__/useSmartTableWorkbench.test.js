import { describe, expect, it } from 'vitest'
import {
  buildFieldPanelSummary,
  buildWorkbenchSummary,
  getSmartTableViewLabel,
} from '../useSmartTableWorkbench.js'

describe('useSmartTableWorkbench', () => {
  it('maps smart table view types to readable labels', () => {
    expect(getSmartTableViewLabel('grid')).toBe('表格视图')
    expect(getSmartTableViewLabel('kanban')).toBe('看板视图')
    expect(getSmartTableViewLabel('unknown')).toBe('数据视图')
  })

  it('builds workbench metrics and states from current table context', () => {
    const summary = buildWorkbenchSummary({
      table: { name: '客户跟进', description: '沉淀重点客户的推进状态' },
      currentView: { viewType: 'grid', name: '全部客户' },
      fields: [
        { name: '名称', fieldKey: 'name', fieldType: 'text', required: true },
        { name: '状态', fieldKey: 'status', fieldType: 'select' },
        { name: '评分', fieldKey: 'score', fieldType: 'formula' },
      ],
      views: [{ id: 1 }, { id: 2 }],
      totalRecords: 18,
      visibleRecords: 6,
      activeFilters: [{ fieldKey: 'status' }],
      activeSorts: [{ fieldKey: 'updatedAt' }, { fieldKey: 'owner' }],
      groupByField: 'status',
      permissionRole: 'viewer',
      conditionalFormats: [{ fieldKey: 'priority' }, { fieldKey: 'status' }],
    })

    expect(summary.title).toBe('客户跟进')
    expect(summary.permissionLabel).toBe('仅查看')
    expect(summary.metrics[0]).toMatchObject({
      key: 'records',
      label: '当前记录',
      value: '6',
      hint: '已筛出 6/18',
    })
    expect(summary.metrics[1]).toMatchObject({
      key: 'fields',
      value: '3',
      hint: '1 个必填字段',
    })
    expect(summary.states).toEqual([
      expect.objectContaining({ key: 'filters', text: '1 条规则', active: true }),
      expect.objectContaining({ key: 'sorts', text: '2 个条件', active: true }),
      expect.objectContaining({ key: 'groups', text: '状态', active: true }),
      expect.objectContaining({ key: 'formats', text: '2 条规则', active: true }),
    ])
  })

  it('summarizes field panel statistics', () => {
    const summary = buildFieldPanelSummary([
      { name: '标题', fieldType: 'text', required: true },
      { name: '状态', fieldType: 'select' },
      { name: '标签', fieldType: 'multi_select' },
      { name: '得分', fieldType: 'formula' },
    ])

    expect(summary).toEqual({
      total: 4,
      requiredCount: 1,
      selectFieldCount: 2,
      formulaFieldCount: 1,
      primaryFieldName: '标题',
    })
  })
})
