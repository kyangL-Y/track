function normalizeNumber(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : 0
}

function cleanupQuery(query = {}) {
  return Object.fromEntries(
    Object.entries(query).filter(
      ([, value]) => value !== undefined && value !== null && value !== ''
    )
  )
}

function buildRoute(path, routeQueryBase = {}, extraQuery = {}) {
  return {
    path,
    query: cleanupQuery({
      ...routeQueryBase,
      ...extraQuery,
    }),
  }
}

function createAction({ key, label, description, to, tone = 'primary', ctaLabel = '去执行' }) {
  if (!to) return null
  return { key, label, description, to, tone, ctaLabel }
}

function isCompletedStatus(status) {
  return ['已完成', '已交付', 'completed', 'done'].includes(status)
}

function isActiveStatus(status) {
  return ['进行中', '执行中', 'in_progress', 'active'].includes(status)
}

function buildRenewalDraft(projectName) {
  const safeProjectName = projectName || '项目'
  return {
    type: 'feature',
    priority: 'P1',
    title: `${safeProjectName}续约复盘`,
    description: '复盘已交付成果、客户反馈和下一轮合作空间，形成续约或增购推进动作。',
  }
}

function getProjectHealthScore(project) {
  return normalizeNumber(project?.healthScore ?? project?.health_score)
}

function getProjectRiskCount(project) {
  return normalizeNumber(project?.riskCount ?? project?.risk_count)
}

function getProjectStatus(project) {
  return project?.status || ''
}

function isRiskProject(project) {
  return (
    getProjectRiskCount(project) > 0 ||
    getProjectHealthScore(project) < 60 ||
    getProjectStatus(project) === '延期'
  )
}

/**
 * Build the project list tracking panel model.
 * @param {Array<object>} projects
 * @param {{ routeQueryBase?: object, clientId?: string|number|null }} options
 * @returns {object}
 */
export function buildProjectListTrackingPanel(projects = [], options = {}) {
  const routeQueryBase = options.routeQueryBase || {}
  const clientId = options.clientId ?? null
  const projectList = Array.isArray(projects) ? projects.filter(Boolean) : []
  const riskProjects = projectList.filter(isRiskProject)
  const activeProjects = projectList.filter(
    project =>
      !isCompletedStatus(getProjectStatus(project)) && isActiveStatus(getProjectStatus(project))
  )
  const closureProjects = projectList.filter(project =>
    isCompletedStatus(getProjectStatus(project))
  )
  const avgHealthScore = projectList.length
    ? Math.round(
        projectList.reduce((sum, project) => sum + getProjectHealthScore(project), 0) /
          projectList.length
      )
    : 0

  const createProjectRoute = buildRoute('/projects/create', routeQueryBase, {
    clientId,
    type: clientId ? '大客户合作' : undefined,
  })
  const riskProject = riskProjects[0] || null
  const activeProject = activeProjects[0] || riskProjects[0] || null
  const closureProject = closureProjects[0] || null

  let currentStage = {
    key: 'bootstrap',
    label: '待立项',
    tone: 'info',
    reason: '当前还没有项目，建议先创建项目并补齐目标、时间线和负责人。',
  }

  if (riskProject) {
    currentStage = {
      key: 'risk',
      label: '风险排查',
      tone: 'warning',
      reason: `${riskProject.name || '当前项目'} 已出现风险、延期或健康分预警，建议优先排查执行任务。`,
    }
  } else if (activeProject) {
    currentStage = {
      key: 'execution',
      label: '推进交付',
      tone: 'primary',
      reason: `当前有 ${activeProjects.length} 个项目处于执行中，建议持续跟进交付节奏和负责人协同。`,
    }
  } else if (closureProject) {
    currentStage = {
      key: 'renewal',
      label: '续约收口',
      tone: 'success',
      reason: `${closureProject.name || '已交付项目'} 已进入收口阶段，建议尽快安排复盘与续约动作。`,
    }
  }

  const renewalDraft = buildRenewalDraft(closureProject?.name)
  const actions = [
    riskProject
      ? createAction({
          key: 'risk-project',
          label: '查看风险项目',
          description: `${riskProject.name || '当前项目'} 需要优先排查风险项、延期节点和阻塞原因。`,
          to: buildRoute(`/projects/${riskProject.id}`, routeQueryBase),
          tone: 'warning',
          ctaLabel: '去排查',
        })
      : null,
    activeProject
      ? createAction({
          key: 'project-tasks',
          label: '查看执行任务',
          description: `${activeProject.name || '当前项目'} 正在推进中，可直接进入任务页继续盯交付节奏。`,
          to: buildRoute('/tasks', routeQueryBase, { projectId: activeProject.id }),
          tone: 'primary',
          ctaLabel: '去跟进',
        })
      : null,
    closureProject
      ? createAction({
          key: 'renewal-task',
          label: '发起续约任务',
          description: `为 ${closureProject.name || '已交付项目'} 自动生成续约/复盘任务草稿，推动交付后的下一轮合作。`,
          to: buildRoute('/tasks/create', routeQueryBase, {
            projectId: closureProject.id,
            ...renewalDraft,
          }),
          tone: 'success',
          ctaLabel: '去发起',
        })
      : null,
    createAction({
      key: 'create-project',
      label: projectList.length > 0 ? '补充新项目' : '创建首个项目',
      description:
        projectList.length > 0
          ? '继续补充新的跟进项目，避免客户经营只停留在已交付阶段。'
          : '先创建首个项目，形成可执行的交付和任务跟踪链路。',
      to: createProjectRoute,
      tone: 'info',
      ctaLabel: projectList.length > 0 ? '去立项' : '去创建',
    }),
  ].filter(Boolean)

  return {
    currentStage,
    metrics: {
      totalProjects: projectList.length,
      activeCount: activeProjects.length,
      riskCount: riskProjects.length,
      closureCount: closureProjects.length,
      avgHealthScore,
    },
    actions: actions.slice(0, 4),
  }
}
