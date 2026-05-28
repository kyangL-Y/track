import { ref } from 'vue'
import {
  getCommunications,
  createCommunication,
  updateCommunication,
  deleteCommunication,
} from '@/api/client'

export const commMethodOptions = [
  { value: 'phone', label: '电话', icon: 'icon-phone' },
  { value: 'wechat', label: '微信', icon: 'icon-message' },
  { value: 'email', label: '邮件', icon: 'icon-mail' },
  { value: 'meeting', label: '面谈', icon: 'icon-users' },
]

export function getCommMethodLabel(method) {
  const opt = commMethodOptions.find(o => o.value === method)
  return opt ? opt.label : method
}

export function getCommMethodIcon(method) {
  const opt = commMethodOptions.find(o => o.value === method)
  return opt ? opt.icon : 'icon-message'
}

function getStringQuery(query, key) {
  return typeof query?.[key] === 'string' ? query[key].trim() : ''
}

function normalizeProjectId(value) {
  if (value === '' || value === undefined || value === null) return null
  const projectId = Number(value)
  return Number.isFinite(projectId) && projectId > 0 ? projectId : null
}

export function createCommunicationDraft(overrides = {}) {
  return {
    commTime:
      typeof overrides.commTime === 'string' && overrides.commTime
        ? overrides.commTime
        : new Date().toISOString().slice(0, 16),
    commMethod: commMethodOptions.some(option => option.value === overrides.commMethod)
      ? overrides.commMethod
      : 'phone',
    summary: typeof overrides.summary === 'string' ? overrides.summary : '',
    content: typeof overrides.content === 'string' ? overrides.content : '',
    followUpUserId: overrides.followUpUserId ?? null,
    projectId: normalizeProjectId(overrides.projectId),
  }
}

export function buildCommunicationDraftFromQuery(query = {}) {
  return createCommunicationDraft({
    commMethod: getStringQuery(query, 'commMethod') || 'phone',
    summary: getStringQuery(query, 'summary'),
    content: getStringQuery(query, 'content'),
    projectId: getStringQuery(query, 'projectId'),
  })
}

export function useClientCommunications(clientId) {
  const communications = ref([])
  const communicationsLoading = ref(false)
  const communicationsTotal = ref(0)
  const communicationsPage = ref(1)
  const showCommDialog = ref(false)
  const editingComm = ref(null)
  const commForm = ref(createCommunicationDraft())

  async function loadCommunications(page = 1) {
    communicationsLoading.value = true
    try {
      const response = await getCommunications(clientId, {
        page,
        size: 20,
      })
      const data = response
      if (data && data.records) {
        communications.value = data.records
        communicationsTotal.value = data.total || 0
        communicationsPage.value = page
      } else if (Array.isArray(data)) {
        communications.value = data
        communicationsTotal.value = data.length
      } else {
        communications.value = []
        communicationsTotal.value = 0
      }
    } catch (error) {
      if (error?.response?.status !== 403 && error?.response?.status !== 404) {
        console.error('加载沟通记录失败', error)
      }
      communications.value = []
    } finally {
      communicationsLoading.value = false
    }
  }

  function openCommunicationDraft(draft = {}) {
    editingComm.value = null
    commForm.value = createCommunicationDraft(draft)
    showCommDialog.value = true
  }

  function handleAddComm() {
    openCommunicationDraft()
  }

  function handleEditComm(comm) {
    editingComm.value = comm
    commForm.value = createCommunicationDraft({
      commTime: comm.commTime ? comm.commTime.slice(0, 16) : '',
      commMethod: comm.commMethod || 'phone',
      summary: comm.summary || '',
      content: comm.content || '',
      followUpUserId: comm.followUpUserId || null,
      projectId: comm.projectId || null,
    })
    showCommDialog.value = true
  }

  async function submitComm() {
    if (!commForm.value.summary.trim()) {
      window.$toast.warning('请输入沟通摘要')
      return
    }
    try {
      const payload = {
        ...commForm.value,
        summary: commForm.value.summary.trim(),
        content: commForm.value.content?.trim() || null,
        commTime: commForm.value.commTime ? commForm.value.commTime + ':00' : null,
      }
      if (editingComm.value) {
        await updateCommunication(clientId, editingComm.value.id, payload)
        window.$toast.success('沟通记录已更新')
      } else {
        await createCommunication(clientId, payload)
        window.$toast.success('沟通记录已添加')
      }
      showCommDialog.value = false
      await loadCommunications(communicationsPage.value)
    } catch (error) {
      console.error('保存沟通记录失败', error)
      window.$toast.error('保存沟通记录失败')
    }
  }

  async function handleDeleteComm(comm) {
    if (!confirm('确定删除这条沟通记录？')) return
    try {
      await deleteCommunication(clientId, comm.id)
      window.$toast.success('沟通记录已删除')
      await loadCommunications(communicationsPage.value)
    } catch (error) {
      console.error('删除沟通记录失败', error)
      window.$toast.error('删除失败')
    }
  }

  return {
    communications,
    communicationsLoading,
    communicationsTotal,
    communicationsPage,
    showCommDialog,
    editingComm,
    commForm,
    loadCommunications,
    openCommunicationDraft,
    handleAddComm,
    handleEditComm,
    submitComm,
    handleDeleteComm,
  }
}
