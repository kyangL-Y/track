<template>
  <section class="basehub-card basehub-record-card">
    <div class="basehub-section-header">
      <div>
        <strong>{{ currentTable?.name || 'Grid 视图' }}</strong>
        <p>支持 relation 录入、公式列展示和批量记录操作。</p>
        <div v-if="hasViewState" class="view-state-row">
          <span v-if="viewState.filters?.length" class="view-state-chip">
            筛选 {{ viewState.filters.length }}
          </span>
          <span v-if="viewState.sorts?.length" class="view-state-chip">
            排序 {{ viewState.sorts.length }}
          </span>
          <span v-if="viewState.groupFieldName" class="view-state-chip">
            分组 {{ viewState.groupFieldName }}
          </span>
        </div>
      </div>
      <span>{{ rows.length }} / {{ totalRows }} rows</span>
    </div>

    <form
      v-if="fields.length && canEdit"
      class="basehub-record-form"
      @submit.prevent="handleSubmit"
    >
      <div class="basehub-record-grid">
        <label v-for="field in editableFields" :key="field.id" class="basehub-record-field">
          <span>{{ field.name }}</span>

          <select
            v-if="field.fieldType === 'select'"
            v-model="form[field.fieldKey]"
            class="basehub-select"
          >
            <option value="">选择 {{ field.name }}</option>
            <option
              v-for="option in getSelectOptions(field)"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </option>
          </select>

          <select
            v-else-if="field.fieldType === 'multi_select'"
            v-model="form[field.fieldKey]"
            class="basehub-select"
            multiple
          >
            <option
              v-for="option in getSelectOptions(field)"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </option>
          </select>

          <select
            v-else-if="field.fieldType === 'relation'"
            v-model="form[field.fieldKey]"
            class="basehub-select"
            multiple
          >
            <option
              v-for="option in relationOptionsMap[field.id] || []"
              :key="option.recordId"
              :value="String(option.recordId)"
            >
              {{ option.label }}
            </option>
          </select>

          <label v-else-if="field.fieldType === 'checkbox'" class="record-checkbox">
            <input v-model="form[field.fieldKey]" type="checkbox" />
            <span>{{ form[field.fieldKey] ? '已勾选' : '未勾选' }}</span>
          </label>

          <FileUpload
            v-else-if="field.fieldType === 'attachment'"
            v-model="form[field.fieldKey]"
            entity-type="basehub"
            :entity-id="currentTable?.id || 0"
            :hint="`最多 ${getAttachmentMaxCount(field)} 个文件`"
            :accept="getAttachmentAccept(field)"
            :multiple="true"
          />

          <input
            v-else
            v-model="form[field.fieldKey]"
            class="basehub-input"
            :type="
              field.fieldType === 'number' ? 'number' : field.fieldType === 'date' ? 'date' : 'text'
            "
            :placeholder="`填写${field.name}`"
          />
        </label>
      </div>
      <button class="basehub-primary" type="submit">{{ saving ? '提交中...' : '新增记录' }}</button>
    </form>
    <div v-else-if="fields.length && !canEdit" class="basehub-readonly-banner">
      当前角色为只读模式，可浏览记录但不能新增、编辑或批量修改内容。
    </div>

    <div v-if="loading" class="basehub-state">正在加载工作区数据…</div>
    <div v-else-if="error" class="basehub-state error">{{ error }}</div>
    <div v-else-if="!currentBase" class="basehub-state">
      创建或选择一个 Base 后即可进入新工作区。
    </div>
    <div v-else-if="!fields.length" class="basehub-state">
      当前表还没有字段，先创建字段再录入记录。
    </div>
    <div v-else class="basehub-record-workspace">
      <div class="basehub-table-area st-grid-surface">
        <div v-if="canEdit && rows.length" class="basehub-batch-toolbar">
          <div class="batch-toolbar-main">
            <label class="batch-toggle">
              <input
                type="checkbox"
                :checked="allVisibleSelected"
                @change="toggleSelectAll($event)"
              />
              <span>全选当前视图</span>
            </label>
            <strong>已选 {{ selectedCount }} 条</strong>
            <button
              class="toolbar-btn"
              type="button"
              :disabled="!selectedCount"
              @click="clearSelection"
            >
              清空
            </button>
          </div>

          <div class="batch-toolbar-actions">
            <select
              v-model="batchForm.fieldId"
              class="basehub-select compact batch-field-select"
              :disabled="!selectedCount || saving"
            >
              <option value="">选择批量更新字段</option>
              <option v-for="field in bulkEditableFields" :key="field.id" :value="String(field.id)">
                {{ field.name }}
              </option>
            </select>

            <select
              v-if="
                selectedBatchField?.fieldType === 'select' ||
                selectedBatchField?.fieldType === 'checkbox'
              "
              v-model="batchForm.value"
              class="basehub-select compact batch-value-select"
              :disabled="!selectedCount || saving"
            >
              <option value="">
                {{ selectedBatchField?.fieldType === 'checkbox' ? '选择状态' : '选择值' }}
              </option>
              <option
                v-for="option in getBatchOptions(selectedBatchField)"
                :key="option.value"
                :value="option.value"
              >
                {{ option.label }}
              </option>
            </select>

            <input
              v-else
              v-model="batchForm.value"
              class="basehub-input compact batch-value-input"
              :type="
                selectedBatchField?.fieldType === 'number'
                  ? 'number'
                  : selectedBatchField?.fieldType === 'date'
                    ? 'date'
                    : 'text'
              "
              :placeholder="
                selectedBatchField ? `批量填写${selectedBatchField.name}` : '先选择字段'
              "
              :disabled="!selectedCount || !selectedBatchField || saving"
            />

            <button
              class="toolbar-btn primary batch-apply-btn"
              type="button"
              :disabled="!canApplyBatchUpdate"
              @click="applyBatchUpdate"
            >
              批量更新
            </button>
            <button
              class="toolbar-btn danger batch-delete-btn"
              type="button"
              :disabled="!selectedCount || saving"
              @click="deleteSelectedRecords"
            >
              批量删除
            </button>
          </div>
        </div>

        <div class="st-grid-workspace-rail basehub-grid-rail">
          <div class="st-grid-workspace-rail-copy">
            <span class="st-grid-workspace-rail-kicker">Grid Workspace</span>
            <div class="st-grid-workspace-rail-title-row">
              <strong class="st-grid-workspace-rail-title">
                {{ currentTable?.name || '当前数据表' }}
              </strong>
              <span class="st-grid-workspace-rail-badge st-grid-workspace-rail-badge--active">
                {{ rows.length }} 行
              </span>
              <span class="st-grid-workspace-rail-badge">{{ fields.length }} 列</span>
            </div>
            <p class="st-grid-workspace-rail-desc">
              BaseHub Grid 现在对齐 SmartTable 的同系界面风格，保证观感和项目内主表格一致。
            </p>
          </div>
          <div class="st-grid-workspace-rail-pills">
            <span class="st-grid-workspace-rail-pill st-grid-workspace-rail-pill--density">
              密度 {{ viewState?.layout || 'comfortable' }}
            </span>
            <span
              v-if="viewState.filters?.length"
              class="st-grid-workspace-rail-pill st-grid-workspace-rail-pill--active"
            >
              筛选 {{ viewState.filters.length }}
            </span>
            <span
              v-if="viewState.sorts?.length"
              class="st-grid-workspace-rail-pill st-grid-workspace-rail-pill--sort"
            >
              排序 {{ viewState.sorts.length }}
            </span>
            <span
              v-if="viewState.groupFieldName"
              class="st-grid-workspace-rail-pill st-grid-workspace-rail-pill--group"
            >
              分组 {{ viewState.groupFieldName }}
            </span>
          </div>
        </div>

        <div class="basehub-table-wrap st-grid-table-shell">
          <table class="basehub-table st-grid">
            <thead>
              <tr>
                <th v-if="canEdit" class="selection-col st-th st-th-checkbox"></th>
                <th class="sticky-col st-th st-th-rownum">#</th>
                <th v-for="field in fields" :key="field.id" class="st-th">
                  <div class="th-title st-th-title">{{ field.name }}</div>
                  <div class="th-meta">{{ field.fieldType }}</div>
                  <div v-if="showFieldDescription" class="th-hint">
                    {{ stringifyFieldConfigSummary(field) || '基础字段' }}
                  </div>
                </th>
              </tr>
            </thead>
            <tbody>
              <template v-if="rowGroups.length && viewState?.groupFieldName">
                <template v-for="group in rowGroups" :key="group.key">
                  <tr class="group-row st-group-header">
                    <td :colspan="fields.length + (canEdit ? 2 : 1)" class="st-group-header-cell">
                      <div class="group-row-inner st-group-header-main">
                        <div class="st-group-header-copy">
                          <span class="st-group-header-title">
                            {{ viewState.groupFieldName }}：{{ group.label }}
                          </span>
                        </div>
                        <span class="st-group-header-badge">{{ group.count }} 条</span>
                      </div>
                    </td>
                  </tr>
                  <tr
                    v-for="row in group.rows"
                    :key="row.id"
                    class="basehub-row st-row group/row"
                    :class="{
                      'is-active': Number(activeRecordId) === Number(row.id),
                      'is-selected': isSelected(row.id),
                      'st-row-focused': Number(activeRecordId) === Number(row.id),
                      'st-row-selected': isSelected(row.id),
                    }"
                    @click="emit('select-record', row.id)"
                  >
                    <td v-if="canEdit" class="selection-col st-td st-td-checkbox" @click.stop>
                      <input
                        type="checkbox"
                        :checked="isSelected(row.id)"
                        @change="toggleRowSelection(row.id, $event)"
                      />
                    </td>
                    <td class="sticky-col sticky-summary st-td st-td-rownum">
                      <div class="sticky-summary-index">{{ getDisplayIndex(row.id) }}</div>
                      <div class="sticky-summary-flags">
                        <span
                          v-if="getCommentSummary(row.id).mentionCount"
                          class="summary-pill mention"
                        >
                          @{{ getCommentSummary(row.id).mentionCount }}
                        </span>
                        <span
                          v-if="getCommentSummary(row.id).unreadCount"
                          class="summary-pill unread"
                        >
                          {{ getCommentSummary(row.id).unreadCount }}
                        </span>
                      </div>
                    </td>
                    <td
                      v-for="field in fields"
                      :key="field.id"
                      class="record-cell st-td"
                      :data-record-id="String(row.id)"
                      :data-field-id="String(field.id)"
                      :tabindex="isEditingCell(row.id, field.id) ? -1 : 0"
                      :class="{
                        'is-inline-editable': canInlineEdit(field),
                        'is-cell-active st-td-focused': isCellActive(row.id, field.id),
                      }"
                      @click="handleCellClick(row, field)"
                      @dblclick.stop="startInlineEdit(row, field)"
                      @keydown="handleCellKeydown($event, row, field)"
                      @copy="handleCellCopy($event, row, field)"
                      @paste="handleCellPaste($event, row, field)"
                    >
                      <template v-if="isEditingCell(row.id, field.id)">
                        <div
                          class="inline-editor"
                          :data-record-id="row.id"
                          :data-field-id="field.id"
                          @click.stop
                          @keydown.esc.prevent="cancelInlineEdit"
                          @keydown.enter.stop="handleInlineEditorEnter($event, row, field)"
                        >
                          <select
                            v-if="field.fieldType === 'select'"
                            :ref="setInlineInputRef"
                            v-model="inlineValue"
                            class="basehub-select compact inline-input"
                            :disabled="saving"
                          >
                            <option value="">选择 {{ field.name }}</option>
                            <option
                              v-for="option in getSelectOptions(field)"
                              :key="option.value"
                              :value="option.value"
                            >
                              {{ option.label }}
                            </option>
                          </select>

                          <select
                            v-else-if="field.fieldType === 'multi_select'"
                            :ref="setInlineInputRef"
                            v-model="inlineValue"
                            class="basehub-select compact inline-input"
                            multiple
                            :disabled="saving"
                          >
                            <option
                              v-for="option in getSelectOptions(field)"
                              :key="option.value"
                              :value="option.value"
                            >
                              {{ option.label }}
                            </option>
                          </select>

                          <select
                            v-else-if="field.fieldType === 'relation'"
                            :ref="setInlineInputRef"
                            v-model="inlineValue"
                            class="basehub-select compact inline-input"
                            multiple
                            :disabled="saving"
                          >
                            <option
                              v-for="option in relationOptionsMap[field.id] || []"
                              :key="option.recordId"
                              :value="String(option.recordId)"
                            >
                              {{ option.label }}
                            </option>
                          </select>

                          <label
                            v-else-if="field.fieldType === 'checkbox'"
                            class="record-checkbox inline-checkbox"
                          >
                            <input v-model="inlineValue" type="checkbox" :disabled="saving" />
                            <span>{{ inlineValue ? '已勾选' : '未勾选' }}</span>
                          </label>

                          <input
                            v-else
                            :ref="setInlineInputRef"
                            v-model="inlineValue"
                            class="basehub-input compact inline-input"
                            :type="
                              field.fieldType === 'number'
                                ? 'number'
                                : field.fieldType === 'date'
                                  ? 'date'
                                  : 'text'
                            "
                            :disabled="saving"
                          />

                          <div class="inline-actions">
                            <button
                              class="inline-action primary"
                              type="button"
                              :disabled="saving"
                              @click="saveInlineEdit(row, field)"
                            >
                              保存
                            </button>
                            <button
                              class="inline-action"
                              type="button"
                              :disabled="saving"
                              @click="cancelInlineEdit"
                            >
                              取消
                            </button>
                          </div>
                        </div>
                      </template>
                      <span v-else>{{ displayCellValue(row, field) }}</span>
                    </td>
                  </tr>
                </template>
              </template>
              <template v-else>
                <tr
                  v-for="(row, index) in rows"
                  :key="row.id"
                  class="basehub-row st-row group/row"
                  :class="{
                    'is-active': Number(activeRecordId) === Number(row.id),
                    'is-selected': isSelected(row.id),
                    'st-row-focused': Number(activeRecordId) === Number(row.id),
                    'st-row-selected': isSelected(row.id),
                  }"
                  @click="emit('select-record', row.id)"
                >
                  <td v-if="canEdit" class="selection-col st-td st-td-checkbox" @click.stop>
                    <input
                      type="checkbox"
                      :checked="isSelected(row.id)"
                      @change="toggleRowSelection(row.id, $event)"
                    />
                  </td>
                  <td class="sticky-col sticky-summary st-td st-td-rownum">
                    <div class="sticky-summary-index">{{ index + 1 }}</div>
                    <div class="sticky-summary-flags">
                      <span
                        v-if="getCommentSummary(row.id).mentionCount"
                        class="summary-pill mention"
                      >
                        @{{ getCommentSummary(row.id).mentionCount }}
                      </span>
                      <span
                        v-if="getCommentSummary(row.id).unreadCount"
                        class="summary-pill unread"
                      >
                        {{ getCommentSummary(row.id).unreadCount }}
                      </span>
                    </div>
                  </td>
                  <td
                    v-for="field in fields"
                    :key="field.id"
                    class="record-cell st-td"
                    :data-record-id="String(row.id)"
                    :data-field-id="String(field.id)"
                    :tabindex="isEditingCell(row.id, field.id) ? -1 : 0"
                    :class="{
                      'is-inline-editable': canInlineEdit(field),
                      'is-cell-active st-td-focused': isCellActive(row.id, field.id),
                    }"
                    @click="handleCellClick(row, field)"
                    @dblclick.stop="startInlineEdit(row, field)"
                    @keydown="handleCellKeydown($event, row, field)"
                    @copy="handleCellCopy($event, row, field)"
                    @paste="handleCellPaste($event, row, field)"
                  >
                    <template v-if="isEditingCell(row.id, field.id)">
                      <div
                        class="inline-editor"
                        :data-record-id="row.id"
                        :data-field-id="field.id"
                        @click.stop
                        @keydown.esc.prevent="cancelInlineEdit"
                        @keydown.enter.stop="handleInlineEditorEnter($event, row, field)"
                      >
                        <select
                          v-if="field.fieldType === 'select'"
                          :ref="setInlineInputRef"
                          v-model="inlineValue"
                          class="basehub-select compact inline-input"
                          :disabled="saving"
                        >
                          <option value="">选择 {{ field.name }}</option>
                          <option
                            v-for="option in getSelectOptions(field)"
                            :key="option.value"
                            :value="option.value"
                          >
                            {{ option.label }}
                          </option>
                        </select>

                        <select
                          v-else-if="field.fieldType === 'multi_select'"
                          :ref="setInlineInputRef"
                          v-model="inlineValue"
                          class="basehub-select compact inline-input"
                          multiple
                          :disabled="saving"
                        >
                          <option
                            v-for="option in getSelectOptions(field)"
                            :key="option.value"
                            :value="option.value"
                          >
                            {{ option.label }}
                          </option>
                        </select>

                        <select
                          v-else-if="field.fieldType === 'relation'"
                          :ref="setInlineInputRef"
                          v-model="inlineValue"
                          class="basehub-select compact inline-input"
                          multiple
                          :disabled="saving"
                        >
                          <option
                            v-for="option in relationOptionsMap[field.id] || []"
                            :key="option.recordId"
                            :value="String(option.recordId)"
                          >
                            {{ option.label }}
                          </option>
                        </select>

                        <label
                          v-else-if="field.fieldType === 'checkbox'"
                          class="record-checkbox inline-checkbox"
                        >
                          <input v-model="inlineValue" type="checkbox" :disabled="saving" />
                          <span>{{ inlineValue ? '已勾选' : '未勾选' }}</span>
                        </label>

                        <input
                          v-else
                          :ref="setInlineInputRef"
                          v-model="inlineValue"
                          class="basehub-input compact inline-input"
                          :type="
                            field.fieldType === 'number'
                              ? 'number'
                              : field.fieldType === 'date'
                                ? 'date'
                                : 'text'
                          "
                          :disabled="saving"
                        />

                        <div class="inline-actions">
                          <button
                            class="inline-action primary"
                            type="button"
                            :disabled="saving"
                            @click="saveInlineEdit(row, field)"
                          >
                            保存
                          </button>
                          <button
                            class="inline-action"
                            type="button"
                            :disabled="saving"
                            @click="cancelInlineEdit"
                          >
                            取消
                          </button>
                        </div>
                      </div>
                    </template>
                    <span v-else>{{ displayCellValue(row, field) }}</span>
                  </td>
                </tr>
              </template>
              <tr v-if="!rows.length">
                <td :colspan="fields.length + (canEdit ? 2 : 1)" class="basehub-table-empty st-td">
                  还没有记录，使用上方表单创建第一条。
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <BaseHubRecordCommentPanel
        :active-row="activeRow"
        :comments="recordComments"
        :comments-loading="recordCommentsLoading"
        :fields="fields"
        :relation-options-map="relationOptionsMap"
        :saving="saving"
        :can-comment="canComment"
        :can-edit="canEdit"
        :can-manage-members="canManageMembers"
        :members="members"
        @update-record="emit('update-record', $event)"
        @add-comment="emit('add-comment', $event)"
        @reply-comment="emit('reply-comment', $event)"
        @delete-comment="emit('delete-comment', $event)"
      />
    </div>
  </section>
