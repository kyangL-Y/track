import { ref } from 'vue'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useSmartTableSharing } from '../useSmartTableSharing'
import {
  getSmartTableMembers,
  inviteSmartTableMember,
  removeSmartTableMember,
  searchSmartTableInviteCandidates,
} from '@/api/smartTable'

vi.mock('@/api/smartTable', () => ({
  getSmartTableMembers: vi.fn(),
  searchSmartTableInviteCandidates: vi.fn(),
  inviteSmartTableMember: vi.fn(),
  removeSmartTableMember: vi.fn(),
}))

function createDeferred() {
  let resolve
  let reject
  const promise = new Promise((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
}

describe('useSmartTableSharing', () => {
  let currentTableId
  let canManageCurrentTable
  let ensureCanManageAction
  let toastSuccess
  let toastError

  beforeEach(() => {
    vi.clearAllMocks()
    currentTableId = ref(42)
    canManageCurrentTable = ref(true)
    ensureCanManageAction = vi.fn(() => true)
    toastSuccess = vi.fn()
    toastError = vi.fn()
    window.$toast = {
      success: toastSuccess,
      error: toastError,
    }
    vi.stubGlobal(
      'confirm',
      vi.fn(() => true)
    )
  })

  it('blocks share actions when permission gate fails', async () => {
    ensureCanManageAction.mockReturnValue(false)
    const sharing = useSmartTableSharing(
      currentTableId,
      canManageCurrentTable,
      ensureCanManageAction
    )

    await sharing.openShareDialog()
    await sharing.handleInviteMember({ id: 8, nickname: '协作者' })
    await sharing.handleRemoveMember({ userId: 8, nickname: '协作者' })

    expect(sharing.showShareDialog.value).toBe(false)
    expect(ensureCanManageAction).toHaveBeenCalledWith('仅创建人可管理共享成员')
    expect(ensureCanManageAction).toHaveBeenCalledWith('仅创建人可邀请成员')
    expect(ensureCanManageAction).toHaveBeenCalledWith('仅创建人可移除成员')
    expect(getSmartTableMembers).not.toHaveBeenCalled()
    expect(searchSmartTableInviteCandidates).not.toHaveBeenCalled()
    expect(inviteSmartTableMember).not.toHaveBeenCalled()
    expect(removeSmartTableMember).not.toHaveBeenCalled()
  })

  it('opens share dialog and loads members and candidates concurrently', async () => {
    const membersDeferred = createDeferred()
    const candidatesDeferred = createDeferred()
    getSmartTableMembers.mockReturnValueOnce(membersDeferred.promise)
    searchSmartTableInviteCandidates.mockReturnValueOnce(candidatesDeferred.promise)

    const sharing = useSmartTableSharing(
      currentTableId,
      canManageCurrentTable,
      ensureCanManageAction
    )
    sharing.inviteKeyword.value = '  stale-keyword  '

    const pending = sharing.openShareDialog()

    expect(sharing.showShareDialog.value).toBe(true)
    expect(sharing.inviteKeyword.value).toBe('')
    expect(sharing.memberLoading.value).toBe(true)
    expect(sharing.inviteLoading.value).toBe(true)
    expect(getSmartTableMembers).toHaveBeenCalledWith(42)
    expect(searchSmartTableInviteCandidates).toHaveBeenCalledWith(42, '')

    membersDeferred.resolve([{ userId: 1, nickname: '成员A' }])
    candidatesDeferred.resolve([{ id: 2, username: 'invitee' }])
    await pending
    await flushPromises()

    expect(sharing.tableMembers.value).toEqual([{ userId: 1, nickname: '成员A' }])
    expect(sharing.inviteCandidates.value).toEqual([{ id: 2, username: 'invitee' }])
    expect(sharing.memberLoading.value).toBe(false)
    expect(sharing.inviteLoading.value).toBe(false)
  })

  it('shows error toast and does not reload lists when invite fails', async () => {
    inviteSmartTableMember.mockRejectedValueOnce(new Error('邀请失败: 重复成员'))
    const sharing = useSmartTableSharing(
      currentTableId,
      canManageCurrentTable,
      ensureCanManageAction
    )

    await sharing.handleInviteMember({ id: 7, nickname: '张三' })

    expect(inviteSmartTableMember).toHaveBeenCalledWith(42, 7)
    expect(toastError).toHaveBeenCalledWith('邀请失败: 重复成员')
    expect(getSmartTableMembers).not.toHaveBeenCalled()
    expect(searchSmartTableInviteCandidates).not.toHaveBeenCalled()
  })

  it('does not remove member when confirm is cancelled', async () => {
    confirm.mockReturnValueOnce(false)
    const sharing = useSmartTableSharing(
      currentTableId,
      canManageCurrentTable,
      ensureCanManageAction
    )

    await sharing.handleRemoveMember({ userId: 9, nickname: '李四' })

    expect(removeSmartTableMember).not.toHaveBeenCalled()
    expect(getSmartTableMembers).not.toHaveBeenCalled()
    expect(searchSmartTableInviteCandidates).not.toHaveBeenCalled()
  })

  it('shows error toast and skips reload when remove member fails', async () => {
    removeSmartTableMember.mockRejectedValueOnce(new Error('移除失败'))
    const sharing = useSmartTableSharing(
      currentTableId,
      canManageCurrentTable,
      ensureCanManageAction
    )

    await sharing.handleRemoveMember({ userId: 9, nickname: '李四' })

    expect(removeSmartTableMember).toHaveBeenCalledWith(42, 9)
    expect(toastError).toHaveBeenCalledWith('移除失败')
    expect(getSmartTableMembers).not.toHaveBeenCalled()
    expect(searchSmartTableInviteCandidates).not.toHaveBeenCalled()
  })
})
