import request from '@/utils/request'

const api = request

const getCurrentUserId = () => {
  try {
    const raw = JSON.parse(localStorage.getItem('userInfo') || '{}')
    const userId = raw?.userId ?? raw?.id
    return userId != null ? Number(userId) : null
  } catch (_error) {
    return null
  }
}

// Document API
export const documentApi = {
  // Get document list
  getDocuments: params => api.get('/documents', { params }),

  // Get document by id
  getDocument: id => api.get(`/documents/${id}`),

  // Create document
  createDocument: data => api.post('/documents', data),

  // Update document
  updateDocument: (id, data) => api.put(`/documents/${id}`, data),

  // Delete document
  deleteDocument: id => api.delete(`/documents/${id}`),

  // Duplicate document
  duplicateDocument: id => api.post(`/documents/${id}/duplicate`),

  // Export document
  exportDocument: (id, format = 'markdown') =>
    api.get(`/documents/${id}/export?format=${format}`, { responseType: 'blob' }),

  // Share document
  shareDocument: (id, data) => api.post(`/documents/${id}/share`, data),

  // Get shared document
  getSharedDocument: token => api.get(`/shared/documents/${token}`),

  // Document blocks
  getBlocks: documentId => api.get(`/documents/${documentId}/blocks`),

  createBlock: (documentId, data) => api.post(`/documents/${documentId}/blocks`, data),

  updateBlock: (documentId, blockId, data) =>
    api.put(`/documents/${documentId}/blocks/${blockId}`, data),

  deleteBlock: (documentId, blockId) => api.delete(`/documents/${documentId}/blocks/${blockId}`),

  // Move block
  moveBlock: (documentId, blockId, position) =>
    api.post(`/documents/${documentId}/blocks/${blockId}/move`, { position }),

  // Comments
  getComments: documentId => api.get(`/documents/${documentId}/comments`),

  addComment: (documentId, data) => api.post(`/documents/${documentId}/comments`, data),

  // Versions
  getVersions: documentId => api.get(`/documents/${documentId}/versions`),

  restoreVersion: (documentId, versionId) =>
    api.post(`/documents/${documentId}/versions/${versionId}/restore`),
}

// Block Editor API
export const blockApi = {
  // Block templates
  getTemplates: () => api.get('/block-templates'),

  // Block references
  createReference: data => api.post('/block-references', data),

  getReferencedBlocks: blockId => api.get(`/block-references/${blockId}/referenced`),

  getReferencingBlocks: blockId => api.get(`/block-references/${blockId}/referencing`),
}

// Collaboration API
export const collaborationApi = {
  // Join document session
  joinDocument: documentId => api.post(`/collaboration/documents/${documentId}/join`),

  // Leave document session
  leaveDocument: documentId => api.post(`/collaboration/documents/${documentId}/leave`),

  // Send operation
  sendOperation: (documentId, operation) =>
    api.post(`/collaboration/documents/${documentId}/operations`, operation),

  // Get active users
  getActiveUsers: documentId => api.get(`/collaboration/documents/${documentId}/users`),
}

// Smart Table API
export const smartTableApi = {
  // Get tables
  getTables: projectId => api.get(`/projects/${projectId}/smart-tables`),

  // Get table by id
  getTable: id => api.get(`/smart-tables/${id}`),

  // Create table
  createTable: data => api.post('/smart-tables', data),

  // Update table
  updateTable: (id, data) => api.put(`/smart-tables/${id}`, data),

  // Fields
  getFields: tableId => api.get(`/smart-tables/${tableId}/fields`),

  createField: (tableId, data) => api.post(`/smart-tables/${tableId}/fields`, data),

  updateField: (tableId, fieldId, data) =>
    api.put(`/smart-tables/${tableId}/fields/${fieldId}`, data),

  deleteField: (tableId, fieldId) => api.delete(`/smart-tables/${tableId}/fields/${fieldId}`),

  // Records
  getRecords: (tableId, params) => api.get(`/smart-tables/${tableId}/records`, { params }),

  createRecord: (tableId, data) => api.post(`/smart-tables/${tableId}/records`, data),

  updateRecord: (tableId, recordId, data) =>
    api.put(`/smart-tables/${tableId}/records/${recordId}`, data),

  deleteRecord: (tableId, recordId) => api.delete(`/smart-tables/${tableId}/records/${recordId}`),

  // Relations
  getRelationData: (fieldId, recordId) =>
    api.get(`/smart-tables/fields/${fieldId}/relations/${recordId}`),
}

