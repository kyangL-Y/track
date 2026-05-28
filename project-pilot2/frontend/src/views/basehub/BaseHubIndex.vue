<template>
  <div class="basehub-shell">
    <BaseHubSidebar
      :loading="loading"
      :saving="saving"
      :bases="bases"
      :current-base-id="currentBaseId"
      @create-base="handleCreateBase"
      @select-base="selectBase"
    />

    <section class="basehub-main">
      <header class="basehub-hero">
        <div class="basehub-hero-copy">
          <p class="basehub-overline">Workspace</p>
          <div class="basehub-hero-title">
            <h2>{{ currentBase?.name || '准备创建你的第一个 Base' }}</h2>
            <span v-if="currentRole" class="basehub-role-chip" :class="`role-${currentRole}`">
              {{ currentRole }}
            </span>
          </div>
          <p>
            {{
              currentBase?.description ||
              '当前版本已打通基础 CRUD，并进入字段类型 / 关联 / 公式 / 视图配置阶段。'
            }}
          </p>
          <div v-if="currentBase" class="basehub-status-row">
            <span class="basehub-status-pill" :class="{ readonly: !canEdit }">
              {{ canEdit ? '可编辑工作区' : '只读工作区' }}
            </span>
            <span class="basehub-status-pill" :class="{ active: canManageMembers }">
              {{ canManageMembers ? '可管理成员' : '仅查看成员' }}
            </span>
          </div>
        </div>
        <div class="basehub-hero-meta">
          <div>
            <strong>{{ tables.length }}</strong>
            <span>Tables</span>
          </div>
          <div>
            <strong>{{ fields.length }}</strong>
            <span>Fields</span>
          </div>
          <div>
            <strong>{{ rows.length }}</strong>
            <span>Records</span>
          </div>
          <div>
            <strong>{{ views.length }}</strong>
            <span>Views</span>
          </div>
        </div>
      </header>

      <template v-if="currentBase">
        <div class="basehub-toolbar">
          <div class="basehub-tabs">
            <button
              v-for="table in tables"
              :key="table.id"
              type="button"
              class="basehub-tab"
              :class="{ 'is-active': currentTableId === table.id }"
              :disabled="loading || saving"
              @click="selectTable(table.id)"
            >
              {{ table.name }}
            </button>
          </div>
          <form class="basehub-inline-form" @submit.prevent="handleCreateTable">
            <input
              v-model.trim="tableForm.name"
              class="basehub-input compact"
              type="text"
              placeholder="新表名"
              :disabled="!currentBase || !canEdit"
            />
            <button
              class="basehub-secondary"
              type="submit"
              :disabled="!currentBase || !canEdit || saving"
            >
              添加表
            </button>
          </form>
        </div>

        <section class="basehub-card basehub-presentation-actions">
          <div class="basehub-section-header">
            <strong>领导汇报视图</strong>
            <div class="presentation-meta">
              <small>{{ presentationRefreshLabel }}</small>
              <button
                type="button"
                class="presentation-refresh"
                :disabled="refreshingPresentation || loading || saving || !currentTableId"
                @click="refreshPresentationWorkspace(false)"
              >
                {{ refreshingPresentation ? '刷新中...' : '立即刷新' }}
              </button>
            </div>
          </div>
          <div class="presentation-action-row">
            <button
              v-for="item in presentationViewEntries"
              :key="item.type"
              type="button"
              class="presentation-action"
              :class="{ active: activeViewType === item.type }"
              :disabled="!item.available"
              @click="openOrCreatePresentationView(item.type)"
            >
              <div>
                <strong>{{ item.label }}</strong>
                <small>{{ item.description }}</small>
              </div>
              <span>{{ item.exists ? '已创建' : '未创建' }}</span>
            </button>
          </div>
        </section>

        <div class="basehub-grid">
          <BaseHubFieldPanel
            :fields="fields"
            :views="views"
            :tables="tables"
            :current-table-id="currentTableId"
            :field-catalog="fieldCatalog"
            :saving="saving"
            :can-edit="canEdit"
            @create-field="handleCreateField"
            @update-field="handleUpdateField"
            @delete-field="handleDeleteField"
            @reorder-fields="handleReorderFields"
          />
          <BaseHubViewPanel
            :views="views"
            :active-view="activeView"
            :fields="fields"
            :relation-options-map="relationOptionsMap"
            :saving="saving"
            :can-edit="canEdit"
            @select-view="store.setActiveView"
            @create-view="handleCreateView"
            @save-view="handleSaveView"
          />
        </div>

        <div class="basehub-support-grid">
          <BaseHubMemberPanel
            :members="members"
            :invite-candidates="inviteCandidates"
            :members-loading="membersLoading"
            :invite-searching="inviteSearching"
            :saving="saving"
            :current-role="currentRole"
            :can-manage-members="canManageMembers"
            @search-candidates="handleSearchCandidates"
            @add-member="handleAddMember"
            @update-member-role="handleUpdateMemberRole"
            @remove-member="handleRemoveMember"
          />

          <section class="basehub-card">
            <div class="basehub-section-header">
              <strong>字段能力目录</strong>
              <span>{{ fieldCatalog.length }}</span>
            </div>
            <div class="catalog-list">
              <article v-for="item in fieldCatalog" :key="item.type" class="catalog-item">
                <strong>{{ item.label }}</strong>
                <small>{{ item.type }}</small>
                <p>{{ item.description }}</p>
              </article>
            </div>
          </section>

          <section class="basehub-card">
            <div class="basehub-section-header">
              <strong>平台扩展位</strong>
              <span>{{ capabilityEntries.length }}</span>
            </div>
            <div class="basehub-chip-row">
              <span
                v-for="[key, value] in capabilityEntries"
                :key="key"
                class="basehub-chip"
                :class="value.status"
              >
                {{ key }}
                <small>{{ value.status }}</small>
              </span>
            </div>
            <p class="basehub-note">
              本轮已补齐 Gallery / Chart / Dashboard 页面能力，并保持 relation、formula、views
              与成员协作链路可用。
            </p>
          </section>
        </div>

        <BaseHubKanbanPanel
          v-if="activeViewType === 'kanban'"
          :fields="fields"
          :rows="kanbanRows"
          :lanes="kanbanLanes"
          :view-state="kanbanPresentation"
          :loading="loading"
          :error="error"
          :saving="saving"
          :current-base="currentBase"
          :current-table="currentTable"
          :active-record-id="activeRecordId"
          :active-row="activeRecord"
          :record-comments="recordComments"
          :record-comments-loading="recordCommentsLoading"
          :comment-summary="recordCommentSummary"
          :relation-options-map="relationOptionsMap"
          :can-edit="canEdit"
          :can-comment="canComment"
          :can-manage-members="canManageMembers"
          :members="members"
          @select-record="handleSelectRecord"
          @move-record="handleMoveRecord"
          @add-comment="handleAddRecordComment"
          @reply-comment="handleReplyRecordComment"
          @delete-comment="handleDeleteRecordComment"
        />
        <BaseHubCalendarPanel
          v-else-if="activeViewType === 'calendar'"
          :fields="fields"
          :rows="calendarRows"
          :events="calendarEvents"
          :view-state="calendarPresentation"
          :loading="loading"
          :error="error"
          :saving="saving"
          :current-base="currentBase"
          :current-table="currentTable"
          :active-record-id="activeRecordId"
          :active-row="activeRecord"
          :record-comments="recordComments"
          :record-comments-loading="recordCommentsLoading"
          :comment-summary="recordCommentSummary"
          :relation-options-map="relationOptionsMap"
          :can-edit="canEdit"
          :can-comment="canComment"
          :can-manage-members="canManageMembers"
          :members="members"
          @select-record="handleSelectRecord"
          @update-record="handleMoveRecord"
          @add-comment="handleAddRecordComment"
          @reply-comment="handleReplyRecordComment"
          @delete-comment="handleDeleteRecordComment"
        />
        <BaseHubGalleryPanel
          v-else-if="activeViewType === 'gallery'"
          :fields="visibleFields"
          :rows="visibleRows"
          :view-state="galleryPresentation"
          :loading="loading"
          :error="error"
          :active-record-id="activeRecordId"
          @select-record="handleSelectRecord"
        />
        <BaseHubChartPanel
          v-else-if="activeViewType === 'chart'"
          :view-state="chartPresentation"
          :loading="loading"
          :error="error"
        />
        <BaseHubDashboardPanel
          v-else-if="activeViewType === 'dashboard'"
          :fields="visibleFields"
          :rows="visibleRows"
          :view-state="dashboardPresentation"
          :loading="loading"
          :error="error"
          :active-record-id="activeRecordId"
          @select-record="handleSelectRecord"
        />
        <BaseHubFormPanel
          v-else-if="activeViewType === 'form'"
          :fields="fields"
          :view-config="activeViewConfig"
          :saving="saving"
          :current-base="currentBase"
          :current-table="currentTable"
          :relation-options-map="relationOptionsMap"
          :can-edit="canEdit"
          @create-record="handleCreateRecord"
        />
        <BaseHubRecordPanel
          v-else
          :fields="visibleFields"
          :rows="visibleRows"
          :row-groups="rowGroups"
          :view-state="viewPresentation"
          :loading="loading"
          :error="error"
          :saving="saving"
          :current-base="currentBase"
          :current-table="currentTable"
          :active-record-id="activeRecordId"
          :active-row="activeRecord"
          :record-comments="recordComments"
          :record-comments-loading="recordCommentsLoading"
          :comment-summary="recordCommentSummary"
          :relation-options-map="relationOptionsMap"
          :show-field-description="Boolean(activeViewConfig.showFieldDescription)"
          :can-edit="canEdit"
          :can-comment="canComment"
          :can-manage-members="canManageMembers"
          :members="members"
          @create-record="handleCreateRecord"
          @update-record="handleMoveRecord"
          @select-record="handleSelectRecord"
          @batch-update-records="handleBatchUpdateRecords"
          @batch-delete-records="handleBatchDeleteRecords"
          @add-comment="handleAddRecordComment"
          @reply-comment="handleReplyRecordComment"
          @delete-comment="handleDeleteRecordComment"
        />
      </template>
      <section v-else class="basehub-card basehub-empty-state">
        <h3>先创建一个 Base 才能开始操作</h3>
        <p>左侧填写 Base 名称后点击“新建 Base”，创建成功后这里会自动切换为可编辑工作区。</p>
      </section>
    </section>
  </div>
