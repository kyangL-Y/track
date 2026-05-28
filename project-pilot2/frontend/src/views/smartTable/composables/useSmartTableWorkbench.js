const VIEW_TYPE_LABELS = {
  grid: '表格视图',
  kanban: '看板视图',
  form: '表单视图',
  grouped: '分组视图',
  gallery: '画廊视图',
  calendar: '日历视图',
  statistics: '统计视图',
  dashboard: '仪表盘',
}

const toArray = value => (Array.isArray(value) ? value : [])

const formatCount = value => String(Number(value || 0))

const normalizeFieldKey = value => (typeof value === 'string' ? value.trim() : '')

const resolveFieldLabel = (fields, fieldKey) => {
  const normalizedFieldKey = normalizeFieldKey(fieldKey)
  if (!normalizedFieldKey) return '无分组'

  const matchedField = toArray(fields).find(
    field => field?.fieldKey === normalizedFieldKey || field?.name === normalizedFieldKey
  )

  return matchedField?.name || normalizedFieldKey
}

export function getSmartTableViewLabel(viewType) {
  return VIEW_TYPE_LABELS[viewType] || '数据视图'
}

export function buildWorkbenchSummary({
  table,
  currentView,
  fields,
  views,
  totalRecords,
  visibleRecords,
  activeFilters,
  activeSorts,
  groupByField,
  permissionRole,
  conditionalFormats,
}) {
  const safeFields = toArray(fields)
  const safeViews = toArray(views)
  const filterList = toArray(activeFilters)
  const sortList = toArray(activeSorts)
  const formatList = toArray(conditionalFormats)
  const total = Number(totalRecords || 0)
  const visible = Number(visibleRecords ?? total)
  const requiredCount = safeFields.filter(field => field?.required).length
  const optionFieldCount = safeFields.filter(field =>
    ['select', 'multi_select'].includes(field?.fieldType)
  ).length
  const description =
    table?.description?.trim() || '用统一的数据工作台管理视图、字段配置和记录编辑。'

  return {
    title: table?.name || '智能表格工作台',
    description,
    viewLabel: getSmartTableViewLabel(currentView?.viewType),
    permissionLabel: permissionRole === 'viewer' ? '仅查看' : '可编辑',
    metrics: [
      {
        key: 'records',
        label: visible !== total ? '当前记录' : '记录规模',
        value: formatCount(visible !== total ? visible : total),
        hint: visible !== total ? `已筛出 ${visible}/${total}` : `共 ${total} 条记录`,
      },
      {
        key: 'fields',
        label: '字段结构',
        value: formatCount(safeFields.length),
        hint:
          requiredCount > 0
            ? `${requiredCount} 个必填字段`
            : optionFieldCount > 0
              ? `${optionFieldCount} 个选项字段`
              : '支持灵活扩展字段',
      },
      {
        key: 'views',
        label: '视图配置',
        value: formatCount(safeViews.length),
        hint: currentView?.name || getSmartTableViewLabel(currentView?.viewType),
      },
    ],
    states: [
      {
        key: 'filters',
        label: '筛选',
        text: filterList.length ? `${filterList.length} 条规则` : '未启用',
        tone: filterList.length ? 'violet' : 'slate',
        active: Boolean(filterList.length),
      },
      {
        key: 'sorts',
        label: '排序',
        text: sortList.length ? `${sortList.length} 个条件` : '默认顺序',
        tone: sortList.length ? 'amber' : 'slate',
        active: Boolean(sortList.length),
      },
      {
        key: 'groups',
        label: '分组',
        text: groupByField ? resolveFieldLabel(safeFields, groupByField) : '无分组',
        tone: groupByField ? 'emerald' : 'slate',
        active: Boolean(groupByField),
      },
      {
        key: 'formats',
        label: '格式',
        text: formatList.length ? `${formatList.length} 条规则` : '未启用',
        tone: formatList.length ? 'rose' : 'slate',
        active: Boolean(formatList.length),
      },
    ],
  }
}

export function buildFieldPanelSummary(fields) {
  const safeFields = toArray(fields)
  const requiredCount = safeFields.filter(field => field?.required).length
  const selectFieldCount = safeFields.filter(field =>
    ['select', 'multi_select'].includes(field?.fieldType)
  ).length
  const formulaFieldCount = safeFields.filter(field => field?.fieldType === 'formula').length

  return {
    total: safeFields.length,
    requiredCount,
    selectFieldCount,
    formulaFieldCount,
    primaryFieldName: safeFields[0]?.name || '未设置',
  }
}
