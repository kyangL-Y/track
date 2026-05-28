function parseFieldConfig(rawConfig) {
  if (!rawConfig) return {}
  if (typeof rawConfig === 'object') return rawConfig
  try {
    return JSON.parse(rawConfig)
  } catch {
    return {}
  }
}

const READONLY_FIELD_TYPES = new Set(['created_at', 'updated_at', 'created_by', 'updated_by'])

export function isReadonlyFieldType(fieldType) {
  return READONLY_FIELD_TYPES.has(String(fieldType || ''))
}

export function isEditableField(field) {
  return field?.fieldType !== 'formula' && !isReadonlyFieldType(field?.fieldType)
}

function resolveCheckboxDisplay(field, cell) {
  const config = parseFieldConfig(field?.configJson)
  const checkedLabel = config.checkbox?.checkedLabel || '已勾选'
  const uncheckedLabel = config.checkbox?.uncheckedLabel || '未勾选'
  const rawValue = cell?.valueText ?? cell?.valueJson
  const checked = rawValue === true || rawValue === 'true' || rawValue === '1' || rawValue === 1
  return checked ? checkedLabel : uncheckedLabel
}

function resolveAttachmentDisplay(cell) {
  const rawValue = cell?.valueJson
  if (!rawValue) return ''
  try {
    const attachments = JSON.parse(rawValue)
    if (!Array.isArray(attachments) || !attachments.length) {
      return ''
    }
    const names = attachments.map(item => item?.fileName || item?.name || '').filter(Boolean)
    if (!names.length) {
      return `${attachments.length} 个附件`
    }
    return names.length <= 2
      ? names.join(', ')
      : `${names.slice(0, 2).join(', ')} 等 ${attachments.length} 个附件`
  } catch {
    return ''
  }
}

export function resolveFieldDisplayValue(field, cell, record) {
  switch (field?.fieldType) {
    case 'checkbox':
      return resolveCheckboxDisplay(field, cell)
    case 'attachment':
      return resolveAttachmentDisplay(cell)
    case 'created_at':
      return record?.createdAt || ''
    case 'updated_at':
      return record?.updatedAt || ''
    case 'created_by':
      return record?.createdBy == null ? '' : String(record.createdBy)
    case 'updated_by':
      return record?.updatedBy == null ? '' : String(record.updatedBy)
    default:
      return null
  }
}

export function describeFieldConfig(field) {
  const config = parseFieldConfig(field?.configJson)
  switch (field?.fieldType) {
    case 'attachment':
      return `最多 ${config.attachment?.maxCount ?? 5} 个文件`
    case 'checkbox':
      return `${config.checkbox?.checkedLabel || '已勾选'} / ${config.checkbox?.uncheckedLabel || '未勾选'}`
    case 'created_at':
      return '系统创建时间'
    case 'updated_at':
      return '系统更新时间'
    case 'created_by':
      return '系统创建人'
    case 'updated_by':
      return '系统更新人'
    default:
      return ''
  }
}
