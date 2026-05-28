import request from '@/utils/request'

/**
 * 工作流管理 API
 */

export function getWorkflows(params) {
  return request({ url: '/workflows', method: 'get', params })
}

export function getWorkflow(id) {
  return request({ url: `/workflows/${id}`, method: 'get' })
}

export function createWorkflow(data) {
  return request({ url: '/workflows', method: 'post', data })
}

export function updateWorkflow(id, data) {
  return request({ url: `/workflows/${id}`, method: 'put', data })
}

export function deleteWorkflow(id) {
  return request({ url: `/workflows/${id}`, method: 'delete' })
}

export function getWorkflowExecutionHistory(workflowId) {
  return request({ url: `/workflows/executions/history/${workflowId}`, method: 'get' })
}
