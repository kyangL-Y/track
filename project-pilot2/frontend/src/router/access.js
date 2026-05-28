export const PUBLIC_PATH_PREFIXES = [
  '/login',
  '/register',
  '/forgot-password',
  '/reset-password',
  '/public/form',
  '/client-portal',
]

export function routeMatchesPath(path, prefix) {
  if (!path || !prefix) return false
  return path === prefix || path.startsWith(`${prefix}/`)
}

function isPublicPath(path) {
  return PUBLIC_PATH_PREFIXES.some(prefix => routeMatchesPath(path, prefix))
}

function isAdminPath(path) {
  return routeMatchesPath(path, '/admin')
}

export function normalizeRouteMeta(routeLike = {}) {
  const meta = routeLike.meta || {}
  const path = routeLike.path || ''
  const audience =
    meta.audience ??
    (meta.layout === 'anonymous' || isPublicPath(path)
      ? 'public'
      : meta.adminOnly || isAdminPath(path)
        ? 'admin'
        : 'member')
  const visibility = meta.visibility ?? (audience === 'public' ? 'public' : 'private')

  return {
    ...meta,
    audience,
    visibility,
  }
}

export function canAccessRoute(userStore, routeLike = {}) {
  const meta = normalizeRouteMeta(routeLike)

  if (meta.audience === 'public') {
    return true
  }
  if (meta.audience === 'admin') {
    return Boolean(userStore?.isAdmin)
  }
  return Boolean(userStore?.isLoggedIn)
}

export function decorateRoutesWithAccessMeta(routes = []) {
  return routes.map(route => {
    const meta = normalizeRouteMeta(route)
    const nextRoute = {
      ...route,
      meta,
    }

    if (Array.isArray(route.children) && route.children.length) {
      nextRoute.children = decorateRoutesWithAccessMeta(route.children)
    }

    return nextRoute
  })
}

export function filterAccessibleMenuItems(userStore, items = []) {
  return items
    .map(item => {
      const nextItem = { ...item }
      if (Array.isArray(item.children) && item.children.length) {
        nextItem.children = filterAccessibleMenuItems(userStore, item.children)
      }
      return nextItem
    })
    .filter(item => {
      const hasVisibleChildren = Array.isArray(item.children) && item.children.length > 0
      return canAccessRoute(userStore, item) || hasVisibleChildren
    })
}
