export function buildTaskExecutionPanel(
  task,
  subtasks = [],
  comments = [],
  logs = [],
  options = {}
) {
  const safeTask = task && typeof task === 'object' ? task : {}
  const safeSubtasks = Array.isArray(subtasks) ? subtasks : []
  const safeComments = Array.isArray(comments) ? comments : []
  const safeLogs = Array.isArray(logs) ? logs : []
  const routeQueryBase =
    options.routeQueryBase && typeof options.routeQueryBase === 'object'
      ? options.routeQueryBase
      : {}
  const insightReturnTo = typeof options.insightReturnTo === 'string' ? options.insightReturnTo : ''

  const openSubtasks = safeSubtasks.filter(item => item?.status !== 'done').length
  const completedSubtasks = safeSubtasks.filter(item => item?.status === 'done').length
  const overdue = isOverdue(safeTask.dueDate, safeTask.status)
  const currentStage = getCurrentStage(safeTask, { overdue, openSubtasks })
  const riskSummary = getRiskSummary(safeTask, { overdue, openSubtasks, safeComments, safeLogs })
  const summary = [
    safeTask.projectName ? `项目：${safeTask.projectName}` : '未关联项目',
    `子任务 ${safeSubtasks.length} 个`,
    `评论 ${safeComments.length} 条`,
  ].join(' · ')

  const highlights = []
  if (overdue) {
    highlights.push(`截止日期 ${safeTask.dueDate} 已逾期，建议优先补充执行项或调整节奏。`)
  }
  if (openSubtasks > 0) {
    highlights.push(`当前仍有 ${openSubtasks} 个子任务未完成，可继续拆分或推进关键执行项。`)
  }
  if (!safeComments.length && safeTask.status !== 'done') {
    highlights.push('暂无评论记录，建议补充执行进展、阻塞项或协作结论。')
  }
  if (safeLogs.length <= 1 && safeTask.status !== 'done') {
    highlights.push('活动日志较少，建议记录关键状态变化，方便后续复盘和交接。')
  }
  if (safeTask.status === 'done') {
    highlights.push('任务已完成，建议回看项目结果并沉淀可复用经验或续约线索。')
  }

  return {
    currentStage,
    summary,
    riskSummary,
    highlights,
    stages: buildStages(currentStage.key, completedSubtasks, safeSubtasks.length),
    actions: buildActions(safeTask, {
      overdue,
      routeQueryBase,
      insightReturnTo,
      clientId: options.clientId,
      clientName: options.clientName,
      focus: options.focus,
      currentTaskReturnTo: options.currentTaskReturnTo,
    }),
  }
}

function getCurrentStage(task, context) {
  if (task?.status === 'done') {
    return {
      key: 'retrospective',
      label: '验收复盘',
      badge: '已完成',
      tone: 'success',
    }
  }

  if (task?.status === 'in_review') {
    return {
      key: 'review',
      label: '审核收口',
      badge: '待确认',
      tone: 'primary',
    }
  }

  if (task?.status === 'in_progress') {
    return {
      key: 'execution',
      label: '执行推进',
      badge: context.overdue ? '需纠偏' : '推进中',
      tone: context.overdue ? 'danger' : 'warning',
    }
  }

  return {
    key: 'planning',
    label: '待启动',
    badge: context.openSubtasks > 0 ? '已拆解' : '待拆解',
    tone: context.openSubtasks > 0 ? 'info' : 'secondary',
  }
}

function buildStages(currentKey, completedSubtasks, totalSubtasks) {
  const order = ['planning', 'execution', 'review', 'retrospective']
  const currentIndex = order.indexOf(currentKey)
  const progressSummary =
    totalSubtasks > 0 ? `子任务 ${completedSubtasks}/${totalSubtasks}` : '待补执行项'

  return [
    {
      key: 'planning',
      label: '任务拆解',
      summary: totalSubtasks > 0 ? progressSummary : '补齐子任务与负责人',
    },
    { key: 'execution', label: '执行推进', summary: '同步进展、风险与评论记录' },
    { key: 'review', label: '审核收口', summary: '确认结果、验收口径和剩余问题' },
    { key: 'retrospective', label: '复盘沉淀', summary: '回看价值、沉淀经验与后续动作' },
  ].map((stage, index) => ({
    ...stage,
    status: index < currentIndex ? 'done' : index === currentIndex ? 'current' : 'pending',
  }))
}

