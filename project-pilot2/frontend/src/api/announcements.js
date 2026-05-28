import request from '@/utils/request'

// Admin announcement management (requires SUPER_ADMIN role)
export const adminAnnouncementApi = {
  list: params => request.get('/admin/announcements', { params }),

  detail: id => request.get(`/admin/announcements/${id}`),

  create: data => request.post('/admin/announcements', data),

  update: (id, data) => request.put(`/admin/announcements/${id}`, data),

  publish: id => request.post(`/admin/announcements/${id}/publish`),

  offline: id => request.post(`/admin/announcements/${id}/offline`),

  delete: id => request.delete(`/admin/announcements/${id}`),
}

// User-facing announcement endpoints
export const announcementApi = {
  getActive: () => request.get('/announcements/active'),

  getDetail: id => request.get(`/announcements/${id}`),

  markRead: id => request.post(`/announcements/${id}/read`),
}
