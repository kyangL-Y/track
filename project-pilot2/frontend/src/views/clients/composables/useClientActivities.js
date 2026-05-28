import { ref, computed } from 'vue'
import {
  getPersonActivities,
  createPersonActivity,
  updatePersonActivity,
  deletePersonActivity,
  getPersonNotes,
  createPersonNote,
  updatePersonNote,
  deletePersonNote,
} from '@/api/person'

const activityIcons = {
  call: 'icon-phone',
  meeting: 'icon-users',
  lunch: 'icon-calendar',
  task: 'icon-check-square',
  deadline: 'icon-clock',
  email: 'icon-mail',
  note: 'icon-note',
  file: 'icon-file',
}

const activityTitles = {
  call: '通话记录',
  meeting: '会议',
  lunch: '午餐会',
  task: '任务',
  deadline: '截止日期',
  email: '邮件',
  note: '备注',
  file: '文件',
}

export function getActivityIcon(type) {
  return activityIcons[type] || 'icon-activity'
}

export function getActivityTitle(type) {
  return activityTitles[type] || '活动'
}

export function useClientActivities(clientId, activeTab) {
  const activities = ref([])
  const notes = ref([])
  const activitiesLoading = ref(false)

  const filteredActivities = computed(() => {
    if (activeTab.value === 'all') return activities.value
    if (activeTab.value === 'notes') return notes.value
    if (activeTab.value === 'emails') return activities.value.filter(a => a.type === 'email')
    if (activeTab.value === 'calls') return activities.value.filter(a => a.type === 'call')
    if (activeTab.value === 'files') return activities.value.filter(a => a.type === 'file')
    return activities.value
  })

  async function loadActivities() {
    activitiesLoading.value = true
    try {
      const response = await getPersonActivities(clientId)
      const data = response || []
      activities.value = Array.isArray(data)
        ? data.map(activity => ({
            id: activity.id,
            icon: getActivityIcon(activity.type),
            title: activity.title || getActivityTitle(activity.type),
            description: activity.comment || activity.description || '',
            type: activity.type,
            createdAt: activity.createdAt || activity.created_at,
            scheduleFrom: activity.scheduleFrom || activity.schedule_from || null,
            scheduleTo: activity.scheduleTo || activity.schedule_to || null,
            location: activity.location || null,
          }))
        : []
    } catch (error) {
      if (error?.response?.status !== 403 && error?.response?.status !== 404) {
        console.error('加载活动失败', error)
      }
      activities.value = []
    } finally {
      activitiesLoading.value = false
    }
  }

  async function loadNotes() {
    try {
      const response = await getPersonNotes(clientId)
      const data = response || []
      notes.value = Array.isArray(data)
        ? data.map(note => ({
            id: note.id,
            icon: 'icon-note',
            title: '备注',
            description: note.content || note.comment || '',
            type: 'note',
            createdAt: note.createdAt || note.created_at,
            content: note.content || note.comment || '',
          }))
        : []
    } catch (error) {
      if (error?.response?.status !== 403 && error?.response?.status !== 404) {
        console.error('加载备注失败', error)
      }
      notes.value = []
    }
  }

  // --- Note dialog ---
  const showNoteDialog = ref(false)
  const noteForm = ref({ content: '' })

  function handleAddNote() {
    noteForm.value = { content: '' }
    showNoteDialog.value = true
  }

  async function submitNote() {
    if (!noteForm.value.content.trim()) {
      window.$toast.warning('请输入备注内容')
      return
    }
    try {
      await createPersonNote(clientId, {
        content: noteForm.value.content.trim(),
      })
      window.$toast.success('备注添加成功')
      showNoteDialog.value = false
      noteForm.value = { content: '' }
      await loadNotes()
      await loadActivities()
    } catch (error) {
      console.error('添加备注失败', error)
      window.$toast.error('添加备注失败')
    }
  }

  // --- Activity dialog ---
  const showActivityDialog = ref(false)
  const activityForm = ref({
    title: '',
    type: 'call',
    comment: '',
    scheduleFrom: '',
    scheduleTo: '',
    location: '',
  })

  const activityTypes = [
    { value: 'call', label: '电话' },
    { value: 'meeting', label: '会议' },
    { value: 'lunch', label: '午餐' },
    { value: 'task', label: '任务' },
    { value: 'deadline', label: '截止日期' },
  ]

  function handleAddActivity() {
    activityForm.value = {
      title: '',
      type: 'call',
      comment: '',
      scheduleFrom: '',
      scheduleTo: '',
      location: '',
    }
    showActivityDialog.value = true
  }

  async function submitActivity() {
    if (!activityForm.value.title.trim()) {
      window.$toast.warning('请输入活动标题')
      return
    }
    try {
      await createPersonActivity(clientId, {
        title: activityForm.value.title.trim(),
        type: activityForm.value.type,
        comment: activityForm.value.comment.trim(),
        scheduleFrom: activityForm.value.scheduleFrom || null,
        scheduleTo: activityForm.value.scheduleTo || null,
        location: activityForm.value.location.trim() || null,
      })
      window.$toast.success('活动添加成功')
      showActivityDialog.value = false
      activityForm.value = {
        title: '',
        type: 'call',
        comment: '',
        scheduleFrom: '',
        scheduleTo: '',
        location: '',
      }
      await loadActivities()
    } catch (error) {
      console.error('添加活动失败', error)
      window.$toast.error('添加活动失败')
    }
  }

  async function handleEditNote(note) {
    const original = note?.content || note?.description || ''
    const nextContent = window.prompt('编辑备注', original)
    if (nextContent === null) return
    const normalized = nextContent.trim()
    if (!normalized) {
      window.$toast.warning('备注内容不能为空')
      return
    }
    try {
      await updatePersonNote(clientId, note.id, { content: normalized })
      window.$toast.success('备注已更新')
      await loadNotes()
      await loadActivities()
    } catch (error) {
      console.error('编辑备注失败', error)
      window.$toast.error('编辑备注失败')
    }
  }

  async function handleDeleteNote(note) {
    if (!window.confirm('确认删除这条备注吗？')) return
    try {
      await deletePersonNote(clientId, note.id)
      window.$toast.success('备注已删除')
      await loadNotes()
      await loadActivities()
    } catch (error) {
      console.error('删除备注失败', error)
      window.$toast.error('删除备注失败')
    }
  }

  async function handleEditActivity(activity) {
    const originalTitle = activity?.title || ''
    const originalComment = activity?.description || ''
    const nextTitle = window.prompt('编辑活动标题', originalTitle)
    if (nextTitle === null) return
    const nextComment = window.prompt('编辑活动备注', originalComment)
    if (nextComment === null) return

    const title = nextTitle.trim()
    if (!title) {
      window.$toast.warning('活动标题不能为空')
      return
    }
    try {
      await updatePersonActivity(clientId, activity.id, {
        type: activity.type,
        title,
        comment: nextComment.trim(),
        scheduleFrom: activity.scheduleFrom || null,
        scheduleTo: activity.scheduleTo || null,
        location: activity.location || null,
      })
      window.$toast.success('活动已更新')
      await loadActivities()
    } catch (error) {
      console.error('编辑活动失败', error)
      window.$toast.error('编辑活动失败')
    }
  }

  async function handleDeleteActivity(activity) {
    if (!window.confirm('确认删除这条活动吗？')) return
    try {
      await deletePersonActivity(clientId, activity.id)
      window.$toast.success('活动已删除')
      await loadActivities()
    } catch (error) {
      console.error('删除活动失败', error)
      window.$toast.error('删除活动失败')
    }
  }

  return {
    activities,
    notes,
    activitiesLoading,
    filteredActivities,
    loadActivities,
    loadNotes,
    showNoteDialog,
    noteForm,
    handleAddNote,
    submitNote,
    showActivityDialog,
    activityForm,
    activityTypes,
    handleAddActivity,
    submitActivity,
    handleEditNote,
    handleDeleteNote,
    handleEditActivity,
    handleDeleteActivity,
  }
}
