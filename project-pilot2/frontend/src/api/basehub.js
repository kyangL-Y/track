import request from '@/utils/request'

export function getBaseHubBases() {
  return request.dedupeGet('/basehub/bases')
}

export function createBaseHubBase(data) {
  return request.post('/basehub/bases', data)
}

export function getBaseHubWorkspace(baseId) {
  return request.dedupeGet(`/basehub/bases/${baseId}`)
}

export function getBaseHubMembers(baseId) {
  return request.dedupeGet(`/basehub/bases/${baseId}/members`)
}

export function searchBaseHubInviteCandidates(baseId, keyword) {
  return request({
    url: `/basehub/bases/${baseId}/invite-candidates`,
    method: 'get',
    params: keyword ? { keyword } : {},
  })
}

export function addBaseHubMember(baseId, data) {
  return request.post(`/basehub/bases/${baseId}/members`, data)
}

export function updateBaseHubMemberRole(baseId, memberId, data) {
  return request.put(`/basehub/bases/${baseId}/members/${memberId}`, data)
}

export function removeBaseHubMember(baseId, memberId) {
  return request.delete(`/basehub/bases/${baseId}/members/${memberId}`)
}

export function getBaseHubTables(baseId) {
  return request.dedupeGet(`/basehub/bases/${baseId}/tables`)
}

export function createBaseHubTable(baseId, data) {
  return request.post(`/basehub/bases/${baseId}/tables`, data)
}

export function getBaseHubTableWorkspace(tableId) {
  return request.dedupeGet(`/basehub/tables/${tableId}/workspace`)
}

export function getBaseHubFields(tableId) {
  return request.dedupeGet(`/basehub/tables/${tableId}/fields`)
}

export function createBaseHubField(tableId, data) {
  return request.post(`/basehub/tables/${tableId}/fields`, data)
}

export function updateBaseHubField(tableId, fieldId, data) {
  return request.put(`/basehub/tables/${tableId}/fields/${fieldId}`, data)
}

export function deleteBaseHubField(tableId, fieldId) {
  return request.delete(`/basehub/tables/${tableId}/fields/${fieldId}`)
}

export function reorderBaseHubFields(tableId, fieldIds) {
  return request.post(`/basehub/tables/${tableId}/fields/reorder`, { fieldIds })
}

export function getBaseHubRecords(tableId) {
  return request.dedupeGet(`/basehub/tables/${tableId}/records`)
}

export function createBaseHubRecord(tableId, data) {
  return request.post(`/basehub/tables/${tableId}/records`, data)
}

export function updateBaseHubRecord(tableId, recordId, data) {
  return request.put(`/basehub/tables/${tableId}/records/${recordId}`, data)
}

export function batchUpdateBaseHubRecords(tableId, data) {
  return request.post(`/basehub/tables/${tableId}/records/batch-update`, data)
}

export function batchDeleteBaseHubRecords(tableId, recordIds) {
  return request.post(`/basehub/tables/${tableId}/records/batch-delete`, { recordIds })
}

export function getBaseHubRecordComments(tableId, recordId) {
  return request.dedupeGet(`/basehub/tables/${tableId}/records/${recordId}/comments`)
}

export function getBaseHubCommentSummary(tableId) {
  return request.dedupeGet(`/basehub/tables/${tableId}/comment-summary`)
}

export function addBaseHubRecordComment(tableId, recordId, data) {
  return request.post(`/basehub/tables/${tableId}/records/${recordId}/comments`, data)
}

export function replyBaseHubRecordComment(commentId, data) {
  return request.post(`/basehub/comments/${commentId}/reply`, data)
}

export function deleteBaseHubRecordComment(commentId) {
  return request.delete(`/basehub/comments/${commentId}`)
}

export function createBaseHubView(tableId, data) {
  return request.post(`/basehub/tables/${tableId}/views`, data)
}

export function updateBaseHubViewConfig(viewId, data) {
  return request.post(`/basehub/views/${viewId}/config`, data)
}
