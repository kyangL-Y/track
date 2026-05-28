function cleanupQuery(query = {}) {
  return Object.fromEntries(
    Object.entries(query).filter(
      ([, value]) => value !== undefined && value !== null && value !== ''
    )
  )
}

function buildRoute(path, extraQuery = {}) {
  return {
    path,
    query: cleanupQuery({
      from: 'dashboard-cockpit',
      returnTo: '/dashboard',
      ...extraQuery,
    }),
  }
}

function normalizeNumber(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number : 0
}

function normalizeText(value) {
  return typeof value === 'string' ? value.trim() : ''
}

function normalizeId(value) {
  const text = normalizeText(value)
  if (text) return text
  const number = Number(value)
  return Number.isFinite(number) ? String(number) : ''
}

function isCompletedProject(project) {
  return ['已完成', '已交付', 'completed', 'done'].includes(project?.status)
}

function isActiveProject(project) {
  return ['进行中', '执行中', 'in_progress', 'active'].includes(project?.status)
}

function isDoneTask(task) {
  return ['done', '已完成'].includes(task?.status)
}

function isTaskOverdue(task) {
  if (!task?.dueDate || isDoneTask(task)) return false
  const today = new Date(new Date().toDateString()).getTime()
  return new Date(task.dueDate).getTime() < today
}

function getPriorityLevel(priority) {
  return ['P0', 'P1'].includes(priority) ? 1 : 0
}

function getProjectRiskCount(project) {
  return normalizeNumber(project?.riskCount ?? project?.risk_count)
}

function getClientHealthScore(client) {
  return normalizeNumber(client?.healthScore ?? client?.health_score)
}

function getDateLabel(dateText) {
  if (!dateText) return '待补日期'
  const date = new Date(dateText)
  if (Number.isNaN(date.getTime())) return '待补日期'
  return date.toLocaleDateString('zh-CN')
}

function containsRenewalKeyword(text) {
  return ['续约', '复盘', '增购', '扩容', '框架', '二期'].some(keyword => text.includes(keyword))
}

function getProjectClient(project, clientsById, clientsByName) {
  const projectClientId = normalizeId(project?.clientId ?? project?.client_id)
  if (projectClientId && clientsById.has(projectClientId)) {
    return clientsById.get(projectClientId)
  }

  const projectClientName = normalizeText(project?.clientName ?? project?.client_name)
  if (projectClientName && clientsByName.has(projectClientName)) {
    return clientsByName.get(projectClientName)
  }

  return null
}

function getTaskClient(task, projectClient, clientsById, clientsByName) {
  const taskClientId = normalizeId(task?.clientId ?? task?.client_id)
  if (taskClientId && clientsById.has(taskClientId)) {
    return clientsById.get(taskClientId)
  }

  const taskClientName = normalizeText(task?.clientName ?? task?.client_name)
  if (taskClientName && clientsByName.has(taskClientName)) {
    return clientsByName.get(taskClientName)
  }

  return projectClient
}

function buildRenewalTaskDraft(clientName, projectName) {
  const safeName = clientName || projectName || '客户'
  return {
    type: 'feature',
    priority: 'P1',
    title: `${safeName}续约推进`,
    description: `基于 ${projectName || '当前项目'} 的交付结果，补齐复盘、预算确认和下一轮合作推进动作。`,
  }
}

function createAction(label, to, tone = 'primary') {
  if (!to) return null
  return { label, to, tone }
}

