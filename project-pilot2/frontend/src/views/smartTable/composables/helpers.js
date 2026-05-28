/**
 * Stateless helper functions for SmartTable display.
 */

export function getFieldIcon(fieldType) {
  const map = {
    text: 'icon-text',
    textarea: 'icon-file',
    number: 'icon-hash',
    currency: 'icon-dollar',
    percent: 'icon-percent',
    select: 'icon-list',
    multi_select: 'icon-tag',
    checkbox: 'icon-tick',
    date: 'icon-calendar',
    datetime: 'icon-calendar',
    url: 'icon-link',
    email: 'icon-email',
    phone: 'icon-phone',
    rating: 'icon-star',
    progress: 'icon-chart',
    person: 'icon-user',
    attachment: 'icon-attachment',
    formula: 'icon-hash',
  }
  return map[fieldType] || 'icon-text'
}

export function getFieldTypeLabel(fieldType) {
  const map = {
    text: '文本',
    textarea: '多行文本',
    number: '数字',
    currency: '货币',
    percent: '百分比',
    select: '单选',
    multi_select: '多选',
    checkbox: '复选',
    date: '日期',
    datetime: '日期时间',
    url: '链接',
    email: '邮箱',
    phone: '电话',
    rating: '评分',
    progress: '进度',
    person: '人员',
    attachment: '附件',
    formula: '公式',
  }
  return map[fieldType] || fieldType
}

export function getFieldDisplayValue(field, value) {
  if (value === null || value === undefined || value === '') return ''
  if (field.fieldType === 'formula') {
    if (typeof value === 'number')
      return Number.isInteger(value) ? value.toString() : value.toFixed(2)
    return String(value)
  }
  if (field.fieldType === 'select' && field.options?.options) {
    const opt = field.options.options.find(o => o.id === value)
    return opt ? opt.name : value
  }
  if (field.fieldType === 'checkbox') return value ? '是' : '否'
  if (field.fieldType === 'rating') return '★'.repeat(Number(value) || 0)
  if (field.fieldType === 'progress') return value + '%'
  if (field.fieldType === 'currency') return '¥' + value
  if (field.fieldType === 'percent') return value + '%'
  return String(value)
}

export function getRecordTitle(record) {
  return record.data?.field_title || record.data?.title || '无标题'
}

export function getRecordAccentColor(record, tableData) {
  const statusField = tableData?.fields?.find(f => f.fieldKey === 'field_status')
  if (!statusField?.options?.options) return '#6366f1'
  const opt = statusField.options.options.find(o => o.id === record.data?.field_status)
  return opt?.color || '#6366f1'
}

export function resolveGroupField(fields, preferredFieldKey, options = {}) {
  const normalizedFields = Array.isArray(fields)
    ? fields.filter(field => field && field.fieldKey)
    : []
  if (normalizedFields.length === 0) return null

  const { requireOptions = false, fallbackFieldKey = 'field_status' } = options
  const isCompatibleField = field => {
    if (!field) return false
    if (!requireOptions) return true
    return Array.isArray(field.options?.options) && field.options.options.length > 0
  }

  const findByFieldKey = fieldKey =>
    normalizedFields.find(field => field.fieldKey === fieldKey && isCompatibleField(field))

  return (
    findByFieldKey(preferredFieldKey) ||
    findByFieldKey(fallbackFieldKey) ||
    normalizedFields.find(isCompatibleField) ||
    null
  )
}

export const recordColors = [
  { name: '红', class: 'bg-red-50', value: 'red' },
  { name: '橙', class: 'bg-orange-50', value: 'orange' },
  { name: '黄', class: 'bg-yellow-50', value: 'yellow' },
  { name: '绿', class: 'bg-green-50', value: 'green' },
  { name: '青', class: 'bg-cyan-50', value: 'cyan' },
  { name: '蓝', class: 'bg-blue-50', value: 'blue' },
  { name: '紫', class: 'bg-purple-50', value: 'purple' },
  { name: '灰', class: 'bg-gray-50', value: 'gray' },
]

export const viewTypes = [
  { type: 'grid', label: '表格视图', icon: 'icon-table' },
  { type: 'kanban', label: '看板视图', icon: 'icon-kanban' },
  { type: 'grouped', label: '分组视图', icon: 'icon-group' },
  { type: 'gallery', label: '画廊视图', icon: 'icon-image' },
  { type: 'calendar', label: '日历视图', icon: 'icon-calendar' },
  { type: 'statistics', label: '统计视图', icon: 'icon-chart' },
  { type: 'dashboard', label: '仪表盘', icon: 'icon-dashboard' },
]

export function getRecordColorClass(record) {
  const color = record.color || record.data?.color
  if (!color) return ''
  return `bg-${color}-50`
}

export function exportData(tableData, filteredGridData) {
  if (!tableData?.records) return
  const fields = tableData.fields
  const records = filteredGridData

  let csv = fields.map(f => f.name).join(',') + '\n'
  records.forEach(record => {
    const row = fields
      .map(f => {
        const val = record[f.fieldKey] || ''
        return `"${String(val).replace(/"/g, '""')}"`
      })
      .join(',')
    csv += row + '\n'
  })

  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = `${tableData.table?.name || 'table'}_${new Date().toISOString().slice(0, 10)}.csv`
  link.click()
}