function buildActions(task, context) {
  const actions = []

  if (task?.id && task?.status !== 'done') {
    actions.push({
      key: 'create-subtask',
      label: '创建子任务',
      tone: 'primary',
      to: buildRoute('/tasks/create', {
        ...context.routeQueryBase,
        projectId: task.projectId,
        parentTaskId: task.id,
        parentTaskTitle: task.title,
        type: task.type === 'milestone' ? 'task' : task.type || 'task',
        priority: context.overdue ? 'P1' : task.priority || 'P2',
        title: `${task.title || '任务'} - 子任务`,
        description: context.overdue
          ? `承接父任务「${task.title || '当前任务'}」，优先处理逾期风险和剩余执行项。`
          : `承接父任务「${task.title || '当前任务'}」，补充具体执行步骤和负责人。`,
      }),
    })
  }

  if (task?.projectId) {
    actions.push({
      key: 'view-project',
      label: '查看项目',
      tone: 'secondary',
      to: buildRoute(`/projects/${task.projectId}`, context.routeQueryBase),
    })
  }

  if (context.clientId) {
    actions.push({
      key: 'view-client',
      label: '查看客户',
      tone: 'info',
      to: buildRoute(`/clients/${context.clientId}`, {
        ...context.routeQueryBase,
        tab: context.focus === 'renewal' || task?.status === 'done' ? 'communications' : undefined,
      }),
    })
  }

  if (
    context.clientId &&
    (context.focus === 'renewal' || task?.status === 'done' || task?.status === 'in_review')
  ) {
    actions.push({
      key: 'renewal-communication',
      label: '发起续约沟通',
      tone: 'success',
      to: buildRoute(`/clients/${context.clientId}`, {
        from: context.routeQueryBase.from,
        returnTo: context.currentTaskReturnTo || context.routeQueryBase.returnTo,
        clientId: context.clientId,
        clientName: context.clientName,
        focus: 'renewal',
        tab: 'communications',
        action: 'new-communication',
        summary: `${context.clientName || task.projectName || '客户'}续约推进沟通`,
        content: task?.title
          ? `承接任务「${task.title}」继续推进复盘、续约或收口动作。`
          : '建议承接当前任务结果，继续推进复盘、续约或收口动作。',
        commMethod: 'meeting',
        projectId: task.projectId,
      }),
    })
  }

  if (task?.id) {
    actions.push({
      key: 'edit-task',
      label: task.status === 'done' ? '查看编辑页' : '调整任务',
      tone: 'info',
      to: buildRoute(`/tasks/${task.id}/edit`, context.routeQueryBase),
    })
  }

  if (context.insightReturnTo) {
    actions.push({
      key: 'back-insight',
      label: '返回洞察',
      tone: 'success',
      to: context.insightReturnTo,
    })
  }

  return actions.slice(0, 4)
}

function getRiskSummary(task, context) {
  if (context.overdue) {
    return '任务已逾期，建议先拆分或补齐高优先执行项，再同步进度和责任人。'
  }

  if (task?.status === 'in_review') {
    return '当前处于审核收口阶段，建议确认验收标准、遗留问题和下一步复盘动作。'
  }

  if (task?.status === 'done') {
    return '当前任务已完成，可进一步回看项目结果或触发后续复盘、续约动作。'
  }

  if (context.openSubtasks > 0) {
    return `当前还有 ${context.openSubtasks} 个子任务待完成，建议先推进关键执行项。`
  }

  if (!context.safeComments.length && !context.safeLogs.length) {
    return '当前缺少评论和活动记录，建议先补进展说明，降低后续交接与复盘成本。'
  }

  return '当前任务尚未形成足够的执行闭环，建议先创建子任务或同步最新进展。'
}

function buildRoute(path, query = {}) {
  const search = new URLSearchParams()
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value))
    }
  })
  const queryString = search.toString().replace(/\+/g, '%20')
  return queryString ? `${path}?${queryString}` : path
}

function isOverdue(dueDate, status) {
  if (!dueDate || status === 'done') return false
  const endOfToday = new Date(new Date().toDateString()).getTime()
  return new Date(dueDate).getTime() < endOfToday
}
