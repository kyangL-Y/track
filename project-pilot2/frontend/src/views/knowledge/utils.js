/**
 * Knowledge module shared utility functions.
 */

// Re-export extractList from the shared utility for backward compatibility
export { extractList } from '@/utils/formatters'

export const getCurrentUserId = () => {
  try {
    const user = JSON.parse(localStorage.getItem('user') || '{}')
    const candidateId = user?.id ?? user?.userId
    const parsedId = Number(candidateId)
    return Number.isFinite(parsedId) && parsedId > 0 ? parsedId : null
  } catch {
    return null
  }
}

export const withCurrentUserParams = extraParams => {
  const params = { ...(extraParams || {}) }
  const userId = getCurrentUserId()
  if (userId !== null) {
    params.userId = userId
  }
  return params
}

export const formatTime = time => {
  if (!time) return '-'
  return new Date(time).toLocaleString()
}

export const formatTimeAgo = time => {
  if (!time) return ''
  const now = Date.now()
  const diff = now - new Date(time).getTime()
  const minutes = Math.floor(diff / 60000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}小时前`
  const days = Math.floor(hours / 24)
  if (days < 30) return `${days}天前`
  return formatTime(time)
}
