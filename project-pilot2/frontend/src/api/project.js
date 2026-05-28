import request from '@/utils/request'

/**
 * 项目管理 API
 */

export function getProjects(params) {
  return request({ url: '/projects', method: 'get', params })
}

export function getProject(id) {
  return request({ url: `/projects/${id}`, method: 'get' })
}

export function createProject(data) {
  return request({ url: '/projects', method: 'post', data })
}

export function updateProject(id, data) {
  return request({ url: `/projects/${id}`, method: 'put', data })
}

export function deleteProject(id) {
  return request({ url: `/projects/${id}`, method: 'delete' })
}

export function getProjectAISuggestion(id) {
  return request({ url: `/projects/${id}/ai-suggestion`, method: 'get' })
}

export function getProjectHealthScore(id) {
  return request({ url: `/projects/${id}/health-score`, method: 'get' })
}

export function updateProjectStatus(id, status) {
  return request({ url: `/projects/${id}/status`, method: 'put', data: { status } })
}

export function getProjectStatistics(id) {
  return request({ url: `/projects/${id}/statistics`, method: 'get' })
}

export function getProjectTaskStats(id) {
  return request({ url: `/projects/${id}/task-stats`, method: 'get' })
}

export function getProjectTrackingOverview(id) {
  return request({ url: `/projects/${id}/tracking-overview`, method: 'get' })
}
