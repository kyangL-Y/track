/**
 * Meta 守卫：处理页面标题、布局等元信息
 */

/**
 * 设置页面标题
 * @param {Object} to - 目标路由
 */
function setPageTitle(to) {
  const title = to.meta.title
  document.title = title ? `${title} - ProjectPilot` : 'ProjectPilot'
}

/**
 * Meta 守卫执行函数
 * @param {Object} to - 目标路由
 * @param {Object} from - 来源路由
 * @returns {boolean|Object} true 表示通过，Object 表示重定向
 */
export async function metaGuard(to, from) {
  // 设置页面标题
  setPageTitle(to)

  // Meta 守卫总是通过，只负责设置元信息
  return true
}
