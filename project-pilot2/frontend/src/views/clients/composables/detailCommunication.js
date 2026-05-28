function cleanupQuery(query = {}) {
  return Object.fromEntries(
    Object.entries(query).filter(
      ([, value]) => value !== undefined && value !== null && value !== ''
    )
  )
}

function buildRoute(path, routeQueryBase = {}, extraQuery = {}) {
  const search = new URLSearchParams(
    cleanupQuery({
      ...routeQueryBase,
      ...extraQuery,
    })
  )
  const queryString = search.toString().replace(/\+/g, '%20')
  return queryString ? `${path}?${queryString}` : path
}

function createAction({
  key,
  label,
  description,
  tone = 'primary',
  ctaLabel = '去执行',
  type = 'route',
  to = '',
  draft = null,
}) {
  if (type === 'draft' && draft) {
    return { key, label, description, tone, ctaLabel, type, draft }
  }
  if (!to) return null
  return { key, label, description, tone, ctaLabel, type, to }
}

function normalizeProjectId(value) {
  const projectId = Number(value)
  return Number.isFinite(projectId) && projectId > 0 ? projectId : null
}

function isCompletedProject(project) {
  return ['已完成', '已交付', 'completed', 'done'].includes(project?.status)
}

function isInProgressProject(project) {
  return ['进行中', '执行中', 'in_progress', 'active'].includes(project?.status)
}

function sortCommunications(communications = []) {
  return [...communications].sort((left, right) => {
    const leftTime = left?.commTime ? new Date(left.commTime).getTime() : 0
    const rightTime = right?.commTime ? new Date(right.commTime).getTime() : 0
    return rightTime - leftTime
  })
}

function getCommunicationText(comm = {}) {
  return [comm.summary, comm.content, comm.projectName].filter(Boolean).join(' ')
}

function daysSince(dateTime) {
  if (!dateTime) return null
  const timestamp = new Date(dateTime).getTime()
  if (!Number.isFinite(timestamp)) return null
  const diff = Date.now() - timestamp
  return diff >= 0 ? Math.floor(diff / (1000 * 60 * 60 * 24)) : 0
}

function formatDaysAgoLabel(dayCount) {
  if (dayCount === null) return '暂无'
  if (dayCount <= 0) return '今天'
  if (dayCount === 1) return '1 天前'
  return `${dayCount} 天前`
}