</template>

<script setup>
  import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
  import { storeToRefs } from 'pinia'
  import { useBaseHubStore } from '@/stores/basehub'
  import {
    applyViewPresentation,
    buildCalendarPresentation,
    buildChartPresentation,
    buildDashboardPresentation,
    buildGalleryPresentation,
    buildKanbanPresentation,
    parseConfigJson,
  } from '@/views/basehub/utils'
  import BaseHubCalendarPanel from './components/BaseHubCalendarPanel.vue'
  import BaseHubChartPanel from './components/BaseHubChartPanel.vue'
  import BaseHubDashboardPanel from './components/BaseHubDashboardPanel.vue'
  import BaseHubKanbanPanel from './components/BaseHubKanbanPanel.vue'
  import BaseHubGalleryPanel from './components/BaseHubGalleryPanel.vue'
  import BaseHubFieldPanel from './components/BaseHubFieldPanel.vue'
  import BaseHubFormPanel from './components/BaseHubFormPanel.vue'
  import BaseHubMemberPanel from './components/BaseHubMemberPanel.vue'
  import BaseHubRecordPanel from './components/BaseHubRecordPanel.vue'
  import BaseHubSidebar from './components/BaseHubSidebar.vue'
  import BaseHubViewPanel from './components/BaseHubViewPanel.vue'

  const store = useBaseHubStore()
  const {
    loading,
    saving,
    error,
    bases,
    currentBaseId,
    currentTableId,
    workspace,
    relationOptionsByTableId,
    members,
    recordCommentSummary,
    inviteCandidates,
    membersLoading,
    inviteSearching,
    currentRole,
    canEdit,
    canManageMembers,
    activeRecordId,
    recordComments,
    recordCommentsLoading,
    activeRecord,
    canComment,
  } = storeToRefs(store)

  const tableForm = reactive({
    name: '',
  })
  const presentationRefreshTimer = ref(null)
  const refreshingPresentation = ref(false)
  const lastPresentationRefreshAt = ref(0)

  const currentBase = computed(() => workspace.value.base)
  const currentTable = computed(() => workspace.value.table)
  const tables = computed(() => workspace.value.tables || [])
  const fields = computed(() => workspace.value.fields || [])
  const rows = computed(() => workspace.value.rows || [])
  const views = computed(() => workspace.value.views || [])
  const activeView = computed(() => workspace.value.activeView)
  const fieldCatalog = computed(() => workspace.value.fieldCatalog || [])
  const capabilityEntries = computed(() => Object.entries(workspace.value.capabilities || {}))
  const activeViewConfig = computed(() => parseConfigJson(activeView.value?.configJson))
  const activeViewType = computed(() => activeView.value?.viewType || 'grid')
  const visibleFields = computed(() => {
    const visibleIds = activeViewConfig.value.visibleFieldIds || []
    return visibleIds.length
      ? fields.value.filter(field => visibleIds.includes(field.id))
      : fields.value
  })
  const viewPresentation = computed(() =>
    applyViewPresentation(rows.value, fields.value, activeView.value?.configJson || {})
  )
  const kanbanPresentation = computed(() =>
    buildKanbanPresentation(rows.value, fields.value, activeView.value?.configJson || {})
  )
  const calendarPresentation = computed(() =>
    buildCalendarPresentation(rows.value, fields.value, activeView.value?.configJson || {})
  )
  const galleryPresentation = computed(() =>
    buildGalleryPresentation(rows.value, fields.value, activeView.value?.configJson || {})
  )
  const chartPresentation = computed(() =>
    buildChartPresentation(rows.value, fields.value, activeView.value?.configJson || {})
  )
  const dashboardPresentation = computed(() =>
    buildDashboardPresentation(rows.value, fields.value, activeView.value?.configJson || {})
  )
  const visibleRows = computed(() => viewPresentation.value.rows || [])
  const rowGroups = computed(() => viewPresentation.value.groups || [])
  const kanbanRows = computed(() => kanbanPresentation.value.rows || [])
  const kanbanLanes = computed(() => kanbanPresentation.value.lanes || [])
  const calendarRows = computed(() => calendarPresentation.value.rows || [])
  const calendarEvents = computed(() => calendarPresentation.value.events || [])
  const presentationViewEntries = computed(() => {
    const definitions = [
      { type: 'gallery', label: 'Gallery', description: '卡片墙展示，适合汇报封面' },
      { type: 'chart', label: '图表', description: '按维度自动聚合趋势' },
      { type: 'dashboard', label: '仪表盘', description: 'KPI + 分布 + 最新记录' },
    ]
    return definitions.map(item => {
      const exists = views.value.some(view => view.viewType === item.type)
      const available = exists || canEdit.value
      return {
        ...item,
        exists,
        available,
      }
    })
  })
  const isPresentationViewActive = computed(() =>
    ['gallery', 'chart', 'dashboard'].includes(activeViewType.value)
  )
  const presentationRefreshLabel = computed(() => {
    if (!currentTableId.value) return '请先选择数据表'
    if (refreshingPresentation.value) return '正在同步最新数据...'
    if (!lastPresentationRefreshAt.value) return '自动每 15 秒同步'
    const date = new Date(lastPresentationRefreshAt.value)
    const timeText = date.toLocaleTimeString('zh-CN', { hour12: false })
    return `最新同步 ${timeText}`
  })
  const relationOptionsMap = computed(() => {
    const entries = {}
    fields.value.forEach(field => {
      if (field.fieldType !== 'relation') return
      const config = parseConfigJson(field.configJson)
      const targetTableId = config.relation?.targetTableId
      entries[field.id] = targetTableId
        ? relationOptionsByTableId.value[String(targetTableId)] || []
        : []
    })
    return entries
  })

  onMounted(async () => {
    try {
      await store.bootstrap()
      await preloadRelationOptions()
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '加载 BaseHub 工作区失败')
    }
  })

  onBeforeUnmount(() => {
    stopPresentationAutoRefresh()
  })

  watch(
    () => [
      currentTableId.value,
      fields.value.map(field => `${field.id}:${field.fieldType}:${field.configJson}`).join('|'),
    ],
    async () => {
      await preloadRelationOptions()
    }
  )

  watch(
    () => isPresentationViewActive.value,
    enabled => {
      if (enabled) {
        startPresentationAutoRefresh()
        if (!lastPresentationRefreshAt.value) {
          refreshPresentationWorkspace(true)
        }
        return
      }
      stopPresentationAutoRefresh()
    },
    { immediate: true }
  )

  async function preloadRelationOptions() {
    const jobs = fields.value
      .filter(field => field.fieldType === 'relation')
      .map(field => {
        const config = parseConfigJson(field.configJson)
        return store.ensureRelationOptions(config.relation?.targetTableId)
      })
    if (jobs.length) {
      await Promise.all(jobs)
    }
  }

  function startPresentationAutoRefresh() {
    stopPresentationAutoRefresh()
    if (!currentTableId.value) return
    presentationRefreshTimer.value = window.setInterval(() => {
      refreshPresentationWorkspace(true)
    }, 15000)
  }

  function stopPresentationAutoRefresh() {
    if (!presentationRefreshTimer.value) return
    window.clearInterval(presentationRefreshTimer.value)
    presentationRefreshTimer.value = null
  }

  async function refreshPresentationWorkspace(silent = true) {
    if (!currentTableId.value || refreshingPresentation.value || saving.value) {
      return
    }
    refreshingPresentation.value = true
    try {
      await store.switchTable(currentTableId.value)
      await preloadRelationOptions()
      lastPresentationRefreshAt.value = Date.now()
      if (!silent) {
        window.$toast?.success?.('已同步最新数据')
      }
    } catch (currentError) {
      if (!silent) {
        window.$toast?.error?.(currentError?.message || '刷新数据失败')
      }
    } finally {
      refreshingPresentation.value = false
    }
  }

  async function handleCreateBase(payload) {
    try {
      await store.createBase(payload)
      await preloadRelationOptions()
      window.$toast?.success?.('Base 已创建')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '创建 Base 失败')
    }
  }

  async function handleCreateTable() {
    if (!currentBase.value) {
      window.$toast?.warning?.('请先创建或选择一个 Base')
      return
    }
    if (!tableForm.name) {
      window.$toast?.warning?.('请输入数据表名称')
      return
    }
    try {
      await store.createTable({ name: tableForm.name, kind: 'grid' })
      tableForm.name = ''
      await preloadRelationOptions()
      window.$toast?.success?.('数据表已创建')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '创建数据表失败')
    }
  }

  async function handleCreateField(payload) {
    try {
      await store.createField(payload)
      await preloadRelationOptions()
      window.$toast?.success?.('字段已创建')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '创建字段失败')
    }
  }

  async function handleUpdateField(payload) {
    try {
      await store.updateField(payload.fieldId, payload.data)
      await preloadRelationOptions()
      window.$toast?.success?.('字段已更新')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '更新字段失败')
    }
  }

  async function handleDeleteField(field) {
    if (!field?.id) return
    const warning =
      Number(field.isPrimaryField) === 1
        ? '主字段不允许删除。'
        : `确定删除字段「${field.name}」吗？该字段下现有单元格数据会同时删除。`
    if (Number(field.isPrimaryField) === 1) {
      window.$toast?.error?.(warning)
      return
    }
    if (!window.confirm(warning)) {
      return
    }
    try {
      await store.deleteField(field.id)
      await preloadRelationOptions()
      window.$toast?.success?.('字段已删除')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '删除字段失败')
    }
  }

  async function handleReorderFields(fieldIds) {
    try {
      await store.reorderFields(fieldIds)
      await preloadRelationOptions()
      window.$toast?.success?.('字段顺序已更新')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '调整字段顺序失败')
    }
  }

  async function handleCreateView(payload) {
    try {
      await store.createView(payload)
      window.$toast?.success?.('视图已创建')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '创建视图失败')
    }
  }

  function buildPresentationViewPayload(viewType) {
    const visibleFieldIds = fields.value.map(field => field.id)
    const primaryField =
      fields.value.find(field => Number(field.isPrimaryField) === 1) || fields.value[0] || null
    const numberField = fields.value.find(field => field.fieldType === 'number') || null
    const attachmentField = fields.value.find(field => field.fieldType === 'attachment') || null
    const defaultConfig = {
      layout: 'comfortable',
      visibleFieldIds,
      frozenFieldId: visibleFieldIds[0] || null,
      showFieldDescription: false,
      groupFieldId: null,
      kanbanFieldId: null,
      calendarFieldId: null,
      galleryTitleFieldId: null,
      gallerySubtitleFieldId: null,
      galleryCoverFieldId: null,
      chartType: '',
      chartDimensionFieldId: null,
      chartMetricFieldId: null,
      chartAggregation: '',
      dashboardChartType: '',
      dashboardDimensionFieldId: null,
      dashboardMetricFieldId: null,
      dashboardAggregation: '',
      formFieldIds: [],
      formTitle: '',
      formDescription: '',
      formSubmitLabel: '',
      filters: [],
      sorts: [],
    }
    if (viewType === 'gallery') {
      defaultConfig.galleryTitleFieldId = primaryField?.id || null
      defaultConfig.gallerySubtitleFieldId = fields.value[1]?.id || null
      defaultConfig.galleryCoverFieldId = attachmentField?.id || null
    } else if (viewType === 'chart') {
      defaultConfig.chartType = 'bar'
      defaultConfig.chartDimensionFieldId = primaryField?.id || null
      defaultConfig.chartMetricFieldId = numberField?.id || null
      defaultConfig.chartAggregation = numberField ? 'sum' : 'count'
    } else if (viewType === 'dashboard') {
      defaultConfig.dashboardChartType = 'bar'
      defaultConfig.dashboardDimensionFieldId = primaryField?.id || null
      defaultConfig.dashboardMetricFieldId = numberField?.id || null
      defaultConfig.dashboardAggregation = numberField ? 'sum' : 'count'
    }
    return {
      name:
        viewType === 'chart'
          ? '图表视图'
          : viewType === 'dashboard'
            ? '仪表盘视图'
            : 'Gallery 视图',
      viewType,
      configJson: JSON.stringify(defaultConfig),
    }
  }

  async function openOrCreatePresentationView(viewType) {
    const existing = views.value.find(view => view.viewType === viewType)
    if (existing) {
      store.setActiveView(existing.id)
      window.$toast?.success?.(
        `已切换到${viewType === 'chart' ? '图表' : viewType === 'dashboard' ? '仪表盘' : 'Gallery'}视图`
      )
      return
    }
    if (!canEdit.value) {
      window.$toast?.warning?.('当前角色无创建视图权限')
      return
    }
    try {
      await store.createView(buildPresentationViewPayload(viewType))
      window.$toast?.success?.(
        `${viewType === 'chart' ? '图表' : viewType === 'dashboard' ? '仪表盘' : 'Gallery'}视图已创建`
      )
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '创建汇报视图失败')
    }
  }

  async function handleSaveView(payload) {
    try {
      await store.saveViewConfig(payload)
      window.$toast?.success?.('视图配置已保存')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '保存视图配置失败')
    }
  }

  async function handleCreateRecord(payload) {
    try {
      await store.createRecord(payload)
      await preloadRelationOptions()
      window.$toast?.success?.('记录已创建')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '创建记录失败')
    }
  }

  async function handleBatchUpdateRecords(payload) {
    try {
      await store.batchUpdateRecords(payload.recordIds, payload.values)
      await preloadRelationOptions()
      window.$toast?.success?.('已完成批量更新')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '批量更新失败')
    }
  }

  async function handleBatchDeleteRecords(payload) {
    const count = payload?.recordIds?.length || 0
    if (!count) return
    if (!window.confirm(`确定删除选中的 ${count} 条记录吗？对应评论和单元格数据也会一并删除。`)) {
      return
    }
    try {
      await store.batchDeleteRecords(payload.recordIds)
      await preloadRelationOptions()
      window.$toast?.success?.('已完成批量删除')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '批量删除失败')
    }
  }

  async function handleMoveRecord(payload) {
    try {
      await store.updateRecord(payload.recordId, payload.values)
      window.$toast?.success?.('记录已更新')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '更新记录失败')
    }
  }

  async function handleSelectRecord(recordId) {
    try {
      await store.selectRecord(recordId)
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '加载记录评论失败')
    }
  }

  async function handleAddRecordComment(payload) {
    try {
      await store.addRecordComment(payload)
      window.$toast?.success?.('评论已发布')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '发表评论失败')
    }
  }

  async function handleReplyRecordComment(payload) {
    try {
      await store.replyRecordComment(payload.commentId, payload.payload)
      window.$toast?.success?.('回复已发送')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '回复评论失败')
    }
  }

  async function handleDeleteRecordComment(comment) {
    if (!comment?.id) return
    if (!window.confirm('确定删除这条评论吗？删除后将同时移除其回复。')) {
      return
    }
    try {
      await store.deleteRecordComment(comment.id)
      window.$toast?.success?.('评论已删除')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '删除评论失败')
    }
  }

  async function selectBase(baseId) {
    try {
      await store.loadBaseWorkspace(baseId)
      await preloadRelationOptions()
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '加载 Base 失败')
    }
  }

  async function selectTable(tableId) {
    try {
      await store.switchTable(tableId)
      await preloadRelationOptions()
      if (isPresentationViewActive.value) {
        lastPresentationRefreshAt.value = Date.now()
      }
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '切换数据表失败')
    }
  }

  async function handleSearchCandidates(keyword) {
    try {
      await store.searchInviteCandidates(keyword)
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '搜索候选成员失败')
    }
  }

  async function handleAddMember(payload) {
    try {
      await store.addMember(payload)
      window.$toast?.success?.('成员已添加')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '添加成员失败')
    }
  }

  async function handleUpdateMemberRole(payload) {
    try {
      await store.updateMemberRole(payload.memberId, payload.role)
      window.$toast?.success?.('成员角色已更新')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '更新成员角色失败')
    }
  }

  async function handleRemoveMember(member) {
    if (!member?.id) return
    if (
      !window.confirm(
        `确定移除成员「${member.nickname || member.username || member.email || member.userId}」吗？`
      )
    ) {
      return
    }
    try {
      await store.removeMember(member.id)
      window.$toast?.success?.('成员已移除')
    } catch (currentError) {
      window.$toast?.error?.(currentError?.message || '移除成员失败')
    }
  }
