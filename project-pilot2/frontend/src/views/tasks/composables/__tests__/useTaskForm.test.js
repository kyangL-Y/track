import { describe, expect, it, vi } from 'vitest'

vi.mock('@/api/project', () => ({
  getProjects: vi.fn(),
}))

vi.mock('@/api/user', () => ({
  getUsers: vi.fn(),
}))

vi.mock('@/api/auth', () => ({
  getCurrentUser: vi.fn(),
}))

import { getProjects } from '@/api/project'
import { getUsers } from '@/api/user'
import { getCurrentUser } from '@/api/auth'
import { hydrateTaskFormFromQuery, useTaskForm } from '../useTaskForm'

describe('hydrateTaskFormFromQuery', () => {
  it('hydrates recommended task fields from query', () => {
    const form = {
      title: '',
      description: '',
      type: 'task',
      priority: 'P2',
      status: 'todo',
      projectId: '',
      assigneeId: '',
      dueDate: '',
      parentTaskId: '',
      parentTaskTitle: '',
    }

    hydrateTaskFormFromQuery(form, {
      projectId: '11',
      type: 'milestone',
      title: '华住年度合作里程碑纠偏',
      description: '根据项目风险创建跟进任务',
      priority: 'P1',
      dueDate: '2026-03-31',
      status: 'in_review',
      assigneeId: '9',
      parentTaskId: '201',
      parentTaskTitle: '年度合作主任务',
    })

    expect(form.projectId).toBe('11')
    expect(form.type).toBe('milestone')
    expect(form.title).toBe('华住年度合作里程碑纠偏')
    expect(form.description).toBe('根据项目风险创建跟进任务')
    expect(form.priority).toBe('P1')
    expect(form.dueDate).toBe('2026-03-31')
    expect(form.status).toBe('in_review')
    expect(form.assigneeId).toBe('9')
    expect(form.parentTaskId).toBe('201')
    expect(form.parentTaskTitle).toBe('年度合作主任务')
  })

  it('keeps existing values when query does not provide them', () => {
    const form = {
      title: '默认标题',
      description: '默认描述',
      type: 'task',
      priority: 'P2',
      status: 'todo',
      projectId: '',
      assigneeId: '7',
      dueDate: '2026-03-18',
      parentTaskId: '301',
      parentTaskTitle: '已有父任务',
    }

    hydrateTaskFormFromQuery(form, {})

    expect(form.title).toBe('默认标题')
    expect(form.description).toBe('默认描述')
    expect(form.type).toBe('task')
    expect(form.priority).toBe('P2')
    expect(form.status).toBe('todo')
    expect(form.assigneeId).toBe('7')
    expect(form.dueDate).toBe('2026-03-18')
    expect(form.parentTaskId).toBe('301')
    expect(form.parentTaskTitle).toBe('已有父任务')
  })

  it('builds parentTaskId as a numeric payload field', () => {
    const { form, buildPayload } = useTaskForm()

    form.title = '执行项'
    form.projectId = '11'
    form.parentTaskId = '301'
    form.parentTaskTitle = '主任务'

    expect(buildPayload()).toMatchObject({
      title: '执行项',
      projectId: 11,
      parentTaskId: 301,
    })
  })
})

describe('useTaskForm.loadOptions', () => {
  it('uses current user only for non-admin members and skips /users', async () => {
    getProjects.mockResolvedValue({
      records: [{ id: 11, name: '年度合作项目' }],
    })
    getCurrentUser.mockResolvedValue({
      id: 9,
      username: 'lisi',
      nickname: '李四',
      isAdmin: false,
    })

    const { loadOptions, projects, users } = useTaskForm()
    await loadOptions()

    expect(getUsers).not.toHaveBeenCalled()
    expect(projects.value).toEqual([{ id: 11, name: '年度合作项目' }])
    expect(users.value).toHaveLength(1)
    expect(users.value[0]).toMatchObject({
      id: 9,
      username: 'lisi',
      nickname: '李四',
      name: '李四',
      isAdmin: false,
    })
  })

  it('loads full user list for admin users', async () => {
    getProjects.mockResolvedValue({ records: [] })
    getCurrentUser.mockResolvedValue({
      id: 1,
      username: 'admin',
      nickname: '管理员',
      isAdmin: true,
    })
    getUsers.mockResolvedValue([
      { id: 1, username: 'admin', nickname: '管理员' },
      { id: 9, username: 'lisi', nickname: '李四' },
    ])

    const { loadOptions, users } = useTaskForm()
    await loadOptions()

    expect(getUsers).toHaveBeenCalledTimes(1)
    expect(users.value.map(user => user.name)).toEqual(['管理员', '李四'])
  })
})
