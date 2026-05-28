import request from '@/utils/request'

/**
 * 线索管理 API
 */

// ===== 线索 CRUD =====

export function getLeads(params) {
  return request({ url: '/leads', method: 'get', params })
}

export function getLead(id) {
  return request({ url: `/leads/${id}`, method: 'get' })
}

export function createLead(data) {
  return request({ url: '/leads', method: 'post', data })
}

export function updateLead(id, data) {
  return request({ url: `/leads/${id}`, method: 'put', data })
}

export function deleteLead(id) {
  return request({ url: `/leads/${id}`, method: 'delete' })
}

// ===== 阶段 & 管道 & 来源 & 类型 =====

export function getLeadStages() {
  return request({ url: '/lead-stages', method: 'get' })
}

export function getLeadPipelines() {
  return request({ url: '/lead-pipelines', method: 'get' })
}

export function getLeadPipelineStages(pipelineId) {
  return request({ url: `/lead-pipelines/${pipelineId}/stages`, method: 'get' })
}

export function getLeadSources() {
  return request({ url: '/lead-sources', method: 'get' })
}

export function getLeadTypes() {
  return request({ url: '/lead-types', method: 'get' })
}

// ===== 线索活动 =====

export function getLeadActivities(leadId) {
  return request({ url: `/leads/${leadId}/activities`, method: 'get' })
}

export function createLeadActivity(leadId, data) {
  return request({ url: `/leads/${leadId}/activities`, method: 'post', data })
}

// ===== 线索备注 =====

export function getLeadNotes(leadId) {
  return request({ url: `/leads/${leadId}/notes`, method: 'get' })
}

export function createLeadNote(leadId, data) {
  return request({ url: `/leads/${leadId}/notes`, method: 'post', data })
}

// ===== 线索标签 =====

export function addLeadTag(leadId, tag) {
  return request({ url: `/leads/${leadId}/tags`, method: 'post', data: { tag } })
}

export function removeLeadTag(leadId, tagId) {
  return request({ url: `/leads/${leadId}/tags/${tagId}`, method: 'delete' })
}

// ===== 线索转换 =====

export function convertLead(leadId, data) {
  return request({ url: `/leads/${leadId}/convert`, method: 'post', data })
}

export function convertLeadToClient(leadId) {
  return request({ url: `/leads/${leadId}/convert-to-client`, method: 'post' })
}
