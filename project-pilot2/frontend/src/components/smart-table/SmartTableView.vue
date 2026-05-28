<template>
  <div class="st-root" tabindex="0" @keydown="handleKeydown">
    <!-- 顶栏 48px -->
    <div class="st-topbar">
      <div class="st-topbar-left">
        <i class="fas fa-table st-topbar-icon"></i>
        <span class="st-topbar-title">{{ table.name }}</span>
      </div>
      <div class="st-topbar-right">
        <button class="st-btn st-btn-ghost" @click="shareTable">
          <i class="fas fa-user-plus"></i>
          共享
        </button>
        <button class="st-btn st-btn-ghost st-btn-icon"><i class="fas fa-ellipsis-h"></i></button>
      </div>
    </div>

    <!-- 主体 -->
    <div class="st-body">
      <!-- 左侧导航 200px -->
      <div class="st-sidebar">
        <div class="st-sidebar-label">数据表</div>
        <div
          v-for="t in tableList"
          :key="t.id"
          :class="['st-sidebar-item', { active: t.id === table.id }]"
          @click="switchTable(t)"
        >
          <i class="fas fa-table"></i>
          <span>{{ t.name }}</span>
        </div>
        <button class="st-sidebar-add" @click="addTable">
          <i class="fas fa-plus"></i>
          新建数据表
        </button>
      </div>

      <!-- 右侧内容 -->
      <div class="st-content">
        <!-- 视图 Tab -->
        <div class="st-view-tabs">
          <div
            v-for="view in views"
            :key="view.id"
            :class="['st-tab', { active: currentView.id === view.id }]"
            @click="switchView(view)"
          >
            <i :class="viewIcon(view.type)"></i>
            <span>{{ view.name }}</span>
          </div>
          <button class="st-tab-add" @click="showCreateView = true">
            <i class="fas fa-plus"></i>
          </button>
          <div class="st-tab-spacer"></div>
        </div>

        <!-- 工具栏 -->
        <div class="st-toolbar">
          <div class="st-toolbar-left">
            <button class="st-tool-btn" @click="toggleSearch">
              <i class="fas fa-search"></i>
              <span>搜索</span>
            </button>
            <button
              class="st-tool-btn"
              :class="{ active: filters.length }"
              @click="showFilterPanel = !showFilterPanel"
            >
              <i class="fas fa-filter"></i>
              <span>筛选</span>
              <span v-if="filters.length" class="st-badge">{{ filters.length }}</span>
            </button>
            <button
              class="st-tool-btn"
              :class="{ active: sortField }"
              @click="showSortPanel = !showSortPanel"
            >
              <i class="fas fa-sort"></i>
              <span>排序</span>
            </button>
            <button class="st-tool-btn" @click="showGroupPanel = !showGroupPanel">
              <i class="fas fa-layer-group"></i>
              <span>分组</span>
            </button>
            <button
              class="st-tool-btn"
              :class="{ active: hiddenFields.size }"
              @click="showHidePanel = !showHidePanel"
            >
              <i class="fas fa-eye-slash"></i>
              <span>隐藏字段</span>
              <span v-if="hiddenFields.size" class="st-badge">{{ hiddenFields.size }}</span>
            </button>
            <button class="st-tool-btn" @click="cycleRowHeight">
              <i class="fas fa-arrows-alt-v"></i>
              <span>行高</span>
            </button>
          </div>
          <div class="st-toolbar-right">
            <button class="st-btn st-btn-primary" @click="addRecord">
              <i class="fas fa-plus"></i>
              新增记录
            </button>
          </div>
        </div>

        <!-- 搜索栏 -->
        <transition name="st-fade">
          <div v-if="showSearch" class="st-search-bar">
            <i class="fas fa-search"></i>
            <input
              ref="searchInputRef"
              v-model="searchQuery"
              placeholder="搜索记录..."
              class="st-search-input"
              @keydown.esc="toggleSearch"
            />
            <button class="st-btn-close" @click="toggleSearch"><i class="fas fa-times"></i></button>
          </div>
        </transition>

        <!-- 隐藏字段面板 -->
        <transition name="st-fade">
          <div v-if="showHidePanel" class="st-panel st-hide-panel">
            <div class="st-panel-header">
              <span>隐藏字段</span>
              <button class="st-btn-close" @click="showHidePanel = false">
                <i class="fas fa-times"></i>
              </button>
            </div>
            <div class="st-panel-body">
              <div v-for="field in fields" :key="field.id" class="st-hide-item">
                <label class="st-toggle">
                  <input
                    type="checkbox"
                    :checked="!hiddenFields.has(field.id)"
                    @change="toggleFieldVisibility(field.id)"
                  />
                  <span class="st-toggle-track"></span>
                </label>
                <i :class="fieldIcon(field.type)"></i>
                <span>{{ field.name }}</span>
              </div>
            </div>
          </div>
        </transition>

        <!-- 表格视图 -->
        <div v-if="currentView.type === 'table'" class="st-canvas-wrap">
          <GridCanvas
            ref="gridCanvasRef"
            :fields="visibleFields"
            :records="filteredRecords"
            :active-cell="activeCell"
            :selected-records="selectedRecordsSet"
            :frozen-cols="frozenCols"
            :column-width-map="columnWidthMapObj"
            :comment-count-map="commentCountMap"
            :row-controls="rowControls"
            :row-index-visible="true"
            @cell-click="onCanvasCellClick"
            @cell-dbl-click="onCanvasCellDblClick"
            @header-click="onCanvasHeaderClick"
            @row-select="onCanvasRowSelect"
            @column-resize="onCanvasColumnResize"
            @cell-edit="onCanvasCellEdit"
          />
        </div>

        <!-- 看板视图 -->
        <div v-else-if="currentView.type === 'kanban'" class="st-kanban">
          <div
            v-for="stage in kanbanStages"
            :key="stage.id"
            class="st-kanban-col"
            @drop="onDrop($event, stage.id)"
            @dragover.prevent
          >
            <div class="st-kanban-header">
              <span class="st-kanban-title">{{ stage.name }}</span>
              <span class="st-kanban-count">{{ stage.records.length }}</span>
            </div>
            <div class="st-kanban-body">
              <div
                v-for="record in stage.records"
                :key="record.id"
                draggable="true"
                class="st-kanban-card"
                @dragstart="onDragStart($event, record, stage.id)"
                @click="editRecord(record)"
              >
                <div class="st-card-title">{{ getRecordTitle(record) }}</div>
                <div class="st-card-fields">
                  <div v-for="field in kanbanFields" :key="field.id">
                    <SmartCell
                      :field="field"
                      :value="record.values[field.id]"
                      :record="record"
                      :compact="true"
                      @update="updateCellValue(record.id, field.id, $event)"
                    />
                  </div>
                </div>
              </div>
            </div>
            <button class="st-kanban-add" @click="addRecordToStage(stage)">
              <i class="fas fa-plus"></i>
              添加记录
            </button>
          </div>
        </div>

        <!-- 日历视图 -->
        <div v-else-if="currentView.type === 'calendar'" class="st-calendar-wrap">
          <FullCalendar ref="calendarRef" :options="calendarOptions" />
        </div>

        <!-- 甘特视图 -->
        <div v-else-if="currentView.type === 'gantt'" class="st-gantt-wrap">
          <GanttChart
            :records="filteredRecords"
            :fields="fields"
            @update-task="updateGanttTask"
            @update-dependency="updateTaskDependency"
          />
        </div>

        <!-- 底栏 -->
        <div class="st-footer">
          <button class="st-footer-add" @click="addRecord">
            <i class="fas fa-plus"></i>
            添加记录
          </button>
          <div class="st-footer-right">
            <span class="st-footer-count">共 {{ filteredRecords.length }} 条记录</span>
            <span v-if="selectedRecords.length" class="st-footer-selected">
              · 已选 {{ selectedRecords.length }} 条
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- 批量操作浮动栏 -->
    <transition name="st-slide-up">
      <div v-if="selectedRecords.length" class="st-bulk-bar">
        <span class="st-bulk-count">已选 {{ selectedRecords.length }} 条</span>
        <button class="st-btn st-btn-ghost" @click="bulkEdit">
          <i class="fas fa-edit"></i>
          批量编辑
        </button>
        <button class="st-btn st-btn-danger" @click="bulkDelete">
          <i class="fas fa-trash"></i>
          删除
        </button>
        <button class="st-btn st-btn-ghost" @click="selectedRecords = []">
          <i class="fas fa-times"></i>
          取消
        </button>
      </div>
    </transition>

    <SmartTableContextMenu
      v-if="contextMenu.visible"
      :x="contextMenu.x"
      :y="contextMenu.y"
      :type="contextMenu.type"
      :payload="contextMenu.payload"
      @action="handleContextAction"
      @close="contextMenu.visible = false"
    />
    <FieldManager
      v-if="showFieldManager"
      :table="table"
      :fields="fields"
      @close="showFieldManager = false"
      @update="updateFields"
    />
    <CreateViewModal
      v-if="showCreateView"
      :table="table"
      @close="showCreateView = false"
      @create="createView"
    />
    <RecordEditor
      v-if="showRecordEditor"
      :record="editingRecord"
      :fields="fields"
      :is-new="!editingRecord"
      @close="showRecordEditor = false"
      @save="saveRecord"
    />
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, onUnmounted, watch, nextTick, defineAsyncComponent } from 'vue'
  import SmartCell from './SmartCell.vue'
  import GridCanvas from './GridCanvas.vue'
  import FieldManager from './FieldManager.vue'
  import CreateViewModal from './CreateViewModal.vue'
  import RecordEditor from './RecordEditor.vue'
  // import SmartTableContextMenu from './SmartTableContextMenu.vue'  // TODO: 待实现
  const FullCalendar = defineAsyncComponent(() =>
    import('@fullcalendar/vue3').then(m => m.default || m)
  )
  import dayGridPlugin from '@fullcalendar/daygrid'
  import interactionPlugin from '@fullcalendar/interaction'
  const GanttChart = defineAsyncComponent(() => import('./GanttChart.vue'))
  import { smartTableApi, viewApi } from '@/api'

  const props = defineProps({ tableId: { type: String, required: true } })

  // ─── 基础数据 ───
  const table = ref({})
  const tableList = ref([])
  const fields = ref([])
  const records = ref([])
  const views = ref([])
  const currentView = ref({ id: 'default', type: 'table', name: '表格视图' })
  const editingRecord = ref(null)

  // ─── UI 状态 ───
  const showFieldManager = ref(false)
  const showCreateView = ref(false)
  const showRecordEditor = ref(false)
  const showSearch = ref(false)
  const showFilterPanel = ref(false)
  const showSortPanel = ref(false)
  const showGroupPanel = ref(false)
  const showHidePanel = ref(false)
  const searchInputRef = ref(null)
  const searchQuery = ref('')
  const tableWrapRef = ref(null)

  // ─── 行高 ───
  const ROW_HEIGHTS = ['compact', 'medium', 'tall']
  const rowHeightIdx = ref(1)
  const rowHeight = computed(() => ROW_HEIGHTS[rowHeightIdx.value])
  const cycleRowHeight = () => {
    rowHeightIdx.value = (rowHeightIdx.value + 1) % ROW_HEIGHTS.length
  }

  // ─── 隐藏字段 ───
  const hiddenFields = ref(new Set())
  const toggleFieldVisibility = fieldId => {
    const s = new Set(hiddenFields.value)
    s.has(fieldId) ? s.delete(fieldId) : s.add(fieldId)
    hiddenFields.value = s
  }

  // ─── 列宽拖拽 ───
  const colWidths = ref({})
  const DEFAULT_COL_WIDTH = 160
  const colWidth = fieldId => colWidths.value[fieldId] || DEFAULT_COL_WIDTH
  const totalTableWidth = computed(
    () => 48 + visibleFields.value.reduce((sum, f) => sum + colWidth(f.id), 0) + 48
  )
  let resizingField = null
  let resizeStartX = 0
  let resizeStartW = 0
  const startResize = (e, fieldId) => {
    resizingField = fieldId
    resizeStartX = e.clientX
    resizeStartW = colWidth(fieldId)
    document.addEventListener('mousemove', onResizeMove)
    document.addEventListener('mouseup', stopResize)
    document.body.style.cursor = 'col-resize'
    document.body.style.userSelect = 'none'
  }
  const onResizeMove = e => {
    if (!resizingField) return
    colWidths.value = {
      ...colWidths.value,
      [resizingField]: Math.max(80, resizeStartW + e.clientX - resizeStartX),
    }
  }
  const stopResize = () => {
    resizingField = null
    document.removeEventListener('mousemove', onResizeMove)
    document.removeEventListener('mouseup', stopResize)
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }

  // ─── 冻结列 ───
  const frozenCols = ref(new Set())
  const isFrozen = fieldId => frozenCols.value.has(fieldId)
  const toggleFreezeCol = fieldId => {
    const s = new Set(frozenCols.value)
    s.has(fieldId) ? s.delete(fieldId) : s.add(fieldId)
    frozenCols.value = s
  }

  // ─── computed / helpers ───
  const filters = ref([])
  const sortField = ref(null)
  const sortOrder = ref('asc')
  const groupField = ref(null)
  const selectedRecords = ref([])
  const activeCell = ref(null)
  const editingCell = ref(null)

  // ── Canvas mode ───────────────────────────────────────────────────────────────
  const gridCanvasRef = ref(null)

  // GridCanvas needs Set-based selectedRecords and object-based columnWidthMap
  const selectedRecordsSet = computed(() => new Set(selectedRecords.value))
  const columnWidthMapObj = computed(() => {
    const map = {}
    visibleFields.value.forEach((f, i) => {
      if (colWidths.value?.[f.id]) map[i] = colWidths.value[f.id]
    })
    return map
  })

  // Comment count map (demo data - can be populated from API)
  const commentCountMap = ref({
    // Example: { 0: 3, 2: 1, 5: 12 } means row 0 has 3 comments, row 2 has 1, etc.
  })

  // Row controls configuration (matching Teable's pattern)
  const rowControls = ref([{ type: 'checkbox' }, { type: 'drag' }, { type: 'expand' }])

  function onCanvasCellClick({ rowIndex, colIndex }) {
    const field = visibleFields.value[colIndex]
    if (field) activeCell.value = { rowIdx: rowIndex, fieldId: field.id }
  }
  function onCanvasCellDblClick({ rowIndex, colIndex }) {
    const field = visibleFields.value[colIndex]
    if (field) startEdit(rowIndex, field.id)
  }
  function onCanvasHeaderClick({ colIndex }) {
    const field = visibleFields.value[colIndex]
    if (field) handleHeaderClick(field)
  }
  function onCanvasRowSelect({ rowIndex }) {
    const record = filteredRecords.value[rowIndex]
    if (record) toggleSelectRow(record.id, rowIndex)
  }
  function onCanvasColumnResize({ colIndex, width, field }) {
    if (field) colWidths.value = { ...colWidths.value, [field.id]: width }
  }
  function onCanvasCellEdit({ rowIndex, colIndex, value }) {
    const record = filteredRecords.value[rowIndex]
    const field = visibleFields.value[colIndex]
    if (record && field) updateCellValue(record.id, field.id, value)
  }
  const contextMenu = ref(null)
  const dragOverRow = ref(null)
  let dragSrcIdx = null

  const visibleFields = computed(() => fields.value.filter(f => !hiddenFields.value.has(f.id)))

  const filteredRecords = computed(() => {
    let rows = [...records.value]
    if (searchQuery.value) {
      const q = searchQuery.value.toLowerCase()
      rows = rows.filter(r =>
        visibleFields.value.some(f =>
          String(r.data?.[f.id] ?? '')
            .toLowerCase()
            .includes(q)
        )
      )
    }
    filters.value.forEach(({ fieldId, op, value }) => {
      rows = rows.filter(r => {
        const v = String(r.data?.[fieldId] ?? '')
        if (op === 'contains') return v.toLowerCase().includes(String(value).toLowerCase())
        if (op === 'equals') return v === String(value)
        if (op === 'not_empty') return v.trim() !== ''
        return true
      })
    })
    if (sortField.value) {
      rows.sort((a, b) => {
        const cmp = String(a.data?.[sortField.value] ?? '').localeCompare(
          String(b.data?.[sortField.value] ?? '')
        )
        return sortOrder.value === 'asc' ? cmp : -cmp
      })
    }
    return rows
  })

  const allSelected = computed(
    () =>
      filteredRecords.value.length > 0 &&
      filteredRecords.value.every(r => selectedRecords.value.includes(r.id))
  )

  const groupedRecords = computed(() => {
    if (!groupField.value) return null
    const groups = {}
    filteredRecords.value.forEach(r => {
      const key = String(r.data?.[groupField.value] ?? '(空)')
      if (!groups[key]) groups[key] = []
      groups[key].push(r)
    })
    return groups
  })

  const toggleSelectAll = () => {
    if (allSelected.value) selectedRecords.value = []
    else selectedRecords.value = filteredRecords.value.map(r => r.id)
  }
  const toggleSelectRow = id => {
    const i = selectedRecords.value.indexOf(id)
    if (i === -1) selectedRecords.value.push(id)
    else selectedRecords.value.splice(i, 1)
  }

  const onDragStart = idx => {
    dragSrcIdx = idx
  }
  const onDragOver = (e, idx) => {
    e.preventDefault()
    dragOverRow.value = idx
  }
  const onDrop = idx => {
    if (dragSrcIdx === null || dragSrcIdx === idx) {
      dragOverRow.value = null
      return
    }
    const arr = [...records.value]
    const [removed] = arr.splice(dragSrcIdx, 1)
    arr.splice(idx, 0, removed)
    records.value = arr
    dragSrcIdx = null
    dragOverRow.value = null
  }

  const activateCell = (rowIdx, fieldId) => {
    activeCell.value = { rowIdx, fieldId }
    editingCell.value = null
  }
  const startEdit = (rowIdx, fieldId) => {
    activeCell.value = { rowIdx, fieldId }
    editingCell.value = { rowIdx, fieldId }
  }
  const stopEdit = () => {
    editingCell.value = null
  }
  const isActive = (rowIdx, fieldId) =>
    activeCell.value?.rowIdx === rowIdx && activeCell.value?.fieldId === fieldId
  const isEditing = (rowIdx, fieldId) =>
    editingCell.value?.rowIdx === rowIdx && editingCell.value?.fieldId === fieldId

  const handleKeydown = e => {
    if (!activeCell.value) return
    const { rowIdx, fieldId } = activeCell.value
    const cols = visibleFields.value.map(f => f.id)
    const colIdx = cols.indexOf(fieldId)
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      activateCell(Math.min(rowIdx + 1, filteredRecords.value.length - 1), fieldId)
    } else if (e.key === 'ArrowUp') {
      e.preventDefault()
      activateCell(Math.max(rowIdx - 1, 0), fieldId)
    } else if (e.key === 'ArrowRight' || e.key === 'Tab') {
      e.preventDefault()
      activateCell(rowIdx, cols[Math.min(colIdx + 1, cols.length - 1)])
    } else if (e.key === 'ArrowLeft') {
      e.preventDefault()
      activateCell(rowIdx, cols[Math.max(colIdx - 1, 0)])
    } else if (e.key === 'Enter') {
      e.preventDefault()
      startEdit(rowIdx, fieldId)
    } else if (e.key === 'Escape') {
      stopEdit()
    }
  }

  const showColMenu = (e, field) => {
    contextMenu.value = { type: 'col', x: e.clientX, y: e.clientY, field }
  }
  const showRowMenu = (e, record, rowIdx) => {
    contextMenu.value = { type: 'row', x: e.clientX, y: e.clientY, record, rowIdx }
  }
  const closeContextMenu = () => {
    contextMenu.value = null
  }
  const handleHeaderClick = field => {
    if (sortField.value === field.id) sortOrder.value = sortOrder.value === 'asc' ? 'desc' : 'asc'
    else {
      sortField.value = field.id
      sortOrder.value = 'asc'
    }
  }

  const toggleSearch = () => {
    showSearch.value = !showSearch.value
    if (showSearch.value) setTimeout(() => searchInputRef.value?.focus(), 50)
  }

  const viewIcon = type =>
    ({
      table: 'fas fa-table',
      kanban: 'fas fa-columns',
      calendar: 'fas fa-calendar-alt',
      gallery: 'fas fa-th',
      gantt: 'fas fa-bars',
    })[type] || 'fas fa-table'

  const fieldIcon = type =>
    ({
      text: 'fas fa-font',
      number: 'fas fa-hashtag',
      select: 'fas fa-chevron-circle-down',
      multi_select: 'fas fa-tags',
      date: 'fas fa-calendar',
      checkbox: 'fas fa-check-square',
      url: 'fas fa-link',
      email: 'fas fa-envelope',
      phone: 'fas fa-phone',
      relation: 'fas fa-link',
      formula: 'fas fa-calculator',
      attachment: 'fas fa-paperclip',
    })[type] || 'fas fa-font'

  const addRecord = async () => {
    try {
      const rec = await smartTableApi.createRecord(table.value.id, { data: {} })
      records.value.push(rec.data || rec)
    } catch (e) {
      console.error(e)
    }
  }
  const editRecord = record => {
    editingRecord.value = record
    showRecordEditor.value = true
  }
  const saveRecord = async data => {
    try {
      if (data.id) {
        await smartTableApi.updateRecord(table.value.id, data.id, data)
        const i = records.value.findIndex(r => r.id === data.id)
        if (i !== -1) records.value[i] = { ...records.value[i], ...data }
      } else {
        const rec = await smartTableApi.createRecord(table.value.id, data)
        records.value.push(rec.data || rec)
      }
      showRecordEditor.value = false
    } catch (e) {
      console.error(e)
    }
  }
  const deleteRecord = async recordId => {
    if (!confirm('确认删除该记录？')) return
    try {
      await smartTableApi.deleteRecord(table.value.id, recordId)
      records.value = records.value.filter(r => r.id !== recordId)
    } catch (e) {
      console.error(e)
    }
  }
  const deleteSelectedRecords = async () => {
    if (!selectedRecords.value.length || !confirm('确认删除选中记录？')) return
    try {
      await Promise.all(
        selectedRecords.value.map(id => smartTableApi.deleteRecord(table.value.id, id))
      )
      records.value = records.value.filter(r => !selectedRecords.value.includes(r.id))
      selectedRecords.value = []
    } catch (e) {
      console.error(e)
    }
  }

  const switchTable = async t => {
    await loadTable(t.id)
  }
  const addTable = async () => {
    const name = prompt('新建数据表名称：')
    if (!name) return
    try {
      const res = await smartTableApi.createTable({ name, projectId: table.value.projectId })
      tableList.value.push(res.data || res)
      await loadTable((res.data || res).id)
    } catch (e) {
      console.error(e)
    }
  }
  const shareTable = () => {
    alert('共享功能开发中')
  }

  const switchView = view => {
    currentView.value = view
  }
  const createView = async data => {
    try {
      const res = await viewApi.createView(table.value.id, data)
      views.value.push(res.data || res)
      currentView.value = res.data || res
      showCreateView.value = false
    } catch (e) {
      console.error(e)
    }
  }

  const updateFields = newFields => {
    fields.value = newFields
  }

  const loadTable = async id => {
    try {
      const [tRes, fRes, rRes] = await Promise.all([
        smartTableApi.getTable(id),
        smartTableApi.getFields(id),
        smartTableApi.getRecords(id),
      ])
      table.value = tRes.data || tRes
      fields.value = fRes.data || fRes || []
      records.value = rRes.data || rRes || []
    } catch (e) {
      console.error(e)
    }
  }

  onMounted(async () => {
    await loadTable(props.tableId)
    try {
      const res = await smartTableApi.getTables(table.value.projectId)
      tableList.value = res.data || res || []
    } catch (e) {
      tableList.value = []
    }
  })
