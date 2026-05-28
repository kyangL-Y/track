function normalizeNumber(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : 0
}

function createAction({ key, label, description, to, tone = 'primary', ctaLabel = '去执行' }) {
  if (!to) return null
  return { key, label, description, to, tone, ctaLabel }
}

function buildRouteQuery(projectId, routeQueryBase = {}, extraQuery = {}) {
  const query = {
    projectId: String(projectId),
    ...routeQueryBase,
    ...extraQuery,
  }

  Object.keys(query).forEach(key => {
    if (query[key] === undefined || query[key] === null || query[key] === '') {
      delete query[key]
    }
  })

  return query
}

function getCurrentStageKey(project, taskStats, trackingOverview) {
  const completionRate = normalizeNumber(
    taskStats?.completionRate ?? trackingOverview?.completionRate
  )
  const progressGap = normalizeNumber(trackingOverview?.progressGap)
  const overdueTasks = normalizeNumber(trackingOverview?.overdueTasks)
  const riskItems = Array.isArray(trackingOverview?.riskItems) ? trackingOverview.riskItems : []
  const hasHighRisk = riskItems.some(item => item?.severity === 'high')

  if (project?.status === '已完成' || completionRate >= 100) return 'closure'
  if (overdueTasks > 0 || progressGap < -5 || hasHighRisk) return 'risk'
  if (normalizeNumber(taskStats?.total) > 0 || project?.status === '进行中') return 'execution'
  return 'kickoff'
}

function buildStages(currentStageKey, taskStats, trackingOverview) {
  const completionRate = normalizeNumber(
    taskStats?.completionRate ?? trackingOverview?.completionRate
  )
  const overdueTasks = normalizeNumber(trackingOverview?.overdueTasks)
  const progressGap = normalizeNumber(trackingOverview?.progressGap)
  const milestoneCount = Array.isArray(trackingOverview?.milestones)
    ? trackingOverview.milestones.length
    : 0

  const stageOrder = ['kickoff', 'execution', 'risk', 'closure']
  const currentIndex = stageOrder.indexOf(currentStageKey)
  const summaries = {
    kickoff: normalizeNumber(taskStats?.total) > 0 ? '已开始拆解任务' : '待补齐首批任务',
    execution: `完成率 ${Math.round(completionRate)}%`,
    risk: overdueTasks > 0 ? `逾期 ${overdueTasks} 项` : `偏差 ${Math.round(progressGap)}%`,
    closure: milestoneCount > 0 ? `里程碑 ${milestoneCount} 个` : '准备收口验收',
  }

  return [
    { key: 'kickoff', label: '启动对齐' },
    { key: 'execution', label: '推进执行' },
    { key: 'risk', label: '风险纠偏' },
    { key: 'closure', label: '交付收口' },
  ].map((stage, index) => ({
    ...stage,
    summary: summaries[stage.key],
    status: index < currentIndex ? 'done' : index === currentIndex ? 'current' : 'pending',
  }))
}

