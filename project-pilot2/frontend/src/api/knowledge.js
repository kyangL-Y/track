import request from '@/utils/request'

/**
 * 知识库 API
 */

// ========== 空间管理 ==========

/**
 * 获取空间列表
 */
export function getSpaces() {
  return request({
    url: '/knowledge/spaces',
    method: 'get',
  })
}

/**
 * 创建空间
 * @param {Object} data - 空间数据
 */
export function createSpace(data) {
  return request({
    url: '/knowledge/spaces',
    method: 'post',
    data,
  })
}

/**
 * 更新空间
 * @param {number} id - 空间ID
 * @param {Object} data - 空间数据
 */
export function updateSpace(id, data) {
  return request({
    url: `/knowledge/spaces/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除空间
 * @param {number} id - 空间ID
 */
export function deleteSpace(id) {
  return request({
    url: `/knowledge/spaces/${id}`,
    method: 'delete',
  })
}

// ========== 文档管理 ==========

/**
 * 获取文档树
 * @param {number} spaceId - 空间ID
 */
export function getDocumentTree(spaceId) {
  return request({
    url: `/knowledge/spaces/${spaceId}/documents`,
    method: 'get',
  })
}

/**
 * 获取文档详情
 * @param {number} id - 文档ID
 */
export function getDocument(id) {
  return request({
    url: `/knowledge/documents/${id}`,
    method: 'get',
  })
}

/**
 * 创建文档
 * @param {Object} data - 文档数据
 */
export function createDocument(data) {
  return request({
    url: '/knowledge/documents',
    method: 'post',
    data,
  })
}

/**
 * 更新文档
 * @param {number} id - 文档ID
 * @param {Object} data - 文档数据
 */
export function updateDocument(id, data) {
  return request({
    url: `/knowledge/documents/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除文档
 * @param {number} id - 文档ID
 */
export function deleteDocument(id) {
  return request({
    url: `/knowledge/documents/${id}`,
    method: 'delete',
  })
}

/**
 * 搜索文档
 * @param {Object} params - 搜索参数
 * @param {string} params.keyword - 关键词
 * @param {number} params.limit - 返回数量
 * @param {string} params.type - 搜索类型 (fulltext/title)
 */
export function searchDocuments(params) {
  return request({
    url: '/knowledge/search',
    method: 'get',
    params,
  })
}

/**
 * 移动文档
 * @param {number} id - 文档ID
 * @param {number} newParentId - 新父节点ID
 * @param {number} newSortOrder - 新排序
 */
export function moveDocument(id, newParentId, newSortOrder) {
  return request({
    url: `/knowledge/documents/${id}/move`,
    method: 'post',
    params: { newParentId, newSortOrder },
  })
}

/**
 * 关联文档到项目
 * @param {number} documentId - 文档ID
 * @param {number} projectId - 项目ID
 * @param {string} relationType - 关联类型
 */
export function linkDocumentToProject(documentId, projectId, relationType) {
  return request({
    url: `/knowledge/documents/${documentId}/link-project`,
    method: 'post',
    params: { projectId, relationType },
  })
}

/**
 * 获取项目关联的文档
 * @param {number} projectId - 项目ID
 */
export function getProjectDocuments(projectId) {
  return request({
    url: `/knowledge/projects/${projectId}/documents`,
    method: 'get',
  })
}

/**
 * 推荐相关文档 (AI功能)
 * @param {number} projectId - 项目ID
 */
export function recommendDocuments(projectId) {
  return request({
    url: `/knowledge/projects/${projectId}/recommend-documents`,
    method: 'get',
  })
}

/**
 * 收藏文档
 * @param {number} documentId - 文档ID
 * @param {number} userId - 用户ID
 */
export function favoriteDocument(documentId, userId) {
  return request({
    url: `/knowledge/documents/${documentId}/favorite`,
    method: 'post',
    params: { userId },
  })
}

/**
 * 取消收藏文档
 * @param {number} documentId - 文档ID
 * @param {number} userId - 用户ID
 */
export function unfavoriteDocument(documentId, userId) {
  return request({
    url: `/knowledge/documents/${documentId}/favorite`,
    method: 'delete',
    params: { userId },
  })
}

/**
 * 获取用户收藏
 * @param {number} userId - 用户ID
 */
export function getUserFavorites(userId) {
  return request({
    url: '/knowledge/favorites',
    method: 'get',
    params: { userId },
  })
}

// ========== 空间详情 ==========

export function getSpace(id) {
  return request({
    url: `/knowledge/spaces/${id}`,
    method: 'get',
  })
}

// ========== 空间成员管理 ==========

export function getSpaceMembers(spaceId) {
  return request({
    url: `/knowledge/spaces/${spaceId}/members`,
    method: 'get',
  })
}

export function addSpaceMember(spaceId, userId, privilege = 'viewer') {
  return request({
    url: `/knowledge/spaces/${spaceId}/members`,
    method: 'post',
    params: { userId, privilege },
  })
}

export function updateMemberPrivilege(memberId, privilege) {
  return request({
    url: `/knowledge/spaces/members/${memberId}`,
    method: 'put',
    params: { privilege },
  })
}

export function removeSpaceMember(memberId) {
  return request({
    url: `/knowledge/spaces/members/${memberId}`,
    method: 'delete',
  })
}

// ========== 文档关注 ==========

export function followDocument(documentId, userId) {
  return request({
    url: `/knowledge/documents/${documentId}/follow`,
    method: 'post',
    params: { userId },
  })
}

export function unfollowDocument(documentId, userId) {
  return request({
    url: `/knowledge/documents/${documentId}/follow`,
    method: 'delete',
    params: { userId },
  })
}

export function getUserFollowedDocuments(userId) {
  return request({
    url: '/knowledge/follows',
    method: 'get',
    params: { userId },
  })
}

export function getDocumentFollowers(documentId) {
  return request({
    url: `/knowledge/documents/${documentId}/followers`,
    method: 'get',
  })
}

// ========== 文档版本 ==========

export function getDocumentVersions(documentId) {
  return request({
    url: `/knowledge/documents/${documentId}/versions`,
    method: 'get',
  })
}

export function restoreDocumentVersion(documentId, version) {
  return request({
    url: `/knowledge/documents/${documentId}/restore/${version}`,
    method: 'post',
  })
}

// ========== 文档操作日志 ==========

export function getDocumentLogs(documentId) {
  return request({
    url: `/knowledge/documents/${documentId}/logs`,
    method: 'get',
  })
}

export function getSpaceLogs(spaceId) {
  return request({
    url: `/knowledge/spaces/${spaceId}/logs`,
    method: 'get',
  })
}

// ========== 文档评论 ==========

export function getDocumentComments(documentId) {
  return request({
    url: `/knowledge/documents/${documentId}/comments`,
    method: 'get',
  })
}

export function addComment(documentId, userId, content, quoteText, position, mentions) {
  return request({
    url: `/knowledge/documents/${documentId}/comments`,
    method: 'post',
    params: { userId, content, quoteText, position, mentions },
  })
}

export function replyComment(commentId, userId, content, mentions) {
  return request({
    url: `/knowledge/comments/${commentId}/reply`,
    method: 'post',
    params: { userId, content, mentions },
  })
}

export function deleteComment(commentId, userId) {
  return request({
    url: `/knowledge/comments/${commentId}`,
    method: 'delete',
    params: { userId },
  })
}

export function resolveComment(commentId) {
  return request({
    url: `/knowledge/comments/${commentId}/resolve`,
    method: 'put',
  })
}

export function reopenComment(commentId) {
  return request({
    url: `/knowledge/comments/${commentId}/reopen`,
    method: 'put',
  })
}

export function getUserMentions(userId) {
  return request({
    url: '/knowledge/mentions',
    method: 'get',
    params: { userId },
  })
}

// ========== 在空间内创建文档 ==========

export function createDocumentInSpace(spaceId, data) {
  return request({
    url: `/knowledge/spaces/${spaceId}/documents`,
    method: 'post',
    data,
  })
}

// ========== 文档模板 ==========

export function getTemplates(category) {
  return request({
    url: '/knowledge/templates',
    method: 'get',
    params: category ? { category } : {},
  })
}

export function createTemplate(data) {
  return request({
    url: '/knowledge/templates',
    method: 'post',
    params: data,
  })
}

export function createDocumentFromTemplate(templateId, spaceId, userId, title) {
  return request({
    url: `/knowledge/templates/${templateId}/create-document`,
    method: 'post',
    params: { spaceId, userId, title },
  })
}

export function deleteTemplate(templateId) {
  return request({
    url: `/knowledge/templates/${templateId}`,
    method: 'delete',
  })
}
