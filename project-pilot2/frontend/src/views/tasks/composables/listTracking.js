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

function createAction({ key, label, description, to, tone = 'primary', ctaLabel = '去执行' }) {
  if (!to) return null
  return { key, label, description, to, tone, ctaLabel }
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

function isDoneStatus(status) {
  return status === 'done' || status === '已完成'
}

function isOverdueTask(task) {
  if (!task?.dueDate || isDoneStatus(task?.status)) return false
  const today = new Date(new Date().toDateString())
  return new Date(task.dueDate) < today
}

function buildTaskDraft(projectName, kind = 'follow-up') {
  const safeProjectName = projectName || '当前项目'
  if (kind === 'milestone') {
    return {
      type: 'milestone',
      priority: 'P1',
      title: `${safeProjectName}里程碑纠偏`,
      description: '补齐关键里程碑、负责人和预计完成时间，尽快恢复项目交付节奏。',
    }
  }

  if (kind === 'renewal') {
    return {
      type: 'feature',
      priority: 'P1',
      title: `${safeProjectName}续约复盘`,
      description: '复盘当前交付结果、客户反馈和下一轮合作机会，推进续约或增购动作。',
    }
  }

  return {
    type: 'task',
    priority: 'P2',
    title: `${safeProjectName}跟进任务`,
    description: '补充当前阶段的执行任务、负责人和截止时间，形成可持续跟进的任务节奏。',
  }
}

/**
 * Build a detail route that keeps client insight context.
 * @param {string|number} taskId
 * @param {object} routeQueryBase
 * @returns {{path: string, query: object}}
 */
export function buildTaskDetailRoute(taskId, routeQueryBase = {}) {
  return buildRoute(`/tasks/${taskId}`, routeQueryBase)
}

/**
 * Build an edit route that keeps client insight context.
 * @param {string|number} taskId
 * @param {object} routeQueryBase
 * @returns {{path: string, query: object}}
 */
export function buildTaskEditRoute(taskId, routeQueryBase = {}) {
  return buildRoute(`/tasks/${taskId}/edit`, routeQueryBase)
}

/**
 * Build a create route that keeps current project and insight context.
 * @param {{ projectId?: string|number, projectName?: string, routeQueryBase?: object, draftKind?: string, dueDate?: string, status?: string, assigneeId?: string|number, clientId?: string|number, clientName?: string, focus?: string }} options
 * @returns {{path: string, query: object}}
 */
export function buildTaskCreateRoute(options = {}) {
  const draft = buildTaskDraft(options.projectName, options.draftKind)
  return buildRoute('/tasks/create', options.routeQueryBase || {}, {
    projectId: options.projectId,
    clientId: options.clientId,
    clientName: options.clientName,
    focus: options.focus,
    dueDate: options.dueDate,
    status: options.status,
    assigneeId: options.assigneeId,
    ...draft,
  })
}

/**
 * Build the task list closure panel model.
 * @param {Array<object>} tasks
 * @param {{ project?: object|null, projectId?: string|number|null, routeQueryBase?: object, totalRecords?: number, clientId?: string|number|null, clientName?: string, focus?: string }} options
 * @returns {object}
 */
export function buildTaskListTrackingPanel(tasks = [], options = {}) {
  const taskList = Array.isArray(tasks) ? tasks.filter(Boolean) : []
  const routeQueryBase = options.routeQueryBase || {}
  const projectId = options.projectId ?? options.project?.id ?? null
  const projectName = options.project?.name || '当前项目'
  const clientId = options.clientId ?? null
  const clientName = options.clientName || '当前客户'
  const focus = options.focus || ''
  const totalRecords = normalizeNumber(options.totalRecords) || taskList.length

  const metrics = taskList.reduce(
    (summary, task) => {
      if (task.status === 'todo') summary.todoCount += 1
      if (task.status === 'in_progress') summary.inProgressCount += 1
      if (task.status === 'in_review') summary.inReviewCount += 1
      if (isDoneStatus(task.status)) summary.doneCount += 1
      if (isOverdueTask(task)) summary.overdueCount += 1
      if (!isDoneStatus(task.status) && ['P0', 'P1'].includes(task.priority))
        summary.highPriorityOpenCount += 1
      if (task.type === 'milestone') summary.milestoneCount += 1
      return summary
    },
    {
      total: totalRecords,
      todoCount: 0,
      inProgressCount: 0,
      inReviewCount: 0,
      doneCount: 0,
      overdueCount: 0,
      highPriorityOpenCount: 0,
      milestoneCount: 0,
    }
  )

  const completionRate =
    metrics.total > 0 ? Math.round((metrics.doneCount / metrics.total) * 100) : 0
  let currentStage = {
    key: 'bootstrap',
    label: '待拆解',
    tone: 'info',
    reason: projectId
      ? `${projectName} 还没有形成任务节奏，建议先补齐首批任务和里程碑。`
      : '当前筛选范围内暂无任务，建议先创建跟进任务或切换筛选条件。',
  }

  if (focus === 'renewal' && metrics.total === 0) {
    currentStage = {
      key: 'renewal-bootstrap',
      label: '待补续约任务',
      tone: 'warning',
      reason: projectId
        ? `${projectName} 已进入续约链路，但当前还没有承接任务，建议先创建复盘或收口任务。`
        : `${clientName} 当前缺少续约任务，建议先补齐续约推进任务。`,
    }
  }

  if (metrics.overdueCount > 0 || metrics.highPriorityOpenCount > 0) {
    currentStage = {
      key: 'risk',
      label: '风险纠偏',
      tone: 'warning',
      reason: `当前有 ${metrics.overdueCount} 个逾期任务、${metrics.highPriorityOpenCount} 个高优未完任务，建议先排查风险。`,
    }
  } else if (metrics.total > 0 && metrics.doneCount >= metrics.total) {
    currentStage = {
      key: 'renewal',
      label: '续约收口',
      tone: 'success',
      reason: projectId
        ? `${projectName} 的任务已全部完成，建议进入复盘和续约推进。`
        : '当前任务已完成，建议复盘成果并安排后续经营动作。',
    }
  } else if (metrics.inProgressCount > 0 || metrics.inReviewCount > 0) {
    currentStage = {
      key: 'execution',
      label: '推进执行',
      tone: 'primary',
      reason: `当前有 ${metrics.inProgressCount + metrics.inReviewCount} 个任务处于执行或审核中，建议继续跟进交付节奏。`,
    }
  }

  const actions = [
    metrics.total === 0
      ? createAction({
          key: 'bootstrap-task',
          label: projectId ? '拆解首批任务' : '创建跟进任务',
          description: projectId
            ? `为 ${projectName} 创建首批任务，尽快形成执行节奏。`
            : '为当前经营阶段新增跟进任务，补齐执行入口。',
          to: buildTaskCreateRoute({
            projectId,
            projectName,
            clientId,
            clientName,
            focus,
            routeQueryBase,
          }),
          tone: 'primary',
          ctaLabel: '去创建',
        })
      : null,
    projectId && (metrics.overdueCount > 0 || metrics.milestoneCount === 0)
      ? createAction({
          key: 'milestone-task',
          label: metrics.overdueCount > 0 ? '补里程碑纠偏' : '补充里程碑',
          description:
            metrics.overdueCount > 0
              ? `为 ${projectName} 增加里程碑纠偏任务，收口延期风险。`
              : `为 ${projectName} 补充关键里程碑，明确时间线和负责人。`,
          to: buildTaskCreateRoute({
            projectId,
            projectName,
            clientId,
            clientName,
            focus,
            routeQueryBase,
            draftKind: 'milestone',
          }),
          tone: 'warning',
          ctaLabel: metrics.overdueCount > 0 ? '去纠偏' : '去补齐',
        })
      : null,
    projectId && metrics.total > 0 && (completionRate >= 80 || metrics.doneCount >= metrics.total)
      ? createAction({
          key: 'renewal-task',
          label: '发起续约收口',
          description: `基于 ${projectName} 当前交付结果，直接创建续约/复盘任务草稿。`,
          to: buildTaskCreateRoute({
            projectId,
            projectName,
            clientId,
            clientName,
            focus: 'renewal',
            routeQueryBase,
            draftKind: 'renewal',
          }),
          tone: 'success',
          ctaLabel: '去发起',
        })
      : null,
    projectId
      ? createAction({
          key: 'project-detail',
          label: '查看项目详情',
          description: `返回 ${projectName} 查看项目状态、风险摘要和附件信息。`,
          to: buildRoute(`/projects/${projectId}`, routeQueryBase),
          tone: 'info',
          ctaLabel: '去查看',
        })
      : null,
    clientId
      ? createAction({
          key: 'client-detail',
          label: '查看客户详情',
          description: `返回 ${clientName} 客户详情，继续查看沟通记录、洞察和续约提醒。`,
          to: buildRoute(`/clients/${clientId}`, routeQueryBase, {
            tab: focus === 'renewal' ? 'communications' : undefined,
          }),
          tone: focus === 'renewal' ? 'success' : 'info',
          ctaLabel: focus === 'renewal' ? '去收口' : '去查看',
        })
      : null,
    metrics.total > 0
      ? createAction({
          key: 'follow-up-task',
          label: '新增跟进任务',
          description: projectId
            ? `继续为 ${projectName} 补充执行任务，避免交付链路在当前阶段断开。`
            : '新增一条跟进任务，继续推进当前业务链路。',
          to: buildTaskCreateRoute({
            projectId,
            projectName,
            clientId,
            clientName,
            focus,
            routeQueryBase,
          }),
          tone: 'primary',
          ctaLabel: '去补充',
        })
      : null,
  ].filter(Boolean)

  return {
    currentStage,
    metrics: {
      ...metrics,
      completionRate,
    },
    emptyState:
      metrics.total === 0
        ? projectId
          ? `${projectName} 暂无任务，建议先拆解首批执行任务。`
          : '当前筛选范围内暂无任务，可先创建跟进任务。'
        : '',
    actions: actions.slice(0, 4),
  }
}