export function buildProjectExecutionPanel(project, taskStats, trackingOverview, options = {}) {
  const projectId = options.projectId ?? project?.id
  if (!projectId) return null

  const routeQueryBase = options.routeQueryBase || {}
  const totalTasks = normalizeNumber(taskStats?.total)
  const completionRate = normalizeNumber(
    taskStats?.completionRate ?? trackingOverview?.completionRate
  )
  const expectedRate = normalizeNumber(trackingOverview?.expectedRate)
  const progressGap = normalizeNumber(trackingOverview?.progressGap)
  const overdueTasks = normalizeNumber(trackingOverview?.overdueTasks)
  const highPriorityOpenTasks = normalizeNumber(trackingOverview?.highPriorityOpenTasks)
  const riskItems = Array.isArray(trackingOverview?.riskItems) ? trackingOverview.riskItems : []
  const milestones = Array.isArray(trackingOverview?.milestones) ? trackingOverview.milestones : []
  const delayedMilestones = milestones.filter(item => item?.status === 'delayed')
  const topRiskItem = riskItems[0]
  const currentStageKey = getCurrentStageKey(project, taskStats, trackingOverview)
  const taskListRoute = {
    path: '/tasks',
    query: buildRouteQuery(projectId, routeQueryBase),
  }
  const defaultTaskCreateRoute = {
    path: '/tasks/create',
    query: buildRouteQuery(projectId, routeQueryBase),
  }
  const milestoneTaskCreateRoute = {
    path: '/tasks/create',
    query: buildRouteQuery(projectId, routeQueryBase, { type: 'milestone' }),
  }
  const editRoute = { path: `/projects/${projectId}/edit` }

  const currentStageMap = {
    kickoff: {
      label: '启动对齐',
      tone: 'info',
      reason: '项目已创建，但仍需补齐任务、负责人和时间线，才能形成可执行节奏。',
    },
    execution: {
      label: '推进执行',
      tone: 'primary',
      reason: `当前共 ${totalTasks} 个任务在推进，建议盯紧执行节奏和负责人协同。`,
    },
    risk: {
      label: '风险纠偏',
      tone: 'warning',
      reason: topRiskItem?.action
        ? `当前需要优先处理风险：${topRiskItem.action}`
        : '已出现进度偏差、逾期任务或高风险项，需优先做纠偏动作。',
    },
    closure: {
      label: '交付收口',
      tone: 'success',
      reason:
        project?.status === '已完成'
          ? '项目已完成，建议回看交付结果并整理复盘动作。'
          : '项目已接近收口，建议检查验收项、遗留问题和复盘安排。',
    },
  }

  const actions = [
    totalTasks === 0
      ? createAction({
          key: 'bootstrap-task',
          label: '拆解首批任务',
          description: '先建立首批任务和责任人，项目才能进入可跟踪状态。',
          to: defaultTaskCreateRoute,
          tone: 'primary',
          ctaLabel: '去拆解',
        })
      : null,
    overdueTasks > 0 || riskItems.length > 0 || highPriorityOpenTasks > 0
      ? createAction({
          key: 'risk-tasks',
          label: '优先排查风险任务',
          description: topRiskItem?.title
            ? `当前重点风险：${topRiskItem.title}`
            : '进入任务列表，优先处理逾期和高优先级未完成任务。',
          to: taskListRoute,
          tone: 'warning',
          ctaLabel: '去排查',
        })
      : null,
    delayedMilestones.length > 0 || milestones.length === 0 || progressGap < -5
      ? createAction({
          key: 'milestone-recovery',
          label: delayedMilestones.length > 0 ? '补充里程碑纠偏' : '补充里程碑节点',
          description:
            delayedMilestones.length > 0
              ? '为延期节点补齐纠偏里程碑，明确恢复节奏和负责人。'
              : '创建里程碑任务，明确关键交付节点和时间线目标。',
          to: milestoneTaskCreateRoute,
          tone: 'success',
          ctaLabel: delayedMilestones.length > 0 ? '去纠偏' : '去补齐',
        })
      : null,
    completionRate >= 80 || project?.status === '已完成'
      ? createAction({
          key: 'closure-check',
          label: project?.status === '已完成' ? '回看交付结果' : '检查收口任务',
          description:
            project?.status === '已完成'
              ? '进入任务列表回看交付结果、遗留项和复盘动作。'
              : '项目已接近完成，建议检查验收、上线和复盘相关任务。',
          to: taskListRoute,
          tone: 'info',
          ctaLabel: '去查看',
        })
      : null,
    createAction({
      key: 'edit-project',
      label: '更新项目计划',
      description: '补充目标、时间线和项目说明，让后续推进建议更准确。',
      to: editRoute,
      tone: 'info',
      ctaLabel: '去更新',
    }),
  ].filter(Boolean)

  return {
    currentStage: {
      key: currentStageKey,
      ...currentStageMap[currentStageKey],
    },
    stages: buildStages(currentStageKey, taskStats, trackingOverview),
    summary: {
      completionRate,
      expectedRate,
      progressGap,
      overdueTasks,
      highPriorityOpenTasks,
      riskCount: riskItems.length,
      milestoneCount: milestones.length,
    },
    actions: actions.slice(0, 4),
  }
}
