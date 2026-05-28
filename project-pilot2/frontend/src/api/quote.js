import request from '@/utils/request'

/**
 * 报价管理 API
 */

/**
 * 获取报价列表
 * @param {Object} params - 查询参数
 * @param {number} params.page - 页码
 * @param {number} params.size - 每页数量
 * @param {string} params.keyword - 搜索关键词
 */
export function getQuotes(params) {
  return request({
    url: '/quotes',
    method: 'get',
    params,
  })
}

/**
 * 获取报价详情
 * @param {number} id - 报价ID
 */
export function getQuote(id) {
  return request({
    url: `/quotes/${id}`,
    method: 'get',
  })
}

/**
 * 创建报价
 * @param {Object} data - 报价数据
 */
export function createQuote(data) {
  return request({
    url: '/quotes',
    method: 'post',
    data,
  })
}

/**
 * 更新报价
 * @param {number} id - 报价ID
 * @param {Object} data - 报价数据
 */
export function updateQuote(id, data) {
  return request({
    url: `/quotes/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除报价
 * @param {number} id - 报价ID
 */
export function deleteQuote(id) {
  return request({
    url: `/quotes/${id}`,
    method: 'delete',
  })
}

/**
 * 下载报价PDF
 * @param {number} id - 报价ID
 */
export function downloadQuotePDF(id) {
  return request({
    url: `/quotes/${id}/pdf`,
    method: 'get',
    responseType: 'blob',
  })
}

export function convertQuoteToProject(id) {
  return request({
    url: `/quotes/${id}/convert-to-project`,
    method: 'post',
  })
}
