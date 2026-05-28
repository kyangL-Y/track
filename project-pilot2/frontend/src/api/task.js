import request from '@/utils/request'

/**
 * 任务管理 API
 */

// ===== 任务 CRUD =====

export function getTasks(params) {
  return request({ url: '/tasks', method: 'get', params })
}

export function getTask(id) {
  return request({ url: `/tasks/${id}`, method: 'get' })
}

export function createTask(data) {
  return request({ url: '/tasks', method: 'post', data })
}

export function updateTask(id, data) {
  return request({ url: `/tasks/${id}`, method: 'put', data })
}

export function deleteTask(id) {
  return request({ url: `/tasks/${id}`, method: 'delete' })
}

export function batchDeleteTasks(ids) {
  return request({ url: '/tasks', method: 'delete', data: ids })
}

// ===== 看板 =====

export function getTaskKanban(params) {
  return request({ url: '/tasks/kanban', method: 'get', params })
}

export function moveTask(id, data) {
  return request({ url: `/tasks/${id}/move`, method: 'put', data })
}

// ===== 子任务 & 评论 & 日志 =====

export function getTaskSubtasks(id) {
  return request({ url: `/tasks/${id}/subtasks`, method: 'get' })
}

export function getTaskComments(id) {
  return request({ url: `/tasks/${id}/comments`, method: 'get' })
}

export function addTaskComment(id, content) {
  return request({ url: `/tasks/${id}/comments`, method: 'post', data: { content } })
}

export function getTaskLogs(id) {
  return request({ url: `/tasks/${id}/logs`, method: 'get' })
}

// ===== 标签 & 统计 =====

export function getTaskLabels(params) {
  return request({ url: '/tasks/labels', method: 'get', params })
}

export function createTaskLabel(data) {
  return request({ url: '/tasks/labels', method: 'post', data })
}

export function getTaskStats(projectId) {
  return request({ url: '/tasks/stats', method: 'get', params: { projectId } })
}
