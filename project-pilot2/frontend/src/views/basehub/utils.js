import dayjs from 'dayjs'
import { describeFieldConfig, resolveFieldDisplayValue } from './fieldMeta'

function stringifyStructuredValue(value) {
  if (Array.isArray(value)) {
    return value
      .map(item => stringifyStructuredValue(item))
      .filter(Boolean)
      .join(', ')
  }
  if (value && typeof value === 'object') {
    if (value.label) {
      return String(value.label)
    }
    return Object.entries(value)
      .map(([key, current]) => `${key}: ${stringifyStructuredValue(current)}`)
      .join(' | ')
  }
  return value == null ? '' : String(value)
}

function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;')
}

function cleanMentionToken(token) {
  return String(token || '').replace(/[.,!?;:，。！？；：、)\]}>"'`]+$/gu, '')
}

function buildMemberMentionMap(members = []) {
  const mentionMap = new Map()
  members.forEach(member => {
    ;[member?.nickname, member?.username]
      .map(value => String(value || '').trim())
      .filter(Boolean)
      .forEach(alias => {
        const normalized = alias.toLocaleLowerCase()
        if (!mentionMap.has(normalized) && member?.userId != null) {
          mentionMap.set(normalized, Number(member.userId))
        }
      })
  })
  return mentionMap
}

export function parseConfigJson(rawConfig) {
  if (!rawConfig) return {}
  if (typeof rawConfig === 'object') return rawConfig
  try {
    return JSON.parse(rawConfig)
  } catch {
    return {}
  }
}

export function resolveCellDisplay(cell) {
  if (!cell) return ''
  if (cell.valueText != null && cell.valueText !== '') {
    return String(cell.valueText)
  }
  if (!cell.valueJson) {
    return ''
  }
  try {
    return stringifyStructuredValue(JSON.parse(cell.valueJson))
  } catch {
    return String(cell.valueJson)
  }
}

export function getPrimaryField(fields = []) {
  return fields.find(field => Number(field.isPrimaryField) === 1) || fields[0] || null
}

function evaluateFormulaExpression(expression, valuesByKey) {
  if (!expression) return ''
  return expression.replace(
    /\{\{\s*([a-zA-Z0-9_]+)\s*\}\}/g,
    (_, fieldKey) => valuesByKey[fieldKey] || ''
  )
}

export function buildGridRows(fields = [], records = []) {
  return records.map(record => {
    const cellMap = new Map((record.cells || []).map(cell => [cell.fieldId, cell]))
    const values = {}
    const valuesByKey = {}

    fields.forEach(field => {
      const rawValue =
        resolveFieldDisplayValue(field, cellMap.get(field.id), record) ??
        resolveCellDisplay(cellMap.get(field.id))
      values[field.id] = rawValue
      valuesByKey[field.fieldKey] = rawValue
    })

    fields.forEach(field => {
      if (field.fieldType !== 'formula') return
      const config = parseConfigJson(field.configJson)
      const expression = config.formula?.expression || ''
      const formulaValue = evaluateFormulaExpression(expression, valuesByKey).trim()
      values[field.id] = formulaValue
      valuesByKey[field.fieldKey] = formulaValue
    })

    return {
      id: record.id,
      displayValue: record.displayValue || '',
      values,
      raw: record,
    }
  })
}

export function getFieldConfig(field) {
  return parseConfigJson(field?.configJson)
}

export function getSelectOptions(field) {
  return getFieldConfig(field).select?.options || []
}

export function isKanbanFieldSupported(field) {
  return field?.fieldType === 'select'
}

export function isCalendarFieldSupported(field) {
  return field?.fieldType === 'date'
}

export function resolveSelectOptionLabel(field, rawValue) {
  const value = String(rawValue ?? '')
  if (!value) return ''
  const matched = getSelectOptions(field).find(
    option => String(option?.value ?? option?.label ?? '') === value
  )
  return matched?.label || value
}

