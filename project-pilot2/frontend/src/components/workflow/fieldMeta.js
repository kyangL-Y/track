/**
 * 各实体类型的字段元数据
 * 驱动字段选择器和智能值输入
 */

export const entityFields = {
  leads: [
    { value: 'title', label: '标题', type: 'text' },
    { value: 'description', label: '描述', type: 'text' },
    {
      value: 'status',
      label: '状态',
      type: 'select',
      options: [
        { value: '0', label: '进行中' },
        { value: '1', label: '已赢单' },
        { value: '2', label: '已输单' },
      ],
    },
    { value: 'leadValue', label: '金额', type: 'number' },
    { value: 'userId', label: '负责人', type: 'user_picker' },
    { value: 'leadSourceId', label: '来源', type: 'text' },
    { value: 'leadTypeId', label: '类型', type: 'text' },
  ],
  persons: [
    { value: 'name', label: '姓名', type: 'text' },
    { value: 'email', label: '邮箱', type: 'text' },
    { value: 'phone', label: '电话', type: 'text' },
    { value: 'company', label: '公司', type: 'text' },
    { value: 'position', label: '职位', type: 'text' },
  ],
  activities: [
    { value: 'title', label: '标题', type: 'text' },
    { value: 'description', label: '描述', type: 'text' },
    {
      value: 'status',
      label: '状态',
      type: 'select',
      options: [
        { value: 'todo', label: '待办' },
        { value: 'in_progress', label: '进行中' },
        { value: 'completed', label: '已完成' },
      ],
    },
    {
      value: 'priority',
      label: '优先级',
      type: 'select',
      options: [
        { value: 'low', label: '低' },
        { value: 'medium', label: '中' },
        { value: 'high', label: '高' },
        { value: 'urgent', label: '紧急' },
      ],
    },
    { value: 'assigneeId', label: '负责人', type: 'user_picker' },
  ],
  quotes: [
    { value: 'title', label: '标题', type: 'text' },
    { value: 'description', label: '描述', type: 'text' },
    { value: 'amount', label: '金额', type: 'number' },
    {
      value: 'status',
      label: '状态',
      type: 'select',
      options: [
        { value: 'draft', label: '草稿' },
        { value: 'sent', label: '已发送' },
        { value: 'accepted', label: '已接受' },
        { value: 'rejected', label: '已拒绝' },
      ],
    },
    { value: 'userId', label: '负责人', type: 'user_picker' },
  ],
}

// 根据实体类型获取字段列表
export function getFieldsForEntity(entityType) {
  return entityFields[entityType] || []
}

// 根据实体类型和字段名获取字段元数据
export function getFieldMeta(entityType, fieldName) {
  const fields = entityFields[entityType] || []
  return fields.find(f => f.value === fieldName)
}
