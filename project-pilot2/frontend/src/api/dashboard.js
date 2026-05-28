import request from '@/utils/request'

/**
 * 总览统计 API
 */

/**
 * 获取收入统计
 * @param {Object} params - 查询参数
 * @param {string} params.startDate - 开始日期
 * @param {string} params.endDate - 结束日期
 */
export function getRevenueStats(params) {
  return request({
    url: '/dashboard/revenue-stats',
    method: 'get',
    params,
  })
}

/**
 * 获取总体统计
 * @param {Object} params - 查询参数
 * @param {string} params.startDate - 开始日期
 * @param {string} params.endDate - 结束日期
 */
export function getOverallStats(params) {
  return request({
    url: '/dashboard/overall-stats',
    method: 'get',
    params,
  })
}

/**
 * 获取线索统计
 * @param {Object} params - 查询参数
 * @param {string} params.startDate - 开始日期
 * @param {string} params.endDate - 结束日期
 */
export function getLeadsStats(params) {
  return request({
    url: '/dashboard/total-leads-stats',
    method: 'get',
    params,
  })
}

/**
 * 获取热门产品
 * @param {Object} params - 查询参数
 * @param {number} params.limit - 返回数量限制
 */
export function getTopProducts(params) {
  return request({
    url: '/dashboard/top-products',
    method: 'get',
    params,
  })
}

/**
 * 获取业绩最佳人员
 * @param {Object} params - 查询参数
 * @param {number} params.limit - 返回数量限制
 */
export function getTopPersons(params) {
  return request({
    url: '/dashboard/top-persons',
    method: 'get',
    params,
  })
}

/**
 * 获取按阶段分组的线索统计
 * @param {Object} params - 查询参数
 */
export function getLeadsByStages(params) {
  return request({
    url: '/dashboard/leads-by-stages',
    method: 'get',
    params,
  })
}

export function getRevenueBySources(params) {
  return request({
    url: '/dashboard/revenue-by-sources',
    method: 'get',
    params,
  })
}

export function getRevenueByTypes(params) {
  return request({
    url: '/dashboard/revenue-by-types',
    method: 'get',
    params,
  })
}
