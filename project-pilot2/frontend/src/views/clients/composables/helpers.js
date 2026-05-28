/**
 * Shared helper functions for client views.
 */

export function formatDate(date) {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

export function formatDateTime(date) {
  if (!date) return '-'
  const d = new Date(date)
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function uniqueItems(items) {
  return Array.from(new Set(items.filter(Boolean)))
}

function getStrategicLevelLabel(level, fallbackLabel) {
  if (fallbackLabel) return fallbackLabel
  const map = {
    S: '战略级',
    A: '重要',
    B: '普通',
    C: '一般',
  }
  return map[level] || '未分级'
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

function createAction({ key, label, description, to, tone = 'primary', ctaLabel = '去执行' }) {
  if (!to) return null
  return { key, label, description, to, tone, ctaLabel }
}

function findProjectByStatuses(projects, statuses) {
  return projects.find(project => statuses.includes(project?.status)) || null
}

function buildInsightReturnRoute(clientId) {
  return clientId ? `/clients/${clientId}/insights` : '/clients'
}

function getStageLabel(stageKey) {
  const map = {
    account: '客户建档',
    opportunity: '商机推进',
    delivery: '项目交付',
    renewal: '售后续约',
  }
  return map[stageKey] || '客户经营'
}

function buildCommunicationDraft({
  currentStageKey,
  clientName,
  primaryProject,
  delayedProjects,
  topOpportunity,
  topRisk,
  topCommunicationTip,
}) {
  const safeClientName = clientName || '客户'
  const safeProjectName = primaryProject?.name || '当前项目'

  if (currentStageKey === 'opportunity') {
    return {
      commMethod: 'phone',
      summary: `推进${safeClientName}合作立项`,
      content: topOpportunity
        ? `建议围绕以下机会推进沟通：${topOpportunity}`
        : '建议确认预算范围、关键决策人和预期签约窗口。',
      projectId: primaryProject?.id || null,
    }
  }

  if (currentStageKey === 'delivery') {
    return {
      commMethod: 'meeting',
      summary: delayedProjects > 0 ? `${safeProjectName}风险跟进` : `${safeProjectName}交付跟进`,
      content: topRisk
        ? `优先跟进风险：${topRisk}`
        : '建议同步项目里程碑、阻塞项和负责人，确认近期交付节奏。',
      projectId: primaryProject?.id || null,
    }
  }

  if (currentStageKey === 'renewal') {
    return {
      commMethod: 'meeting',
      summary: `${safeClientName}续约复盘沟通`,
      content: topCommunicationTip
        ? `建议围绕以下内容安排复盘/续约沟通：${topCommunicationTip}`
        : '建议复盘已交付成果，确认续约窗口与交叉销售机会。',
      projectId: primaryProject?.id || null,
    }
  }

  return {
    commMethod: 'phone',
    summary: `完善${safeClientName}客户画像`,
    content: topCommunicationTip
      ? `建议优先确认：${topCommunicationTip}`
      : '建议补齐关键联系人、沟通偏好、决策链路和下一步跟进时间。',
    projectId: primaryProject?.id || null,
  }
}

function buildProjectPrefill({
  currentStageKey,
  clientName,
  topOpportunity,
  topRisk,
  topCommunicationTip,
}) {
  const safeClientName = clientName || '客户'
  const stageLabel = getStageLabel(currentStageKey)
  const defaultName =
    currentStageKey === 'renewal'
      ? `${safeClientName} - 续约增购项目`
      : `${safeClientName} - 大客户合作项目`

  const reason = topOpportunity || topRisk || topCommunicationTip || '来自客户洞察的推荐动作'
  const description = [
    `来源阶段：${stageLabel}`,
    `客户：${safeClientName}`,
    `推进理由：${reason}`,
    '建议在立项时补齐目标、关键联系人、时间窗口和预期成果。',
  ].join('\n')

  return {
    name: defaultName,
    description,
  }
}

function buildTaskPrefill({
  currentStageKey,
  clientName,
  primaryProject,
  delayedProjects,
  topOpportunity,
  topRisk,
  topCommunicationTip,
}) {
  const safeClientName = clientName || '客户'
  const safeProjectName = primaryProject?.name || `${safeClientName}合作项目`

  if (currentStageKey === 'renewal') {
    return {
      type: 'feature',
      priority: topRisk ? 'P1' : 'P2',
      title: `${safeClientName}续约推进`,
      description: topCommunicationTip
        ? `根据客户洞察推进续约动作：${topCommunicationTip}`
        : '准备复盘材料、续约沟通安排和交叉销售机会梳理。',
      projectId: primaryProject?.id || null,
    }
  }

  if (currentStageKey === 'delivery') {
    return {
      type: delayedProjects > 0 ? 'milestone' : 'task',
      priority: delayedProjects > 0 || topRisk ? 'P1' : 'P2',
      title: delayedProjects > 0 ? `${safeProjectName}里程碑纠偏` : `${safeProjectName}推进跟进`,
      description: topRisk
        ? `根据项目风险创建跟进任务：${topRisk}`
        : '同步项目里程碑、责任人和近期交付节奏。',
      projectId: primaryProject?.id || null,
    }
  }

  return {
    type: 'feature',
    priority: topRisk ? 'P1' : 'P2',
    title: `${safeClientName}立项推进`,
    description: topOpportunity
      ? `根据客户洞察推进商机：${topOpportunity}`
      : '确认预算、决策人和下一步签约窗口。',
    projectId: primaryProject?.id || null,
  }
}

function buildLifecycleActionLinks({
  currentStageKey,
  clientId,
  clientName,
  projects,
  delayedProjects,
  opportunities,
  risks,
  communicationTips,
}) {
  const insightReturnTo = buildInsightReturnRoute(clientId)
  const queryBase = {
    from: 'client-insights',
    returnTo: insightReturnTo,
  }
  const clientDetailRoute = clientId ? buildRoute(`/clients/${clientId}`, queryBase) : '/clients'

  const inProgressProject = findProjectByStatuses(projects, ['进行中'])
  const completedProject =
    findProjectByStatuses(projects, ['已完成', '已交付']) || projects.at(-1) || null
  const primaryProject = inProgressProject || completedProject || projects[0] || null

  const topOpportunity = opportunities[0]?.content
  const topRisk = risks[0]?.content
  const topCommunicationTip = communicationTips[0]

  const communicationDraft = buildCommunicationDraft({
    currentStageKey,
    clientName,
    primaryProject,
    delayedProjects,
    topOpportunity,
    topRisk,
    topCommunicationTip,
  })
  const projectPrefill = buildProjectPrefill({
    currentStageKey,
    clientName,
    topOpportunity,
    topRisk,
    topCommunicationTip,
  })
  const taskPrefill = buildTaskPrefill({
    currentStageKey,
    clientName,
    primaryProject,
    delayedProjects,
    topOpportunity,
    topRisk,
    topCommunicationTip,
  })

  const communicationRoute = clientId
    ? buildRoute(`/clients/${clientId}`, {
        ...queryBase,
        tab: 'communications',
        action: 'new-communication',
        summary: communicationDraft.summary,
        content: communicationDraft.content,
        commMethod: communicationDraft.commMethod,
        projectId: communicationDraft.projectId,
      })
    : '/clients'
  const projectCreateRoute = buildRoute('/projects/create', {
    ...queryBase,
    clientId,
    type: '大客户合作',
    name: projectPrefill.name,
    description: projectPrefill.description,
  })
  const projectDetailRoute = primaryProject?.id
    ? buildRoute(`/projects/${primaryProject.id}`, queryBase)
    : buildRoute('/projects', queryBase)
  const projectTasksRoute = buildRoute('/tasks', {
    ...queryBase,
    projectId: primaryProject?.id,
  })
  const projectTaskCreateRoute = buildRoute('/tasks/create', {
    ...queryBase,
    projectId: taskPrefill.projectId,
    type: taskPrefill.type,
    priority: taskPrefill.priority,
    title: taskPrefill.title,
    description: taskPrefill.description,
  })
  const renewalTaskPrefill = buildTaskPrefill({
    currentStageKey: 'renewal',
    clientName,
    primaryProject,
    delayedProjects,
    topOpportunity,
    topRisk,
    topCommunicationTip,
  })
  const renewalTaskCreateRoute = buildRoute('/tasks/create', {
    ...queryBase,
    projectId: renewalTaskPrefill.projectId,
    type: renewalTaskPrefill.type,
    priority: renewalTaskPrefill.priority,
    title: renewalTaskPrefill.title,
    description: renewalTaskPrefill.description,
  })

  const stageActionsMap = {
    account: [
      createAction({
        key: 'account-profile',
        label: '补齐客户画像',
        description: '进入客户详情页，完善联系人、标签、战略等级和基础资料。',
        to: clientDetailRoute,
        tone: 'primary',
        ctaLabel: '去完善',
      }),
      createAction({
        key: 'account-communication',
        label: '记录首次沟通',
        description: topCommunicationTip
          ? `自动带入沟通草稿，建议先确认：${topCommunicationTip}`
          : '自动打开沟通草稿，补第一条客户沟通记录。',
        to: communicationRoute,
        tone: 'success',
        ctaLabel: '去记录',
      }),
    ],
    opportunity: [
      createAction({
        key: 'opportunity-project',
        label: '发起项目立项',
        description: topOpportunity
          ? `打开项目创建页，并预填“${topOpportunity}”相关背景。`
          : '打开项目创建页，并自动带入当前客户上下文。',
        to: projectCreateRoute,
        tone: 'primary',
        ctaLabel: '去立项',
      }),
      createAction({
        key: 'opportunity-communication',
        label: '补充沟通记录',
        description: '自动打开沟通草稿，继续确认预算、决策人和签约窗口。',
        to: communicationRoute,
        tone: 'warning',
        ctaLabel: '去沟通',
      }),
    ],
    delivery: [
      createAction({
        key: 'delivery-project',
        label: inProgressProject ? '查看执行中项目' : '查看项目列表',
        description: inProgressProject?.name
          ? `进入项目“${inProgressProject.name}”，继续查看交付状态、风险和健康度。`
          : '进入项目页查看当前交付状态。',
        to: projectDetailRoute,
        tone: 'primary',
        ctaLabel: '去查看',
      }),
      createAction({
        key: 'delivery-tasks',
        label: '查看项目任务',
        description:
          delayedProjects > 0
            ? '进入任务页优先处理延期项目相关任务和阻塞项。'
            : '进入任务页查看当前项目执行节奏和负责人分配。',
        to: projectTasksRoute,
        tone: 'warning',
        ctaLabel: '去排查',
      }),
      createAction({
        key: 'delivery-create-task',
        label: delayedProjects > 0 ? '补里程碑任务' : '新增推进任务',
        description:
          delayedProjects > 0
            ? '自动带入里程碑纠偏任务草稿，收口延期风险并明确交付节点。'
            : '自动带入推进任务草稿，继续推动项目执行。',
        to: projectTaskCreateRoute,
        tone: 'success',
        ctaLabel: '去创建',
      }),
    ],
    renewal: [
      createAction({
        key: 'renewal-communication',
        label: '发起续约沟通',
        description: '自动打开续约沟通草稿，安排复盘、续约拜访或交叉销售沟通。',
        to: communicationRoute,
        tone: 'primary',
        ctaLabel: '去安排',
      }),
      createAction({
        key: 'renewal-task',
        label: '创建续约任务',
        description: '自动带入续约推进任务草稿，跟踪复盘材料、拜访安排和续约动作。',
        to: renewalTaskCreateRoute,
        tone: 'success',
        ctaLabel: '去创建',
      }),
      createAction({
        key: 'renewal-project',
        label: completedProject ? '回看已交付项目' : '查看项目列表',
        description: completedProject?.name
          ? `进入项目“${completedProject.name}”，复盘已交付成果和下一轮合作空间。`
          : '进入项目页查看已交付项目成果。',
        to: projectDetailRoute,
        tone: 'info',
        ctaLabel: '去复盘',
      }),
    ],
  }

  const stageActions = (stageActionsMap[currentStageKey] || []).filter(Boolean)

  if (topRisk && currentStageKey !== 'delivery') {
    stageActions.push(
      createAction({
        key: 'risk-follow-up',
        label: '查看风险相关任务',
        description: `优先关注风险：${topRisk}`,
        to: projectTasksRoute,
        tone: 'warning',
        ctaLabel: '去跟进',
      })
    )
  }

  return stageActions.slice(0, 4)
}

export function buildClientListTracking(record = {}) {
  const clientId = record?.id
  const clientName = record?.name || '客户'
  const healthScore = Number(record?.health_score ?? record?.healthScore ?? 0)
  const detailRoute = clientId ? `/clients/${clientId}` : '/clients'
  const insightsRoute = clientId ? `/clients/${clientId}/insights` : '/clients'

  if (healthScore < 60) {
    return {
      priorityLabel: '优先跟进',
      tone: 'danger',
      description: `${clientName} 当前健康分偏低，建议先查看洞察，明确风险项和下一步负责人。`,
      primaryAction: {
        label: '查看洞察',
        to: insightsRoute,
      },
      secondaryAction: {
        label: '客户详情',
        to: detailRoute,
      },
    }
  }

  if (healthScore < 80) {
    return {
      priorityLabel: '持续推进',
      tone: 'warning',
      description: `${clientName} 需要持续跟进，建议先看洞察再决定沟通、任务或项目动作。`,
      primaryAction: {
        label: '经营洞察',
        to: insightsRoute,
      },
      secondaryAction: {
        label: '客户详情',
        to: detailRoute,
      },
    }
  }

  return {
    priorityLabel: '关系维护',
    tone: 'success',
    description: `${clientName} 当前健康稳定，可先查看详情维护画像，再按需进入洞察安排后续动作。`,
    primaryAction: {
      label: '客户详情',
      to: detailRoute,
    },
    secondaryAction: {
      label: '经营洞察',
      to: insightsRoute,
    },
  }
}

export function buildClientLifecycleJourney(detail, insights, options = {}) {
  const client = detail?.client || {}
  const projectStats = detail?.projectStats || {}
  const projects = Array.isArray(detail?.projects) ? detail.projects.filter(Boolean) : []
  const risks = Array.isArray(insights?.risks) ? insights.risks : []
  const opportunities = Array.isArray(insights?.opportunities) ? insights.opportunities : []
  const communicationTips = Array.isArray(insights?.communicationTips)
    ? insights.communicationTips
    : []
  const totalProjects = Number(projectStats.total ?? projects.length ?? 0)
  const inProgressProjects = Number(projectStats.inProgress ?? 0)
  const completedProjects = Number(projectStats.completed ?? 0)
  const delayedProjects = Number(projectStats.delayed ?? 0)
  const avgDecisionDays = Number(insights?.projectPattern?.avgDecisionDays ?? 0)
  const strategicLevelLabel = getStrategicLevelLabel(
    client?.strategicLevel,
    client?.strategicLevelLabel
  )
  const healthScore = Number(client?.healthScore ?? 0)
  const clientId = typeof options === 'object' ? options?.clientId : options
  const clientName = client?.name || insights?.clientName || ''

  let currentStageKey = 'account'
  if (inProgressProjects > 0) {
    currentStageKey = 'delivery'
  } else if (completedProjects > 0) {
    currentStageKey = 'renewal'
  } else if (opportunities.length > 0 || avgDecisionDays > 0 || communicationTips.length > 0) {
    currentStageKey = 'opportunity'
  }

  const currentStageMap = {
    account: {
      label: '客户建档',
      tone: 'info',
      reason: '客户已建档，下一步应尽快补齐决策链、沟通偏好和商机判断。',
    },
    opportunity: {
      label: '商机推进',
      tone: 'warning',
      reason: `已出现 ${opportunities.length || communicationTips.length} 条推进信号，建议推动预算、方案和决策窗口。`,
    },
    delivery: {
      label: '项目交付',
      tone: 'primary',
      reason: `当前有 ${inProgressProjects} 个项目处于执行中，需要持续盯住交付节奏与风险。`,
    },
    renewal: {
      label: '售后续约',
      tone: 'success',
      reason: `已有 ${completedProjects} 个项目完成交付，应进入复盘、续约和交叉销售阶段。`,
    },
  }

  const phaseOrder = ['account', 'opportunity', 'delivery', 'renewal']
  const currentIndex = phaseOrder.indexOf(currentStageKey)
  const phases = [
    {
      key: 'account',
      label: '客户建档',
      summary: `${strategicLevelLabel} · 健康 ${healthScore}`,
    },
    {
      key: 'opportunity',
      label: '商机推进',
      summary:
        opportunities.length > 0
          ? `${opportunities.length} 条机会建议`
          : avgDecisionDays > 0
            ? `平均决策 ${avgDecisionDays} 天`
            : '待补充商机信号',
    },
    {
      key: 'delivery',
      label: '项目交付',
      summary:
        totalProjects > 0
          ? `进行中 ${inProgressProjects} / 延期 ${delayedProjects}`
          : '尚未进入交付阶段',
    },
    {
      key: 'renewal',
      label: '售后续约',
      summary:
        completedProjects > 0 ? `已完成 ${completedProjects} 个项目` : '待形成复盘与续约动作',
    },
  ].map((phase, index) => ({
    ...phase,
    status: index < currentIndex ? 'done' : index === currentIndex ? 'current' : 'pending',
  }))

  const nextActions = uniqueItems([
    currentStageKey === 'account' ? '补齐关键联系人、战略等级与沟通偏好，形成完整客户画像。' : '',
    currentStageKey === 'opportunity'
      ? opportunities[0]?.content || '确认预算、决策人和预期签约窗口，推动商机进入项目阶段。'
      : '',
    currentStageKey === 'delivery'
      ? delayedProjects > 0
        ? '优先处理延期项目与风险升级项，避免客户健康进一步下滑。'
        : '同步项目里程碑、负责人和任务节奏，确保交付状态对客户可解释。'
      : '',
    currentStageKey === 'renewal' ? '围绕已交付成果安排复盘、续约拜访和交叉销售机会梳理。' : '',
    risks[0]?.content ? `优先关注风险：${risks[0].content}` : '',
    communicationTips[0] ? `沟通建议：${communicationTips[0]}` : '',
  ]).slice(0, 4)

  const actionLinks = buildLifecycleActionLinks({
    currentStageKey,
    clientId: clientId ?? client?.id,
    clientName,
    projects,
    delayedProjects,
    opportunities,
    risks,
    communicationTips,
  })

  return {
    currentStage: {
      key: currentStageKey,
      ...currentStageMap[currentStageKey],
    },
    phases,
    nextActions,
    actionLinks,
    summary: {
      strategicLevelLabel,
      healthScore,
      totalProjects,
      inProgressProjects,
      completedProjects,
      delayedProjects,
      riskCount: risks.length,
      opportunityCount: opportunities.length,
    },
  }
}