</template>

<script setup>
  import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
  import { getFieldConfig, stringifyFieldConfigSummary } from '@/views/basehub/utils'
  import { isEditableField } from '@/views/basehub/fieldMeta'
  import FileUpload from '@/components/common/FileUpload.vue'
  import BaseHubRecordCommentPanel from './BaseHubRecordCommentPanel.vue'

  const BULK_EDITABLE_TYPES = ['text', 'number', 'date', 'select', 'checkbox']
  const INLINE_EDITABLE_TYPES = [
    'text',
    'number',
    'date',
    'select',
    'multi_select',
    'relation',
    'checkbox',
  ]
  const TRUE_CLIPBOARD_TOKENS = new Set(['true', '1', 'yes', 'on', 'y', '是', '已勾选', '勾选'])
  const FALSE_CLIPBOARD_TOKENS = new Set(['false', '0', 'no', 'off', 'n', '否', '未勾选', '未选'])

  const props = defineProps({
    fields: {
      type: Array,
      default: () => [],
    },
    rows: {
      type: Array,
      default: () => [],
    },
    rowGroups: {
      type: Array,
      default: () => [],
    },
    viewState: {
      type: Object,
      default: () => ({}),
    },
    loading: {
      type: Boolean,
      default: false,
    },
    error: {
      type: String,
      default: '',
    },
    saving: {
      type: Boolean,
      default: false,
    },
    currentBase: {
      type: Object,
      default: null,
    },
    currentTable: {
      type: Object,
      default: null,
    },
    activeRecordId: {
      type: [Number, String],
      default: null,
    },
    activeRow: {
      type: Object,
      default: null,
    },
    recordComments: {
      type: Array,
      default: () => [],
    },
    recordCommentsLoading: {
      type: Boolean,
      default: false,
    },
    relationOptionsMap: {
      type: Object,
      default: () => ({}),
    },
    showFieldDescription: {
      type: Boolean,
      default: false,
    },
    canEdit: {
      type: Boolean,
      default: true,
    },
    canComment: {
      type: Boolean,
      default: false,
    },
    canManageMembers: {
      type: Boolean,
      default: false,
    },
    commentSummary: {
      type: Object,
      default: () => ({}),
    },
    members: {
      type: Array,
      default: () => [],
    },
  })

  const emit = defineEmits([
    'create-record',
    'update-record',
    'select-record',
    'add-comment',
    'reply-comment',
    'delete-comment',
    'batch-update-records',
    'batch-delete-records',
  ])

  const form = reactive({})
  const selectedRecordIds = ref([])
  const editingCell = reactive({
    recordId: null,
    fieldId: null,
  })
  const activeCell = reactive({
    recordId: null,
    fieldId: null,
  })
  const inlineValue = ref('')
  const inlineInputRef = ref(null)
  const batchForm = reactive({
    fieldId: '',
    value: '',
  })

  const editableFields = computed(() => props.fields.filter(field => isEditableField(field)))
  const bulkEditableFields = computed(() =>
    props.fields.filter(field => BULK_EDITABLE_TYPES.includes(field.fieldType))
  )
  const selectedBatchField = computed(
    () => props.fields.find(field => String(field.id) === String(batchForm.fieldId)) || null
  )
  const totalRows = computed(() => Number(props.viewState?.totalRows ?? props.rows.length))
  const hasViewState = computed(() =>
    Boolean(
      props.viewState?.filters?.length ||
      props.viewState?.sorts?.length ||
      props.viewState?.groupFieldName
    )
  )
  const visibleRowIds = computed(() => props.rows.map(row => Number(row.id)).filter(Boolean))
  const selectedCount = computed(() => selectedRecordIds.value.length)
  const allVisibleSelected = computed(
    () =>
      Boolean(visibleRowIds.value.length) &&
      visibleRowIds.value.every(rowId => selectedRecordIds.value.includes(rowId))
  )
  const canApplyBatchUpdate = computed(() => {
    if (!selectedCount.value || !selectedBatchField.value || props.saving) return false
    if (selectedBatchField.value.fieldType === 'number') {
      return batchForm.value !== '' && !Number.isNaN(Number(batchForm.value))
    }
    return batchForm.value !== ''
  })

  watch(
    () => props.fields,
    () => {
      resetForm()
      if (!bulkEditableFields.value.some(field => String(field.id) === String(batchForm.fieldId))) {
        batchForm.fieldId = ''
        batchForm.value = ''
      }
    },
    { immediate: true }
  )

  watch(
    () => batchForm.fieldId,
    () => {
      batchForm.value = ''
    }
  )

  watch(
    () => props.rows.map(row => Number(row.id)).join('|'),
    () => {
      const visibleIds = new Set(visibleRowIds.value)
      selectedRecordIds.value = selectedRecordIds.value.filter(id => visibleIds.has(Number(id)))
      ensureActiveCellValid()
    }
  )

  watch(
    () => props.fields.map(field => Number(field.id)).join('|'),
    () => {
      ensureActiveCellValid()
    }
  )

  function getSelectOptions(field) {
    return getFieldConfig(field).select?.options || []
  }

  function getBatchOptions(field) {
    if (field?.fieldType === 'checkbox') {
      return [
        { label: '已勾选', value: 'true' },
        { label: '未勾选', value: 'false' },
      ]
    }
    return getSelectOptions(field)
  }

  function getAttachmentMaxCount(field) {
    return Math.max(1, Number(getFieldConfig(field).attachment?.maxCount) || 5)
  }

  function getAttachmentAccept(field) {
    return getFieldConfig(field).attachment?.accept || ''
  }

  function canInlineEdit(field) {
    return props.canEdit && INLINE_EDITABLE_TYPES.includes(field?.fieldType)
  }

  function normalizeClipboardToken(value) {
    return String(value ?? '')
      .trim()
      .toLocaleLowerCase()
  }

  function findRowById(recordId) {
    return props.rows.find(row => Number(row.id) === Number(recordId)) || null
  }

  function findFieldById(fieldId) {
    return props.fields.find(field => Number(field.id) === Number(fieldId)) || null
  }

  function isCellActive(recordId, fieldId) {
    return (
      Number(activeCell.recordId) === Number(recordId) &&
      Number(activeCell.fieldId) === Number(fieldId)
    )
  }

  function setActiveCell(recordId, fieldId, options = {}) {
    const { focus = true } = options
    const row = findRowById(recordId)
    const field = findFieldById(fieldId)
    if (!row || !field) return
    activeCell.recordId = Number(row.id)
    activeCell.fieldId = Number(field.id)
    if (!focus) return
    nextTick(() => {
      focusCell(activeCell.recordId, activeCell.fieldId)
    })
  }

  function ensureActiveCellValid() {
    if (!props.rows.length || !props.fields.length) {
      activeCell.recordId = null
      activeCell.fieldId = null
      return
    }
    if (!findRowById(activeCell.recordId) || !findFieldById(activeCell.fieldId)) {
      activeCell.recordId = null
      activeCell.fieldId = null
    }
  }

  function focusCell(recordId, fieldId) {
    if (!recordId || !fieldId) return
    const selector = `[data-record-id="${recordId}"][data-field-id="${fieldId}"]`
    const element = document.querySelector(selector)
    if (typeof element?.focus === 'function') {
      element.focus()
    }
  }

  function getCellIndices(recordId, fieldId) {
    const rowIndex = props.rows.findIndex(row => Number(row.id) === Number(recordId))
    const fieldIndex = props.fields.findIndex(field => Number(field.id) === Number(fieldId))
    if (rowIndex < 0 || fieldIndex < 0) return null
    return { rowIndex, fieldIndex }
  }

  function moveActiveCellBy(rowOffset, fieldOffset) {
    const fallbackRecordId = activeCell.recordId || props.rows[0]?.id
    const fallbackFieldId = activeCell.fieldId || props.fields[0]?.id
    const indices = getCellIndices(fallbackRecordId, fallbackFieldId)
    if (!indices) return
    const nextRowIndex = Math.min(Math.max(indices.rowIndex + rowOffset, 0), props.rows.length - 1)
    const nextFieldIndex = Math.min(
      Math.max(indices.fieldIndex + fieldOffset, 0),
      props.fields.length - 1
    )
    const nextRow = props.rows[nextRowIndex]
    const nextField = props.fields[nextFieldIndex]
    if (!nextRow || !nextField) return
    setActiveCell(nextRow.id, nextField.id)
    emit('select-record', nextRow.id)
  }

  function handleCellClick(row, field) {
    setActiveCell(row?.id, field?.id, { focus: false })
  }

  function isEditingCell(recordId, fieldId) {
    return (
      Number(editingCell.recordId) === Number(recordId) &&
      Number(editingCell.fieldId) === Number(fieldId)
    )
  }

  function displayCellValue(row, field) {
    const value = row?.values?.[field.id]
    return value == null || value === '' ? '—' : value
  }

  function startInlineEdit(row, field) {
    if (!canInlineEdit(field) || props.saving) return
    setActiveCell(row?.id, field?.id, { focus: false })
    editingCell.recordId = row.id
    editingCell.fieldId = field.id
    inlineValue.value = resolveInlineInitialValue(row, field)
    nextTick(() => {
      focusInlineEditor()
    })
  }

  function cancelInlineEdit() {
    editingCell.recordId = null
    editingCell.fieldId = null
    inlineValue.value = ''
  }

  function resolveInlineInitialValue(row, field) {
    const cell = row?.raw?.cells?.find(item => Number(item.fieldId) === Number(field.id))
    if (field.fieldType === 'relation' || field.fieldType === 'multi_select') {
      if (!cell?.valueJson) return []
      try {
        const parsed = JSON.parse(cell.valueJson)
        if (field.fieldType === 'relation') {
          return Array.isArray(parsed)
            ? parsed.map(item => String(item?.recordId ?? item?.id ?? '')).filter(Boolean)
            : []
        }
        return Array.isArray(parsed)
          ? parsed.map(item => String(item?.value ?? item?.label ?? '')).filter(Boolean)
          : []
      } catch {
        return []
      }
    }
    if (field.fieldType === 'checkbox') {
      return cell?.valueText === 'true' || cell?.valueText === '1'
    }
    return cell?.valueText ?? ''
  }

  function saveInlineEdit(row, field) {
    if (!isEditingCell(row?.id, field?.id) || !canInlineEdit(field)) return
    const payload = {}
    if (field.fieldType === 'relation') {
      const options = props.relationOptionsMap[field.id] || []
      payload[field.fieldKey] =
        Array.isArray(inlineValue.value) && inlineValue.value.length
          ? inlineValue.value
              .map(selectedId =>
                options.find(option => String(option.recordId) === String(selectedId))
              )
              .filter(Boolean)
              .map(option => ({
                recordId: option.recordId,
                label: option.label,
              }))
          : ''
    } else if (field.fieldType === 'multi_select') {
      const options = getSelectOptions(field)
      payload[field.fieldKey] =
        Array.isArray(inlineValue.value) && inlineValue.value.length
          ? inlineValue.value
              .map(selectedValue =>
                options.find(option => String(option.value) === String(selectedValue))
              )
              .filter(Boolean)
              .map(option => ({
                value: option.value,
                label: option.label,
              }))
          : ''
    } else if (field.fieldType === 'checkbox') {
      payload[field.fieldKey] = Boolean(inlineValue.value)
    } else if (field.fieldType === 'number') {
      payload[field.fieldKey] = inlineValue.value === '' ? '' : Number(inlineValue.value)
    } else {
      payload[field.fieldKey] = inlineValue.value
    }
    emit('update-record', {
      recordId: row.id,
      values: payload,
    })
    cancelInlineEdit()
  }

  function handleInlineEditorEnter(event, row, field) {
    if (!isEditingCell(row?.id, field?.id) || props.saving) return
    const target = event?.target
    const isTextarea = target?.tagName === 'TEXTAREA'
    const isMultiSelect = target?.tagName === 'SELECT' && target?.multiple
    if (isTextarea) return
    if (isMultiSelect && !(event.ctrlKey || event.metaKey)) return
    event.preventDefault()
    saveInlineEdit(row, field)
  }

  function readCellTextValue(row, field) {
    const value = row?.values?.[field?.id]
    if (value == null || value === '' || value === '—') return ''
    return String(value)
  }

  function copyCellValue(row, field) {
    const text = readCellTextValue(row, field)
    if (!text) return
    if (navigator?.clipboard?.writeText) {
      navigator.clipboard.writeText(text).catch(() => {})
    }
  }

  function handleCellCopy(event, row, field) {
    if (!row || !field || isEditingCell(row.id, field.id)) return
    setActiveCell(row.id, field.id, { focus: false })
    const text = readCellTextValue(row, field)
    if (event?.clipboardData) {
      event.clipboardData.setData('text/plain', text)
      event.preventDefault()
      return
    }
    copyCellValue(row, field)
  }

  function parseClipboardValue(field, rawText) {
    const text = String(rawText ?? '').trim()
    if (!field) return { valid: false, value: '' }
    if (!text) {
      if (field.fieldType === 'checkbox') {
        return { valid: true, value: false }
      }
      return { valid: true, value: '' }
    }

    if (field.fieldType === 'number') {
      const parsed = Number(text)
      return Number.isFinite(parsed) ? { valid: true, value: parsed } : { valid: false, value: '' }
    }

    if (field.fieldType === 'checkbox') {
      const normalized = normalizeClipboardToken(text)
      if (TRUE_CLIPBOARD_TOKENS.has(normalized)) return { valid: true, value: true }
      if (FALSE_CLIPBOARD_TOKENS.has(normalized)) return { valid: true, value: false }
      return { valid: false, value: '' }
    }

    if (field.fieldType === 'select') {
      const normalized = normalizeClipboardToken(text)
      const option = getSelectOptions(field).find(current => {
        return (
          normalizeClipboardToken(current?.value) === normalized ||
          normalizeClipboardToken(current?.label) === normalized
        )
      })
      return option ? { valid: true, value: option.value } : { valid: false, value: '' }
    }

    if (field.fieldType === 'multi_select') {
      const tokens = text
        .split(/[,，;\n]/)
        .map(item => normalizeClipboardToken(item))
        .filter(Boolean)
      if (!tokens.length) return { valid: true, value: '' }
      const options = getSelectOptions(field)
      const selected = tokens
        .map(token =>
          options.find(
            option =>
              normalizeClipboardToken(option?.value) === token ||
              normalizeClipboardToken(option?.label) === token
          )
        )
        .filter(Boolean)
      if (!selected.length) return { valid: false, value: '' }
      return {
        valid: true,
        value: selected.map(option => ({
          value: option.value,
          label: option.label,
        })),
      }
    }

    if (field.fieldType === 'relation') {
      const tokens = text
        .split(/[,，;\n]/)
        .map(item => normalizeClipboardToken(item))
        .filter(Boolean)
      if (!tokens.length) return { valid: true, value: '' }
      const options = props.relationOptionsMap[field.id] || []
      const selected = tokens
        .map(token =>
          options.find(
            option =>
              normalizeClipboardToken(option?.recordId) === token ||
              normalizeClipboardToken(option?.label) === token
          )
        )
        .filter(Boolean)
      if (!selected.length) return { valid: false, value: '' }
      return {
        valid: true,
        value: selected.map(option => ({
          recordId: option.recordId,
          label: option.label,
        })),
      }
    }

    if (field.fieldType === 'date') {
      return { valid: true, value: text.slice(0, 10) }
    }

    return { valid: true, value: text }
  }

  function handleCellPaste(event, row, field) {
    if (!row || !field || !canInlineEdit(field) || props.saving) return
    const pasted = event?.clipboardData?.getData('text/plain')
    if (typeof pasted !== 'string') return
    const parsed = parseClipboardValue(field, pasted)
    if (!parsed.valid) {
      window.$toast?.error?.(`无法将剪贴板内容粘贴到字段「${field.name}」`)
      event.preventDefault()
      return
    }
    const payload = {
      [field.fieldKey]: parsed.value,
    }
    emit('update-record', {
      recordId: row.id,
      values: payload,
    })
    setActiveCell(row.id, field.id, { focus: false })
    event.preventDefault()
  }

  function handleCellKeydown(event, row, field) {
    if (!row || !field || isEditingCell(row.id, field.id)) return
    setActiveCell(row.id, field.id, { focus: false })

    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'c') {
      copyCellValue(row, field)
      event.preventDefault()
      return
    }

    if (event.key === 'Enter' && canInlineEdit(field) && !event.shiftKey) {
      event.preventDefault()
      startInlineEdit(row, field)
      return
    }

    if (event.key === 'ArrowUp') {
      event.preventDefault()
      moveActiveCellBy(-1, 0)
      return
    }
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      moveActiveCellBy(1, 0)
      return
    }
    if (event.key === 'ArrowLeft') {
      event.preventDefault()
      moveActiveCellBy(0, -1)
      return
    }
    if (event.key === 'ArrowRight') {
      event.preventDefault()
      moveActiveCellBy(0, 1)
      return
    }
    if (event.key === 'Tab') {
      event.preventDefault()
      moveActiveCellBy(0, event.shiftKey ? -1 : 1)
    }
  }

  function setInlineInputRef(element) {
    inlineInputRef.value = element || null
  }

  function focusInlineEditor() {
    if (typeof inlineInputRef.value?.focus === 'function') {
      inlineInputRef.value.focus()
    }
  }

  function handleDocumentPointerDown(event) {
    if (!editingCell.recordId || !editingCell.fieldId || props.saving) return
    if (event?.target?.closest?.('.inline-editor')) return
    cancelInlineEdit()
  }

  onMounted(() => {
    document.addEventListener('pointerdown', handleDocumentPointerDown)
  })

  onBeforeUnmount(() => {
    document.removeEventListener('pointerdown', handleDocumentPointerDown)
  })

  function handleSubmit() {
    if (!props.canEdit) return
    const payload = {}
    editableFields.value.forEach(field => {
      const currentValue = form[field.fieldKey]
      if (field.fieldType === 'relation') {
        const options = props.relationOptionsMap[field.id] || []
        if (Array.isArray(currentValue) && currentValue.length) {
          payload[field.fieldKey] = currentValue
            .map(selectedId =>
              options.find(option => String(option.recordId) === String(selectedId))
            )
            .filter(Boolean)
            .map(option => ({
              recordId: option.recordId,
              label: option.label,
            }))
        }
        return
      }
      if (field.fieldType === 'multi_select') {
        const options = getSelectOptions(field)
        if (Array.isArray(currentValue) && currentValue.length) {
          payload[field.fieldKey] = currentValue
            .map(selectedValue =>
              options.find(option => String(option.value) === String(selectedValue))
            )
            .filter(Boolean)
            .map(option => ({
              value: option.value,
              label: option.label,
            }))
        }
        return
      }
      if (field.fieldType === 'number' && currentValue !== '') {
        payload[field.fieldKey] = Number(currentValue)
        return
      }
      if (field.fieldType === 'attachment') {
        if (Array.isArray(currentValue) && currentValue.length) {
          payload[field.fieldKey] = currentValue
        }
        return
      }
      if (currentValue !== '') {
        payload[field.fieldKey] = currentValue
      }
    })
    emit('create-record', payload)
    resetForm()
  }

  function resetForm() {
    Object.keys(form).forEach(key => {
      delete form[key]
    })
    editableFields.value.forEach(field => {
      form[field.fieldKey] =
        field.fieldType === 'relation' ||
        field.fieldType === 'attachment' ||
        field.fieldType === 'multi_select'
          ? []
          : field.fieldType === 'checkbox'
            ? false
            : ''
    })
  }

  function isSelected(recordId) {
    return selectedRecordIds.value.includes(Number(recordId))
  }

  function toggleRowSelection(recordId, event) {
    const nextChecked = Boolean(event?.target?.checked)
    const normalizedId = Number(recordId)
    if (!normalizedId) return
    if (nextChecked) {
      if (!selectedRecordIds.value.includes(normalizedId)) {
        selectedRecordIds.value = [...selectedRecordIds.value, normalizedId]
      }
      return
    }
    selectedRecordIds.value = selectedRecordIds.value.filter(id => id !== normalizedId)
  }

  function toggleSelectAll(event) {
    const nextChecked = Boolean(event?.target?.checked)
    selectedRecordIds.value = nextChecked ? [...visibleRowIds.value] : []
  }

  function clearSelection() {
    selectedRecordIds.value = []
  }

  function applyBatchUpdate() {
    if (!canApplyBatchUpdate.value || !selectedBatchField.value) return
    const payload = {}
    if (selectedBatchField.value.fieldType === 'number') {
      payload[selectedBatchField.value.fieldKey] = Number(batchForm.value)
    } else if (selectedBatchField.value.fieldType === 'checkbox') {
      payload[selectedBatchField.value.fieldKey] = batchForm.value === 'true'
    } else {
      payload[selectedBatchField.value.fieldKey] = batchForm.value
    }
    emit('batch-update-records', {
      recordIds: [...selectedRecordIds.value],
      values: payload,
    })
    batchForm.value = ''
    clearSelection()
  }

  function deleteSelectedRecords() {
    if (!selectedCount.value) return
    emit('batch-delete-records', {
      recordIds: [...selectedRecordIds.value],
    })
    clearSelection()
  }

  function getCommentSummary(recordId) {
    return props.commentSummary?.[recordId] || props.commentSummary?.[String(recordId)] || {}
  }

  function getDisplayIndex(recordId) {
    return props.rows.findIndex(row => Number(row.id) === Number(recordId)) + 1
  }