export function buildCommentThreads(comments = []) {
  const ordered = [...comments].sort((left, right) => {
    const leftTime = new Date(left.createdAt || 0).getTime()
    const rightTime = new Date(right.createdAt || 0).getTime()
    if (leftTime !== rightTime) {
      return leftTime - rightTime
    }
    return Number(left.id || 0) - Number(right.id || 0)
  })
  const topLevel = ordered.filter(comment => !comment.parentId)
  const replies = ordered.filter(comment => comment.parentId)

  return topLevel.map(comment => ({
    ...comment,
    replies: replies.filter(reply => Number(reply.parentId) === Number(comment.id)),
  }))
}

export function extractMentionUserIds(content, members = []) {
  if (!content) return []
  const mentionMap = buildMemberMentionMap(members)
  if (!mentionMap.size) return []

  const ids = []
  const regex = /(^|[\s([{'"“‘])@([^\s@]+)/gu
  let match = regex.exec(content)
  while (match) {
    const token = cleanMentionToken(match[2]).toLocaleLowerCase()
    const userId = mentionMap.get(token)
    if (userId != null && !ids.includes(userId)) {
      ids.push(userId)
    }
    match = regex.exec(content)
  }
  return ids
}

export function highlightCommentMentions(content) {
  const escaped = escapeHtml(content || '')
  return escaped.replace(/(^|[\s([{'"“‘])@([^\s@<]+)/gu, (matched, prefix, rawToken) => {
    const token = cleanMentionToken(rawToken)
    const suffix = rawToken.slice(token.length)
    if (!token) {
      return matched
    }
    return `${prefix}<span class="mention-token">@${token}</span>${suffix}`
  })
}

const TRUE_TOKENS = new Set(['true', '1', 'yes', 'checked', 'on', 'y', '是', '已勾选'])
const FALSE_TOKENS = new Set(['false', '0', 'no', 'unchecked', 'off', 'n', '否', '未勾选'])

function normalizeTextValue(value) {
  return String(value == null ? '' : value)
    .trim()
    .toLocaleLowerCase()
}

function getRowCell(row, fieldId) {
  const cells = row?.raw?.cells
  if (!Array.isArray(cells)) return null
  return cells.find(cell => Number(cell?.fieldId) === Number(fieldId)) || null
}

function parseStructuredTokens(rawValue) {
  if (!rawValue) return []
  try {
    const parsed = JSON.parse(rawValue)
    if (!Array.isArray(parsed)) return []
    const tokenSet = new Set()
    parsed.forEach(item => {
      if (item == null) return
      if (typeof item === 'object') {
        ;[item.value, item.label, item.recordId, item.id]
          .map(current => normalizeTextValue(current))
          .filter(Boolean)
          .forEach(token => tokenSet.add(token))
        return
      }
      const token = normalizeTextValue(item)
      if (token) tokenSet.add(token)
    })
    return Array.from(tokenSet)
  } catch {
    return []
  }
}

function parseDisplayTokens(rawValue) {
  const normalized = String(rawValue == null ? '' : rawValue).trim()
  if (!normalized) return []
  return normalized
    .split(',')
    .map(item => normalizeTextValue(item))
    .filter(Boolean)
}

function parseBooleanToken(rawValue, fieldConfig = {}) {
  const normalized = normalizeTextValue(rawValue)
  if (!normalized) return null
  if (TRUE_TOKENS.has(normalized)) return true
  if (FALSE_TOKENS.has(normalized)) return false

  const checkedLabel = normalizeTextValue(fieldConfig.checkbox?.checkedLabel)
  const uncheckedLabel = normalizeTextValue(fieldConfig.checkbox?.uncheckedLabel)
  if (checkedLabel && normalized === checkedLabel) return true
  if (uncheckedLabel && normalized === uncheckedLabel) return false
  return null
}

function resolveFieldCandidate(row, rule) {
  const fieldType = rule.fieldType
  const cell = getRowCell(row, rule.fieldId)
  const displayValue = row?.values?.[rule.fieldId]

  if (fieldType === 'multi_select' || fieldType === 'relation') {
    const structured = parseStructuredTokens(cell?.valueJson)
    if (structured.length) {
      return { kind: 'tokens', value: structured }
    }
    return { kind: 'tokens', value: parseDisplayTokens(displayValue) }
  }

  if (fieldType === 'checkbox') {
    return {
      kind: 'boolean',
      value: parseBooleanToken(cell?.valueText ?? displayValue, rule.fieldConfig),
    }
  }

  if (fieldType === 'number') {
    const numeric = Number(cell?.valueText ?? displayValue)
    return { kind: 'number', value: Number.isFinite(numeric) ? numeric : null }
  }

  if (fieldType === 'date') {
    const parsed = dayjs(cell?.valueText ?? displayValue)
    return parsed.isValid()
      ? { kind: 'date', value: parsed.valueOf(), text: parsed.format('YYYY-MM-DD') }
      : { kind: 'date', value: null, text: '' }
  }

  return { kind: 'text', value: normalizeTextValue(displayValue) }
}

function isCandidateEmpty(candidate) {
  switch (candidate.kind) {
    case 'tokens':
      return !candidate.value.length
    case 'boolean':
    case 'number':
    case 'date':
      return candidate.value == null
    case 'text':
    default:
      return !candidate.value
  }
}

function compareLocalizedText(leftValue, rightValue) {
  const left = String(leftValue == null ? '' : leftValue).trim()
  const right = String(rightValue == null ? '' : rightValue).trim()
  return left.localeCompare(right, 'zh-CN', { numeric: true, sensitivity: 'base' })
}

function compareNullablePrimitive(leftValue, rightValue) {
  if (leftValue == null && rightValue == null) return 0
  if (leftValue == null) return 1
  if (rightValue == null) return -1
  if (typeof leftValue === 'number' && typeof rightValue === 'number') {
    return leftValue - rightValue
  }
  return compareLocalizedText(leftValue, rightValue)
}

function normalizeFilterRule(rule, fieldMap) {
  const fieldId = Number(rule?.fieldId)
  const field = fieldMap.get(fieldId)
  if (!field) return null
  const operator = String(rule?.operator || 'contains')
  const supported = ['contains', 'equals', 'not_equals', 'empty', 'not_empty']
  if (!supported.includes(operator)) return null
  return {
    fieldId,
    operator,
    value: operator === 'empty' || operator === 'not_empty' ? '' : (rule?.value ?? ''),
    fieldType: String(field.fieldType || 'text'),
    fieldConfig: getFieldConfig(field),
  }
}

function normalizeSortRule(rule, fieldMap) {
  const fieldId = Number(rule?.fieldId)
  const field = fieldMap.get(fieldId)
  if (!field) return null
  const direction = String(rule?.direction || 'asc').toLowerCase() === 'desc' ? 'desc' : 'asc'
  return {
    fieldId,
    direction,
    fieldType: String(field.fieldType || 'text'),
    fieldConfig: getFieldConfig(field),
  }
}

function matchFilterRule(row, rule) {
  const candidate = resolveFieldCandidate(row, rule)
  const expected = normalizeTextValue(rule.value)

  switch (rule.operator) {
    case 'empty':
      return isCandidateEmpty(candidate)
    case 'not_empty':
      return !isCandidateEmpty(candidate)
    case 'contains':
      if (!expected) return true
      if (candidate.kind === 'tokens') {
        return candidate.value.some(item => item.includes(expected))
      }
      if (candidate.kind === 'boolean') {
        const boolText = candidate.value == null ? '' : candidate.value ? 'true' : 'false'
        return boolText.includes(expected)
      }
      if (candidate.kind === 'number') {
        return String(candidate.value == null ? '' : candidate.value).includes(expected)
      }
      if (candidate.kind === 'date') {
        return String(candidate.text || '')
          .toLocaleLowerCase()
          .includes(expected)
      }
      return candidate.value.includes(expected)
    case 'equals':
    case 'not_equals': {
      let matched = false
      if (candidate.kind === 'tokens') {
        matched = expected ? candidate.value.includes(expected) : !candidate.value.length
      } else if (candidate.kind === 'boolean') {
        const expectedBoolean = parseBooleanToken(rule.value, rule.fieldConfig)
        if (expectedBoolean == null) {
          const boolText = candidate.value == null ? '' : candidate.value ? 'true' : 'false'
          matched = boolText === expected
        } else {
          matched = candidate.value === expectedBoolean
        }
      } else if (candidate.kind === 'number') {
        const expectedNumber = Number(rule.value)
        matched = Number.isFinite(expectedNumber)
          ? candidate.value != null && candidate.value === expectedNumber
          : String(candidate.value == null ? '' : candidate.value) === String(rule.value ?? '')
      } else if (candidate.kind === 'date') {
        const expectedDate = dayjs(rule.value)
        matched = expectedDate.isValid()
          ? candidate.value != null && candidate.value === expectedDate.valueOf()
          : normalizeTextValue(candidate.text || '') === expected
      } else {
        matched = candidate.value === expected
      }
      return rule.operator === 'equals' ? matched : !matched
    }
    default:
      return true
  }
}

function resolveSortCandidate(row, rule) {
  const candidate = resolveFieldCandidate(row, rule)
  if (candidate.kind === 'boolean') {
    return candidate.value == null ? null : candidate.value ? 1 : 0
  }
  if (candidate.kind === 'date') {
    return candidate.value
  }
  if (candidate.kind === 'tokens') {
    return candidate.value.join(', ')
  }
  return candidate.value
}

function sortRows(rows, sorts) {
  if (!sorts.length) return rows
  return [...rows].sort((left, right) => {
    for (const rule of sorts) {
      const result = compareNullablePrimitive(
        resolveSortCandidate(left, rule),
        resolveSortCandidate(right, rule)
      )
      if (result !== 0) {
        return rule.direction === 'desc' ? -result : result
      }
    }
    return Number(left?.id || 0) - Number(right?.id || 0)
  })
}

export function applyViewPresentation(rows = [], fields = [], rawConfig = {}) {
  const config = parseConfigJson(rawConfig)
  const fieldMap = new Map((fields || []).map(field => [Number(field.id), field]))
  const fieldIds = new Set(fieldMap.keys())
  const filters = Array.isArray(config.filters)
    ? config.filters.map(rule => normalizeFilterRule(rule, fieldMap)).filter(Boolean)
    : []
  const sorts = Array.isArray(config.sorts)
    ? config.sorts.map(rule => normalizeSortRule(rule, fieldMap)).filter(Boolean)
    : []
  const groupFieldId = fieldIds.has(Number(config.groupFieldId))
    ? Number(config.groupFieldId)
    : null
  const groupField = fields.find(field => Number(field.id) === groupFieldId) || null

  const filteredRows = rows.filter(row => filters.every(rule => matchFilterRule(row, rule)))
  const sortedRows = sortRows(filteredRows, sorts)

  if (!groupFieldId) {
    return {
      rows: sortedRows,
      groups: [],
      filters,
      sorts,
      groupFieldId: null,
      groupFieldName: '',
      totalRows: rows.length,
      visibleRows: sortedRows.length,
    }
  }

  const groupedMap = new Map()
  sortedRows.forEach(row => {
    const rawLabel = row?.values?.[groupFieldId]
    const label = String(rawLabel == null || rawLabel === '' ? '未分组' : rawLabel)
    if (!groupedMap.has(label)) {
      groupedMap.set(label, [])
    }
    groupedMap.get(label).push(row)
  })

  return {
    rows: sortedRows,
    groups: Array.from(groupedMap.entries()).map(([label, groupRows]) => ({
      key: label,
      label,
      rows: groupRows,
      count: groupRows.length,
    })),
    filters,
    sorts,
    groupFieldId,
    groupFieldName: groupField?.name || '',
    totalRows: rows.length,
    visibleRows: sortedRows.length,
  }
}

export function buildKanbanPresentation(rows = [], fields = [], rawConfig = {}) {
  const config = parseConfigJson(rawConfig)
  const basePresentation = applyViewPresentation(rows, fields, {
    filters: config.filters,
    sorts: config.sorts,
  })
  const kanbanFieldId = Number(config.kanbanFieldId)
  const kanbanField =
    fields.find(field => Number(field.id) === kanbanFieldId && isKanbanFieldSupported(field)) ||
    null

  if (!kanbanField) {
    return {
      rows: basePresentation.rows,
      lanes: [],
      filters: basePresentation.filters,
      sorts: basePresentation.sorts,
      kanbanFieldId: null,
      kanbanFieldKey: '',
      kanbanFieldName: '',
      totalRows: rows.length,
      visibleRows: basePresentation.visibleRows,
    }
  }

  const laneMap = new Map()
  getSelectOptions(kanbanField).forEach(option => {
    const value = String(option?.value ?? option?.label ?? '')
    laneMap.set(value, {
      key: `option:${value}`,
      value,
      label: option?.label || value || '未命名选项',
      rows: [],
      count: 0,
    })
  })
  laneMap.set('', {
    key: 'option:__empty__',
    value: '',
    label: '未设置',
    rows: [],
    count: 0,
  })

  basePresentation.rows.forEach(row => {
    const laneValue = String(row?.values?.[kanbanField.id] ?? '')
    if (!laneMap.has(laneValue)) {
      laneMap.set(laneValue, {
        key: `option:${laneValue}`,
        value: laneValue,
        label: resolveSelectOptionLabel(kanbanField, laneValue) || laneValue || '未设置',
        rows: [],
        count: 0,
      })
    }
    const lane = laneMap.get(laneValue)
    lane.rows.push(row)
    lane.count += 1
  })

  return {
    rows: basePresentation.rows,
    lanes: Array.from(laneMap.values()),
    filters: basePresentation.filters,
    sorts: basePresentation.sorts,
    kanbanFieldId: kanbanField.id,
    kanbanFieldKey: kanbanField.fieldKey || '',
    kanbanFieldName: kanbanField.name || '',
    totalRows: rows.length,
    visibleRows: basePresentation.visibleRows,
  }
}

function normalizeCalendarDateValue(rawValue) {
  const value = String(rawValue == null ? '' : rawValue).trim()
  if (!value) return ''
  const parsed = dayjs(value)
  return parsed.isValid() ? parsed.format('YYYY-MM-DD') : ''
}

export function buildCalendarPresentation(rows = [], fields = [], rawConfig = {}) {
  const config = parseConfigJson(rawConfig)
  const basePresentation = applyViewPresentation(rows, fields, {
    filters: config.filters,
    sorts: config.sorts,
  })
  const calendarFieldId = Number(config.calendarFieldId)
  const calendarField =
    fields.find(field => Number(field.id) === calendarFieldId && isCalendarFieldSupported(field)) ||
    null
  const primaryField = getPrimaryField(fields)

  if (!calendarField) {
    return {
      rows: basePresentation.rows,
      events: [],
      eventRowIds: [],
      unscheduledRows: basePresentation.rows,
      filters: basePresentation.filters,
      sorts: basePresentation.sorts,
      calendarFieldId: null,
      calendarFieldKey: '',
      calendarFieldName: '',
      totalRows: rows.length,
      visibleRows: basePresentation.visibleRows,
      scheduledRows: 0,
      unscheduledCount: basePresentation.visibleRows,
    }
  }

  const events = []
  const eventRowIds = []
  basePresentation.rows.forEach(row => {
    const start = normalizeCalendarDateValue(row?.values?.[calendarField.id])
    if (!start) return
    events.push({
      id: String(row.id),
      title: row.displayValue || row?.values?.[primaryField?.id] || `记录 #${row.id}`,
      start,
      allDay: true,
      extendedProps: {
        rowId: row.id,
        dateValue: start,
      },
    })
    eventRowIds.push(Number(row.id))
  })

  const eventRowIdSet = new Set(eventRowIds)
  const unscheduledRows = basePresentation.rows.filter(row => !eventRowIdSet.has(Number(row.id)))

  return {
    rows: basePresentation.rows,
    events,
    eventRowIds,
    unscheduledRows,
    filters: basePresentation.filters,
    sorts: basePresentation.sorts,
    calendarFieldId: calendarField.id,
    calendarFieldKey: calendarField.fieldKey || '',
    calendarFieldName: calendarField.name || '',
    totalRows: rows.length,
    visibleRows: basePresentation.visibleRows,
    scheduledRows: events.length,
    unscheduledCount: unscheduledRows.length,
  }
}

function findFieldById(fields = [], fieldId) {
  const normalizedId = Number(fieldId)
  if (!normalizedId) return null
  return fields.find(field => Number(field.id) === normalizedId) || null
}

function getRowCellRawValue(row, fieldId) {
  const cell = getRowCell(row, fieldId)
  if (!cell) return null
  if (cell.valueText != null && cell.valueText !== '') {
    return cell.valueText
  }
  if (cell.valueJson != null && cell.valueJson !== '') {
    return cell.valueJson
  }
  return null
}

function normalizeNumberValue(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

function resolveMetricValue(row, fieldId) {
  if (!fieldId) return null
  const rawValue = row?.values?.[fieldId]
  const fromDisplay = normalizeNumberValue(rawValue)
  if (fromDisplay != null) {
    return fromDisplay
  }
  return normalizeNumberValue(getRowCellRawValue(row, fieldId))
}

function aggregateMetricValues(values, aggregation) {
  const validValues = values.filter(value => Number.isFinite(value))
  if (!validValues.length) return 0
  if (aggregation === 'avg') {
    return validValues.reduce((total, value) => total + value, 0) / validValues.length
  }
  if (aggregation === 'max') {
    return Math.max(...validValues)
  }
  if (aggregation === 'min') {
    return Math.min(...validValues)
  }
  return validValues.reduce((total, value) => total + value, 0)
}

function resolveGroupLabel(value) {
  if (Array.isArray(value)) {
    const labels = value
      .map(item => {
        if (item && typeof item === 'object') {
          return item.label || item.value || item.recordId
        }
        return item
      })
      .map(item => String(item == null ? '' : item).trim())
      .filter(Boolean)
    return labels.join(', ') || '未设置'
  }
  const normalized = String(value == null ? '' : value).trim()
  return normalized || '未设置'
}

function resolveChartPointValue(groupRows, aggregation, metricFieldId) {
  if (aggregation === 'count' || !metricFieldId) {
    return groupRows.length
  }
  const metricValues = groupRows.map(row => resolveMetricValue(row, metricFieldId))
  return aggregateMetricValues(metricValues, aggregation)
}

function resolveAttachmentCover(row, fieldId) {
  if (!fieldId) return null
  const cell = getRowCell(row, fieldId)
  if (!cell?.valueJson) return null
  try {
    const items = JSON.parse(cell.valueJson)
    if (!Array.isArray(items) || !items.length) return null
    const first = items[0]
    if (!first || typeof first !== 'object') return null
    return {
      url: first.url || first.fileUrl || first.previewUrl || '',
      name: first.fileName || first.name || '附件',
      count: items.length,
    }
  } catch {
    return null
  }
}

export function buildGalleryPresentation(rows = [], fields = [], rawConfig = {}) {
  const config = parseConfigJson(rawConfig)
  const basePresentation = applyViewPresentation(rows, fields, {
    filters: config.filters,
    sorts: config.sorts,
  })
  const primaryField = getPrimaryField(fields)
  const titleField = findFieldById(fields, config.galleryTitleFieldId) || primaryField
  const subtitleField = findFieldById(fields, config.gallerySubtitleFieldId)
  const coverField =
    fields.find(
      field =>
        Number(field.id) === Number(config.galleryCoverFieldId) && field.fieldType === 'attachment'
    ) || null

  const cards = basePresentation.rows.map(row => {
    const title = titleField
      ? resolveGroupLabel(row?.values?.[titleField.id])
      : row.displayValue || `记录 #${row.id}`
    const subtitle = subtitleField ? resolveGroupLabel(row?.values?.[subtitleField.id]) : ''
    const cover = coverField ? resolveAttachmentCover(row, coverField.id) : null
    return {
      rowId: row.id,
      row,
      title,
      subtitle,
      cover,
    }
  })

  return {
    rows: basePresentation.rows,
    cards,
    titleFieldId: titleField?.id || null,
    titleFieldName: titleField?.name || '',
    subtitleFieldId: subtitleField?.id || null,
    subtitleFieldName: subtitleField?.name || '',
    coverFieldId: coverField?.id || null,
    coverFieldName: coverField?.name || '',
    filters: basePresentation.filters,
    sorts: basePresentation.sorts,
    totalRows: rows.length,
    visibleRows: basePresentation.visibleRows,
  }
}

export function buildChartPresentation(rows = [], fields = [], rawConfig = {}) {
  const config = parseConfigJson(rawConfig)
  const basePresentation = applyViewPresentation(rows, fields, {
    filters: config.filters,
    sorts: config.sorts,
  })
  const primaryField = getPrimaryField(fields)
  const dimensionField = findFieldById(fields, config.chartDimensionFieldId) || primaryField
  const metricFieldCandidate = findFieldById(fields, config.chartMetricFieldId)
  const metricField =
    metricFieldCandidate && metricFieldCandidate.fieldType === 'number'
      ? metricFieldCandidate
      : null
  const aggregation = ['count', 'sum', 'avg', 'max', 'min'].includes(
    String(config.chartAggregation)
  )
    ? String(config.chartAggregation)
    : 'count'
  const chartType = ['bar', 'line', 'pie', 'doughnut'].includes(String(config.chartType))
    ? String(config.chartType)
    : 'bar'

  const groupedMap = new Map()
  basePresentation.rows.forEach(row => {
    const label = dimensionField ? resolveGroupLabel(row?.values?.[dimensionField.id]) : '全部记录'
    if (!groupedMap.has(label)) {
      groupedMap.set(label, [])
    }
    groupedMap.get(label).push(row)
  })

  const points = Array.from(groupedMap.entries()).map(([label, groupRows]) => ({
    label,
    value: resolveChartPointValue(groupRows, aggregation, metricField?.id || null),
    count: groupRows.length,
    rowIds: groupRows.map(row => Number(row.id)),
  }))

  const sortedPoints = points.sort(
    (left, right) =>
      right.value - left.value ||
      right.count - left.count ||
      left.label.localeCompare(right.label, 'zh-CN')
  )

  return {
    rows: basePresentation.rows,
    points: sortedPoints,
    labels: sortedPoints.map(point => point.label),
    values: sortedPoints.map(point => point.value),
    chartType,
    aggregation,
    dimensionFieldId: dimensionField?.id || null,
    dimensionFieldName: dimensionField?.name || '',
    metricFieldId: metricField?.id || null,
    metricFieldName: metricField?.name || '',
    filters: basePresentation.filters,
    sorts: basePresentation.sorts,
    totalRows: rows.length,
    visibleRows: basePresentation.visibleRows,
  }
}

export function buildDashboardPresentation(rows = [], fields = [], rawConfig = {}) {
  const config = parseConfigJson(rawConfig)
  const basePresentation = applyViewPresentation(rows, fields, {
    filters: config.filters,
    sorts: config.sorts,
  })

  const chartPresentation = buildChartPresentation(basePresentation.rows, fields, {
    chartType: config.dashboardChartType || config.chartType || 'bar',
    chartAggregation: config.dashboardAggregation || 'count',
    chartDimensionFieldId: config.dashboardDimensionFieldId,
    chartMetricFieldId: config.dashboardMetricFieldId,
  })

  const checkboxField = fields.find(field => field.fieldType === 'checkbox') || null
  const numberField = fields.find(field => field.fieldType === 'number') || null
  const dateField = fields.find(field => field.fieldType === 'date') || null

  const doneCount = checkboxField
    ? basePresentation.rows.filter(row => {
        const candidate = resolveFieldCandidate(row, {
          fieldId: checkboxField.id,
          fieldType: 'checkbox',
          fieldConfig: getFieldConfig(checkboxField),
        })
        return candidate.value === true
      }).length
    : 0
  const doneRate = basePresentation.visibleRows
    ? Math.round((doneCount / basePresentation.visibleRows) * 100)
    : 0

  const metricSum = numberField
    ? basePresentation.rows.reduce(
        (total, row) => total + (resolveMetricValue(row, numberField.id) || 0),
        0
      )
    : 0

  const scheduledCount = dateField
    ? basePresentation.rows.filter(row => {
        const value = row?.values?.[dateField.id]
        return Boolean(String(value == null ? '' : value).trim())
      }).length
    : 0

  const kpis = [
    { key: 'visible', label: '当前记录', value: basePresentation.visibleRows, suffix: '条' },
    {
      key: 'doneRate',
      label: checkboxField ? `${checkboxField.name}达成率` : '达成率',
      value: doneRate,
      suffix: '%',
    },
    {
      key: 'metricSum',
      label: numberField ? `${numberField.name}汇总` : '数值汇总',
      value: Number(metricSum.toFixed(2)),
      suffix: '',
    },
    {
      key: 'scheduled',
      label: dateField ? `${dateField.name}已排期` : '已排期',
      value: scheduledCount,
      suffix: '条',
    },
  ]

  const latestRows = [...basePresentation.rows]
    .sort((left, right) => Number(right.id || 0) - Number(left.id || 0))
    .slice(0, 5)

  return {
    rows: basePresentation.rows,
    kpis,
    chart: chartPresentation,
    latestRows,
    filters: basePresentation.filters,
    sorts: basePresentation.sorts,
    totalRows: rows.length,
    visibleRows: basePresentation.visibleRows,
  }
}

export function buildFieldUsageMap(fields = [], views = []) {
  const validFieldIds = new Set((fields || []).map(field => Number(field.id)).filter(Boolean))
  const usageMap = {}
  validFieldIds.forEach(fieldId => {
    usageMap[fieldId] = 0
  })
  ;(views || []).forEach(view => {
    const config = parseConfigJson(view?.configJson)
    const referencedFieldIds = new Set()
    ;(config.visibleFieldIds || []).forEach(fieldId => referencedFieldIds.add(Number(fieldId)))
    ;[
      config.frozenFieldId,
      config.groupFieldId,
      config.kanbanFieldId,
      config.calendarFieldId,
    ].forEach(fieldId => {
      if (fieldId != null) {
        referencedFieldIds.add(Number(fieldId))
      }
    })
    ;[
      config.galleryTitleFieldId,
      config.gallerySubtitleFieldId,
      config.galleryCoverFieldId,
      config.chartDimensionFieldId,
      config.chartMetricFieldId,
      config.dashboardDimensionFieldId,
      config.dashboardMetricFieldId,
    ].forEach(fieldId => {
      if (fieldId != null) {
        referencedFieldIds.add(Number(fieldId))
      }
    })
    ;(config.formFieldIds || []).forEach(fieldId => referencedFieldIds.add(Number(fieldId)))
    ;(config.filters || []).forEach(rule => referencedFieldIds.add(Number(rule?.fieldId)))
    ;(config.sorts || []).forEach(rule => referencedFieldIds.add(Number(rule?.fieldId)))

    referencedFieldIds.forEach(fieldId => {
      if (validFieldIds.has(fieldId)) {
        usageMap[fieldId] = (usageMap[fieldId] || 0) + 1
      }
    })
  })

  return usageMap
}

export function stringifyFieldConfigSummary(field) {
  const config = getFieldConfig(field)
  switch (field?.fieldType) {
    case 'select':
    case 'multi_select':
      return (config.select?.options || [])
        .map(option => option.label || option.value)
        .filter(Boolean)
        .join(' / ')
    case 'relation':
      return config.relation?.targetTableId
        ? `关联表 #${config.relation.targetTableId}`
        : '待配置关联表'
    case 'formula':
      return config.formula?.expression || '待配置公式'
    case 'date':
      return config.date?.format || 'YYYY-MM-DD'
    case 'number':
      return `精度 ${config.number?.precision ?? 0}`
    default:
      return describeFieldConfig(field) || field?.description || ''
  }
}
