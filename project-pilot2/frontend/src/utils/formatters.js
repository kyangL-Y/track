/**
 * Shared formatting utilities for the entire application.
 * Import from '@/utils/formatters' instead of defining inline.
 */

/**
 * Format a date value to a localized date string (zh-CN).
 * @param {string|number|Date|null} date
 * @returns {string}
 */
export function formatDate(date) {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

/**
 * Format a date value to a localized date+time string (zh-CN).
 * @param {string|number|Date|null} date
 * @returns {string}
 */
export function formatDateTime(date) {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

/**
 * Format a number as CNY currency.
 * @param {number|string} amount
 * @param {{ decimals?: boolean }} options - If decimals=true, show 2 decimal places
 * @returns {string}
 */
export function formatCurrency(amount, { decimals = false } = {}) {
  const num = Number(amount) || 0
  if (decimals) {
    return `¥${num.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
  }
  return `¥${num.toLocaleString('zh-CN')}`
}

/**
 * Format a number as CNY using Intl.NumberFormat (for invoices/quotes).
 * @param {number|string} amount
 * @returns {string}
 */
export function formatCurrencyFull(amount) {
  return new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY' }).format(
    Number(amount) || 0
  )
}

/**
 * Format a relative time string (e.g., "3分钟前", "2小时前").
 * @param {string|number|Date} time
 * @returns {string}
 */
export function formatTimeAgo(time) {
  if (!time) return ''
  const now = Date.now()
  const diff = now - new Date(time).getTime()
  const seconds = Math.floor(diff / 1000)
  if (seconds < 60) return '刚刚'
  const minutes = Math.floor(seconds / 60)
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}小时前`
  const days = Math.floor(hours / 24)
  if (days < 30) return `${days}天前`
  return formatDate(time)
}

/**
 * Extract a list from various API response shapes.
 * Handles: raw array, { records: [] }, { list: [] }, { data: [] }
 * @param {any} response - The API response
 * @returns {Array}
 */
export function extractList(response) {
  if (Array.isArray(response)) return response
  if (Array.isArray(response?.records)) return response.records
  if (Array.isArray(response?.list)) return response.list
  if (Array.isArray(response?.data)) return response.data
  return []
}

/**
 * Show an API error toast with consistent formatting.
 * Extracts the message from Axios error response or uses fallback.
 * @param {Error} error - The caught error
 * @param {string} fallback - Fallback message if no server message available
 */
export function showApiError(error, fallback = '操作失败') {
  const message = error?.response?.data?.message || fallback
  window.$toast?.error(message)
  console.error(fallback + ':', error)
}
