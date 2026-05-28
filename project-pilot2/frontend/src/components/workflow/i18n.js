/**
 * 工作流中文标签映射
 * 所有工作流组件共用，消除技术术语
 */

// 触发事件 → 中文标签
export const eventLabels = {
  'lead.create.after': '新建线索',
  'lead.update.after': '更新线索',
  'lead.delete.before': '删除线索',
  'contacts.person.create.after': '新建联系人',
  'contacts.person.update.after': '更新联系人',
  'contacts.person.delete.before': '删除联系人',
  'activity.create.after': '新建活动',
  'activity.update.after': '更新活动',
  'activity.delete.before': '删除活动',
  'quote.create.after': '新建报价',
  'quote.update.after': '更新报价',
  'quote.delete.before': '删除报价',
}

// 实体类型 → 中文
export const entityTypeLabels = {
  leads: '线索',
  persons: '联系人',
  activities: '活动',
  quotes: '报价',
}

// 操作符 → 中文
export const operatorLabels = {
  equals: '等于',
  not_equals: '不等于',
  contains: '包含',
  not_contains: '不包含',
  greater_than: '大于',
  less_than: '小于',
}

// 操作符选项（供下拉使用）
export const operatorOptions = Object.entries(operatorLabels).map(([value, label]) => ({
  value,
  label,
}))

// 动作类型 → 中文
export const actionTypeLabels = {
  send_email: '发送邮件',
  create_task: '创建任务',
  update_field: '更新字段',
  notification: '发送通知',
}

// 动作类型选项
export const actionTypeOptions = Object.entries(actionTypeLabels).map(([value, label]) => ({
  value,
  label,
}))

// 条件类型 → 中文
export const conditionTypeLabels = {
  and: '全部满足',
  or: '任一满足',
}

// 合并触发选项（entityType + event → 单一下拉）
export const triggerOptions = [
  { label: '新建线索', entityType: 'leads', event: 'lead.create.after' },
  { label: '更新线索', entityType: 'leads', event: 'lead.update.after' },
  { label: '删除线索', entityType: 'leads', event: 'lead.delete.before' },
  { label: '新建联系人', entityType: 'persons', event: 'contacts.person.create.after' },
  { label: '更新联系人', entityType: 'persons', event: 'contacts.person.update.after' },
  { label: '删除联系人', entityType: 'persons', event: 'contacts.person.delete.before' },
  { label: '新建活动', entityType: 'activities', event: 'activity.create.after' },
  { label: '更新活动', entityType: 'activities', event: 'activity.update.after' },
  { label: '删除活动', entityType: 'activities', event: 'activity.delete.before' },
  { label: '新建报价', entityType: 'quotes', event: 'quote.create.after' },
  { label: '更新报价', entityType: 'quotes', event: 'quote.update.after' },
  { label: '删除报价', entityType: 'quotes', event: 'quote.delete.before' },
]

// 根据 event 反查触发标签
export function getTriggerLabel(event) {
  return eventLabels[event] || event
}

// 根据 entityType + event 反查触发选项
export function findTriggerOption(entityType, event) {
  return triggerOptions.find(t => t.entityType === entityType && t.event === event)
}
