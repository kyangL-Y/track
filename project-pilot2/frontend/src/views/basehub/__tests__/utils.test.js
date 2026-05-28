import { describe, expect, it } from 'vitest'
import {
  applyViewPresentation,
  buildCalendarPresentation,
  buildChartPresentation,
  buildDashboardPresentation,
  buildFieldUsageMap,
  buildGalleryPresentation,
  buildKanbanPresentation,
  buildCommentThreads,
  buildGridRows,
  extractMentionUserIds,
  getFieldConfig,
  getPrimaryField,
  highlightCommentMentions,
  resolveCellDisplay,
  stringifyFieldConfigSummary,
} from '../utils'

describe('basehub utils', () => {
  it('prefers explicit primary field', () => {
    const fields = [
      { id: 1, name: '状态', isPrimaryField: 0 },
      { id: 2, name: '名称', isPrimaryField: 1 },
    ]

    expect(getPrimaryField(fields)?.id).toBe(2)
  })

  it('renders structured cell values into readable text', () => {
    const display = resolveCellDisplay({
      valueJson: JSON.stringify({ owner: 'Alice', score: 12 }),
    })

    expect(display).toContain('owner: Alice')
    expect(display).toContain('score: 12')
  })

  it('builds row maps by field id', () => {
    const fields = [{ id: 11, name: '名称', isPrimaryField: 1 }]
    const records = [
      {
        id: 101,
        displayValue: '线索 A',
        cells: [{ fieldId: 11, valueText: '线索 A' }],
      },
    ]

    const [row] = buildGridRows(fields, records)

    expect(row.values[11]).toBe('线索 A')
  })

  it('evaluates formula fields with template placeholders', () => {
    const fields = [
      { id: 11, fieldKey: 'name', name: '名称', fieldType: 'text', isPrimaryField: 1 },
      {
        id: 12,
        fieldKey: 'summary',
        name: '摘要',
        fieldType: 'formula',
        configJson: JSON.stringify({ formula: { expression: '{{name}} / 已同步' } }),
      },
    ]
    const records = [
      {
        id: 101,
        displayValue: '线索 A',
        cells: [{ fieldId: 11, valueText: '线索 A' }],
      },
    ]

    const [row] = buildGridRows(fields, records)

    expect(row.values[12]).toBe('线索 A / 已同步')
  })

  it('builds checkbox and system field values from record metadata', () => {
    const fields = [
      {
        id: 11,
        fieldKey: 'done',
        name: '完成',
        fieldType: 'checkbox',
        configJson: JSON.stringify({
          checkbox: { checkedLabel: '完成', uncheckedLabel: '未完成' },
        }),
      },
      { id: 12, fieldKey: 'createdAtMeta', name: '创建时间', fieldType: 'created_at' },
      { id: 13, fieldKey: 'updatedByMeta', name: '更新人', fieldType: 'updated_by' },
    ]
    const records = [
      {
        id: 101,
        createdAt: '2026-03-24T10:00:00',
        updatedBy: 9,
        cells: [{ fieldId: 11, valueText: 'true' }],
      },
    ]

    const [row] = buildGridRows(fields, records)

    expect(row.values[11]).toBe('完成')
    expect(row.values[12]).toBe('2026-03-24T10:00:00')
    expect(row.values[13]).toBe('9')
  })

  it('summarizes attachment values into readable text', () => {
    const fields = [{ id: 21, fieldKey: 'files', name: '附件', fieldType: 'attachment' }]
    const records = [
      {
        id: 301,
        cells: [
          {
            fieldId: 21,
            valueJson: JSON.stringify([
              { id: 1, fileName: '需求说明.pdf' },
              { id: 2, fileName: '流程图.png' },
              { id: 3, fileName: '报价单.xlsx' },
            ]),
          },
        ],
      },
    ]

    const [row] = buildGridRows(fields, records)

    expect(row.values[21]).toBe('需求说明.pdf, 流程图.png 等 3 个附件')
  })

  it('parses field config json', () => {
    const field = {
      configJson: JSON.stringify({
        relation: { targetTableId: 8, multiple: true },
      }),
    }

    expect(getFieldConfig(field).relation.targetTableId).toBe(8)
  })

  it('groups flat comments into threads', () => {
    const threads = buildCommentThreads([
      { id: 3, parentId: 1, content: 'reply', createdAt: '2026-03-24T10:01:00' },
      { id: 1, parentId: null, content: 'root', createdAt: '2026-03-24T10:00:00' },
      { id: 2, parentId: null, content: 'root-2', createdAt: '2026-03-24T10:00:30' },
    ])

    expect(threads).toHaveLength(2)
    expect(threads[0].id).toBe(1)
    expect(threads[0].replies).toHaveLength(1)
    expect(threads[0].replies[0].id).toBe(3)
  })

  it('extracts mention user ids by nickname and username', () => {
    const members = [
      { userId: 7, nickname: '张三', username: 'zhangsan' },
      { userId: 8, nickname: '李四', username: 'lisi' },
    ]

    expect(extractMentionUserIds('@张三 看一下，顺便 @lisi 跟进', members)).toEqual([7, 8])
  })

  it('highlights mention tokens safely', () => {
    const html = highlightCommentMentions('请 @张三 看下 <script>alert(1)</script>')

    expect(html).toContain('<span class="mention-token">@张三</span>')
    expect(html).toContain('&lt;script&gt;alert(1)&lt;/script&gt;')
  })

  it('applies filters and sorts from view config', () => {
    const fields = [
      { id: 11, name: '名称' },
      { id: 12, name: '状态' },
    ]
    const rows = [
      { id: 1, values: { 11: '线索A', 12: '进行中' } },
      { id: 2, values: { 11: '线索B', 12: '待处理' } },
      { id: 3, values: { 11: '线索C', 12: '进行中' } },
    ]

    const presentation = applyViewPresentation(rows, fields, {
      filters: [{ fieldId: 12, operator: 'equals', value: '进行中' }],
      sorts: [{ fieldId: 11, direction: 'desc' }],
    })

    expect(presentation.rows.map(row => row.id)).toEqual([3, 1])
    expect(presentation.visibleRows).toBe(2)
  })

  it('applies typed filters and numeric sorting for number/checkbox fields', () => {
    const fields = [
      { id: 11, name: '分值', fieldType: 'number' },
      {
        id: 12,
        name: '完成',
        fieldType: 'checkbox',
        configJson: JSON.stringify({
          checkbox: { checkedLabel: '启用', uncheckedLabel: '停用' },
        }),
      },
    ]
    const rows = [
      {
        id: 1,
        values: { 11: '10', 12: '停用' },
        raw: {
          cells: [
            { fieldId: 11, valueText: '10' },
            { fieldId: 12, valueText: 'false' },
          ],
        },
      },
      {
        id: 2,
        values: { 11: '2', 12: '启用' },
        raw: {
          cells: [
            { fieldId: 11, valueText: '2' },
            { fieldId: 12, valueText: 'true' },
          ],
        },
      },
      {
        id: 3,
        values: { 11: '11', 12: '启用' },
        raw: {
          cells: [
            { fieldId: 11, valueText: '11' },
            { fieldId: 12, valueText: 'true' },
          ],
        },
      },
    ]

    const presentation = applyViewPresentation(rows, fields, {
      filters: [{ fieldId: 12, operator: 'equals', value: '启用' }],
      sorts: [{ fieldId: 11, direction: 'asc' }],
    })

    expect(presentation.rows.map(row => row.id)).toEqual([2, 3])
  })

  it('sorts date fields by actual time value', () => {
    const fields = [{ id: 21, name: '开始日期', fieldType: 'date' }]
    const rows = [
      {
        id: 1,
        values: { 21: '2026-3-2' },
        raw: { cells: [{ fieldId: 21, valueText: '2026-3-2' }] },
      },
      {
        id: 2,
        values: { 21: '2026-11-1' },
        raw: { cells: [{ fieldId: 21, valueText: '2026-11-1' }] },
      },
    ]

    const presentation = applyViewPresentation(rows, fields, {
      sorts: [{ fieldId: 21, direction: 'asc' }],
    })

    expect(presentation.rows.map(row => row.id)).toEqual([1, 2])
  })

  it('uses token-aware semantics for multi-select filters', () => {
    const fields = [{ id: 31, name: '标签', fieldType: 'multi_select' }]
    const rows = [
      {
        id: 1,
        values: { 31: 'high' },
        raw: {
          cells: [{ fieldId: 31, valueJson: JSON.stringify([{ value: 'high', label: 'High' }]) }],
        },
      },
      {
        id: 2,
        values: { 31: 'higher' },
        raw: {
          cells: [
            { fieldId: 31, valueJson: JSON.stringify([{ value: 'higher', label: 'Higher' }]) },
          ],
        },
      },
    ]

    const equalsPresentation = applyViewPresentation(rows, fields, {
      filters: [{ fieldId: 31, operator: 'equals', value: 'high' }],
    })
    const containsPresentation = applyViewPresentation(rows, fields, {
      filters: [{ fieldId: 31, operator: 'contains', value: 'high' }],
    })

    expect(equalsPresentation.rows.map(row => row.id)).toEqual([1])
    expect(containsPresentation.rows.map(row => row.id)).toEqual([1, 2])
  })

  it('builds row groups from view config', () => {
    const fields = [
      { id: 11, name: '名称' },
      { id: 12, name: '状态' },
    ]
    const rows = [
      { id: 1, values: { 11: '线索A', 12: '进行中' } },
      { id: 2, values: { 11: '线索B', 12: '待处理' } },
      { id: 3, values: { 11: '线索C', 12: '进行中' } },
    ]

    const presentation = applyViewPresentation(rows, fields, {
      groupFieldId: 12,
      sorts: [{ fieldId: 11, direction: 'asc' }],
    })

    expect(presentation.groupFieldName).toBe('状态')
    expect(presentation.groups).toHaveLength(2)
    expect(presentation.groups[0].label).toBe('进行中')
    expect(presentation.groups[0].rows.map(row => row.id)).toEqual([1, 3])
    expect(presentation.groups[1].label).toBe('待处理')
  })

  it('builds kanban lanes from select field options', () => {
    const fields = [
      { id: 11, name: '名称', fieldType: 'text', isPrimaryField: 1 },
      {
        id: 12,
        name: '状态',
        fieldType: 'select',
        configJson: JSON.stringify({
          select: {
            options: [
              { label: '待处理', value: 'todo' },
              { label: '进行中', value: 'doing' },
              { label: '已完成', value: 'done' },
            ],
          },
        }),
      },
    ]
    const rows = [
      { id: 1, values: { 11: '线索A', 12: 'doing' }, displayValue: '线索A' },
      { id: 2, values: { 11: '线索B', 12: 'todo' }, displayValue: '线索B' },
    ]

    const presentation = buildKanbanPresentation(rows, fields, {
      kanbanFieldId: 12,
      sorts: [{ fieldId: 11, direction: 'asc' }],
    })

    expect(presentation.kanbanFieldName).toBe('状态')
    expect(presentation.lanes.map(lane => lane.label)).toEqual([
      '待处理',
      '进行中',
      '已完成',
      '未设置',
    ])
    expect(presentation.lanes[0].rows.map(row => row.id)).toEqual([2])
    expect(presentation.lanes[1].rows.map(row => row.id)).toEqual([1])
    expect(presentation.lanes[2].rows).toHaveLength(0)
    expect(presentation.lanes[3].rows).toHaveLength(0)
  })

  it('places blank kanban values into empty lane', () => {
    const fields = [
      {
        id: 12,
        name: '状态',
        fieldType: 'select',
        configJson: JSON.stringify({
          select: {
            options: [{ label: '待处理', value: 'todo' }],
          },
        }),
      },
    ]
    const rows = [{ id: 3, values: { 12: '' }, displayValue: '线索C' }]

    const presentation = buildKanbanPresentation(rows, fields, { kanbanFieldId: 12 })

    expect(presentation.lanes[1].label).toBe('未设置')
    expect(presentation.lanes[1].rows.map(row => row.id)).toEqual([3])
  })

  it('builds calendar events from date field values', () => {
    const fields = [
      { id: 11, name: '名称', fieldType: 'text', isPrimaryField: 1 },
      { id: 12, name: '开始日期', fieldType: 'date', fieldKey: 'startDate' },
    ]
    const rows = [
      { id: 1, displayValue: '发布会', values: { 11: '发布会', 12: '2026-03-28' } },
      { id: 2, displayValue: '待补时间', values: { 11: '待补时间', 12: '' } },
    ]

    const presentation = buildCalendarPresentation(rows, fields, {
      calendarFieldId: 12,
      filters: [],
      sorts: [],
    })

    expect(presentation.calendarFieldName).toBe('开始日期')
    expect(presentation.events).toHaveLength(1)
    expect(presentation.events[0]).toMatchObject({
      id: '1',
      title: '发布会',
      start: '2026-03-28',
      allDay: true,
    })
    expect(presentation.unscheduledRows.map(row => row.id)).toEqual([2])
  })

  it('builds gallery cards with title/subtitle/cover mapping', () => {
    const fields = [
      { id: 11, name: '名称', fieldType: 'text', isPrimaryField: 1 },
      { id: 12, name: '描述', fieldType: 'text' },
      { id: 13, name: '封面', fieldType: 'attachment' },
    ]
    const rows = [
      {
        id: 1,
        values: { 11: '客户看板', 12: '管理层汇报视图' },
        raw: {
          cells: [
            {
              fieldId: 13,
              valueJson: JSON.stringify([
                { fileName: 'cover.png', url: 'https://example.com/cover.png' },
              ]),
            },
          ],
        },
      },
    ]

    const presentation = buildGalleryPresentation(rows, fields, {
      galleryTitleFieldId: 11,
      gallerySubtitleFieldId: 12,
      galleryCoverFieldId: 13,
    })

    expect(presentation.cards).toHaveLength(1)
    expect(presentation.cards[0].title).toBe('客户看板')
    expect(presentation.cards[0].subtitle).toBe('管理层汇报视图')
    expect(presentation.cards[0].cover.url).toBe('https://example.com/cover.png')
  })

  it('builds chart points using metric aggregation', () => {
    const fields = [
      { id: 11, name: '阶段', fieldType: 'text', isPrimaryField: 1 },
      { id: 12, name: '金额', fieldType: 'number' },
    ]
    const rows = [
      {
        id: 1,
        values: { 11: '签约', 12: '200' },
        raw: { cells: [{ fieldId: 12, valueText: '200' }] },
      },
      {
        id: 2,
        values: { 11: '签约', 12: '300' },
        raw: { cells: [{ fieldId: 12, valueText: '300' }] },
      },
      {
        id: 3,
        values: { 11: '跟进', 12: '100' },
        raw: { cells: [{ fieldId: 12, valueText: '100' }] },
      },
    ]

    const presentation = buildChartPresentation(rows, fields, {
      chartDimensionFieldId: 11,
      chartMetricFieldId: 12,
      chartAggregation: 'sum',
    })

    expect(presentation.labels[0]).toBe('签约')
    expect(presentation.values[0]).toBe(500)
    expect(presentation.values[1]).toBe(100)
  })

  it('builds dashboard kpis and latest rows', () => {
    const fields = [
      { id: 11, name: '名称', fieldType: 'text', isPrimaryField: 1 },
      {
        id: 12,
        name: '完成',
        fieldType: 'checkbox',
        configJson: JSON.stringify({ checkbox: { checkedLabel: '是', uncheckedLabel: '否' } }),
      },
      { id: 13, name: '金额', fieldType: 'number' },
      { id: 14, name: '日期', fieldType: 'date' },
    ]
    const rows = [
      {
        id: 1,
        values: { 11: 'A', 12: '是', 13: '200', 14: '2026-03-25' },
        raw: {
          cells: [
            { fieldId: 12, valueText: 'true' },
            { fieldId: 13, valueText: '200' },
          ],
        },
      },
      {
        id: 2,
        values: { 11: 'B', 12: '否', 13: '100', 14: '' },
        raw: {
          cells: [
            { fieldId: 12, valueText: 'false' },
            { fieldId: 13, valueText: '100' },
          ],
        },
      },
    ]

    const presentation = buildDashboardPresentation(rows, fields, {
      dashboardDimensionFieldId: 11,
      dashboardMetricFieldId: 13,
      dashboardAggregation: 'sum',
    })

    expect(presentation.kpis.find(item => item.key === 'visible')?.value).toBe(2)
    expect(presentation.kpis.find(item => item.key === 'doneRate')?.value).toBe(50)
    expect(presentation.latestRows).toHaveLength(2)
    expect(presentation.chart.values[0]).toBe(200)
  })

  it('counts field usage across view configs', () => {
    const fields = [
      { id: 11, name: '名称' },
      { id: 12, name: '状态' },
      { id: 13, name: '负责人' },
    ]
    const views = [
      {
        id: 1,
        configJson: JSON.stringify({
          visibleFieldIds: [11, 12],
          frozenFieldId: 11,
          groupFieldId: 12,
          filters: [{ fieldId: 12, operator: 'equals', value: '进行中' }],
          sorts: [{ fieldId: 11, direction: 'asc' }],
        }),
      },
      {
        id: 2,
        configJson: JSON.stringify({
          visibleFieldIds: [11, 13],
          kanbanFieldId: 12,
          calendarFieldId: 13,
          galleryTitleFieldId: 11,
          chartDimensionFieldId: 12,
          chartMetricFieldId: 13,
          dashboardDimensionFieldId: 11,
          dashboardMetricFieldId: 13,
          formFieldIds: [11, 13],
          sorts: [{ fieldId: 13, direction: 'desc' }],
        }),
      },
    ]

    const usageMap = buildFieldUsageMap(fields, views)

    expect(usageMap[11]).toBe(2)
    expect(usageMap[12]).toBe(2)
    expect(usageMap[13]).toBe(1)
  })

  it('describes checkbox and system field config summary', () => {
    expect(
      stringifyFieldConfigSummary({
        fieldType: 'checkbox',
        configJson: JSON.stringify({ checkbox: { checkedLabel: '启用', uncheckedLabel: '停用' } }),
      })
    ).toBe('启用 / 停用')

    expect(
      stringifyFieldConfigSummary({
        fieldType: 'created_at',
        configJson: JSON.stringify({ system: { source: 'created_at', readonly: true } }),
      })
    ).toBe('系统创建时间')

    expect(
      stringifyFieldConfigSummary({
        fieldType: 'attachment',
        configJson: JSON.stringify({ attachment: { maxCount: 8 } }),
      })
    ).toBe('最多 8 个文件')

    expect(
      stringifyFieldConfigSummary({
        fieldType: 'multi_select',
        configJson: JSON.stringify({
          select: {
            options: [
              { label: '高优先级', value: 'high' },
              { label: '后端', value: 'backend' },
            ],
          },
        }),
      })
    ).toBe('高优先级 / 后端')
  })
})