function formatDateTimeLocal(date = new Date()) {
  const currentDate = date instanceof Date ? date : new Date(date)
  const year = currentDate.getFullYear()
  const month = String(currentDate.getMonth() + 1).padStart(2, '0')
  const day = String(currentDate.getDate()).padStart(2, '0')
  const hours = String(currentDate.getHours()).padStart(2, '0')
  const minutes = String(currentDate.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day}T${hours}:${minutes}`
}

const renewalKeywords = ['续约', '复盘', '增购', '扩容', '回访', '框架协议', '二期', '下一轮']
const closingKeywords = ['报价', '合同', '签约', '审批', '采购', '预算', '方案确认']
const deliveryKeywords = ['验收', '交付', '上线', '培训', '里程碑', '实施']

function includesKeyword(text, keywords) {
  return keywords.some(keyword => text.includes(keyword))
}

function isRenewalCommunication(comm, completedProjectIds) {
  const projectId = normalizeProjectId(comm?.projectId)
  const text = getCommunicationText(comm)
  if (includesKeyword(text, renewalKeywords)) return true
  if (projectId && completedProjectIds.has(projectId)) {
    return !includesKeyword(text, deliveryKeywords)
  }
  return false
}

function isClosingCommunication(comm) {
  return includesKeyword(getCommunicationText(comm), closingKeywords)
}

function buildCompletedProjectIdSet(projects = []) {
  return new Set(
    projects
      .filter(isCompletedProject)
      .map(project => normalizeProjectId(project.id))
      .filter(Boolean)
  )
}

function buildTaskDraft(clientName, project, recommendation) {
  const safeClientName = clientName || '客户'
  return {
    type: 'feature',
    priority: recommendation ? 'P1' : 'P2',
    title: `${safeClientName}续约推进`,
    description: recommendation
      ? `根据最新续约沟通继续推进：${recommendation}`
      : '准备复盘材料、续约计划和下一轮合作机会梳理。',
    projectId: normalizeProjectId(project?.id),
  }
}

function createReminder({
  key,
  label,
  description,
  tone = 'info',
  ctaLabel = '去处理',
  action = null,
}) {
  if (!action?.draft && !action?.to) return null
  return { key, label, description, tone, ctaLabel, action }
}

export function buildRenewalCommunicationDraft(options = {}) {
  const clientName = options.clientName || '客户'
  const projectName = options.project?.name || '已交付项目'
  const recommendation = options.recommendation || ''
  const stageKey = options.stageKey || 'start'

  const summaryMap = {
    start: `${clientName}续约复盘沟通`,
    callback: `${clientName}续约回访跟进`,
    ongoing: `${clientName}续约推进跟进`,
    closing: `${clientName}续约收口确认`,
    delivery: `${projectName}交付跟进`,
  }

  const contentMap = {
    start: recommendation
      ? `建议围绕以下内容发起续约沟通：${recommendation}`
      : `建议复盘 ${projectName} 交付成果，确认续约窗口和增购机会。`,
    callback: recommendation
      ? `建议对上轮续约沟通进行回访，并推进：${recommendation}`
      : `建议回访 ${projectName} 负责人，确认续约决策进度和下一步动作。`,
    ongoing: recommendation
      ? `建议补充本轮推进进展，并继续跟进：${recommendation}`
      : `建议记录本轮续约推进进展、阻塞项和下一次回访时间。`,
    closing: recommendation
      ? `建议围绕收口事项确认：${recommendation}`
      : `建议确认合同、预算、审批节点和签约时间，完成续约收口。`,
    delivery: recommendation
      ? `建议先同步交付阶段进展：${recommendation}`
      : `建议同步当前交付进展、客户反馈和后续复盘准备。`,
  }

  return {
    commTime: formatDateTimeLocal(),
    commMethod: stageKey === 'callback' ? 'phone' : 'meeting',
    summary: summaryMap[stageKey] || summaryMap.start,
    content: contentMap[stageKey] || contentMap.start,
    followUpUserId: null,
    projectId: normalizeProjectId(options.project?.id),
  }
}

export function buildRenewalFollowUpDraft(options = {}) {
  const communication = options.communication || {}
  const stageKey = isClosingCommunication(communication) ? 'closing' : 'ongoing'
  const baseDraft = buildRenewalCommunicationDraft({
    clientName: options.clientName,
    project: options.project,
    recommendation: options.recommendation,
    stageKey,
  })
  const previousSummary = communication.summary ? `承接上一轮沟通：${communication.summary}` : ''
  const previousContent = communication.content ? `上轮要点：${communication.content}` : ''

  return {
    ...baseDraft,
    content: [previousSummary, previousContent, baseDraft.content].filter(Boolean).join('\n'),
  }
}

export function getRenewalCommunicationRecordMeta(options = {}) {
  const comm = options.comm || {}
  const projects = Array.isArray(options.projects) ? options.projects.filter(Boolean) : []
  const completedProjectIds =
    options.completedProjectIds instanceof Set
      ? options.completedProjectIds
      : buildCompletedProjectIdSet(projects)
  const isRenewal = isRenewalCommunication(comm, completedProjectIds)
  if (!isRenewal) {
    return {
      isRenewal: false,
      isClosing: false,
      badgeLabel: '',
      badgeTone: 'info',
      followUpLabel: '',
      followUpDraft: null,
    }
  }

  const matchedProject =
    projects.find(
      project => normalizeProjectId(project.id) === normalizeProjectId(comm.projectId)
    ) || null
  const isClosing = isClosingCommunication(comm)
  return {
    isRenewal: true,
    isClosing,
    badgeLabel: isClosing ? '续约收口' : '续约沟通',
    badgeTone: isClosing ? 'success' : 'warning',
    followUpLabel: isClosing ? '继续收口' : '继续跟进',
    followUpDraft: buildRenewalFollowUpDraft({
      clientName: options.clientName,
      project:
        matchedProject || (comm.projectId ? { id: comm.projectId, name: comm.projectName } : null),
      communication: comm,
      recommendation: options.recommendation,
    }),
  }
}

export function buildRenewalCommunicationPanel(options = {}) {
  const routeQueryBase = options.routeQueryBase || {}
  const insightReturnTo = typeof options.insightReturnTo === 'string' ? options.insightReturnTo : ''
  const clientName = options.clientName || options.clientJourney?.summary?.clientName || '客户'
  const projects = Array.isArray(options.projects) ? options.projects.filter(Boolean) : []
  const communications = sortCommunications(
    Array.isArray(options.communications) ? options.communications.filter(Boolean) : []
  )
  const completedProjects = projects.filter(isCompletedProject)
  const inProgressProject = projects.find(isInProgressProject) || null
  const primaryProject = completedProjects[0] || inProgressProject || projects[0] || null
  const completedProjectIds = buildCompletedProjectIdSet(completedProjects)
  const renewalCommunications = communications.filter(comm =>
    isRenewalCommunication(comm, completedProjectIds)
  )
  const latestRenewalCommunication = renewalCommunications[0] || null
  const latestCommunication = communications[0] || null
  const recommendation =
    options.clientJourney?.nextActions?.[0] || options.clientJourney?.currentStage?.reason || ''
  const latestRenewalDays = daysSince(latestRenewalCommunication?.commTime)
  const latestCommunicationDays = daysSince(latestCommunication?.commTime)

  let currentStage = {
    key: 'delivery',
    label: '待进入续约',
    tone: 'info',
    reason:
      completedProjects.length > 0
        ? '已具备续约基础，可开始安排复盘和后续沟通。'
        : inProgressProject
          ? `${inProgressProject.name || '当前项目'} 仍在交付中，建议先补齐交付跟进，再进入续约收口。`
          : '当前还没有已交付项目，建议先形成项目交付与客户反馈，再推进续约闭环。',
  }

  if (completedProjects.length > 0 && !latestRenewalCommunication) {
    currentStage = {
      key: 'start',
      label: '待发起续约沟通',
      tone: 'warning',
      reason: `已有 ${completedProjects.length} 个项目完成交付，但续约沟通尚未启动，建议尽快安排复盘或回访。`,
    }
  } else if (
    completedProjects.length > 0 &&
    latestRenewalCommunication &&
    latestRenewalDays !== null &&
    latestRenewalDays > 14
  ) {
    currentStage = {
      key: 'callback',
      label: '待回访',
      tone: 'warning',
      reason: `最近一次续约沟通已过去 ${latestRenewalDays} 天，建议尽快回访并更新客户决策进度。`,
    }
  } else if (
    completedProjects.length > 0 &&
    latestRenewalCommunication &&
    isClosingCommunication(latestRenewalCommunication)
  ) {
    currentStage = {
      key: 'closing',
      label: '续约收口',
      tone: 'success',
      reason: '最近沟通已进入合同、预算或审批确认阶段，建议继续盯住签约收口。',
    }
  } else if (completedProjects.length > 0 && latestRenewalCommunication) {
    currentStage = {
      key: 'ongoing',
      label: '跟进中',
      tone: 'primary',
      reason: '已发起续约沟通，当前需要持续补充进展、下一步动作和客户反馈。',
    }
  }

  const communicationDraft = buildRenewalCommunicationDraft({
    clientName,
    project: primaryProject,
    recommendation,
    stageKey: currentStage.key,
  })
  const taskDraft = buildTaskDraft(clientName, primaryProject, recommendation)
  const taskCreateRoute = buildRoute('/tasks/create', routeQueryBase, {
    projectId: taskDraft.projectId,
    type: taskDraft.type,
    priority: taskDraft.priority,
    title: taskDraft.title,
    description: taskDraft.description,
  })
  const primaryProjectRoute = primaryProject?.id
    ? buildRoute(`/projects/${primaryProject.id}`, routeQueryBase)
    : buildRoute('/projects', routeQueryBase)
  const projectTaskRoute = primaryProject?.id
    ? buildRoute('/tasks', routeQueryBase, { projectId: primaryProject.id })
    : buildRoute('/tasks', routeQueryBase)
  const followUpDraft = latestRenewalCommunication
    ? buildRenewalFollowUpDraft({
        clientName,
        project: primaryProject,
        communication: latestRenewalCommunication,
        recommendation,
      })
    : null

  const actions = [
    completedProjects.length > 0
      ? createAction({
          key: 'renewal-communication',
          label:
            currentStage.key === 'callback'
              ? '发起回访沟通'
              : currentStage.key === 'ongoing'
                ? '补充本轮进展'
                : currentStage.key === 'closing'
                  ? '确认收口沟通'
                  : '发起续约沟通',
          description:
            currentStage.key === 'callback'
              ? '直接打开续约回访草稿，记录客户最新反馈和决策进度。'
              : currentStage.key === 'ongoing'
                ? '继续补充本轮续约推进情况，避免沟通和任务链路断开。'
                : currentStage.key === 'closing'
                  ? '围绕合同、预算和审批节点做最后一轮确认。'
                  : '直接打开续约复盘草稿，安排复盘、回访或增购沟通。',
          tone: currentStage.key === 'closing' ? 'success' : 'primary',
          ctaLabel: '打开草稿',
          type: 'draft',
          draft: communicationDraft,
        })
      : createAction({
          key: 'delivery-communication',
          label: '记录交付跟进',
          description: '先补齐交付阶段沟通记录，为后续续约复盘沉淀上下文。',
          tone: 'primary',
          ctaLabel: '打开草稿',
          type: 'draft',
          draft: communicationDraft,
        }),
    completedProjects.length > 0
      ? createAction({
          key: 'renewal-task',
          label: '创建续约任务',
          description: '把复盘材料、拜访安排和下一步动作沉到任务链路，形成承接闭环。',
          tone: 'success',
          ctaLabel: '去创建',
          to: taskCreateRoute,
        })
      : null,
    createAction({
      key: 'project-detail',
      label: primaryProject?.id
        ? completedProjects.length > 0
          ? '查看已交付项目'
          : '查看当前项目'
        : '查看项目列表',
      description:
        completedProjects.length > 0
          ? '回看已交付项目成果、客户反馈和下一轮合作空间。'
          : '继续查看项目进展、交付状态和客户反馈。',
      tone: completedProjects.length > 0 ? 'info' : 'primary',
      ctaLabel: completedProjects.length > 0 ? '去复盘' : '去查看',
      to: primaryProjectRoute,
    }),
    insightReturnTo
      ? createAction({
          key: 'return-insights',
          label: '返回洞察',
          description: '回到客户洞察页，继续查看风险、机会和推荐动作。',
          tone: 'info',
          ctaLabel: '去查看',
          to: insightReturnTo,
        })
      : null,
  ].filter(Boolean)

  const nextActions = [
    currentStage.key === 'delivery' ? '先沉淀交付阶段沟通记录，明确客户反馈和复盘切入点。' : '',
    currentStage.key === 'start'
      ? '优先安排一次复盘/回访沟通，确认续约窗口、负责人和预算节奏。'
      : '',
    currentStage.key === 'callback' ? '对上轮沟通的待确认项做回访，避免窗口流失。' : '',
    currentStage.key === 'ongoing' ? '把最新进展补进沟通记录，并同步到任务链路。' : '',
    currentStage.key === 'closing' ? '盯住合同、预算和审批节点，推动本轮续约收口。' : '',
    recommendation || '',
  ]
    .filter(Boolean)
    .slice(0, 4)

  const reminders = [
    currentStage.key === 'start'
      ? createReminder({
          key: 'start-renewal',
          label: '优先发起续约复盘',
          description: '已有已交付项目但仍缺续约沟通，建议先安排复盘/回访，避免窗口继续后移。',
          tone: 'warning',
          ctaLabel: '去发起',
          action: {
            type: 'draft',
            draft: communicationDraft,
          },
        })
      : null,
    currentStage.key === 'callback'
      ? createReminder({
          key: 'stale-follow-up',
          label: '尽快补一次回访',
          description: `最近一次续约沟通已过去 ${latestRenewalDays} 天，建议围绕预算、审批和决策节奏继续跟进。`,
          tone: 'warning',
          ctaLabel: '去回访',
          action: {
            type: 'draft',
            draft: followUpDraft || communicationDraft,
          },
        })
      : null,
    currentStage.key === 'closing'
      ? createReminder({
          key: 'closing-renewal',
          label: '继续推进续约收口',
          description:
            latestRenewalDays !== null && latestRenewalDays > 3
              ? `收口沟通距今 ${latestRenewalDays} 天，建议继续确认合同、预算和审批节点。`
              : '当前已进入续约收口阶段，建议盯住合同、预算和审批节点，避免签约节奏中断。',
          tone: latestRenewalDays !== null && latestRenewalDays > 3 ? 'warning' : 'success',
          ctaLabel: '去收口',
          action: {
            type: 'draft',
            draft: followUpDraft || communicationDraft,
          },
        })
      : null,
    completedProjects.length > 0
      ? createReminder({
          key: 'renewal-task',
          label: '同步续约任务链路',
          description: '把续约推进动作沉到任务列表，便于继续跟踪负责人与截止时间。',
          tone: currentStage.key === 'delivery' ? 'info' : 'primary',
          ctaLabel: '去创建',
          action: {
            to: taskCreateRoute,
          },
        })
      : null,
    renewalCommunications.length > 0
      ? createReminder({
          key: 'renewal-progress',
          label: '回看续约执行链路',
          description: primaryProject?.id
            ? '进入任务列表继续查看续约任务、执行节奏和收口动作。'
            : '进入任务列表继续查看续约动作和后续推进节奏。',
          tone: 'info',
          ctaLabel: '去查看',
          action: {
            to: projectTaskRoute,
          },
        })
      : null,
  ]
    .filter(Boolean)
    .slice(0, 3)

  return {
    currentStage,
    metrics: {
      completedProjects: completedProjects.length,
      renewalCommunicationCount: renewalCommunications.length,
      lastRenewalLabel: formatDaysAgoLabel(latestRenewalDays),
      lastContactLabel: formatDaysAgoLabel(latestCommunicationDays),
      reminderCount: reminders.length,
    },
    lastCommunication: latestRenewalCommunication
      ? {
          summary: latestRenewalCommunication.summary || '未填写摘要',
          content: latestRenewalCommunication.content || '',
          commTime: latestRenewalCommunication.commTime || '',
          projectName: latestRenewalCommunication.projectName || primaryProject?.name || '',
          followUpUserName: latestRenewalCommunication.followUpUserName || '',
        }
      : null,
    actions,
    reminders,
    nextActions,
  }
}
