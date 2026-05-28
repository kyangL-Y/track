import { ref } from 'vue'
import { describe, expect, it } from 'vitest'
import { useSmartTableFiltering } from '../useSmartTableFiltering'

function createFiltering(options = {}) {
  const { records = [] } = options
  const gridRows = Object.prototype.hasOwnProperty.call(options, 'gridRows') ? options.gridRows : []
  const tableData = { records }

  if (Object.prototype.hasOwnProperty.call(options, 'fields')) {
    tableData.fields = options.fields
  }

  return useSmartTableFiltering(ref(tableData), ref(gridRows))
}

describe('useSmartTableFiltering', () => {
  it('returns empty grid data when gridData is undefined', () => {
    const filtering = createFiltering({ gridRows: undefined })

    filtering.searchKeyword.value = '关键字'
    filtering.applyFilters({
      logic: 'AND',
      filters: [{ field: 'name', operator: 'contains', value: 'foo' }],
    })
    filtering.applySorts([{ field: 'name', direction: 'asc' }])

    expect(filtering.filteredGridData.value).toEqual([])
  })

  it('treats 0 and false as not empty values', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, value: 0 },
        { id: 2, value: false },
        { id: 3, value: '' },
        { id: 4, value: null },
        { id: 5, value: undefined },
        { id: 6, value: 'text' },
      ],
    })

    filtering.applyFilters({
      logic: 'AND',
      filters: [{ field: 'value', operator: 'is_not_empty', value: '' }],
    })

    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1, 2, 6])
  })

  it('groups falsy values without collapsing them into empty group', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, category: 0 },
        { id: 2, category: false },
        { id: 3, category: '' },
        { id: 4, category: null },
      ],
    })

    filtering.setGroupBy('category')

    const groups = filtering.groupedGridData.value

    expect(Object.keys(groups)).toEqual(expect.arrayContaining(['0', 'false', '(空)']))
    expect(groups['0'].map(row => row.id)).toEqual([1])
    expect(groups.false.map(row => row.id)).toEqual([2])
    expect(groups['(空)'].map(row => row.id)).toEqual([3, 4])
  })

  it('clears invalid group field instead of collapsing rows into empty group', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, category: '进行中' },
        { id: 2, category: '' },
      ],
    })

    filtering.setGroupBy('not_exists')

    expect(filtering.groupByField.value).toBeNull()
    expect(filtering.groupedGridData.value).toBeNull()
  })

  it('still groups empty values when field exists', () => {
    const filtering = createFiltering({
      fields: [{ fieldKey: 'category', name: '分类' }],
      gridRows: [
        { id: 1, category: '' },
        { id: 2, category: null },
      ],
    })

    filtering.setGroupBy('category')

    expect(filtering.groupByField.value).toBe('category')
    expect(filtering.groupedGridData.value['(空)'].map(row => row.id)).toEqual([1, 2])
  })

  it('keeps 0 out of ungrouped records bucket', () => {
    const filtering = createFiltering({
      records: [
        { id: 'r1', data: { field_status: 0 } },
        { id: 'r2', data: { field_status: 1 } },
        { id: 'r3', data: { field_status: null } },
      ],
      gridRows: [],
    })

    filtering.groupedViewField.value = 'field_status'

    const groups = filtering.groupedRecords.value
    const zeroGroup = groups.find(group => group.key === '0')
    const ungrouped = groups.find(group => group.key === '未分组')

    expect(zeroGroup.records.map(record => record.id)).toEqual(['r1'])
    expect(ungrouped.records.map(record => record.id)).toEqual(['r3'])
  })

  it('returns empty grouped records when grouped view field is invalid', () => {
    const filtering = createFiltering({
      records: [
        { id: 'r1', data: { field_status: 0 } },
        { id: 'r2', data: { field_status: 1 } },
      ],
      fields: [{ fieldKey: 'field_status', name: '状态' }],
      gridRows: [],
    })

    filtering.groupedViewField.value = 'not_exists'

    expect(filtering.groupedRecords.value).toEqual([])
  })

  it('fails closed when filter operator is unknown', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, name: 'alpha' },
        { id: 2, name: 'beta' },
      ],
    })

    filtering.applyFilters({
      logic: 'AND',
      filters: [{ field: 'name', operator: 'unknown_operator', value: 'alpha' }],
    })

    expect(filtering.filteredGridData.value).toEqual([])
  })

  it('does not let unknown operator widen OR filter results', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, status: 'open' },
        { id: 2, status: 'closed' },
        { id: 3, status: 'pending' },
      ],
    })

    filtering.applyFilters({
      logic: 'OR',
      filters: [
        { field: 'status', operator: 'unknown_operator', value: 'whatever' },
        { field: 'status', operator: 'equals', value: 'open' },
      ],
    })

    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1])
  })

  it('treats missing filter config as clearing filters', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, status: 'open' },
        { id: 2, status: 'closed' },
      ],
    })

    filtering.applyFilters({
      logic: 'AND',
      filters: [{ field: 'status', operator: 'equals', value: 'open' }],
    })
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1])

    expect(() => filtering.applyFilters()).not.toThrow()
    expect(filtering.activeFilters.value).toEqual([])
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1, 2])

    expect(() => filtering.applyFilters({})).not.toThrow()
    expect(filtering.activeFilters.value).toEqual([])
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1, 2])
  })

  it('treats non-array filters as empty filters', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, status: 'open' },
        { id: 2, status: 'closed' },
      ],
    })

    const invalidConfigs = [
      { logic: 'AND', filters: null },
      { logic: 'OR', filters: {} },
      { logic: 'AND', filters: 'bad' },
    ]

    invalidConfigs.forEach(config => {
      expect(() => filtering.applyFilters(config)).not.toThrow()
      expect(filtering.activeFilters.value).toEqual([])
      expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1, 2])
    })
  })

  it('falls back to AND when filter logic is invalid', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, status: 'open', priority: 'high' },
        { id: 2, status: 'open', priority: 'low' },
        { id: 3, status: 'closed', priority: 'high' },
      ],
    })

    filtering.applyFilters({
      logic: 'INVALID',
      filters: [
        { field: 'status', operator: 'equals', value: 'open' },
        { field: 'priority', operator: 'equals', value: 'high' },
      ],
    })

    expect(filtering.activeFilters.value[0].logic).toBe('AND')
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1])
  })

  it('drops invalid filter items before applying filters', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, status: 'open' },
        { id: 2, status: 'closed' },
      ],
    })

    filtering.applyFilters({
      logic: 'OR',
      filters: [
        { operator: 'equals', value: 'open' },
        { field: 'status', value: 'open' },
        { field: 'status', operator: 'equals', value: 'open' },
      ],
    })

    expect(filtering.activeFilters.value).toEqual([
      { field: 'status', operator: 'equals', value: 'open', logic: 'OR' },
    ])
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1])
  })

  it('treats missing sort config as clearing sorts', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, name: 'beta' },
        { id: 2, name: 'alpha' },
      ],
    })

    filtering.applySorts([{ field: 'name', direction: 'asc' }])
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([2, 1])

    expect(() => filtering.applySorts()).not.toThrow()
    expect(filtering.activeSorts.value).toEqual([])
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1, 2])
  })

  it('treats non-array sorts as empty sorts', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, name: 'beta' },
        { id: 2, name: 'alpha' },
      ],
    })

    ;[null, {}, 'bad'].forEach(sorts => {
      expect(() => filtering.applySorts(sorts)).not.toThrow()
      expect(filtering.activeSorts.value).toEqual([])
      expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([1, 2])
    })
  })

  it('drops invalid sort items before applying sorts', () => {
    const filtering = createFiltering({
      gridRows: [
        { id: 1, name: 'beta' },
        { id: 2, name: 'alpha' },
        { id: 3, name: 'gamma' },
      ],
    })

    filtering.applySorts([
      { direction: 'asc' },
      { field: '', direction: 'asc' },
      { field: 'name', direction: 'invalid' },
      { field: 'name', direction: 'desc' },
    ])

    expect(filtering.activeSorts.value).toEqual([{ field: 'name', direction: 'desc' }])
    expect(filtering.filteredGridData.value.map(row => row.id)).toEqual([3, 1, 2])
  })
})
