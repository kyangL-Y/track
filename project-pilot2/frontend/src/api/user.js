import request from '@/utils/request'

/**
 * 用户管理 API
 */

/**
 * 获取用户列表
 * @param {Object} params - 查询参数
 * @param {number} params.page - 页码
 * @param {number} params.size - 每页数量
 * @param {string} params.keyword - 搜索关键词
 */
export function getUsers(params) {
  return request({
    url: '/users',
    method: 'get',
    params,
  })
}

/**
 * 获取用户详情
 * @param {number} id - 用户ID
 */
export function getUser(id) {
  return request({
    url: `/users/${id}`,
    method: 'get',
  })
}

/**
 * 创建用户
 * @param {Object} data - 用户数据
 */
export function createUser(data) {
  return request({
    url: '/users',
    method: 'post',
    data,
  })
}

/**
 * 更新用户
 * @param {number} id - 用户ID
 * @param {Object} data - 用户数据
 */
export function updateUser(id, data) {
  return request({
    url: `/users/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除用户
 * @param {number} id - 用户ID
 */
export function deleteUser(id) {
  return request({
    url: `/users/${id}`,
    method: 'delete',
  })
}

/**
 * 批量删除用户
 * @param {number[]} ids - 用户ID列表
 */
export function batchDeleteUsers(ids) {
  return request({
    url: '/users',
    method: 'delete',
    data: ids,
  })
}

/**
 * 搜索用户
 * @param {Object} params - 搜索参数
 * @param {string} params.keyword - 搜索关键词
 */
export function searchUsers(params) {
  return request({
    url: '/users/search',
    method: 'get',
    params,
  })
}
