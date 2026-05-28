import request from '@/utils/request'

/**
 * 活动管理 API
 */

/**
 * 获取活动列表
 * @param {Object} params - 查询参数
 * @param {number} params.page - 页码
 * @param {number} params.size - 每页数量
 * @param {string} params.keyword - 搜索关键词
 */
export function getActivities(params) {
  return request({
    url: '/activities',
    method: 'get',
    params,
  })
}

/**
 * 获取活动详情
 * @param {number} id - 活动ID
 */
export function getActivity(id) {
  return request({
    url: `/activities/${id}`,
    method: 'get',
  })
}

/**
 * 创建活动
 * @param {Object} data - 活动数据
 */
export function createActivity(data) {
  return request({
    url: '/activities',
    method: 'post',
    data,
  })
}

/**
 * 更新活动
 * @param {number} id - 活动ID
 * @param {Object} data - 活动数据
 */
export function updateActivity(id, data) {
  return request({
    url: `/activities/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除活动
 * @param {number} id - 活动ID
 */
export function deleteActivity(id) {
  return request({
    url: `/activities/${id}`,
    method: 'delete',
  })
}

/**
 * 获取日历活动
 * @param {Object} params - 查询参数
 * @param {string} params.startDate - 开始日期
 * @param {string} params.endDate - 结束日期
 */
export function getCalendarActivities(params) {
  return request({
    url: '/activities/calendar',
    method: 'get',
    params,
  })
}

/**
 * 更新活动状态
 * @param {number} id - 活动ID
 * @param {Object} data - 状态数据
 */
export function updateActivityStatus(id, data) {
  return request({
    url: `/activities/${id}/status`,
    method: 'put',
    data,
  })
}