</script>

<style scoped>
  .st-root {
    display: flex;
    flex-direction: column;
    height: 100vh;
    background: #f5f6f7;
    font-family: -apple-system, 'PingFang SC', sans-serif;
    font-size: 13px;
    color: #1f2329;
    outline: none;
  }
  .st-topbar {
    height: 48px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 16px;
    background: #fff;
    border-bottom: 1px solid #e0e4ea;
    flex-shrink: 0;
  }
  .st-topbar-left {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  .st-topbar-icon {
    color: #3370ff;
    font-size: 16px;
  }
  .st-topbar-title {
    font-size: 15px;
    font-weight: 600;
  }
  .st-topbar-right {
    display: flex;
    gap: 8px;
  }
  .st-body {
    display: flex;
    flex: 1;
    overflow: hidden;
  }
  .st-sidebar {
    width: 200px;
    background: #fff;
    border-right: 1px solid #e0e4ea;
    display: flex;
    flex-direction: column;
    padding: 12px 0;
    flex-shrink: 0;
    overflow-y: auto;
  }
  .st-sidebar-label {
    font-size: 11px;
    color: #8f959e;
    font-weight: 500;
    padding: 0 16px 6px;
    text-transform: uppercase;
    letter-spacing: 0.5px;
  }
  .st-sidebar-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 6px 16px;
    cursor: pointer;
    color: #646a73;
    transition: background 0.15s;
  }
  .st-sidebar-item:hover {
    background: #f5f6f7;
  }
  .st-sidebar-item.active {
    background: #f0f4ff;
    color: #3370ff;
    font-weight: 500;
  }
  .st-sidebar-add {
    margin: 8px 12px 0;
    background: none;
    border: none;
    color: #3370ff;
    cursor: pointer;
    font-size: 13px;
    padding: 6px 8px;
    border-radius: 6px;
    text-align: left;
  }
  .st-sidebar-add:hover {
    background: #f0f4ff;
  }
  .st-content {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }
  .st-view-tabs {
    display: flex;
    align-items: center;
    background: #fff;
    border-bottom: 1px solid #e0e4ea;
    padding: 0 12px;
    height: 40px;
    flex-shrink: 0;
    overflow-x: auto;
    gap: 2px;
  }
  .st-tab {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 0 12px;
    height: 36px;
    cursor: pointer;
    color: #646a73;
    border-bottom: 2px solid transparent;
    white-space: nowrap;
    transition: all 0.15s;
    margin-bottom: -1px;
  }
  .st-tab:hover {
    color: #1f2329;
  }
  .st-tab.active {
    color: #3370ff;
    border-bottom-color: #3370ff;
    font-weight: 500;
  }
  .st-tab-add {
    background: none;
    border: none;
    color: #8f959e;
    cursor: pointer;
    width: 28px;
    height: 28px;
    border-radius: 6px;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .st-tab-add:hover {
    background: #f5f6f7;
    color: #3370ff;
  }
  .st-tab-spacer {
    flex: 1;
  }
  .st-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 16px;
    height: 44px;
    background: #fff;
    border-bottom: 1px solid #e0e4ea;
    flex-shrink: 0;
  }
  .st-toolbar-left,
  .st-toolbar-right {
    display: flex;
    align-items: center;
    gap: 4px;
  }
  .st-tool-btn {
    display: flex;
    align-items: center;
    gap: 6px;
    background: none;
    border: none;
    color: #646a73;
    cursor: pointer;
    padding: 5px 10px;
    border-radius: 6px;
    font-size: 13px;
    transition: all 0.15s;
    white-space: nowrap;
  }
  .st-tool-btn:hover {
    background: #f5f6f7;
    color: #1f2329;
  }
  .st-tool-btn.active {
    color: #3370ff;
    background: #f0f4ff;
  }
  .st-badge {
    background: #3370ff;
    color: #fff;
    border-radius: 10px;
    padding: 0 5px;
    font-size: 11px;
    min-width: 16px;
    text-align: center;
  }
  .st-btn {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    border-radius: 6px;
    font-size: 13px;
    padding: 5px 12px;
    cursor: pointer;
    border: none;
    transition: all 0.15s;
    white-space: nowrap;
  }
  .st-btn-primary {
    background: #3370ff;
    color: #fff;
  }
  .st-btn-primary:hover {
    background: #2b5fd9;
  }
  .st-btn-ghost {
    background: none;
    border: 1px solid #e0e4ea;
    color: #646a73;
  }
  .st-btn-ghost:hover {
    background: #f5f6f7;
    color: #1f2329;
  }
  .st-btn-icon {
    padding: 5px 8px;
  }
  .st-btn-close {
    background: none;
    border: none;
    color: #8f959e;
    cursor: pointer;
    padding: 4px;
    border-radius: 6px;
  }
  .st-btn-close:hover {
    background: #f5f6f7;
    color: #1f2329;
  }
  .st-search-bar {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 6px 16px;
    background: #fff;
    border-bottom: 1px solid #e0e4ea;
  }
  .st-search-input {
    flex: 1;
    border: 1px solid #e0e4ea;
    border-radius: 6px;
    padding: 5px 10px;
    font-size: 13px;
    outline: none;
  }
  .st-search-input:focus {
    border-color: #3370ff;
  }
  .st-main {
    flex: 1;
    overflow: auto;
    position: relative;
  }
  .st-table-wrap {
    overflow: auto;
    height: 100%;
  }
  .st-canvas-wrap {
    position: relative;
    height: 100%;
    overflow: hidden;
  }
  .st-grid {
    border-collapse: collapse;
    min-width: 100%;
  }
  .st-grid thead {
    position: sticky;
    top: 0;
    z-index: 10;
    background: #f5f6f7;
  }
  .st-grid th {
    background: #f5f6f7;
    border-right: 1px solid #e0e4ea;
    border-bottom: 1px solid #e0e4ea;
    padding: 0;
    white-space: nowrap;
    user-select: none;
    position: relative;
  }
  .st-grid th.frozen {
    position: sticky;
    z-index: 11;
    box-shadow: 2px 0 4px rgba(0, 0, 0, 0.06);
  }
  .st-th-inner {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 0 12px;
    height: 36px;
    cursor: pointer;
  }
  .st-th-inner:hover {
    background: #ebedf0;
  }
  .st-field-icon {
    color: #8f959e;
    font-size: 12px;
  }
  .st-sort-indicator {
    color: #3370ff;
    font-size: 11px;
    margin-left: auto;
  }
  .st-col-resize {
    width: 4px;
    cursor: col-resize;
    height: 100%;
    position: absolute;
    right: 0;
    top: 0;
    background: transparent;
  }
  .st-col-resize:hover {
    background: #3370ff;
  }
  .st-row {
    transition: background 0.1s;
  }
  .st-row.is-selected {
    background: #f0f4ff;
  }
  .st-row.is-drag-over {
    border-top: 2px solid #3370ff;
  }
  .st-row-num {
    width: 40px;
    min-width: 40px;
    text-align: center;
    color: #8f959e;
    font-size: 12px;
    background: #f5f6f7;
    border-right: 1px solid #e0e4ea;
  }
  .st-checkbox-th,
  .st-checkbox-td {
    width: 36px;
    min-width: 36px;
    text-align: center;
    border-right: 1px solid #e0e4ea;
  }
  .st-td-inner {
    display: flex;
    align-items: center;
    height: 34px;
    padding: 0 10px;
    font-size: 13px;
    color: #1f2329;
    overflow: hidden;
  }
  .st-td-inner.active {
    outline: 2px solid #3370ff;
    outline-offset: -2px;
  }
  .st-td-inner.editing {
    padding: 0;
  }
  .st-td-inner input {
    width: 100%;
    height: 100%;
    border: none;
    outline: none;
    padding: 0 10px;
    font-size: 13px;
    color: #1f2329;
    background: #fff;
  }
  .st-add-row {
    display: flex;
    align-items: center;
    gap: 6px;
    height: 34px;
    padding: 0 14px;
    color: #646a73;
    font-size: 13px;
    cursor: pointer;
    border-bottom: 1px solid #e0e4ea;
    width: 100%;
    background: #fff;
    border-right: none;
    border-left: none;
    border-top: none;
    text-align: left;
  }
  .st-add-row:hover {
    background: #f5f6f7;
    color: #3370ff;
  }
  .st-add-col-th {
    width: 40px;
    min-width: 40px;
    text-align: center;
    color: #8f959e;
    cursor: pointer;
  }
  .st-add-col-th:hover {
    color: #3370ff;
    background: #f0f4ff;
  }
  .st-row-drag {
    cursor: grab;
    color: #c0c4cc;
    font-size: 12px;
    padding: 0 4px;
  }
  .st-row-drag:active {
    cursor: grabbing;
  }
</style>
