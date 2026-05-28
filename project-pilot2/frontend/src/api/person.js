import request from '@/utils/request'

/**
 * 联系人管理 API
 */

export function getPersons(params) {
  return request({ url: '/persons', method: 'get', params })
}

export function getPerson(id) {
  return request({ url: `/persons/${id}`, method: 'get' })
}

export function createPerson(data) {
  return request({ url: '/persons', method: 'post', data })
}

export function updatePerson(id, data) {
  return request({ url: `/persons/${id}`, method: 'put', data })
}

export function deletePerson(id) {
  return request({ url: `/persons/${id}`, method: 'delete' })
}

/**
 * 搜索联系人
 * @param {Object} params - 搜索参数
 * @param {string} params.keyword - 搜索关键词
 */
export function searchPersons(params) {
  return request({ url: '/persons/search', method: 'get', params })
}

/**
 * 获取联系人活动列表
 * @param {number} id - 联系人ID
 */
export function getPersonActivities(id) {
  return request({ url: `/persons/${id}/activities`, method: 'get' })
}

/**
 * 创建联系人活动
 * @param {number} id - 联系人ID
 * @param {Object} data - 活动数据
 */
export function createPersonActivity(id, data) {
  return request({ url: `/persons/${id}/activities`, method: 'post', data })
}

export function updatePersonActivity(id, activityId, data) {
  return request({ url: `/persons/${id}/activities/${activityId}`, method: 'put', data })
}

export function deletePersonActivity(id, activityId) {
  return request({ url: `/persons/${id}/activities/${activityId}`, method: 'delete' })
}

/**
 * 获取联系人备注列表
 * @param {number} id - 联系人ID
 */
export function getPersonNotes(id) {
  return request({ url: `/persons/${id}/notes`, method: 'get' })
}

/**
 * 创建联系人备注
 * @param {number} id - 联系人ID
 * @param {Object} data - 备注数据
 */
export function createPersonNote(id, data) {
  return request({ url: `/persons/${id}/notes`, method: 'post', data })
}

export function updatePersonNote(id, noteId, data) {
  return request({ url: `/persons/${id}/notes/${noteId}`, method: 'put', data })
}

export function deletePersonNote(id, noteId) {
  return request({ url: `/persons/${id}/notes/${noteId}`, method: 'delete' })
}

/**
 * 添加联系人标签
 * @param {number} id - 联系人ID
 * @param {Object} data - 标签数据
 */
export function addPersonTag(id, data) {
  return request({ url: `/persons/${id}/tags`, method: 'post', data })
}

/**
 * 删除联系人标签
 * @param {number} id - 联系人ID
 * @param {number} tagId - 标签ID
 */
export function removePersonTag(id, tagId) {
  return request({ url: `/persons/${id}/tags/${tagId}`, method: 'delete' })
}

export function batchDeletePersons(ids) {
  return request({ url: '/persons', method: 'delete', data: ids })
}

export function exportPersons(params) {
  return request({ url: '/persons', method: 'get', params, responseType: 'blob' })
}