// AI Writing Assistant API
export const aiApi = {
  // Generate content
  generateContent: data =>
    api.post('/ai/writing/generate', {
      context: data?.context ? JSON.stringify(data.context) : '',
      topic: data?.prompt || data?.topic || '',
    }),

  // Continue writing (fallback to generate endpoint with current content as topic/context hint)
  continueWriting: (content, context) =>
    api.post('/ai/writing/generate', {
      context: context ? JSON.stringify(context) : content || '',
      topic: content || '',
    }),

  // Improve writing
  improveWriting: (content, type) =>
    api.post('/ai/writing/rewrite', {
      content,
      tone: type || 'general',
    }),

  // Change tone
  changeTone: (content, tone) =>
    api.post('/ai/writing/rewrite', {
      content,
      tone,
    }),

  // Translate
  translate: (content, targetLanguage) =>
    api.post('/ai/writing/translate', {
      content,
      language: targetLanguage,
    }),

  // Summarize
  summarize: (content, _length) => api.post('/ai/writing/summarize', { content }),

  // Expand
  expand: (content, _style) => api.post('/ai/writing/expand', { content }),

  // Custom instruction rewrite
  customInstruction: (content, instruction) =>
    api.post('/ai/writing/custom-instruction', {
      content,
      instruction,
    }),

  // Check grammar
  checkGrammar: content => api.post('/ai/writing/grammar-check', { content }),
}

// Multi-view Engine API
export const viewApi = {
  // Get views
  getViews: tableId => api.get(`/smart-tables/${tableId}/views`),

  // Create view
  createView: (tableId, data) => api.post(`/smart-tables/${tableId}/views`, data),

  // Update view
  updateView: (tableId, viewId, data) => api.put(`/smart-tables/${tableId}/views/${viewId}`, data),

  // Delete view
  deleteView: (tableId, viewId) => api.delete(`/smart-tables/${tableId}/views/${viewId}`),

  // Kanban specific
  getKanbanData: (tableId, viewId) => api.get(`/smart-tables/${tableId}/views/${viewId}/kanban`),

  updateKanbanStage: (tableId, recordId, stageId) =>
    api.put(`/smart-tables/${tableId}/records/${recordId}/kanban-stage`, { stageId }),

  // Calendar specific
  getCalendarEvents: (tableId, viewId, params) =>
    api.get(`/smart-tables/${tableId}/views/${viewId}/calendar`, { params }),

  updateEventDate: (tableId, recordId, date) =>
    api.put(`/smart-tables/${tableId}/records/${recordId}/event-date`, { date }),

  // Gantt specific
  getGanttData: (tableId, viewId) => api.get(`/smart-tables/${tableId}/views/${viewId}/gantt`),

  updateTaskDates: (tableId, recordId, startDate, endDate) =>
    api.put(`/smart-tables/${tableId}/records/${recordId}/task-dates`, { startDate, endDate }),

  updateTaskDependency: (tableId, recordId, dependsOn) =>
    api.put(`/smart-tables/${tableId}/records/${recordId}/dependency`, { dependsOn }),
}

// Workflow API
export const workflowApi = {
  getWorkflows: params => api.get('/workflows', { params }),
  createWorkflow: data => api.post('/workflows', data),
  updateWorkflow: (id, data) => api.put(`/workflows/${id}`, data),
  deleteWorkflow: id => api.delete(`/workflows/${id}`),
  toggleWorkflow: id => api.post(`/workflows/${id}/toggle`),
  executeWorkflow: (id, context) => api.post(`/workflows/executions/${id}/execute`, context),
  getExecutions: workflowId => api.get(`/workflows/executions/history/${workflowId}`),
  getExecution: (workflowId, executionId) => api.get(`/workflows/executions/${executionId}`),
}

// Notification API
export const notificationApi = {
  // Backend: SmartNotificationController (/api/notifications)
  getNotifications: (userId, params = {}) => {
    if (!userId) return Promise.resolve([])
    const page = Number(params.page ?? 1)
    const limit = Number(params.limit ?? 20)
    return api.get(`/notifications/list/${userId}`, {
      params: {
        // backend uses 0-based page
        page: Math.max(0, page - 1),
        size: limit,
      },
    })
  },

  getUnreadCount: userId => {
    if (!userId) return Promise.resolve(0)
    return api.get(`/notifications/unread/${userId}`)
  },

  markAsRead: notificationId => api.post(`/notifications/read/${notificationId}`),

  markAllAsRead: userId => api.post(`/notifications/read-all/${userId}`),

  // Preferences (stored in-memory on backend currently)
  getPreferences: userId => api.get(`/notifications/preferences/${userId}`),

  updatePreferences: (userId, data) => api.put(`/notifications/preferences/${userId}`, data),

  // No server-side "dismiss" endpoint; treat as mark-as-read for now.
  dismissNotification: notificationId => api.post(`/notifications/read/${notificationId}`),
}

// Project Health API
export const projectHealthApi = {
  // Get health score
  getHealthScore: projectId => api.get(`/projects/${projectId}/health`),

  // Get risks
  getRisks: projectId => api.get(`/projects/${projectId}/risks`),

  // Create risk
  createRisk: (projectId, data) => api.post(`/projects/${projectId}/risks`, data),

  // Update risk
  updateRisk: (projectId, riskId, data) => api.put(`/projects/${projectId}/risks/${riskId}`, data),

  // Get predictions
  getPredictions: projectId => api.get(`/projects/${projectId}/predictions`),

  // Get recommendations
  getRecommendations: projectId => api.get(`/projects/${projectId}/recommendations`),

  // Update health metrics
  updateMetrics: (projectId, data) => api.post(`/projects/${projectId}/health/metrics`, data),
}

