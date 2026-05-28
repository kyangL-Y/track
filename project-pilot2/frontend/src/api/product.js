import request from '@/utils/request'

/**
 * 产品管理 API
 */

/**
 * 获取产品列表
 * @param {Object} params - 查询参数
 * @param {number} params.page - 页码
 * @param {number} params.size - 每页数量
 * @param {string} params.keyword - 搜索关键词
 */
export function getProducts(params) {
  return request({
    url: '/products',
    method: 'get',
    params,
  })
}

/**
 * 获取产品详情
 * @param {number} id - 产品ID
 */
export function getProduct(id) {
  return request({
    url: `/products/${id}`,
    method: 'get',
  })
}

/**
 * 创建产品
 * @param {Object} data - 产品数据
 */
export function createProduct(data) {
  return request({
    url: '/products',
    method: 'post',
    data,
  })
}

/**
 * 更新产品
 * @param {number} id - 产品ID
 * @param {Object} data - 产品数据
 */
export function updateProduct(id, data) {
  return request({
    url: `/products/${id}`,
    method: 'put',
    data,
  })
}

/**
 * 删除产品
 * @param {number} id - 产品ID
 */
export function deleteProduct(id) {
  return request({
    url: `/products/${id}`,
    method: 'delete',
  })
}

export function exportProducts() {
  return request({
    url: '/products/export',
    method: 'get',
    responseType: 'blob',
  })
}
