import request from '@/utils/request'

// Admin banner management (requires SUPER_ADMIN role)
export const adminBannerApi = {
  list: params => request.get('/admin/banners', { params }),

  detail: id => request.get(`/admin/banners/${id}`),

  create: data => request.post('/admin/banners', data),

  update: (id, data) => request.put(`/admin/banners/${id}`, data),

  publish: id => request.post(`/admin/banners/${id}/publish`),

  offline: id => request.post(`/admin/banners/${id}/offline`),

  delete: id => request.delete(`/admin/banners/${id}`),
}

// User-facing banner endpoints
export const bannerApi = {
  getActive: (position = 'TOP') => request.get('/banners/active', { params: { position } }),

  dismiss: id => request.post(`/banners/${id}/dismiss`),
}
