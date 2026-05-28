<template>
  <div class="h-full flex flex-col bg-white dark:bg-gray-900">
    <div
      class="px-6 py-4 border-b border-gray-200 dark:border-gray-700 flex items-center justify-between"
    >
      <div class="flex items-center gap-2">
        <button
          class="px-3 py-1.5 text-sm rounded-md"
          :class="
            activeTab === 'builder'
              ? 'bg-brandColor text-white'
              : 'text-gray-500 hover:bg-gray-100 dark:hover:bg-gray-800'
          "
          @click="activeTab = 'builder'"
        >
          收集表单
        </button>
        <button
          class="px-3 py-1.5 text-sm rounded-md"
          :class="
            activeTab === 'responses'
              ? 'bg-brandColor text-white'
              : 'text-gray-500 hover:bg-gray-100 dark:hover:bg-gray-800'
          "
          @click="activeTab = 'responses'"
        >
          表单收集结果
        </button>
      </div>
      <button
        v-if="selectedForm"
        class="px-3 py-1.5 text-sm rounded-md bg-brandColor text-white hover:opacity-90"
        @click="copyLink"
      >
        分享表单
      </button>
    </div>

    <div class="flex-1 overflow-hidden">
      <div v-if="loading" class="h-full flex items-center justify-center text-gray-400">
        <span class="icon-loading animate-spin text-2xl"></span>
      </div>

      <template v-else-if="activeTab === 'builder'">
        <div class="h-full flex min-w-0">
          <div
            class="w-[320px] min-w-[260px] max-w-[30%] border-r border-gray-200 dark:border-gray-700 p-4 overflow-y-auto shrink-0"
          >
            <div class="flex items-center justify-between mb-3">
              <h4 class="font-medium">收集表</h4>
              <button
                class="text-xs px-2 py-1 rounded bg-brandColor text-white"
                @click="startCreate"
              >
                新建
              </button>
            </div>
            <div class="space-y-2 mb-4">
              <button
                v-for="f in forms"
                :key="f.id"
                class="w-full text-left px-3 py-2 rounded border text-sm"
                :class="
                  selectedFormId === f.id
                    ? 'border-brandColor bg-brandColor/5'
                    : 'border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800'
                "
                @click="selectForm(f.id)"
              >
                <div class="font-medium truncate">{{ f.name }}</div>
                <div class="text-xs text-gray-400 mt-1">回复 {{ f.responseCount || 0 }}</div>
              </button>
            </div>

            <div v-if="editing" class="space-y-3">
              <div>
                <label class="block text-xs text-gray-500 mb-1">表单名称</label>
                <input
                  v-model="draft.name"
                  class="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                  placeholder="请输入表单名称"
                />
              </div>
              <div>
                <label class="block text-xs text-gray-500 mb-1">过期时间</label>
                <input
                  v-model="draft.expiresAt"
                  type="datetime-local"
                  class="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                />
              </div>
              <div>
                <label class="block text-xs text-gray-500 mb-1">最大回复数</label>
                <input
                  v-model.number="draft.maxResponses"
                  type="number"
                  min="0"
                  class="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                  placeholder="不限"
                />
              </div>
              <label class="flex items-center gap-2 text-sm">
                <input v-model="draft.enabled" type="checkbox" />
                启用表单
              </label>
              <div class="border-t border-gray-200 dark:border-gray-700 pt-3 space-y-2">
                <label class="block text-xs text-gray-500">提交后汇总到</label>
                <label class="flex items-center gap-2 text-sm">
                  <input v-model="draft.routeMode" type="radio" value="current_only" />
                  仅当前表
                </label>
                <label class="flex items-center gap-2 text-sm">
                  <input v-model="draft.routeMode" type="radio" value="multi_table" />
                  同步到其他智能表
                </label>

                <div v-if="draft.routeMode === 'multi_table'" class="space-y-2 pt-1">
                  <label class="block text-xs text-gray-500">目标表（可多选）</label>
                  <div
                    class="max-h-32 overflow-auto border border-gray-200 dark:border-gray-700 rounded-md p-2 space-y-1"
                  >
                    <label
                      v-for="table in routeTargetTableOptions"
                      :key="table.id"
                      class="flex items-center gap-2 text-sm px-1 py-1 rounded hover:bg-gray-50 dark:hover:bg-gray-800"
                    >
                      <input
                        type="checkbox"
                        :checked="(draft.targetTableIds || []).includes(Number(table.id))"
                        @change="toggleTargetTable(table.id)"
                      />
                      <span class="truncate">{{ table.name }}</span>
                    </label>
                    <div
                      v-if="routeTargetTableOptions.length === 0"
                      class="text-xs text-gray-400 py-1"
                    >
                      暂无可同步目标表
                    </div>
                  </div>
                  <div>
                    <label class="block text-xs text-gray-500 mb-1">汇总方式</label>
                    <select
                      v-model="draft.syncStrategy"
                      class="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                    >
                      <option value="append">每次都新增一条记录</option>
                      <option value="upsert_title">按“标题”覆盖同名记录</option>
                    </select>
                  </div>
                  <p class="text-xs text-gray-400">仅会同步目标表中存在的同名字段。</p>
                </div>
              </div>
              <div class="flex gap-2">
                <button
                  class="flex-1 px-3 py-2 text-sm rounded bg-brandColor text-white"
                  @click="saveForm"
                >
                  保存
                </button>
                <button
                  v-if="selectedForm"
                  class="px-3 py-2 text-sm rounded border border-red-300 text-red-500"
                  @click="deleteForm"
                >
                  删除
                </button>
              </div>
            </div>
          </div>

          <div class="flex-1 min-w-0 overflow-y-auto p-4 lg:p-6">
            <div
              v-if="!editing"
              class="h-full flex items-center justify-center text-gray-400 text-sm"
            >
              请选择或新建收集表
            </div>
            <template v-else>
              <div class="flex items-center justify-between gap-3 mb-4">
                <div class="flex gap-2 shrink-0">
                  <button
                    class="px-3 py-1.5 text-sm rounded"
                    :class="
                      editMode === 'edit'
                        ? 'bg-brandColor text-white'
                        : 'bg-gray-100 dark:bg-gray-800'
                    "
                    @click="editMode = 'edit'"
                  >
                    编辑表单
                  </button>
                  <button
                    class="px-3 py-1.5 text-sm rounded"
                    :class="
                      editMode === 'fill'
                        ? 'bg-brandColor text-white'
                        : 'bg-gray-100 dark:bg-gray-800'
                    "
                    @click="editMode = 'fill'"
                  >
                    填写表单
                  </button>
                </div>
                <div
                  v-if="selectedForm"
                  class="text-xs text-gray-400 truncate flex-1 min-w-0 text-right"
                >
                  {{ formUrl(selectedForm.token) }}
                </div>
              </div>

              <div
                v-if="editMode === 'edit'"
                class="grid gap-4 xl:gap-6 grid-cols-1 xl:grid-cols-[minmax(320px,1fr)_minmax(420px,1.35fr)]"
              >
                <div>
                  <h5 class="font-medium mb-2">字段选择</h5>
                  <div
                    class="space-y-1 border border-gray-200 dark:border-gray-700 rounded-lg p-2 max-h-[60vh] overflow-auto"
                  >
                    <label
                      v-for="field in availableFields"
                      :key="field.fieldKey"
                      class="flex items-center gap-2 px-2 py-1.5 rounded hover:bg-gray-50 dark:hover:bg-gray-800 text-sm"
                    >
                      <input
                        type="checkbox"
                        :checked="isSelected(field.fieldKey)"
                        @change="toggleField(field)"
                      />
                      <span class="flex-1">{{ field.name }}</span>
                      <span class="text-xs text-gray-400">{{ field.fieldType }}</span>
                    </label>
                  </div>
                  <div
                    class="mt-3 border border-dashed border-gray-300 dark:border-gray-600 rounded-lg p-3 space-y-2"
                  >
                    <h6 class="text-sm font-medium">自定义字段</h6>
                    <input
                      v-model="customFieldDraft.name"
                      class="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                      placeholder="字段名称（如：客户预算）"
                    />
                    <div class="grid grid-cols-2 gap-2">
                      <select
                        v-model="customFieldDraft.fieldType"
                        class="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                      >
                        <option
                          v-for="option in customFieldTypeOptions"
                          :key="option.value"
                          :value="option.value"
                        >
                          {{ option.label }}
                        </option>
                      </select>
                      <label
                        class="flex items-center gap-2 text-sm text-gray-600 dark:text-gray-300"
                      >
                        <input v-model="customFieldDraft.required" type="checkbox" />
                        必填
                      </label>
                    </div>
                    <input
                      v-if="
                        customFieldDraft.fieldType === 'select' ||
                        customFieldDraft.fieldType === 'multi_select'
                      "
                      v-model="customFieldDraft.optionsText"
                      class="w-full px-3 py-2 text-sm border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                      placeholder="选项用逗号分隔，例如：高,中,低"
                    />
                    <button
                      type="button"
                      class="w-full px-3 py-2 text-sm rounded-md bg-brandColor text-white hover:opacity-90"
                      @click="addCustomField"
                    >
                      添加到表单
                    </button>
                  </div>
                  <div
                    v-if="selectedCustomFields.length"
                    class="mt-3 border border-gray-200 dark:border-gray-700 rounded-lg p-2 space-y-1"
                  >
                    <div
                      v-for="field in selectedCustomFields"
                      :key="field.fieldKey"
                      class="flex items-center gap-2 px-2 py-1.5 rounded bg-gray-50 dark:bg-gray-800"
                    >
                      <span class="flex-1 text-sm truncate">{{ field.name }}</span>
                      <span class="text-xs text-blue-500">自定义</span>
                      <button
                        type="button"
                        class="text-xs text-red-500 hover:text-red-600"
                        @click="removeDraftField(field.fieldKey)"
                      >
                        移除
                      </button>
                    </div>
                  </div>
                </div>
                <div>
                  <h5 class="font-medium mb-2">预览</h5>
                  <div
                    class="border border-gray-200 dark:border-gray-700 rounded-lg p-4 space-y-3 max-h-[60vh] overflow-auto"
                  >
                    <div v-for="field in draft.fields" :key="field.fieldKey">
                      <div class="flex items-center justify-between gap-2 mb-1">
                        <label class="block text-sm">
                          {{ field.name }}
                          <span v-if="field.required" class="text-red-500">*</span>
                        </label>
                        <button
                          type="button"
                          class="text-xs text-red-500 hover:text-red-600"
                          @click="removeDraftField(field.fieldKey)"
                        >
                          移除
                        </button>
                      </div>
                      <input
                        disabled
                        class="w-full px-3 py-2 text-sm rounded-md border border-gray-300 dark:border-gray-600 bg-gray-50 dark:bg-gray-800"
                        :placeholder="'请输入' + field.name"
                      />
                    </div>
                  </div>
                </div>
              </div>

              <div
                v-else
                class="max-w-3xl mx-auto bg-gray-50 dark:bg-gray-800/40 rounded-xl p-4 lg:p-6"
              >
                <h3 class="text-lg font-semibold mb-4">{{ draft.name || '未命名收集表' }}</h3>
                <div class="space-y-4">
                  <div v-for="field in draft.fields" :key="field.fieldKey">
                    <label class="block text-sm font-medium mb-1">{{ field.name }}</label>
                    <input
                      v-model="previewData[field.fieldKey]"
                      class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-md dark:bg-gray-800"
                    />
                  </div>
                </div>
                <button
                  :disabled="!selectedForm"
                  class="mt-5 px-4 py-2 bg-brandColor text-white rounded-md disabled:opacity-50"
                  @click="submitPreview"
                >
                  提交测试
                </button>
              </div>
            </template>
          </div>
        </div>
      </template>

      <div v-else class="h-full overflow-y-auto p-6">
        <div v-if="!selectedForm" class="text-gray-400 text-sm">请先选择一个收集表</div>
        <template v-else>
          <div class="flex items-center justify-between mb-3">
            <h4 class="font-medium">{{ selectedForm.name }} · 共 {{ responses.length }} 条回复</h4>
            <button
              class="text-sm px-3 py-1.5 border border-gray-300 dark:border-gray-600 rounded"
              @click="loadResponses"
            >
              刷新
            </button>
          </div>
          <div v-if="responsesLoading" class="py-10 text-center text-gray-400">
            <span class="icon-loading animate-spin"></span>
          </div>
          <div v-else class="overflow-auto border border-gray-200 dark:border-gray-700 rounded-lg">
            <table class="min-w-full text-sm">
              <thead class="bg-gray-50 dark:bg-gray-800">
                <tr>
                  <th class="px-3 py-2 text-left">提交时间</th>
                  <th
                    v-for="field in selectedForm.fields || []"
                    :key="field.fieldKey"
                    class="px-3 py-2 text-left"
                  >
                    {{ field.name }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="row in responses"
                  :key="row.id"
                  class="border-t border-gray-200 dark:border-gray-700"
                >
                  <td class="px-3 py-2 text-gray-500">{{ row.createdAt }}</td>
                  <td
                    v-for="field in selectedForm.fields || []"
                    :key="field.fieldKey"
                    class="px-3 py-2"
                  >
                    {{ row.data?.[field.fieldKey] ?? '-' }}
                  </td>
                </tr>
                <tr v-if="responses.length === 0">
                  <td
                    class="px-3 py-8 text-center text-gray-400"
                    :colspan="(selectedForm.fields || []).length + 1"
                  >
                    暂无提交记录
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { computed, ref, watch } from 'vue'
  import { getSmartTables } from '@/api/smartTable'
  import {
    getTableForms,
    createTableForm,
    updateTableForm,
    deleteTableForm,
    getFormResponses,
  } from '@/api/smartTableForm'
  import { submitPublicForm } from '@/api/publicForm'

  const props = defineProps({
    tableId: { type: [Number, String], default: null },
    fields: { type: Array, default: () => [] },
  })

  const loading = ref(false)
  const activeTab = ref('builder')
  const editMode = ref('edit')
  const forms = ref([])
  const tableOptions = ref([])
  const selectedFormId = ref(null)
  const editing = ref(false)
  const isCreating = ref(false)
  const draft = ref(buildDefaultDraft())
  const previewData = ref({})
  const responses = ref([])
  const responsesLoading = ref(false)

  const selectedForm = computed(() => forms.value.find(f => f.id === selectedFormId.value) || null)
  const availableFields = computed(() => props.fields.filter(f => f.fieldType !== 'formula'))
  const selectedCustomFields = computed(() => {
    const builtInKeySet = new Set(availableFields.value.map(field => field.fieldKey))
    return (draft.value.fields || []).filter(field => !builtInKeySet.has(field.fieldKey))
  })
  const routeTargetTableOptions = computed(() =>
    tableOptions.value.filter(table => String(table.id) !== String(props.tableId || ''))
  )
  const customFieldTypeOptions = [
    { value: 'text', label: '单行文本' },
    { value: 'number', label: '数字' },
    { value: 'select', label: '单选' },
    { value: 'multi_select', label: '多选' },
    { value: 'date', label: '日期' },
    { value: 'checkbox', label: '勾选' },
    { value: 'email', label: '邮箱' },
    { value: 'phone', label: '电话' },
    { value: 'url', label: '链接' },
  ]
  const customFieldDraft = ref(buildDefaultCustomFieldDraft())

  watch(
    () => props.tableId,
    async id => {
      if (!id) return
      await Promise.all([loadForms(id), loadTableOptions()])
    },
    { immediate: true }
  )

  watch(
    () => [activeTab.value, selectedFormId.value],
    async () => {
      if (activeTab.value === 'responses' && selectedFormId.value) {
        await loadResponses()
      }
    }
  )

  function formUrl(token) {
    return `${window.location.origin}/public/form/${token}`
  }

  function buildDefaultDraft() {
    return {
      name: '',
      fields: [],
      expiresAt: '',
      maxResponses: null,
      enabled: true,
      routeMode: 'current_only',
      targetTableIds: [],
      syncStrategy: 'append',
    }
  }

  function buildDefaultCustomFieldDraft() {
    return {
      name: '',
      fieldType: 'text',
      required: false,
      optionsText: '',
    }
  }

  function normalizeIdList(rawList) {
    if (!Array.isArray(rawList)) return []
    const normalizedIds = []
    for (const item of rawList) {
      const id = Number(item)
      if (!Number.isFinite(id)) continue
      if (String(id) === String(props.tableId || '')) continue
      if (!normalizedIds.includes(id)) normalizedIds.push(id)
    }
    return normalizedIds
  }

  function normalizeRouteMode(mode) {
    return mode === 'multi_table' ? 'multi_table' : 'current_only'
  }

  function normalizeSyncStrategy(strategy) {
    return strategy === 'upsert_title' ? 'upsert_title' : 'append'
  }

  async function loadTableOptions() {
    try {
      tableOptions.value = (await getSmartTables()) || []
    } catch (e) {
      console.error('加载可选表失败:', e)
      tableOptions.value = []
    }
  }

  async function loadForms(targetTableId = props.tableId) {
    if (!targetTableId) return
    loading.value = true
    try {
      const list = (await getTableForms(targetTableId)) || []
      if (targetTableId !== props.tableId) return

      forms.value = list
      const exists = forms.value.some(f => f.id === selectedFormId.value)
      if (!exists) {
        selectedFormId.value = forms.value[0]?.id || null
      }

      if (selectedFormId.value) {
        syncDraftFromSelected()
      } else {
        editing.value = false
        isCreating.value = false
        draft.value = buildDefaultDraft()
        previewData.value = {}
        responses.value = []
      }
    } finally {
      if (targetTableId === props.tableId) {
        loading.value = false
      }
    }
  }

  function selectForm(id) {
    selectedFormId.value = id
    isCreating.value = false
    syncDraftFromSelected()
  }

  function syncDraftFromSelected() {
    const f = selectedForm.value
    if (!f) return
    draft.value = {
      name: f.name || '',
      fields: JSON.parse(JSON.stringify(f.fields || [])),
      expiresAt: f.expiresAt ? f.expiresAt.slice(0, 16) : '',
      maxResponses: f.maxResponses || null,
      enabled: !!f.enabled,
      routeMode: normalizeRouteMode(f.settings?.routeMode),
      targetTableIds: normalizeIdList(f.settings?.targetTableIds),
      syncStrategy: normalizeSyncStrategy(f.settings?.syncStrategy),
    }
    previewData.value = {}
    customFieldDraft.value = buildDefaultCustomFieldDraft()
    editing.value = true
  }

  function startCreate() {
    isCreating.value = true
    selectedFormId.value = null
    draft.value = {
      ...buildDefaultDraft(),
      fields: availableFields.value.map(f => ({
        fieldKey: f.fieldKey,
        name: f.name,
        fieldType: f.fieldType,
        required: f.required,
        options: f.options,
      })),
    }
    previewData.value = {}
    customFieldDraft.value = buildDefaultCustomFieldDraft()
    editing.value = true
  }

  function buildSafeCustomFieldKey(name) {
    const normalized = String(name || '')
      .trim()
      .toLowerCase()
      .replace(/[^\w\u4e00-\u9fa5]+/g, '_')
      .replace(/^_+|_+$/g, '')
    return normalized ? `custom_${normalized}` : `custom_${Date.now()}`
  }

  function parseFieldOptions(optionsText) {
    return String(optionsText || '')
      .split(/[,，]/)
      .map(item => item.trim())
      .filter(Boolean)
      .map(value => ({ id: value, name: value }))
  }

  function addCustomField() {
    const name = String(customFieldDraft.value.name || '').trim()
    if (!name) {
      window.$toast?.error('请先填写自定义字段名称')
      return
    }

    const type = customFieldDraft.value.fieldType || 'text'
    const builtInKeySet = new Set(availableFields.value.map(field => field.fieldKey))
    const existingKeySet = new Set((draft.value.fields || []).map(field => field.fieldKey))
    let nextKey = buildSafeCustomFieldKey(name)
    let suffix = 1
    while (builtInKeySet.has(nextKey) || existingKeySet.has(nextKey)) {
      nextKey = `${buildSafeCustomFieldKey(name)}_${suffix}`
      suffix += 1
    }

    const options =
      type === 'select' || type === 'multi_select'
        ? { options: parseFieldOptions(customFieldDraft.value.optionsText) }
        : null

    draft.value.fields.push({
      fieldKey: nextKey,
      name,
      fieldType: type,
      required: customFieldDraft.value.required ? 1 : 0,
      options,
      custom: true,
    })
    customFieldDraft.value = buildDefaultCustomFieldDraft()
  }

  function removeDraftField(fieldKey) {
    const idx = draft.value.fields.findIndex(field => field.fieldKey === fieldKey)
    if (idx >= 0) {
      draft.value.fields.splice(idx, 1)
    }
  }

  function toggleTargetTable(tableId) {
    const normalizedId = Number(tableId)
    if (!Number.isFinite(normalizedId)) return
    if (String(normalizedId) === String(props.tableId || '')) return

    if (!Array.isArray(draft.value.targetTableIds)) {
      draft.value.targetTableIds = []
    }

    const idx = draft.value.targetTableIds.findIndex(id => Number(id) === normalizedId)
    if (idx >= 0) {
      draft.value.targetTableIds.splice(idx, 1)
    } else {
      draft.value.targetTableIds.push(normalizedId)
    }
  }

  function isSelected(fieldKey) {
    return draft.value.fields.some(f => f.fieldKey === fieldKey)
  }

  function toggleField(field) {
    const idx = draft.value.fields.findIndex(f => f.fieldKey === field.fieldKey)
    if (idx >= 0) {
      draft.value.fields.splice(idx, 1)
    } else {
      draft.value.fields.push({
        fieldKey: field.fieldKey,
        name: field.name,
        fieldType: field.fieldType,
        required: field.required,
        options: field.options,
      })
    }
  }

  async function saveForm() {
    if (!props.tableId || !draft.value.name.trim()) {
      window.$toast?.error('请填写表单名称')
      return
    }
    if (
      draft.value.routeMode === 'multi_table' &&
      normalizeIdList(draft.value.targetTableIds).length === 0
    ) {
      window.$toast?.error('请选择至少一个目标表')
      return
    }

    const routeMode = normalizeRouteMode(draft.value.routeMode)
    const targetTableIds =
      routeMode === 'multi_table' ? normalizeIdList(draft.value.targetTableIds) : []
    const syncStrategy = normalizeSyncStrategy(draft.value.syncStrategy)
    const payload = {
      name: draft.value.name.trim(),
      fields: draft.value.fields,
      settings: {
        routeMode,
        targetTableIds,
        syncStrategy,
      },
      enabled: draft.value.enabled ? 1 : 0,
      expiresAt: draft.value.expiresAt || null,
      maxResponses: draft.value.maxResponses || null,
    }
    try {
      if (isCreating.value) {
        const created = await createTableForm(props.tableId, payload)
        selectedFormId.value = created.id
        isCreating.value = false
        window.$toast?.success('收集表已创建')
      } else if (selectedFormId.value) {
        await updateTableForm(props.tableId, selectedFormId.value, payload)
        window.$toast?.success('收集表已更新')
      }
      await loadForms()
    } catch (e) {
      console.error('保存收集表失败:', e)
      window.$toast?.error('保存收集表失败')
    }
  }

  async function deleteForm() {
    if (!props.tableId || !selectedForm.value) return
    if (!confirm(`确定删除收集表「${selectedForm.value.name}」？`)) return
    try {
      await deleteTableForm(props.tableId, selectedForm.value.id)
      window.$toast?.success('收集表已删除')
      await loadForms()
    } catch (e) {
      console.error('删除收集表失败:', e)
      window.$toast?.error('删除收集表失败')
    }
  }

  function copyLink() {
    if (!selectedForm.value?.token) return
    navigator.clipboard.writeText(formUrl(selectedForm.value.token))
    window.$toast?.success('链接已复制')
  }

  async function submitPreview() {
    if (!selectedForm.value?.token) {
      window.$toast?.error('请先保存表单')
      return
    }
    try {
      await submitPublicForm(selectedForm.value.token, previewData.value)
      previewData.value = {}
      window.$toast?.success('测试提交成功')
      if (activeTab.value === 'responses') await loadResponses()
    } catch (e) {
      console.error('测试提交失败:', e)
      window.$toast?.error(e.response?.data?.message || '测试提交失败')
    }
  }

  async function loadResponses() {
    if (!props.tableId || !selectedForm.value) return
    responsesLoading.value = true
    try {
      responses.value = (await getFormResponses(props.tableId, selectedForm.value.id)) || []
    } catch (e) {
      console.error('加载回复失败:', e)
      window.$toast?.error('加载回复失败')
    } finally {
      responsesLoading.value = false
    }
  }
</script>
