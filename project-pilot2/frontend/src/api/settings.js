import request from '@/utils/request'

// ===== Webhooks =====

export function getWebhook(id) {
  return request({ url: `/webhooks/${id}`, method: 'get' })
}

export function createWebhook(data) {
  return request({ url: '/webhooks', method: 'post', data })
}

export function updateWebhook(id, data) {
  return request({ url: `/webhooks/${id}`, method: 'put', data })
}

// ===== Groups =====

export function getGroup(url) {
  return request({ url, method: 'get' })
}

export function createGroup(data) {
  return request({ url: '/groups', method: 'post', data })
}

export function updateGroup(id, data) {
  return request({ url: `/groups/${id}`, method: 'put', data })
}

// ===== Configuration =====

export function getImplementationStatus() {
  return request({ url: '/configuration/implementation-status', method: 'get' })
}

export function searchConfiguration(params) {
  return request({ url: '/configuration/search', method: 'get', params })
}

export function getConfiguration(category, key) {
  return request({ url: `/configuration/${category}/${key}`, method: 'get' })
}

export function saveConfiguration(category, key, data) {
  return request({ url: `/configuration/${category}/${key}`, method: 'post', data })
}

// ===== Lead Sources =====

export function getLeadSource(url) {
  return request({ url, method: 'get' })
}

export function createLeadSource(data) {
  return request({ url: '/lead-sources', method: 'post', data })
}

export function updateLeadSource(id, data) {
  return request({ url: `/lead-sources/${id}`, method: 'put', data })
}

// ===== Lead Types =====

export function getLeadType(url) {
  return request({ url, method: 'get' })
}

export function createLeadType(data) {
  return request({ url: '/lead-types', method: 'post', data })
}

export function updateLeadType(id, data) {
  return request({ url: `/lead-types/${id}`, method: 'put', data })
}

// ===== Tags =====

export function getTag(id) {
  return request({ url: `/tags/${id}`, method: 'get' })
}

export function createTag(data) {
  return request({ url: '/tags', method: 'post', data })
}

export function updateTag(id, data) {
  return request({ url: `/tags/${id}`, method: 'put', data })
}

// ===== Attributes =====

export function getAttribute(id) {
  return request({ url: `/attributes/${id}`, method: 'get' })
}

export function getAttributeOptions(id) {
  return request({ url: `/attributes/${id}/options`, method: 'get' })
}

export function createAttribute(data) {
  return request({ url: '/attributes', method: 'post', data })
}

export function updateAttribute(id, data) {
  return request({ url: `/attributes/${id}`, method: 'put', data })
}

// ===== Web Forms =====

export function getWebForm(id) {
  return request({ url: `/web-forms/${id}`, method: 'get' })
}

export function createWebForm(data) {
  return request({ url: '/web-forms', method: 'post', data })
}

export function updateWebForm(id, data) {
  return request({ url: `/web-forms/${id}`, method: 'put', data })
}

// ===== Pipelines =====

export function getPipeline(id) {
  return request({ url: `/lead-pipelines/${id}`, method: 'get' })
}

export function createPipeline(data) {
  return request({ url: '/lead-pipelines', method: 'post', data })
}

export function updatePipeline(id, data) {
  return request({ url: `/lead-pipelines/${id}`, method: 'put', data })
}

// ===== Roles =====

export function getRole(id) {
  return request({ url: `/roles/${id}`, method: 'get' })
}

export function getRoles() {
  return request({ url: '/roles', method: 'get' })
}

export function createRole(data) {
  return request({ url: '/roles', method: 'post', data })
}

export function updateRole(id, data) {
  return request({ url: `/roles/${id}`, method: 'put', data })
}

// ===== Groups (for user form) =====

export function getGroups() {
  return request({ url: '/groups', method: 'get' })
}

// ===== Data Transfer / Imports =====

export function createImport(data, config) {
  return request({ url: '/data-transfer/imports', method: 'post', data, ...config })
}

export function getImport(id) {
  return request({ url: `/data-transfer/imports/${id}`, method: 'get' })
}

export function updateImport(id, data, config) {
  return request({ url: `/data-transfer/imports/${id}`, method: 'post', data, ...config })
}

export function getImportStatus(id) {
  return request({ url: `/data-transfer/imports/${id}/status`, method: 'get' })
}

export function startImport(id) {
  return request({ url: `/data-transfer/imports/${id}/start`, method: 'post' })
}

// ===== Marketing Events =====

export function getMarketingEvents() {
  return request({ url: '/marketing/events', method: 'get' })
}

export function createMarketingEvent(data) {
  return request({ url: '/marketing/events', method: 'post', data })
}

export function updateMarketingEvent(id, data) {
  return request({ url: `/marketing/events/${id}`, method: 'put', data })
}

export function deleteMarketingEvent(id) {
  return request({ url: `/marketing/events/${id}`, method: 'delete' })
}

// ===== Marketing Campaigns =====

export function getCampaign(id) {
  return request({ url: `/marketing/campaigns/${id}`, method: 'get' })
}

export function createCampaign(data) {
  return request({ url: '/marketing/campaigns', method: 'post', data })
}

export function updateCampaign(id, data) {
  return request({ url: `/marketing/campaigns/${id}`, method: 'put', data })
}

export function deleteCampaign(id) {
  return request({ url: `/marketing/campaigns/${id}`, method: 'delete' })
}

// ===== Warehouses =====

export function getWarehouse(id) {
  return request({ url: `/warehouses/${id}`, method: 'get' })
}

export function createWarehouse(data) {
  return request({ url: '/warehouses', method: 'post', data })
}

export function updateWarehouse(id, data) {
  return request({ url: `/warehouses/${id}`, method: 'put', data })
}

// ===== Locations =====

export function getLocations(params) {
  return request({ url: '/locations', method: 'get', params })
}

export function createLocation(data) {
  return request({ url: '/locations', method: 'post', data })
}

export function deleteLocation(id) {
  return request({ url: `/locations/${id}`, method: 'delete' })
}

// ===== Auth (profile/account) =====

export function updateCurrentUser(data, config) {
  return request({ url: '/auth/me', method: 'put', data, ...config })
}
