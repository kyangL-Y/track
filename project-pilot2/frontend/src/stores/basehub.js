import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  addBaseHubMember,
  addBaseHubRecordComment,
  batchDeleteBaseHubRecords,
  batchUpdateBaseHubRecords,
  createBaseHubBase,
  createBaseHubField,
  createBaseHubRecord,
  createBaseHubTable,
  createBaseHubView,
  deleteBaseHubField,
  deleteBaseHubRecordComment,
  getBaseHubBases,
  getBaseHubCommentSummary,
  getBaseHubMembers,
  getBaseHubRecordComments,
  getBaseHubTableWorkspace,
  getBaseHubWorkspace,
  removeBaseHubMember,
  reorderBaseHubFields,
  replyBaseHubRecordComment,
  searchBaseHubInviteCandidates,
  updateBaseHubField,
  updateBaseHubMemberRole,
  updateBaseHubRecord,
  updateBaseHubViewConfig,
} from '@/api/basehub'
import { buildGridRows, getPrimaryField } from '@/views/basehub/utils'

function enrichWorkspace(data = {}, preferredViewId = null) {
  const views = data.views || []
  const activeView =
    views.find(view => view.id === preferredViewId) ||
    views.find(view => view.id === data.activeView?.id) ||
    views.find(view => view.id === data.table?.defaultViewId) ||
    views[0] ||
    null

  return {
    base: data.base || null,
    table: data.table || null,
    tables: data.tables || [],
    fields: data.fields || [],
    views,
    activeView,
    records: data.records || [],
    capabilities: data.capabilities || {},
    fieldCatalog: data.fieldCatalog || [],
    permissions: data.permissions || {
      role: data.base?.currentRole || null,
      canView: Boolean(data.base),
      canEdit: Boolean(data.base?.canEdit),
      canManageMembers: Boolean(data.base?.canManageMembers),
    },
    rows: buildGridRows(data.fields || [], data.records || []),
  }
}

function buildRelationOptionsFromWorkspace(data = {}) {
  const fields = data.fields || []
  const rows = data.rows || buildGridRows(fields, data.records || [])
  const primaryField = getPrimaryField(fields)
  return rows.map(row => ({
    recordId: row.id,
    label: row.values[primaryField?.id] || row.displayValue || `记录 ${row.id}`,
  }))
}

