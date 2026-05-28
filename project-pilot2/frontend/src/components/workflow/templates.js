/**
 * 工作流预设模板
 * 前端静态数据，用户选择模板后预填工作流配置
 */

export const templateCategories = [
  { value: 'all', label: '全部' },
  { value: 'leads', label: '线索' },
  { value: 'activities', label: '活动' },
  { value: 'quotes', label: '报价' },
  { value: 'persons', label: '联系人' },
]

export const workflowTemplates = [
  {
    id: 'lead_auto_assign',
    name: '新线索自动分配',
    description: '当新线索创建时，自动分配给指定负责人',
    icon: 'icon-leads',
    category: 'leads',
    entityType: 'leads',
    event: 'lead.create.after',
    conditionType: 'and',
    conditions: [],
    actions: [{ type: 'update_field', entityType: 'leads', fieldName: 'userId', fieldValue: '' }],
    params: [{ key: 'actions.0.fieldValue', label: '分配给', type: 'user_picker' }],
  },
  {
    id: 'lead_create_notify',
    name: '新线索通知提醒',
    description: '当新线索创建时，自动发送通知给指定人员',
    icon: 'icon-leads',
    category: 'leads',
    entityType: 'leads',
    event: 'lead.create.after',
    conditionType: 'and',
    conditions: [],
    actions: [
      { type: 'notification', userId: '', title: '新线索提醒', content: '有一条新线索需要您关注' },
    ],
    params: [{ key: 'actions.0.userId', label: '通知谁', type: 'user_picker' }],
  },
  {
    id: 'task_due_reminder',
    name: '任务到期提醒',
    description: '当活动更新时，如果状态不是已完成，发送通知提醒负责人',
    icon: 'icon-activity',
    category: 'activities',
    entityType: 'activities',
    event: 'activity.update.after',
    conditionType: 'and',
    conditions: [{ field: 'status', operator: 'not_equals', value: 'completed' }],
    actions: [
      {
        type: 'notification',
        userId: '',
        title: '任务即将到期',
        content: '您负责的任务即将到期，请及时处理',
      },
    ],
    params: [{ key: 'actions.0.userId', label: '通知谁', type: 'user_picker' }],
  },
  {
    id: 'quote_approval_notify',
    name: '报价审批通知',
    description: '当新报价创建时，自动通知审批人进行审批',
    icon: 'icon-quote',
    category: 'quotes',
    entityType: 'quotes',
    event: 'quote.create.after',
    conditionType: 'and',
    conditions: [],
    actions: [
      {
        type: 'notification',
        userId: '',
        title: '新报价待审批',
        content: '有一份新报价需要您审批',
      },
    ],
    params: [{ key: 'actions.0.userId', label: '审批人', type: 'user_picker' }],
  },
  {
    id: 'lead_followup_task',
    name: '客户跟进提醒',
    description: '当新线索创建时，自动创建一个跟进任务',
    icon: 'icon-leads',
    category: 'leads',
    entityType: 'leads',
    event: 'lead.create.after',
    conditionType: 'and',
    conditions: [],
    actions: [
      {
        type: 'create_task',
        title: '跟进新线索',
        description: '请及时跟进该线索',
        status: 'todo',
        priority: 'medium',
      },
    ],
    params: [],
  },
  {
    id: 'lead_status_email',
    name: '线索状态变更通知',
    description: '当线索更新时，发送邮件通知相关人员',
    icon: 'icon-leads',
    category: 'leads',
    entityType: 'leads',
    event: 'lead.update.after',
    conditionType: 'and',
    conditions: [],
    actions: [
      {
        type: 'send_email',
        to: '',
        subject: '线索状态已变更',
        body: '您关注的线索状态已发生变更，请及时查看。',
      },
    ],
    params: [{ key: 'actions.0.to', label: '收件人邮箱', type: 'text' }],
  },
  {
    id: 'contact_welcome_email',
    name: '新联系人欢迎邮件',
    description: '当新联系人创建时，自动发送欢迎邮件',
    icon: 'icon-person',
    category: 'persons',
    entityType: 'persons',
    event: 'contacts.person.create.after',
    conditionType: 'and',
    conditions: [],
    actions: [
      {
        type: 'send_email',
        to: '',
        subject: '欢迎加入',
        body: '感谢您的关注，我们将竭诚为您服务。',
      },
    ],
    params: [{ key: 'actions.0.to', label: '收件人邮箱', type: 'text' }],
  },
]

// 根据模板和参数值，生成预填的 workflow 数据
export function applyTemplateParams(template, paramValues) {
  const data = {
    name: template.name,
    description: template.description,
    entityType: template.entityType,
    event: template.event,
    conditionType: template.conditionType,
    conditions: JSON.parse(JSON.stringify(template.conditions)),
    actions: JSON.parse(JSON.stringify(template.actions)),
  }
  for (const param of template.params) {
    const val = paramValues[param.key]
    if (val === undefined) continue
    const parts = param.key.split('.')
    let target = data
    for (let i = 0; i < parts.length - 1; i++) {
      const k = isNaN(parts[i]) ? parts[i] : Number(parts[i])
      target = target[k]
    }
    target[parts[parts.length - 1]] = val
  }
  return data
}
