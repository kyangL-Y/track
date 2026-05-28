import request from '@/utils/request'

export function getPublicForm(token) {
  return request.get(`/public/forms/${token}`)
}

export function submitPublicForm(token, data) {
  return request.post(`/public/forms/${token}/submit`, data)
}