export function buildDashboardCockpitModel(input = {}, options = {}) {
  const clients = Array.isArray(input.clients) ? input.clients.filter(Boolean) : []
  const projects = Array.isArray(input.projects) ? input.projects.filter(Boolean) : []
  const tasks = Array.isArray(input.tasks) ? input.tasks.filter(Boolean) : []

  const fallbackClients = projects
    .filter(
      project =>
        normalizeId(project?.clientId ?? project?.client_id) ||
        normalizeText(project?.clientName ?? project?.client_name)
    )
    .map(project => ({
      id: normalizeId(project?.clientId ?? project?.client_id),
      name: normalizeText(project?.clientName ?? project?.client_name),
      healthScore: project?.healthScore ?? project?.health_score ?? 0,
    }))

  const mergedClients = [...clients]
  fallbackClients.forEach(client => {
    if (
      !mergedClients.some(
        item =>
          normalizeId(item.id) === normalizeId(client.id) ||
          normalizeText(item.name) === normalizeText(client.name)
      )
    ) {
      mergedClients.push(client)
    }
  })

  const clientsById = new Map(
    mergedClients
      .filter(client => normalizeId(client.id))
      .map(client => [normalizeId(client.id), client])
  )
  const clientsByName = new Map(
    mergedClients
      .filter(client => normalizeText(client.name))
      .map(client => [normalizeText(client.name), client])
  )

  const projectById = new Map(
    projects
      .filter(project => normalizeId(project.id))
      .map(project => [normalizeId(project.id), project])
  )

  const taskDetails = tasks.map(task => {
    const taskProject = projectById.get(normalizeId(task?.projectId ?? task?.project_id)) || null
    const projectClient = getProjectClient(taskProject, clientsById, clientsByName)
    const taskClient = getTaskClient(task, projectClient, clientsById, clientsByName)
    const projectId = normalizeId(task?.projectId ?? task?.project_id)
    const clientId = normalizeId(taskClient?.id) || normalizeId(task?.clientId ?? task?.client_id)
    const clientName =
      normalizeText(taskClient?.name) || normalizeText(task?.clientName ?? task?.client_name)
    const focus = containsRenewalKeyword(`${task?.title || ''} ${task?.description || ''}`)
      ? 'renewal'
      : ''

    return {
      task,
      project: taskProject,
      client: taskClient,
      projectId,
      clientId,
      clientName,
      focus,
      isOverdue: isTaskOverdue(task),
      isOpen: !isDoneTask(task),
    }
  })

  const renewalItems = projects
    .filter(project => isCompletedProject(project))
    .map(project => {
      const projectId = normalizeId(project.id)
      const client = getProjectClient(project, clientsById, clientsByName)
      const clientId =
        normalizeId(client?.id) || normalizeId(project?.clientId ?? project?.client_id)
      const clientName =
        normalizeText(client?.name) || normalizeText(project?.clientName ?? project?.client_name)
      const relatedTasks = taskDetails.filter(item => item.projectId === projectId && item.isOpen)
      const renewalTask = relatedTasks.find(item =>
        containsRenewalKeyword(`${item.task.title || ''} ${item.task.description || ''}`)
      )
      const draft = buildRenewalTaskDraft(clientName, project.name)
      const primaryRoute = clientId
        ? buildRoute(`/clients/${clientId}`, {
            clientId,
            clientName,
            focus: 'renewal',
            tab: 'communications',
          })
        : buildRoute(`/projects/${projectId}`, {
            clientName,
            focus: 'renewal',
          })

      return {
        key: `renewal-${projectId}`,
        title: clientName
          ? `${clientName} · ${project.name || '已交付项目'}`
          : project.name || '已交付项目',
        badge: renewalTask ? '已承接' : '待跟进',
        tone: renewalTask ? 'success' : 'warning',
        summary: renewalTask
          ? `已存在续约任务「${renewalTask.task.title}」，建议继续推进预算、签约或复盘动作。`
          : `项目已完成交付，建议尽快发起复盘/续约动作，避免窗口继续后移。`,
        primaryAction: createAction(clientId ? '查看客户' : '查看项目', primaryRoute, 'primary'),
        secondaryAction: renewalTask
          ? createAction(
              '查看任务',
              buildRoute(`/tasks/${renewalTask.task.id}`, {
                clientId,
                clientName,
                focus: 'renewal',
              }),
              'success'
            )
          : createAction(
              '创建续约任务',
              buildRoute('/tasks/create', {
                projectId,
                clientId,
                clientName,
                focus: 'renewal',
                ...draft,
              }),
              'warning'
            ),
        score: (renewalTask ? 0 : 10) + relatedTasks.filter(item => item.isOverdue).length * 3,
      }
    })
    .sort((left, right) => right.score - left.score)
    .slice(0, 3)

  const taskFlowItems = taskDetails
    .filter(
      item =>
        item.isOpen &&
        (item.isOverdue || item.task.status === 'in_review' || getPriorityLevel(item.task.priority))
    )
    .sort((left, right) => {
      const leftScore =
        (left.isOverdue ? 10 : 0) +
        (left.task.status === 'in_review' ? 4 : 0) +
        getPriorityLevel(left.task.priority) * 2
      const rightScore =
        (right.isOverdue ? 10 : 0) +
        (right.task.status === 'in_review' ? 4 : 0) +
        getPriorityLevel(right.task.priority) * 2
      return rightScore - leftScore
    })
    .slice(0, 4)
    .map(item => ({
      key: `task-${item.task.id}`,
      title: item.task.title || '待推进任务',
      badge: item.isOverdue
        ? '已逾期'
        : item.task.status === 'in_review'
          ? '待审核'
          : item.task.priority || '待跟进',
      tone: item.isOverdue ? 'danger' : item.task.status === 'in_review' ? 'warning' : 'primary',
      summary: [
        item.project?.name ? `项目：${item.project.name}` : '',
        item.clientName ? `客户：${item.clientName}` : '',
        item.task.dueDate ? `截止：${getDateLabel(item.task.dueDate)}` : '',
      ]
        .filter(Boolean)
        .join(' · '),
      primaryAction: createAction(
        '查看任务',
        buildRoute(`/tasks/${item.task.id}`, {
          projectId: item.projectId,
          clientId: item.clientId,
          clientName: item.clientName,
          focus: item.focus,
        }),
        'primary'
      ),
      secondaryAction: item.clientId
        ? createAction(
            '查看客户',
            buildRoute(`/clients/${item.clientId}`, {
              clientId: item.clientId,
              clientName: item.clientName,
              focus: item.focus || undefined,
              tab: item.focus === 'renewal' ? 'communications' : undefined,
            }),
            'info'
          )
        : item.projectId
          ? createAction(
              '查看项目',
              buildRoute(`/projects/${item.projectId}`, {
                clientName: item.clientName,
                focus: item.focus || undefined,
              }),
              'info'
            )
          : null,
    }))

  const priorityItems = mergedClients
    .map(client => {
      const clientId = normalizeId(client.id)
      const clientName = normalizeText(client.name)
      const relatedProjects = projects.filter(project => {
        const projectClientId = normalizeId(project?.clientId ?? project?.client_id)
        const projectClientName = normalizeText(project?.clientName ?? project?.client_name)
        return (
          (clientId && projectClientId === clientId) ||
          (clientName && projectClientName === clientName)
        )
      })
      const relatedTasks = taskDetails.filter(item => {
        const itemClientId = normalizeId(item.clientId)
        const itemClientName = normalizeText(item.clientName)
        return (
          (clientId && itemClientId === clientId) || (clientName && itemClientName === clientName)
        )
      })
      const riskProjectCount = relatedProjects.filter(
        project => getProjectRiskCount(project) > 0
      ).length
      const overdueTaskCount = relatedTasks.filter(item => item.isOverdue).length
      const activeProjectCount = relatedProjects.filter(project => isActiveProject(project)).length
      const completedProjectCount = relatedProjects.filter(project =>
        isCompletedProject(project)
      ).length
      const healthScore = getClientHealthScore(client)
      const score =
        Math.max(0, 100 - healthScore) +
        riskProjectCount * 12 +
        overdueTaskCount * 10 +
        activeProjectCount * 3

      return {
        key: `client-${clientId || clientName}`,
        title: clientName || '重点客户',
        badge: healthScore ? `健康 ${healthScore}` : '待评估',
        tone:
          healthScore > 75 && overdueTaskCount === 0
            ? 'success'
            : healthScore >= 60
              ? 'warning'
              : 'danger',
        summary: [
          `进行中项目 ${activeProjectCount}`,
          `风险项目 ${riskProjectCount}`,
          `逾期任务 ${overdueTaskCount}`,
          completedProjectCount > 0 ? `可续约项目 ${completedProjectCount}` : '',
        ]
          .filter(Boolean)
          .join(' · '),
        primaryAction: clientId
          ? createAction(
              '查看客户',
              buildRoute(`/clients/${clientId}`, {
                clientId,
                clientName,
                focus: completedProjectCount > 0 ? 'renewal' : undefined,
                tab: completedProjectCount > 0 ? 'communications' : undefined,
              }),
              'primary'
            )
          : null,
        secondaryAction: relatedProjects[0]
          ? createAction(
              '查看项目',
              buildRoute(`/projects/${relatedProjects[0].id}`, {
                clientId,
                clientName,
                focus: completedProjectCount > 0 ? 'renewal' : undefined,
              }),
              'info'
            )
          : createAction(
              '查看任务',
              buildRoute('/tasks', {
                clientId,
                clientName,
                focus: completedProjectCount > 0 ? 'renewal' : undefined,
              }),
              'info'
            ),
        score,
      }
    })
    .sort((left, right) => right.score - left.score)
    .slice(0, 4)

  return {
    meta: {
      clientCount: mergedClients.length,
      projectCount: projects.length,
      taskCount: tasks.length,
      updatedAt: options.now || new Date().toLocaleString('zh-CN'),
    },
    renewal: {
      title: '续约提醒',
      summary: renewalItems.length
        ? `已识别 ${renewalItems.length} 条优先续约提醒，优先处理已交付但尚未形成续约动作的客户。`
        : '暂无高优先续约提醒，可继续关注交付收口后的复盘机会。',
      items: renewalItems,
    },
    taskFlow: {
      title: '任务联动',
      summary: taskFlowItems.length
        ? `当前有 ${taskFlowItems.length} 条需优先联动的风险任务，建议从逾期、高优和待审核项开始处理。`
        : '当前没有需要立即联动的风险任务，可继续保持执行节奏。',
      items: taskFlowItems,
    },
    priorities: {
      title: '客户经营优先级',
      summary: priorityItems.length
        ? '已按健康分、风险项目和逾期任务排序，建议优先处理列表前列客户。'
        : '暂无客户优先级提醒。',
      items: priorityItems,
    },
  }
}
