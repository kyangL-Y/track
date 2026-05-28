import { ref } from 'vue'
import { extractList } from '../utils.js'
import {
  getSpaceMembers as fetchSpaceMembers,
  addSpaceMember,
  updateMemberPrivilege as updatePrivilege,
  removeSpaceMember,
} from '@/api/knowledge'

export function useSpaceMembers(spaceId) {
  const showMembers = ref(false)
  const membersLoading = ref(false)
  const members = ref([])
  const newMemberUserId = ref('')
  const newMemberPrivilege = ref('viewer')

  const loadMembers = async () => {
    membersLoading.value = true
    try {
      const res = await fetchSpaceMembers(spaceId.value)
      members.value = extractList(res)
    } catch (e) {
      console.error('加载成员失败:', e)
      members.value = []
    } finally {
      membersLoading.value = false
    }
  }

  const addMember = async () => {
    if (!newMemberUserId.value) {
      window.$toast.error('请输入用户ID')
      return
    }
    try {
      await addSpaceMember(spaceId.value, newMemberUserId.value, newMemberPrivilege.value)
      newMemberUserId.value = ''
      newMemberPrivilege.value = 'viewer'
      await loadMembers()
      window.$toast.success('成员已添加')
    } catch (e) {
      console.error('添加成员失败:', e)
      window.$toast.error('添加成员失败')
    }
  }

  const updateMemberPrivilege = async (memberId, privilege) => {
    try {
      await updatePrivilege(memberId, privilege)
      await loadMembers()
    } catch (e) {
      console.error('更新权限失败:', e)
      window.$toast.error('更新权限失败')
    }
  }

  const removeMember = async memberId => {
    if (!confirm('确定要移除此成员吗？')) return
    try {
      await removeSpaceMember(memberId)
      await loadMembers()
      window.$toast.success('成员已移除')
    } catch (e) {
      console.error('移除成员失败:', e)
      window.$toast.error('移除成员失败')
    }
  }

  return {
    showMembers,
    membersLoading,
    members,
    newMemberUserId,
    newMemberPrivilege,
    loadMembers,
    addMember,
    updateMemberPrivilege,
    removeMember,
  }
}
