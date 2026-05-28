import request from '@/utils/request'

/**
 * 客户管理 API
 */

/**
 * 获取客户列表
 * @param {Object} params - 查询参数
 * @param {number} params.page - 页码
 * @param {number} params.size - 每页数量
 * @param {string} params.keyword - 搜索关键词
 * @param {string} params.strategicLevel - 战略等级
 * @param {string} params.healthStatus - 健康状态
 */
export function getList(params) {
  return request({
    url: '/clients',
    method: 'get',
    params,
  })
}

/**
 * 获取客户详情
 * @param {number} id - 客户ID
 */
export function getDetail(id) {
  return request({
    url: `/clients/${id}`,
    method: 'get',
  })
}

/**
 * 创建客户
 * @param {Object} data - 客户数据
 */
export function create(data) {
  return request({
    url: '/clients',
    method: 'post',
    data,
  })
}

/**
 * 更新客户
 * @param {number} id - 客户ID
 * @param {Object} data - 客户数据
 */
export function update(id, data) {
  return request({
    url: `/clients/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除客户
 * @param {number} id - 客户ID
 */
export function deleteClient(id) {
  return request({
    url: `/clients/${id}`,
    method: 'delete',
  })
}

/**
 * 获取客户洞察
 * @param {number} id - 客户ID
 */
export function getInsights(id) {
  return request({
    url: `/clients/${id}/insights`,
    method: 'get',
  })
}

/**
 * 更新客户健康分
 * @param {number} id - 客户ID
 */
export function updateHealthScore(id) {
  return request({
    url: `/clients/${id}/update-health-score`,
    method: 'post',
  })
}

/**
 * 根据标签搜索客户
 * @param {Array<string>} tags - 标签列表
 */
export function searchByTags(tags) {
  return request({
    url: '/clients/search-by-tags',
    method: 'get',
    params: { tags: tags.join(',') },
  })
}

/**
 * 添加客户标签
 * @param {number} id - 客户ID
 * @param {string} tag - 标签名称
 */
export function addTag(id, tag) {
  return request({
    url: `/clients/${id}/tags`,
    method: 'post',
    data: { tag },
  })
}

/**
 * 删除客户标签
 * @param {number} id - 客户ID
 * @param {string} tag - 标签名称
 */
export function removeTag(id, tag) {
  return request({
    url: `/clients/${id}/tags/${tag}`,
    method: 'delete',
  })
}

// ===== 沟通记录 API =====

/**
 * 获取客户沟通记录列表
 */
export function getCommunications(clientId, params) {
  return request({
    url: `/clients/${clientId}/communications`,
    method: 'get',
    params,
  })
}

/**
 * 创建沟通记录
 */
export function createCommunication(clientId, data) {
  return request({
    url: `/clients/${clientId}/communications`,
    method: 'post',
    data,
  })
}

/**
 * 更新沟通记录
 */
export function updateCommunication(clientId, commId, data) {
  return request({
    url: `/clients/${clientId}/communications/${commId}`,
    method: 'put',
    data,
  })
}

/**
 * 删除沟通记录
 */
export function deleteCommunication(clientId, commId) {
  return request({
    url: `/clients/${clientId}/communications/${commId}`,
    method: 'delete',
  })
}