</script>

<style scoped>
  .basehub-card {
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 18px 40px -26px rgba(15, 23, 42, 0.4);
    backdrop-filter: blur(12px);
    padding: 16px;
  }

  .basehub-section-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
  }

  .basehub-section-header strong {
    color: #0f172a;
    font-size: 14px;
  }

  .basehub-section-header p,
  .th-meta,
  .th-hint {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.4;
  }

  .basehub-section-header span {
    color: #64748b;
    font-size: 12px;
  }

  .view-state-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 8px;
  }

  .view-state-chip,
  .summary-pill {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 700;
    padding: 4px 8px;
  }

  .view-state-chip,
  .summary-pill.unread {
    background: rgba(37, 99, 235, 0.12);
    color: #1d4ed8;
  }

  .summary-pill.mention {
    background: rgba(250, 204, 21, 0.2);
    color: #a16207;
  }

  .basehub-record-form {
    display: flex;
    flex-direction: column;
    gap: 10px;
    margin-bottom: 14px;
  }

  .basehub-record-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
    gap: 10px;
  }

  .basehub-record-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .basehub-record-field span,
  .th-title {
    color: #0f172a;
    font-weight: 600;
  }

  .record-checkbox {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    min-height: 42px;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    padding: 10px 12px;
  }

  .basehub-input,
  .basehub-select {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
  }

  .basehub-input.compact,
  .basehub-select.compact {
    min-width: 180px;
    width: auto;
  }

  .basehub-primary,
  .toolbar-btn {
    border: none;
    border-radius: 14px;
    cursor: pointer;
    font: inherit;
    font-weight: 600;
    padding: 10px 14px;
  }

  .basehub-primary,
  .toolbar-btn.primary {
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    color: #fff;
  }

  .toolbar-btn {
    background: #e2e8f0;
    color: #0f172a;
    font-size: 12px;
    padding: 9px 12px;
  }

  .toolbar-btn.danger {
    background: #fff1f2;
    color: #be123c;
  }

  .toolbar-btn:disabled,
  .basehub-primary:disabled,
  .basehub-input:disabled,
  .basehub-select:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  .basehub-state,
  .basehub-table-empty,
  .basehub-readonly-banner {
    color: #64748b;
    font-size: 13px;
  }

  .basehub-readonly-banner {
    margin-bottom: 14px;
    border: 1px solid rgba(251, 191, 36, 0.4);
    border-radius: 14px;
    background: rgba(254, 249, 195, 0.7);
    padding: 12px 14px;
  }

  .basehub-state {
    padding: 24px 0;
    text-align: center;
  }

  .basehub-state.error {
    color: #b91c1c;
  }

  .basehub-record-workspace {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 360px;
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 18px;
    overflow: hidden;
    background: rgba(248, 250, 252, 0.72);
  }

  .basehub-table-area {
    min-width: 0;
    display: flex;
    flex-direction: column;
  }

  .basehub-batch-toolbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    border-bottom: 1px solid rgba(226, 232, 240, 0.9);
    background: rgba(248, 250, 252, 0.94);
    padding: 12px 14px;
  }

  .batch-toolbar-main,
  .batch-toolbar-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .batch-toolbar-main strong {
    color: #0f172a;
    font-size: 13px;
  }

  .batch-toggle {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    color: #334155;
    font-size: 12px;
    font-weight: 600;
  }

  .basehub-table-wrap {
    min-width: 0;
    overflow: auto;
  }

  .basehub-table {
    width: 100%;
    border-collapse: separate;
    border-spacing: 0;
    min-width: 760px;
  }

  .basehub-table th,
  .basehub-table td {
    border-bottom: 1px solid rgba(226, 232, 240, 0.9);
    padding: 12px 14px;
    text-align: left;
    font-size: 13px;
    background: #fff;
  }

  .basehub-table thead th {
    background: #f8fafc;
    position: sticky;
    top: 0;
    z-index: 2;
  }

  .selection-col {
    width: 44px;
    min-width: 44px;
    text-align: center !important;
    padding-left: 10px !important;
    padding-right: 10px !important;
  }

  .group-row td {
    background: linear-gradient(180deg, #eff6ff 0%, #f8fafc 100%);
    border-bottom: 1px solid rgba(191, 219, 254, 0.9);
    padding: 10px 14px;
  }

  .group-row-inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .group-row-inner strong {
    color: #1e3a8a;
    font-size: 12px;
  }

  .group-row-inner span {
    color: #64748b;
    font-size: 12px;
  }

  .sticky-col {
    position: sticky;
    left: 0;
    z-index: 3;
    background: linear-gradient(180deg, #eff6ff 0%, #ffffff 100%);
  }

  .sticky-summary {
    min-width: 84px;
  }

  .sticky-summary-index {
    display: inline-flex;
    min-width: 24px;
    font-weight: 700;
  }

  .sticky-summary-flags {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 6px;
  }

  .basehub-row {
    cursor: pointer;
  }

  .record-cell {
    vertical-align: top;
    outline: none;
  }

  .record-cell.is-inline-editable {
    cursor: text;
  }

  .record-cell.is-cell-active {
    box-shadow: inset 0 0 0 2px rgba(37, 99, 235, 0.45);
    background: #eff6ff !important;
  }

  .inline-editor {
    display: flex;
    flex-direction: column;
    gap: 8px;
    min-width: 180px;
  }

  .inline-input {
    min-width: 0;
  }

  .inline-checkbox {
    min-height: 38px;
    padding: 8px 10px;
  }

  .inline-actions {
    display: flex;
    gap: 6px;
  }

  .inline-action {
    border: 1px solid rgba(148, 163, 184, 0.24);
    border-radius: 10px;
    background: #f8fafc;
    color: #0f172a;
    cursor: pointer;
    font: inherit;
    font-size: 12px;
    font-weight: 600;
    padding: 6px 10px;
  }

  .inline-action.primary {
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    border-color: transparent;
    color: #fff;
  }

  .basehub-row:hover td {
    background: #f8fbff;
  }

  .basehub-row.is-active td {
    background: #eff6ff;
  }

  .basehub-row.is-selected td {
    background: #eefcf7;
  }

  .basehub-row.is-active .sticky-col {
    background: linear-gradient(180deg, #dbeafe 0%, #eff6ff 100%);
  }

  .basehub-row.is-selected .sticky-col {
    background: linear-gradient(180deg, #dcfce7 0%, #eefcf7 100%);
  }

  @media (max-width: 1100px) {
    .basehub-record-workspace {
      grid-template-columns: 1fr;
    }

    .basehub-batch-toolbar {
      align-items: stretch;
    }
  }

  /* SmartTable-aligned skin */
  .basehub-record-card {
    --st-brand: #3370ff;
    --st-brand-light: rgba(51, 112, 255, 0.12);
    --st-text-primary: #1d2129;
    --st-text-secondary: #4e5969;
    --st-text-muted: #86909c;
  }

  .basehub-record-workspace {
    border-radius: 14px;
    border-color: rgba(226, 232, 240, 0.9);
    background: #fff;
  }

  .basehub-table-area.st-grid-surface {
    background: #fff;
    border-right: 1px solid rgba(226, 232, 240, 0.82);
  }

  .st-grid-workspace-rail.basehub-grid-rail {
    padding-top: 12px;
    padding-bottom: 10px;
  }

  .basehub-batch-toolbar {
    border-bottom: 1px solid rgba(226, 232, 240, 0.82);
    background: #fff;
  }

  .batch-toggle {
    color: var(--st-text-secondary);
  }

  .toolbar-btn {
    border-radius: 10px;
    border: 1px solid rgba(203, 213, 225, 0.9);
    background: #fff;
    color: var(--st-text-secondary);
    min-height: 34px;
    padding: 0 12px;
  }

  .toolbar-btn.primary {
    border-color: rgba(51, 112, 255, 0.28);
    background: rgba(219, 234, 254, 0.86);
    color: var(--st-brand);
  }

  .toolbar-btn.danger {
    border-color: rgba(254, 205, 211, 0.92);
    background: #fff1f2;
    color: #be123c;
  }

  .basehub-table-wrap.st-grid-table-shell {
    margin: 0 6px 6px;
    border-radius: 12px;
    border: 1px solid rgba(226, 232, 240, 0.88);
    background: #fff;
  }

  .basehub-table.st-grid {
    font-size: 12px;
    min-width: 860px;
    border-spacing: 0;
  }

  .basehub-table.st-grid thead th {
    position: sticky;
    top: 0;
    z-index: 10;
    height: 36px;
    padding: 6px 8px;
    border-right: 1px solid rgba(241, 245, 249, 0.92);
    border-bottom: 1px solid rgba(226, 232, 240, 0.9);
    background: #fff;
  }

  .basehub-table.st-grid tbody td {
    height: 34px;
    padding: 0 8px;
    border-right: 1px solid rgba(241, 245, 249, 0.92);
    border-bottom: 1px solid rgba(226, 232, 240, 0.64);
    vertical-align: middle;
    background: #fff;
  }

  .basehub-table.st-grid .selection-col {
    width: 36px;
    min-width: 36px;
    max-width: 36px;
    text-align: center !important;
    padding: 0 !important;
  }

  .basehub-table.st-grid .sticky-col.st-th-rownum,
  .basehub-table.st-grid .sticky-col.st-td-rownum {
    left: 36px;
    width: 44px;
    min-width: 44px;
    max-width: 44px;
    background: #fff;
    box-shadow: 1px 0 0 rgba(241, 245, 249, 0.92);
  }

  .basehub-table.st-grid .st-th-checkbox,
  .basehub-table.st-grid .st-td-checkbox {
    position: sticky;
    left: 0;
    z-index: 14;
    background: #fff;
    box-shadow: 1px 0 0 rgba(241, 245, 249, 0.92);
  }

  .basehub-table.st-grid .th-title {
    color: var(--st-text-primary);
    font-size: 12px;
    font-weight: 600;
    line-height: 1.2;
  }

  .basehub-table.st-grid .th-meta,
  .basehub-table.st-grid .th-hint {
    margin: 2px 0 0;
    color: var(--st-text-muted);
    font-size: 10px;
    line-height: 1.25;
  }

  .basehub-table.st-grid .basehub-row:nth-child(even) .st-td {
    background: rgba(251, 252, 253, 0.76);
  }

  .basehub-table.st-grid .basehub-row:hover .st-td {
    background: rgba(247, 250, 252, 0.96);
  }

  .basehub-table.st-grid .basehub-row.is-active .st-td,
  .basehub-table.st-grid .basehub-row.st-row-focused .st-td {
    background: rgba(247, 250, 252, 0.96);
  }

  .basehub-table.st-grid .basehub-row.is-selected .st-td,
  .basehub-table.st-grid .basehub-row.st-row-selected .st-td {
    background: rgba(236, 243, 255, 0.92);
  }

  .basehub-table.st-grid .record-cell.is-cell-active {
    box-shadow: inset 0 0 0 1px rgba(51, 112, 255, 0.9);
    background: #fff !important;
  }

  .basehub-table.st-grid .group-row td {
    padding: 0;
    border-bottom: 1px solid rgba(226, 232, 240, 0.72);
    background: transparent;
  }

  .basehub-table.st-grid .group-row-inner {
    padding: 6px 10px;
    background: rgba(248, 250, 252, 0.92);
  }

  .basehub-table.st-grid .group-row-inner strong {
    color: var(--st-text-primary);
    font-size: 12px;
    font-weight: 600;
  }

  .basehub-table.st-grid .group-row-inner span {
    color: var(--st-text-secondary);
    font-size: 11px;
  }

  .summary-pill.unread {
    background: rgba(219, 234, 254, 0.86);
    color: var(--st-brand);
  }

  .summary-pill.mention {
    background: rgba(254, 243, 199, 0.88);
    color: #a16207;
  }

  .inline-editor {
    border: 1px solid rgba(51, 112, 255, 0.2);
    border-radius: 10px;
    background: #fff;
    padding: 8px;
    box-shadow: 0 10px 24px rgba(15, 23, 42, 0.14);
  }

  .inline-action {
    border-radius: 8px;
    border-color: rgba(203, 213, 225, 0.9);
    background: #fff;
    color: var(--st-text-secondary);
  }

  .inline-action.primary {
    border-color: rgba(51, 112, 255, 0.28);
    background: rgba(219, 234, 254, 0.9);
    color: var(--st-brand);
  }
</style>