// AI Assistant API
const requireUserId = () => {
  const id = getCurrentUserId()
  if (id == null) throw new Error('用户未登录，无法获取用户ID')
  return id
}

export const aiAssistantApi = {
  getUserId: getCurrentUserId,

  // Chat with assistant
  chat: (message, context, sessionId) =>
    api.post('/ai/global/chat', {
      message,
      context: typeof context === 'object' ? JSON.stringify(context) : context || '',
      sessionId,
    }),

  chatStream: async (message, context, sessionId, { onToken, onDone, onError }) => {
    const token = localStorage.getItem('token')
    const controller = new globalThis.AbortController()
    try {
      const res = await fetch('/api/ai/global/chat-stream', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        body: JSON.stringify({
          message,
          context: typeof context === 'object' ? JSON.stringify(context) : context || '',
          sessionId,
        }),
        signal: controller.signal,
      })
      if (!res.ok) throw new Error(`HTTP ${res.status}`)
      const reader = res.body.getReader()
      const decoder = new globalThis.TextDecoder()
      let buffer = ''
      while (true) {
        const { done, value } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() || ''
        for (const line of lines) {
          if (line.startsWith('data:')) {
            const data = line.slice(5).trim()
            if (!data) continue
            try {
              const evt = JSON.parse(data)
              if (evt.type === 'token' && evt.content) onToken(evt.content)
              else if (evt.type === 'done') onDone?.()
              else if (evt.type === 'error') onError?.(evt.content)
            } catch (_parseError) {
              continue
            }
          }
        }
      }
      onDone?.()
    } catch (err) {
      if (err.name !== 'AbortError') onError?.(err.message)
    }
    return controller
  },

  // Get suggestions
  getSuggestions: scenario =>
    api.get(`/ai/global/recommendations/${requireUserId()}`, {
      params: { scenario: scenario || 'project_optimization' },
    }),

  // Execute command
  executeCommand: (command, params) =>
    api.post('/ai/global/command', {
      command,
      params,
    }),

  // Get history
  getHistory: (sessionId, limit = 50) =>
    api.get(`/ai/global/history/${requireUserId()}/${sessionId}`, {
      params: { limit },
    }),

  // Clear history
  clearHistory: sessionId => api.delete(`/ai/global/history/${requireUserId()}/${sessionId}`),

  // Confirm AI action (MEDIUM risk)
  confirm: (pendingAction, sessionId) =>
    api.post('/ai/global/confirm', {
      pendingAction,
      sessionId,
    }),
}

// Meeting Assistant API
export const meetingApi = {
  // Get meetings
  getMeetings: projectId => api.get(`/projects/${projectId}/meetings`),

  // Create meeting
  createMeeting: data => api.post('/meetings', data),

  // Update meeting
  updateMeeting: (id, data) => api.put(`/meetings/${id}`, data),

  // Join meeting
  joinMeeting: id => api.post(`/meetings/${id}/join`),

  // Leave meeting
  leaveMeeting: id => api.post(`/meetings/${id}/leave`),

  // Get transcript
  getTranscript: id => api.get(`/meetings/${id}/transcript`),

  // Get summary
  getSummary: id => api.get(`/meetings/${id}/summary`),

  // Get action items
  getActionItems: id => api.get(`/meetings/${id}/action-items`),

  // Update action item
  updateActionItem: (meetingId, itemId, data) =>
    api.put(`/meetings/${meetingId}/action-items/${itemId}`, data),
}

// Client Portal API
export const clientPortalApi = {
  // Generate token
  generateToken: data => api.post('/client-portal/tokens/generate', data),

  // Validate token
  validateToken: token => api.post('/client-portal/tokens/validate', { token }),

  // Revoke token
  revokeToken: token => api.post('/client-portal/tokens/revoke', { token }),

  // Get client tokens
  getClientTokens: clientId => api.get(`/client-portal/tokens/${clientId}`),

  // Get accessible projects
  getAccessibleProjects: clientId => api.get(`/client-portal/projects/${clientId}`),

  // Get accessible documents
  getAccessibleDocuments: clientId => api.get(`/client-portal/documents/${clientId}`),

  // Get project progress
  getProjectProgress: (clientId, projectId) =>
    api.get(`/client-portal/projects/${clientId}/${projectId}/progress`),

  // Get access stats
  getAccessStats: (clientId, days) =>
    api.get(`/client-portal/stats/${clientId}`, { params: { days } }),

  // Portal access
  portalAccess: (token, entityType, entityId) =>
    api.get('/client-portal/access', {
      params: { token, entityType, entityId },
    }),
}

// File API
export const fileApi = {
  upload: (files, entityType = 'general', entityId = 0) => {
    const formData = new FormData()
    files.forEach(f => formData.append('files', f))
    formData.append('entityType', entityType)
    formData.append('entityId', entityId)
    return api.post('/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
  list: (entityType, entityId) => api.get('/files', { params: { entityType, entityId } }),
  getDownloadUrl: id => api.get(`/files/${id}/download-url`),
  delete: id => api.delete(`/files/${id}`),
  getInfo: id => api.get(`/files/${id}/info`),
}

export default api
