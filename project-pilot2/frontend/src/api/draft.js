import request from '@/utils/request'

export function saveDraft(data) {
  return request.post('/drafts', data)
}

export function getDraft() {
  return request.get('/drafts')
}

export function deleteDraft() {
  return request.delete('/drafts')
}
