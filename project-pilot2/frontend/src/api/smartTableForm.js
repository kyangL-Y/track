import request from '@/utils/request'

export function getTableForms(tableId) {
  return request.get(`/smart-tables/${tableId}/forms`)
}

export function createTableForm(tableId, data) {
  return request.post(`/smart-tables/${tableId}/forms`, data)
}

export function updateTableForm(tableId, formId, data) {
  return request.put(`/smart-tables/${tableId}/forms/${formId}`, data)
}

export function deleteTableForm(tableId, formId) {
  return request.delete(`/smart-tables/${tableId}/forms/${formId}`)
}

export function getFormResponses(tableId, formId) {
  return request.get(`/smart-tables/${tableId}/forms/${formId}/responses`)
}