</script>

<style scoped>
  .basehub-shell {
    display: grid;
    grid-template-columns: 280px 1fr;
    min-height: calc(100vh - 48px);
    background:
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.14), transparent 30%),
      linear-gradient(180deg, #f8fafc 0%, #eef2ff 100%);
  }

  .basehub-main {
    display: flex;
    flex-direction: column;
    gap: 16px;
    padding: 20px;
  }

  .basehub-overline {
    margin: 0 0 8px;
    color: #2563eb;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.16em;
    text-transform: uppercase;
  }

  .basehub-hero,
  .basehub-card {
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 18px 40px -26px rgba(15, 23, 42, 0.4);
    backdrop-filter: blur(12px);
  }

  .basehub-hero {
    display: flex;
    justify-content: space-between;
    gap: 16px;
    padding: 20px 24px;
  }

  .basehub-hero-copy {
    min-width: 0;
  }

  .basehub-hero-title,
  .basehub-status-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .basehub-hero h2 {
    margin: 0;
    color: #0f172a;
    font-size: 28px;
    line-height: 1.1;
  }

  .basehub-role-chip,
  .basehub-status-pill {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    padding: 6px 10px;
    font-size: 12px;
    font-weight: 700;
  }

  .basehub-role-chip {
    text-transform: capitalize;
    background: rgba(37, 99, 235, 0.12);
    color: #1d4ed8;
  }

  .basehub-role-chip.role-owner {
    background: rgba(245, 158, 11, 0.16);
    color: #b45309;
  }

  .basehub-role-chip.role-viewer {
    background: rgba(148, 163, 184, 0.16);
    color: #475569;
  }

  .basehub-status-pill {
    margin-top: 12px;
    background: rgba(226, 232, 240, 0.7);
    color: #334155;
  }

  .basehub-status-pill.readonly {
    background: rgba(254, 249, 195, 0.8);
    color: #854d0e;
  }

  .basehub-status-pill.active {
    background: rgba(220, 252, 231, 0.85);
    color: #166534;
  }

  .basehub-hero p,
  .basehub-note,
  .catalog-item p {
    margin: 6px 0 0;
    color: #475569;
    font-size: 13px;
    line-height: 1.5;
  }

  .basehub-hero-meta {
    display: grid;
    grid-template-columns: repeat(4, minmax(72px, 1fr));
    gap: 10px;
  }

  .basehub-hero-meta div {
    border-radius: 16px;
    background: linear-gradient(180deg, #dbeafe 0%, #eff6ff 100%);
    padding: 12px;
    text-align: center;
  }

  .basehub-hero-meta strong {
    display: block;
    color: #1d4ed8;
    font-size: 20px;
  }

  .basehub-hero-meta span,
  .basehub-section-header span,
  .catalog-item small,
  .basehub-chip small {
    color: #64748b;
    font-size: 12px;
  }

  .basehub-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
  }

  .basehub-tabs,
  .basehub-chip-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .basehub-tab,
  .basehub-chip,
  .basehub-secondary {
    border: 1px solid rgba(148, 163, 184, 0.24);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.9);
    color: #334155;
    padding: 8px 12px;
  }

  .basehub-tab {
    cursor: pointer;
    font: inherit;
  }

  .basehub-tab.is-active {
    border-color: rgba(37, 99, 235, 0.28);
    background: #dbeafe;
    color: #1d4ed8;
    font-weight: 600;
  }

  .basehub-tab:disabled,
  .basehub-input:disabled,
  .basehub-secondary:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  .basehub-inline-form {
    display: flex;
    gap: 10px;
  }

  .basehub-input {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
  }

  .basehub-input.compact {
    min-width: 180px;
  }

  .basehub-secondary {
    cursor: pointer;
    font: inherit;
    font-weight: 600;
  }

  .basehub-grid,
  .basehub-support-grid {
    display: grid;
    gap: 16px;
  }

  .basehub-presentation-actions {
    padding: 14px 16px;
  }

  .presentation-action-row {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .presentation-meta {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  .presentation-meta small {
    color: #64748b;
    font-size: 12px;
  }

  .presentation-refresh {
    border: 1px solid rgba(148, 163, 184, 0.28);
    border-radius: 10px;
    background: #fff;
    color: #1d4ed8;
    cursor: pointer;
    font-size: 12px;
    font-weight: 700;
    padding: 6px 10px;
  }

  .presentation-action {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    border: 1px solid rgba(148, 163, 184, 0.24);
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    cursor: pointer;
    text-align: left;
    padding: 12px;
  }

  .presentation-action strong {
    display: block;
    font-size: 14px;
  }

  .presentation-action small {
    display: block;
    margin-top: 4px;
    color: #64748b;
    font-size: 12px;
    line-height: 1.4;
  }

  .presentation-action span {
    border-radius: 999px;
    background: rgba(37, 99, 235, 0.1);
    color: #1d4ed8;
    font-size: 11px;
    font-weight: 700;
    padding: 4px 8px;
    flex-shrink: 0;
  }

  .presentation-action.active {
    border-color: rgba(37, 99, 235, 0.38);
    background: rgba(239, 246, 255, 0.75);
  }

  .presentation-action:disabled {
    cursor: not-allowed;
    opacity: 0.58;
  }

  .presentation-refresh:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  .basehub-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .basehub-support-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .basehub-card {
    padding: 16px;
  }

  .basehub-empty-state {
    padding: 24px;
  }

  .basehub-empty-state h3 {
    margin: 0;
    color: #0f172a;
    font-size: 18px;
  }

  .basehub-empty-state p {
    margin: 10px 0 0;
    color: #475569;
    font-size: 14px;
    line-height: 1.6;
  }

  .basehub-section-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 10px;
  }

  .basehub-section-header strong,
  .catalog-item strong {
    color: #0f172a;
    font-size: 14px;
  }

  .catalog-list {
    display: grid;
    gap: 10px;
  }

  .catalog-item {
    border: 1px solid rgba(226, 232, 240, 0.9);
    border-radius: 16px;
    background: #fff;
    padding: 12px 14px;
  }

  .basehub-chip {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
  }

  .basehub-chip.available {
    background: #dcfce7;
  }

  .basehub-chip.beta {
    background: #fef3c7;
  }

  .basehub-chip.planned {
    background: #f8fafc;
  }

  @media (max-width: 1280px) {
    .basehub-support-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  @media (max-width: 1100px) {
    .basehub-shell {
      grid-template-columns: 1fr;
    }

    .basehub-hero,
    .basehub-toolbar {
      flex-direction: column;
      align-items: stretch;
    }

    .basehub-grid,
    .basehub-support-grid {
      grid-template-columns: 1fr;
    }

    .presentation-action-row {
      grid-template-columns: 1fr;
    }
  }

  @media (max-width: 760px) {
    .basehub-hero-meta {
      grid-template-columns: repeat(2, minmax(72px, 1fr));
    }

    .basehub-inline-form {
      flex-direction: column;
    }
  }
</style>
