import request from '@/utils/request'

// ==================== 表格管理 ====================

// 获取所有表格
export function getSmartTables() {
  return request.dedupeGet('/smart-tables')
}

// 获取表格详情（包含字段、视图、记录）
export function getSmartTable(id) {
  return request.dedupeGet(`/smart-tables/${id}`)
}

// 创建表格
export function createSmartTable(data) {
  return request.post('/smart-tables', data)
}

// 更新表格
export function updateSmartTable(id, data) {
  return request.put(`/smart-tables/${id}`, data)
}

// 删除表格
export function deleteSmartTable(id) {
  return request.delete(`/smart-tables/${id}`)
}

// ==================== 字段管理 ====================

// 获取表格字段
export function getTableFields(tableId) {
  return request.dedupeGet(`/smart-tables/${tableId}/fields`)
}

// 添加字段
export function addTableField(tableId, data) {
  return request.post(`/smart-tables/${tableId}/fields`, data)
}

// 更新字段
export function updateTableField(tableId, fieldId, data) {
  return request.put(`/smart-tables/${tableId}/fields/${fieldId}`, data)
}

// 删除字段
export function deleteTableField(tableId, fieldId) {
  return request.delete(`/smart-tables/${tableId}/fields/${fieldId}`)
}

// 调整字段顺序
export function reorderTableFields(tableId, fieldIds) {
  return request.put(`/smart-tables/${tableId}/fields/reorder`, fieldIds)
}

// ==================== 视图管理 ====================

// 获取表格视图
export function getTableViews(tableId) {
  return request.get(`/smart-tables/${tableId}/views`)
}

// 创建视图
export function createTableView(tableId, data) {
  return request.post(`/smart-tables/${tableId}/views`, data)
}

// 更新视图
export function updateTableView(tableId, viewId, data) {
  return request.put(`/smart-tables/${tableId}/views/${viewId}`, data)
}

// 删除视图
export function deleteTableView(tableId, viewId) {
  return request.delete(`/smart-tables/${tableId}/views/${viewId}`)
}

// 获取视图详情
export function getTableView(tableId, viewId) {
  return request.get(`/smart-tables/${tableId}/views/${viewId}`)
}

// ==================== 记录管理 ====================

// 获取表格记录
export function getTableRecords(tableId) {
  return request.dedupeGet(`/smart-tables/${tableId}/records`)
}

// 创建记录
export function createTableRecord(tableId, data) {
  return request.post(`/smart-tables/${tableId}/records`, data)
}

// 更新记录
export function updateTableRecord(tableId, recordId, data) {
  return request.put(`/smart-tables/${tableId}/records/${recordId}`, data)
}

// 获取记录详情
export function getTableRecord(tableId, recordId) {
  return request.get(`/smart-tables/${tableId}/records/${recordId}`)
}

// 删除记录
export function deleteTableRecord(tableId, recordId) {
  return request.delete(`/smart-tables/${tableId}/records/${recordId}`)
}

// 批量删除记录
export function deleteTableRecords(tableId, recordIds) {
  return request.delete(`/smart-tables/${tableId}/records`, { data: recordIds })
}

// 获取共享成员
export function getSmartTableMembers(tableId) {
  return request.get(`/smart-tables/${tableId}/members`)
}

// 搜索可邀请用户
export function searchSmartTableInviteCandidates(tableId, keyword) {
  return request.get(`/smart-tables/${tableId}/invite-candidates`, {
    params: keyword ? { keyword } : {},
  })
}

// 邀请成员查看
export function inviteSmartTableMember(tableId, userId) {
  return request.post(`/smart-tables/${tableId}/members`, { userId })
}

// 移除共享成员
export function removeSmartTableMember(tableId, userId) {
  return request.delete(`/smart-tables/${tableId}/members/${userId}`)
}

// ==================== 数据汇总配置 ====================

export function getTableDataSyncConfig(tableId) {
  return request.get(`/smart-tables/${tableId}/data-sync-config`)
}

export function updateTableDataSyncConfig(tableId, data) {
  return request.put(`/smart-tables/${tableId}/data-sync-config`, data)
}

export function runTableDataSyncNow(tableId) {
  return request.post(`/smart-tables/${tableId}/data-sync/run`)
}

// ==================== 模板管理 ====================

// 获取模板列表
export function getSmartTableTemplates(category) {
  return request.get('/smart-table-templates', { params: category ? { category } : {} })
}

// 获取模板详情
export function getSmartTableTemplate(id) {
  return request.get(`/smart-table-templates/${id}`)
}

// 从模板创建表格
export function createTableFromTemplate(templateId, data) {
  return request.post(`/smart-tables/from-template/${templateId}`, data)
}

// ==================== AI 功能 ====================

export function aiAutofillField(tableId, data) {
  return request.post(`/smart-tables/ai/${tableId}/autofill`, data)
}

export function aiAutofillSingle(tableId, data) {
  return request.post(`/smart-tables/ai/${tableId}/autofill-single`, data)
}

export function aiGenerateFormula(data) {
  return request.post('/smart-tables/ai/generate-formula', data)
}

export function aiAnalyzeTable(tableId, data) {
  return request.post(`/smart-tables/ai/${tableId}/analyze`, data || {})
}

export function aiSuggestFieldValues(tableId, data) {
  return request.post(`/smart-tables/ai/${tableId}/suggest`, data)
}

export function aiDetectFieldTypes(data) {
  return request.post('/smart-tables/ai/detect-field-types', data)
}
