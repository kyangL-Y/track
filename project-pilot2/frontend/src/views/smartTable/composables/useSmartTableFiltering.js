import { ref, computed } from 'vue'

export function useSmartTableFiltering(tableData, gridData) {
  const searchKeyword = ref('')
  const activeFilters = ref([])
  const activeSorts = ref([])
  const groupByField = ref(null)
  const collapsedGroups = ref(new Set())
  const showFilterPanel = ref(false)
  const showSortPanel = ref(false)
  const showGroupPanel = ref(false)
  const groupedViewField = ref('field_status')
  const conditionalFormats = ref([])
  const showCondFormatPanel = ref(false)

  function normalizeFieldKey(fieldKey) {
    if (typeof fieldKey !== 'string') return null
    const normalizedFieldKey = fieldKey.trim()
    return normalizedFieldKey === '' ? null : normalizedFieldKey
  }

  function hasFieldKey(target, fieldKey) {
    return (
      !!target &&
      typeof target === 'object' &&
      Object.prototype.hasOwnProperty.call(target, fieldKey)
    )
  }

  function hasDeclaredField(fieldKey) {
    return (
      Array.isArray(tableData.value?.fields) &&
      tableData.value.fields.some(field => field?.fieldKey === fieldKey)
    )
  }

  function hasGridField(fieldKey) {
    return Array.isArray(gridData.value) && gridData.value.some(row => hasFieldKey(row, fieldKey))
  }

  function hasRecordField(fieldKey) {
    return (
      Array.isArray(tableData.value?.records) &&
      tableData.value.records.some(record => hasFieldKey(record?.data, fieldKey))
    )
  }

  function isValidGridGroupField(fieldKey) {
    const normalizedFieldKey = normalizeFieldKey(fieldKey)
    return (
      !!normalizedFieldKey &&
      (hasDeclaredField(normalizedFieldKey) || hasGridField(normalizedFieldKey))
    )
  }

  function isValidRecordGroupField(fieldKey) {
    const normalizedFieldKey = normalizeFieldKey(fieldKey)
    return (
      !!normalizedFieldKey &&
      (hasDeclaredField(normalizedFieldKey) || hasRecordField(normalizedFieldKey))
    )
  }

  function clearGroupBy() {
    groupByField.value = null
    showGroupPanel.value = false
  }

  function setGroupBy(fieldKey) {
    const normalizedFieldKey = normalizeFieldKey(fieldKey)
    groupByField.value =
      normalizedFieldKey && isValidGridGroupField(normalizedFieldKey) ? normalizedFieldKey : null
    showGroupPanel.value = false
  }

  function applyFilters(filterConfig) {
    const normalizedLogic = filterConfig?.logic === 'OR' ? 'OR' : 'AND'
    const normalizedFilters = Array.isArray(filterConfig?.filters)
      ? filterConfig.filters
          .filter(
            filter =>
              filter &&
              typeof filter === 'object' &&
              filter.field != null &&
              filter.field !== '' &&
              filter.operator != null &&
              filter.operator !== ''
          )
          .map(filter => ({ ...filter }))
      : []

    if (normalizedFilters.length > 0) {
      normalizedFilters[0].logic = normalizedLogic
    }

    activeFilters.value = normalizedFilters
  }

  function applySorts(sorts) {
    activeSorts.value = Array.isArray(sorts)
      ? sorts
          .filter(
            sort =>
              sort &&
              typeof sort === 'object' &&
              typeof sort.field === 'string' &&
              sort.field.trim() !== '' &&
              (sort.direction === 'asc' || sort.direction === 'desc')
          )
          .map(sort => ({ ...sort }))
      : []
  }

  const filteredRecords = computed(() => {
    let records = tableData.value?.records || []
    if (searchKeyword.value) {
      const kw = searchKeyword.value.toLowerCase()
      records = records.filter(r =>
        Object.values(r.data || {}).some(v => String(v).toLowerCase().includes(kw))
      )
    }
    return records
  })

  const filteredGridData = computed(() => {
    let data = Array.isArray(gridData.value) ? gridData.value : []

    if (searchKeyword.value) {
      const keyword = searchKeyword.value.toLowerCase()
      data = data.filter(row =>
        Object.values(row).some(val => String(val).toLowerCase().includes(keyword))
      )
    }

    if (activeFilters.value.length > 0) {
      data = data.filter(row => {
        const results = activeFilters.value.map(filter => {
          const value = row[filter.field]
          const filterValue = filter.value
          switch (filter.operator) {
            case 'equals':
              return value == filterValue
            case 'not_equals':
              return value != filterValue
            case 'contains':
              return String(value).toLowerCase().includes(String(filterValue).toLowerCase())
            case 'not_contains':
              return !String(value).toLowerCase().includes(String(filterValue).toLowerCase())
            case 'starts_with':
              return String(value).toLowerCase().startsWith(String(filterValue).toLowerCase())
            case 'ends_with':
              return String(value).toLowerCase().endsWith(String(filterValue).toLowerCase())
            case 'is_empty':
              return value == null || value === ''
            case 'is_not_empty':
              return value != null && value !== ''
            case 'greater_than':
              return Number(value) > Number(filterValue)
            case 'less_than':
              return Number(value) < Number(filterValue)
            default:
              return false
          }
        })
        return activeFilters.value.length > 0 && activeFilters.value[0].logic === 'OR'
          ? results.some(r => r)
          : results.every(r => r)
      })
    }

    if (activeSorts.value.length > 0) {
      data = [...data].sort((a, b) => {
        for (const sort of activeSorts.value) {
          const aVal = a[sort.field]
          const bVal = b[sort.field]
          let comparison = 0
          if (aVal < bVal) comparison = -1
          if (aVal > bVal) comparison = 1
          if (comparison !== 0) return sort.direction === 'asc' ? comparison : -comparison
        }
        return 0
      })
    }

    return data
  })

  const groupedGridData = computed(() => {
    if (!isValidGridGroupField(groupByField.value)) return null
    const groups = {}
    filteredGridData.value.forEach(row => {
      const rawValue = row[groupByField.value]
      const key = rawValue == null || rawValue === '' ? '(空)' : String(rawValue)
      if (!groups[key]) groups[key] = []
      groups[key].push(row)
    })
    return groups
  })

  const groupedRecords = computed(() => {
    if (!tableData.value?.records || !isValidRecordGroupField(groupedViewField.value)) return []
    const groups = new Map()
    filteredRecords.value.forEach(record => {
      const rawValue = record.data?.[groupedViewField.value]
      const key = rawValue == null || rawValue === '' ? '未分组' : String(rawValue)
      if (!groups.has(key)) {
        groups.set(key, { key, label: key, records: [] })
      }
      groups.get(key).records.push(record)
    })
    return Array.from(groups.values())
  })

  function getConditionalStyle(field, value) {
    const rules = conditionalFormats.value.filter(r => r.fieldKey === field.fieldKey)
    for (const rule of rules) {
      if (evaluateCondition(rule, value)) {
        return {
          backgroundColor: rule.bgColor,
          color: rule.textColor,
          fontWeight: rule.bold ? '700' : undefined,
        }
      }
    }
    return {}
  }

  function evaluateCondition(rule, value) {
    const { operator, conditionValue } = rule
    if (value == null || value === '') return operator === 'is_empty'
    const strVal = String(value)
    const numVal = Number(value)
    switch (operator) {
      case 'equals':
        return strVal === conditionValue
      case 'not_equals':
        return strVal !== conditionValue
      case 'contains':
        return strVal.includes(conditionValue)
      case 'greater_than':
        return !isNaN(numVal) && numVal > Number(conditionValue)
      case 'less_than':
        return !isNaN(numVal) && numVal < Number(conditionValue)
      case 'is_empty':
        return value === '' || value == null
      case 'is_not_empty':
        return value !== '' && value != null
      default:
        return false
    }
  }

  return {
    searchKeyword,
    activeFilters,
    activeSorts,
    groupByField,
    collapsedGroups,
    showFilterPanel,
    showSortPanel,
    showGroupPanel,
    groupedViewField,
    conditionalFormats,
    showCondFormatPanel,
    filteredRecords,
    filteredGridData,
    groupedGridData,
    groupedRecords,
    clearGroupBy,
    setGroupBy,
    applyFilters,
    applySorts,
    getConditionalStyle,
  }
}
