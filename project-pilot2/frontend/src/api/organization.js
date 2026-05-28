import request from '@/utils/request'

/**
 * 组织管理 API
 */

/**
 * 获取组织列表
 * @param {Object} params - 查询参数
 * @param {number} params.page - 页码
 * @param {number} params.size - 每页数量
 * @param {string} params.keyword - 搜索关键词
 */
export function getOrganizations(params) {
  return request({
    url: '/organizations',
    method: 'get',
    params,
  })
}

/**
 * 获取组织详情
 * @param {number} id - 组织ID
 */
export function getOrganization(id) {
  return request({
    url: `/organizations/${id}`,
    method: 'get',
  })
}

/**
 * 创建组织
 * @param {Object} data - 组织数据
 */
export function createOrganization(data) {
  return request({
    url: '/organizations',
    method: 'post',
    data,
  })
}

/**
 * 更新组织
 * @param {number} id - 组织ID
 * @param {Object} data - 组织数据
 */
export function updateOrganization(id, data) {
  return request({
    url: `/organizations/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除组织
 * @param {number} id - 组织ID
 */
export function deleteOrganization(id) {
  return request({
    url: `/organizations/${id}`,
    method: 'delete',
  })
}

export function batchDeleteOrganizations(ids) {
  return request({
    url: '/organizations',
    method: 'delete',
    data: ids,
  })
}
