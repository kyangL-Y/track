import { ref, reactive } from 'vue'
import { getProjects } from '@/api/project'
import { getUsers } from '@/api/user'
import { getCurrentUser } from '@/api/auth'
import { extractList } from '@/utils/formatters'

function getStringQuery(query, key) {
  return typeof query?.[key] === 'string' ? query[key].trim() : ''
}

function normalizeUserOption(user) {
  const userId = user?.id ?? user?.userId
  if (!userId) return null

  return {
    ...user,
    id: userId,
    name: user.name || user.nickname || user.username || `用户${userId}`,
  }
}

function isAdminUser(user) {
  return Boolean(
    user?.isAdmin ?? user?.is_admin ?? user?.isSuperAdmin ?? user?.is_super_admin ?? false
  )
}

export async function loadAssignableUsers() {
  try {
    const currentUser = normalizeUserOption(await getCurrentUser())

    if (!currentUser) return []
    if (!isAdminUser(currentUser)) return [currentUser]

    try {
      return extractList(await getUsers())
        .map(normalizeUserOption)
        .filter(Boolean)
    } catch (error) {
      console.error('加载用户选项失败，管理员回退当前用户:', error)
      return [currentUser]
    }
  } catch (error) {
    console.error('加载当前用户失败:', error)
    return []
  }
}

export function hydrateTaskFormFromQuery(form, query = {}) {
  const routeProjectId = getStringQuery(query, 'projectId')
  const routeType = getStringQuery(query, 'type')
  const routeTitle = getStringQuery(query, 'title')
  const routeDescription = getStringQuery(query, 'description')
  const routePriority = getStringQuery(query, 'priority')
  const routeDueDate = getStringQuery(query, 'dueDate')
  const routeStatus = getStringQuery(query, 'status')
  const routeAssigneeId = getStringQuery(query, 'assigneeId')
  const routeParentTaskId = getStringQuery(query, 'parentTaskId')
  const routeParentTaskTitle = getStringQuery(query, 'parentTaskTitle')

  if (routeProjectId) form.projectId = routeProjectId
  if (routeType) form.type = routeType
  if (routeTitle) form.title = routeTitle
  if (routeDescription) form.description = routeDescription
  if (routePriority) form.priority = routePriority
  if (routeDueDate) form.dueDate = routeDueDate
  if (routeStatus) form.status = routeStatus
  if (routeAssigneeId) form.assigneeId = routeAssigneeId
  if (routeParentTaskId) form.parentTaskId = routeParentTaskId
  if (routeParentTaskTitle) form.parentTaskTitle = routeParentTaskTitle
}

export function useTaskForm() {
  const form = reactive({
    title: '',
    description: '',
    type: 'task',
    priority: 'P2',
    status: 'todo',
    projectId: '',
    assigneeId: '',
    dueDate: '',
    estimatedHours: '',
    parentTaskId: '',
    parentTaskTitle: '',
  })

  const errors = reactive({ title: '' })
  const projects = ref([])
  const users = ref([])

  const loadOptions = async () => {
    const [projectResult, userResult] = await Promise.allSettled([
      getProjects({ size: 100 }),
      loadAssignableUsers(),
    ])

    if (projectResult.status === 'fulfilled') {
      projects.value = extractList(projectResult.value)
    } else {
      console.error('加载项目选项失败:', projectResult.reason)
      projects.value = []
    }

    if (userResult.status === 'fulfilled') {
      users.value = userResult.value
      return
    }

    console.error('加载用户选项失败:', userResult.reason)
    users.value = []
  }

  const validate = () => {
    errors.title = ''
    if (!form.title.trim()) {
      errors.title = '请输入任务标题'
      return false
    }
    return true
  }

  const buildPayload = () => ({
    title: form.title,
    description: form.description || null,
    type: form.type,
    priority: form.priority,
    status: form.status,
    projectId: form.projectId ? Number(form.projectId) : null,
    assigneeId: form.assigneeId ? Number(form.assigneeId) : null,
    dueDate: form.dueDate || null,
    estimatedHours: form.estimatedHours ? Number(form.estimatedHours) : null,
    parentTaskId: form.parentTaskId ? Number(form.parentTaskId) : null,
  })

  return { form, errors, projects, users, loadOptions, validate, buildPayload }
}
