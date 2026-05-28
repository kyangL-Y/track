function cleanupQuery(query = {}) {
  return Object.fromEntries(
    Object.entries(query).filter(
      ([, value]) => value !== undefined && value !== null && value !== ''
    )
  )
}

export function readQueryString(value) {
  if (Array.isArray(value)) return value[0] || ''
  return typeof value === 'string' ? value : ''
}

export function buildSourceContext(query = {}, fallbackReturnTo = '') {
  const from = readQueryString(query.from)
  const returnTo = readQueryString(query.returnTo) || fallbackReturnTo

  return {
    from,
    returnTo,
    clientId: readQueryString(query.clientId),
    clientName: readQueryString(query.clientName),
    focus: readQueryString(query.focus),
  }
}

export function buildRouteQueryBase(sourceContext = {}, extraQuery = {}) {
  return cleanupQuery({
    from: sourceContext.from,
    returnTo: sourceContext.returnTo,
    clientId: sourceContext.clientId,
    clientName: sourceContext.clientName,
    focus: sourceContext.focus,
    ...extraQuery,
  })
}

export function getSourceLabel(from = '') {
  const map = {
    'client-insights': '客户洞察',
    'dashboard-cockpit': '经营驾驶舱',
  }
  return map[from] || '上游入口'
}

export function getSourceBackLabel(from = '') {
  const map = {
    'client-insights': '返回洞察',
    'dashboard-cockpit': '返回驾驶舱',
  }
  return map[from] || '返回来源'
}