export const useBaseHubStore = defineStore('basehub', () => {
  const loading = ref(false)
  const saving = ref(false)
  const error = ref('')
  const bases = ref([])
  const currentBaseId = ref(null)
  const currentTableId = ref(null)
  const currentViewId = ref(null)
  const relationOptionsByTableId = ref({})
  const members = ref([])
  const inviteCandidates = ref([])
  const membersLoading = ref(false)
  const inviteSearching = ref(false)
  const lastInviteKeyword = ref('')
  const activeRecordId = ref(null)
  const recordComments = ref([])
  const recordCommentsLoading = ref(false)
  const recordCommentSummary = ref({})
  const workspace = ref(enrichWorkspace())

  const hasWorkspace = computed(() => Boolean(workspace.value.base))
  const permissions = computed(() => workspace.value.permissions || {})
  const currentRole = computed(() => permissions.value.role || null)
  const canEdit = computed(() => Boolean(permissions.value.canEdit))
  const canManageMembers = computed(() => Boolean(permissions.value.canManageMembers))
  const canComment = computed(() => Boolean(permissions.value.canView))
  const activeRecord = computed(
    () => workspace.value.rows.find(row => Number(row.id) === Number(activeRecordId.value)) || null
  )

  function resetRecordComments() {
    activeRecordId.value = null
    recordComments.value = []
  }

  function resetRecordCommentSummary() {
    recordCommentSummary.value = {}
  }

  function applyWorkspace(data, preferredViewId = null) {
    const nextBaseId = data.base?.id || null
    const nextTableId = data.table?.id || null
    const baseChanged = currentBaseId.value !== nextBaseId
    const tableChanged = currentTableId.value !== nextTableId

    workspace.value = enrichWorkspace(data, preferredViewId)
    currentBaseId.value = nextBaseId
    currentTableId.value = nextTableId
    currentViewId.value = workspace.value.activeView?.id || null

    if (baseChanged) {
      members.value = []
      inviteCandidates.value = []
      lastInviteKeyword.value = ''
    }
    if (baseChanged || tableChanged) {
      resetRecordComments()
      resetRecordCommentSummary()
    }

    if (currentTableId.value) {
      relationOptionsByTableId.value = {
        ...relationOptionsByTableId.value,
        [String(currentTableId.value)]: buildRelationOptionsFromWorkspace(workspace.value),
      }
    }

    return baseChanged
  }

  function assertCanEdit() {
    if (!canEdit.value) {
      throw new Error('当前角色为只读，无法修改 Base 内容')
    }
  }

  function assertCanManageMembers() {
    if (!canManageMembers.value) {
      throw new Error('当前角色无成员管理权限')
    }
  }

  function assertCanComment() {
    if (!canComment.value) {
      throw new Error('当前角色无评论权限')
    }
  }

  async function loadBases() {
    loading.value = true
    error.value = ''
    try {
      bases.value = await getBaseHubBases()
      return bases.value
    } catch (currentError) {
      error.value = currentError?.message || '加载 Base 列表失败'
      throw currentError
    } finally {
      loading.value = false
    }
  }

  async function bootstrap() {
    await loadBases()
    if (bases.value.length && !currentBaseId.value) {
      await loadBaseWorkspace(bases.value[0].id)
    }
  }

  async function loadBaseWorkspace(baseId) {
    loading.value = true
    error.value = ''
    try {
      const data = await getBaseHubWorkspace(baseId)
      applyWorkspace(data)
      await loadMembers()
      await loadRecordCommentSummary()
      return workspace.value
    } catch (currentError) {
      error.value = currentError?.message || '加载 Base 工作区失败'
      throw currentError
    } finally {
      loading.value = false
    }
  }

  async function switchTable(tableId) {
    loading.value = true
    error.value = ''
    try {
      const data = await getBaseHubTableWorkspace(tableId)
      const baseChanged = applyWorkspace(data)
      if (baseChanged) {
        await loadMembers()
      }
      await loadRecordCommentSummary()
      return workspace.value
    } catch (currentError) {
      error.value = currentError?.message || '切换数据表失败'
      throw currentError
    } finally {
      loading.value = false
    }
  }

  async function createBase(payload) {
    saving.value = true
    error.value = ''
    try {
      const created = await createBaseHubBase(payload)
      await loadBases()
      await loadBaseWorkspace(created.id)
      return created
    } catch (currentError) {
      error.value = currentError?.message || '创建 Base 失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function createTable(payload) {
    if (!currentBaseId.value) {
      throw new Error('请先选择 Base')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const created = await createBaseHubTable(currentBaseId.value, payload)
      await switchTable(created.id)
      await loadBases()
      return created
    } catch (currentError) {
      error.value = currentError?.message || '创建数据表失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function createField(payload) {
    if (!currentTableId.value) {
      throw new Error('请先选择数据表')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const created = await createBaseHubField(currentTableId.value, payload)
      await switchTable(currentTableId.value)
      return created
    } catch (currentError) {
      error.value = currentError?.message || '创建字段失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function updateField(fieldId, payload) {
    if (!currentTableId.value || !fieldId) {
      throw new Error('请先选择字段')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const updated = await updateBaseHubField(currentTableId.value, fieldId, payload)
      await switchTable(currentTableId.value)
      return updated
    } catch (currentError) {
      error.value = currentError?.message || '更新字段失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function deleteField(fieldId) {
    if (!currentTableId.value || !fieldId) {
      throw new Error('请先选择字段')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      await deleteBaseHubField(currentTableId.value, fieldId)
      await switchTable(currentTableId.value)
    } catch (currentError) {
      error.value = currentError?.message || '删除字段失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function reorderFields(fieldIds) {
    if (!currentTableId.value || !Array.isArray(fieldIds) || !fieldIds.length) {
      throw new Error('字段排序参数无效')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const reordered = await reorderBaseHubFields(currentTableId.value, fieldIds)
      await switchTable(currentTableId.value)
      return reordered
    } catch (currentError) {
      error.value = currentError?.message || '调整字段顺序失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function createRecord(payload) {
    if (!currentTableId.value) {
      throw new Error('请先选择数据表')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const created = await createBaseHubRecord(currentTableId.value, payload)
      await switchTable(currentTableId.value)
      return created
    } catch (currentError) {
      error.value = currentError?.message || '创建记录失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function updateRecord(recordId, payload) {
    if (!currentTableId.value || !recordId) {
      throw new Error('请先选择记录')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const updated = await updateBaseHubRecord(currentTableId.value, recordId, payload)
      await switchTable(currentTableId.value)
      if (activeRecordId.value && Number(activeRecordId.value) === Number(recordId)) {
        await loadRecordComments(recordId)
      }
      return updated
    } catch (currentError) {
      error.value = currentError?.message || '更新记录失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function batchUpdateRecords(recordIds, values) {
    if (!currentTableId.value || !Array.isArray(recordIds) || !recordIds.length) {
      throw new Error('请先选择记录')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const updated = await batchUpdateBaseHubRecords(currentTableId.value, { recordIds, values })
      await switchTable(currentTableId.value)
      if (
        activeRecordId.value &&
        !recordIds.some(id => Number(id) === Number(activeRecordId.value))
      ) {
        resetRecordComments()
      } else if (activeRecordId.value) {
        await loadRecordComments(activeRecordId.value)
      }
      return updated
    } catch (currentError) {
      error.value = currentError?.message || '批量更新记录失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function batchDeleteRecords(recordIds) {
    if (!currentTableId.value || !Array.isArray(recordIds) || !recordIds.length) {
      throw new Error('请先选择记录')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      await batchDeleteBaseHubRecords(currentTableId.value, recordIds)
      await switchTable(currentTableId.value)
      if (
        activeRecordId.value &&
        recordIds.some(id => Number(id) === Number(activeRecordId.value))
      ) {
        resetRecordComments()
      }
    } catch (currentError) {
      error.value = currentError?.message || '批量删除记录失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  function setActiveView(viewId) {
    currentViewId.value = viewId
    workspace.value = enrichWorkspace(
      {
        ...workspace.value,
        activeView:
          workspace.value.views.find(view => view.id === viewId) || workspace.value.activeView,
      },
      viewId
    )
  }

  async function createView(payload) {
    if (!currentTableId.value) {
      throw new Error('请先选择数据表')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const created = await createBaseHubView(currentTableId.value, payload)
      await switchTable(currentTableId.value)
      setActiveView(created.id)
      return created
    } catch (currentError) {
      error.value = currentError?.message || '创建视图失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function saveViewConfig(payload) {
    if (!currentViewId.value) {
      throw new Error('请先选择视图')
    }
    assertCanEdit()
    saving.value = true
    error.value = ''
    try {
      const updated = await updateBaseHubViewConfig(currentViewId.value, payload)
      const updatedViews = workspace.value.views.map(view =>
        view.id === updated.id ? updated : view
      )
      workspace.value = enrichWorkspace(
        {
          ...workspace.value,
          views: updatedViews,
          activeView: updated,
        },
        updated.id
      )
      currentViewId.value = updated.id
      return updated
    } catch (currentError) {
      error.value = currentError?.message || '保存视图配置失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function ensureRelationOptions(tableId) {
    if (!tableId) {
      return []
    }
    const cacheKey = String(tableId)
    if (relationOptionsByTableId.value[cacheKey]) {
      return relationOptionsByTableId.value[cacheKey]
    }

    const data =
      Number(tableId) === Number(currentTableId.value)
        ? workspace.value
        : await getBaseHubTableWorkspace(tableId)
    const options = buildRelationOptionsFromWorkspace(data)
    relationOptionsByTableId.value = {
      ...relationOptionsByTableId.value,
      [cacheKey]: options,
    }
    return options
  }

  async function loadMembers() {
    if (!currentBaseId.value) {
      members.value = []
      return []
    }
    membersLoading.value = true
    try {
      members.value = await getBaseHubMembers(currentBaseId.value)
      return members.value
    } catch (currentError) {
      members.value = []
      throw currentError
    } finally {
      membersLoading.value = false
    }
  }

  async function searchInviteCandidates(keyword = '') {
    if (!currentBaseId.value) {
      inviteCandidates.value = []
      return []
    }
    assertCanManageMembers()
    inviteSearching.value = true
    lastInviteKeyword.value = keyword.trim()
    try {
      inviteCandidates.value = await searchBaseHubInviteCandidates(
        currentBaseId.value,
        lastInviteKeyword.value
      )
      return inviteCandidates.value
    } catch (currentError) {
      inviteCandidates.value = []
      throw currentError
    } finally {
      inviteSearching.value = false
    }
  }

  async function addMember(payload) {
    if (!currentBaseId.value) {
      throw new Error('请先选择 Base')
    }
    assertCanManageMembers()
    saving.value = true
    error.value = ''
    try {
      const created = await addBaseHubMember(currentBaseId.value, payload)
      await loadMembers()
      if (lastInviteKeyword.value) {
        await searchInviteCandidates(lastInviteKeyword.value)
      } else {
        inviteCandidates.value = []
      }
      return created
    } catch (currentError) {
      error.value = currentError?.message || '添加成员失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function updateMemberRole(memberId, role) {
    if (!currentBaseId.value) {
      throw new Error('请先选择 Base')
    }
    assertCanManageMembers()
    saving.value = true
    error.value = ''
    try {
      const updated = await updateBaseHubMemberRole(currentBaseId.value, memberId, { role })
      await loadMembers()
      return updated
    } catch (currentError) {
      error.value = currentError?.message || '更新成员角色失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function removeMember(memberId) {
    if (!currentBaseId.value) {
      throw new Error('请先选择 Base')
    }
    assertCanManageMembers()
    saving.value = true
    error.value = ''
    try {
      await removeBaseHubMember(currentBaseId.value, memberId)
      await loadMembers()
      if (lastInviteKeyword.value) {
        await searchInviteCandidates(lastInviteKeyword.value)
      }
    } catch (currentError) {
      error.value = currentError?.message || '移除成员失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function loadRecordComments(recordId) {
    if (!currentTableId.value || !recordId) {
      recordComments.value = []
      return []
    }
    recordCommentsLoading.value = true
    try {
      recordComments.value = await getBaseHubRecordComments(currentTableId.value, recordId)
      return recordComments.value
    } catch (currentError) {
      recordComments.value = []
      throw currentError
    } finally {
      recordCommentsLoading.value = false
    }
  }

  async function loadRecordCommentSummary() {
    if (!currentTableId.value) {
      resetRecordCommentSummary()
      return {}
    }
    try {
      recordCommentSummary.value = (await getBaseHubCommentSummary(currentTableId.value)) || {}
      return recordCommentSummary.value
    } catch (currentError) {
      resetRecordCommentSummary()
      throw currentError
    }
  }

  async function selectRecord(recordId) {
    if (!recordId) {
      resetRecordComments()
      return []
    }
    activeRecordId.value = recordId
    const comments = await loadRecordComments(recordId)
    await loadRecordCommentSummary()
    return comments
  }

  async function addRecordComment(payload) {
    if (!currentTableId.value || !activeRecordId.value) {
      throw new Error('请先选择记录')
    }
    assertCanComment()
    saving.value = true
    error.value = ''
    try {
      const requestPayload =
        typeof payload === 'string'
          ? { content: payload }
          : {
              content: payload?.content || '',
              mentions: payload?.mentions || [],
            }
      const created = await addBaseHubRecordComment(
        currentTableId.value,
        activeRecordId.value,
        requestPayload
      )
      await loadRecordComments(activeRecordId.value)
      await loadRecordCommentSummary()
      return created
    } catch (currentError) {
      error.value = currentError?.message || '发表评论失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function replyRecordComment(commentId, payload) {
    if (!commentId) {
      throw new Error('缺少评论ID')
    }
    assertCanComment()
    saving.value = true
    error.value = ''
    try {
      const requestPayload =
        typeof payload === 'string'
          ? { content: payload }
          : {
              content: payload?.content || '',
              mentions: payload?.mentions || [],
            }
      const reply = await replyBaseHubRecordComment(commentId, requestPayload)
      if (activeRecordId.value) {
        await loadRecordComments(activeRecordId.value)
        await loadRecordCommentSummary()
      }
      return reply
    } catch (currentError) {
      error.value = currentError?.message || '回复评论失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  async function deleteRecordComment(commentId) {
    if (!commentId) {
      throw new Error('缺少评论ID')
    }
    saving.value = true
    error.value = ''
    try {
      await deleteBaseHubRecordComment(commentId)
      if (activeRecordId.value) {
        await loadRecordComments(activeRecordId.value)
        await loadRecordCommentSummary()
      }
    } catch (currentError) {
      error.value = currentError?.message || '删除评论失败'
      throw currentError
    } finally {
      saving.value = false
    }
  }

  return {
    loading,
    saving,
    error,
    bases,
    currentBaseId,
    currentTableId,
    currentViewId,
    relationOptionsByTableId,
    members,
    inviteCandidates,
    membersLoading,
    inviteSearching,
    activeRecordId,
    recordComments,
    recordCommentsLoading,
    recordCommentSummary,
    workspace,
    hasWorkspace,
    permissions,
    currentRole,
    canEdit,
    canManageMembers,
    canComment,
    activeRecord,
    bootstrap,
    loadBases,
    loadBaseWorkspace,
    switchTable,
    createBase,
    createTable,
    createField,
    updateField,
    deleteField,
    reorderFields,
    createRecord,
    updateRecord,
    batchUpdateRecords,
    batchDeleteRecords,
    setActiveView,
    createView,
    saveViewConfig,
    ensureRelationOptions,
    loadMembers,
    searchInviteCandidates,
    addMember,
    updateMemberRole,
    removeMember,
    loadRecordComments,
    loadRecordCommentSummary,
    selectRecord,
    addRecordComment,
    replyRecordComment,
    deleteRecordComment,
    resetRecordComments,
  }
})
