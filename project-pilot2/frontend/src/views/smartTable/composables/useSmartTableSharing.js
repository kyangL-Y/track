import { ref } from 'vue'
import {
  getSmartTableMembers,
  searchSmartTableInviteCandidates,
  inviteSmartTableMember,
  removeSmartTableMember,
} from '@/api/smartTable'

export function useSmartTableSharing(currentTableId, canManageCurrentTable, ensureCanManageAction) {
  const showShareDialog = ref(false)
  const tableMembers = ref([])
  const inviteCandidates = ref([])
  const inviteKeyword = ref('')
  const memberLoading = ref(false)
  const inviteLoading = ref(false)

  async function loadTableMembers() {
    if (!currentTableId.value || !canManageCurrentTable.value) {
      tableMembers.value = []
      return
    }
    memberLoading.value = true
    try {
      tableMembers.value = (await getSmartTableMembers(currentTableId.value)) || []
    } catch (error) {
      tableMembers.value = []
      console.error('加载共享成员失败:', error)
      window.$toast?.error?.('加载共享成员失败')
    } finally {
      memberLoading.value = false
    }
  }

  async function loadInviteCandidates() {
    if (!currentTableId.value || !canManageCurrentTable.value) {
      inviteCandidates.value = []
      return
    }
    inviteLoading.value = true
    try {
      inviteCandidates.value =
        (await searchSmartTableInviteCandidates(
          currentTableId.value,
          inviteKeyword.value.trim()
        )) || []
    } catch (error) {
      inviteCandidates.value = []
      console.error('加载可邀请用户失败:', error)
      window.$toast?.error?.('加载可邀请用户失败')
    } finally {
      inviteLoading.value = false
    }
  }

  async function openShareDialog() {
    if (!ensureCanManageAction('仅创建人可管理共享成员')) return
    showShareDialog.value = true
    inviteKeyword.value = ''
    await Promise.all([loadTableMembers(), loadInviteCandidates()])
  }

  async function handleInviteMember(user) {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可邀请成员')) return
    try {
      await inviteSmartTableMember(currentTableId.value, user.id)
      window.$toast?.success?.(`已邀请 ${user.nickname || user.username || '该用户'} 查看`)
      await Promise.all([loadTableMembers(), loadInviteCandidates()])
    } catch (error) {
      console.error('邀请成员失败:', error)
      window.$toast?.error?.(error?.message || '邀请成员失败')
    }
  }

  async function handleRemoveMember(member) {
    if (!currentTableId.value || !ensureCanManageAction('仅创建人可移除成员')) return
    if (!confirm(`确定移除成员「${member.nickname || member.username || member.userId}」？`)) return
    try {
      await removeSmartTableMember(currentTableId.value, member.userId)
      window.$toast?.success?.('成员已移除')
      await Promise.all([loadTableMembers(), loadInviteCandidates()])
    } catch (error) {
      console.error('移除成员失败:', error)
      window.$toast?.error?.(error?.message || '移除成员失败')
    }
  }

  return {
    showShareDialog,
    tableMembers,
    inviteCandidates,
    inviteKeyword,
    memberLoading,
    inviteLoading,
    loadTableMembers,
    loadInviteCandidates,
    openShareDialog,
    handleInviteMember,
    handleRemoveMember,
  }
}
