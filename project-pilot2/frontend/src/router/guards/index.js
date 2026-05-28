/**
 * 路由守卫链 - 统一入口
 * 按顺序执行：Meta -> Auth -> Permission -> Route
 */

import { metaGuard } from './metaGuard'
import { authGuard } from './authGuard'
import { permissionGuard } from './permissionGuard'
import { routeGuard } from './routeGuard'

/**
 * 守卫链执行器
 * @param {Object} to - 目标路由
 * @param {Object} from - 来源路由
 * @param {Function} next - 路由跳转函数
 */
export async function executeGuardChain(to, from, next) {
  try {
    // 1. Meta 守卫：处理页面标题、布局等元信息
    const metaResult = await metaGuard(to, from)
    if (metaResult !== true) {
      return next(metaResult)
    }

    // 2. Auth 守卫：认证检查
    const authResult = await authGuard(to, from)
    if (authResult !== true) {
      return next(authResult)
    }

    // 3. Permission 守卫：权限验证
    const permissionResult = await permissionGuard(to, from)
    if (permissionResult !== true) {
      return next(permissionResult)
    }

    // 4. Route 守卫：路由访问控制（重定向等）
    const routeResult = await routeGuard(to, from)
    if (routeResult !== true) {
      return next(routeResult)
    }

    // 所有守卫通过，允许访问
    next()
  } catch (error) {
    console.error('路由守卫执行错误:', error)
    // 发生错误时跳转到登录页
    next({ path: '/login', query: { redirect: to.fullPath } })
  }
}

/**
 * 安装路由守卫到 router 实例
 * @param {Object} router - Vue Router 实例
 */
export function installGuards(router) {
  router.beforeEach(executeGuardChain)
}
