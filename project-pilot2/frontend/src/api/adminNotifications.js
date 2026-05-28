import request from '@/utils/request'

export const adminNotificationApi = {
  // Send notification to a single user (requires SUPER_ADMIN role)
  send: data => request.post('/notifications/send', data),

  // Batch send notifications to multiple users (requires SUPER_ADMIN role)
  batchSend: data => request.post('/notifications/batch-send', data),
}
