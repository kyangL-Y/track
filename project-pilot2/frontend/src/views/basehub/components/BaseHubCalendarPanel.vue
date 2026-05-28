<template>
  <section class="basehub-card basehub-calendar-card">
    <div class="basehub-section-header">
      <div>
        <strong>{{ currentTable?.name || 'Calendar 视图' }}</strong>
        <p>按日期字段把记录投影到月历中，未设置日期的记录会留在未排期区。</p>
        <div v-if="hasViewState" class="view-state-row">
          <span v-if="viewState.filters?.length" class="view-state-chip">
            筛选 {{ viewState.filters.length }}
          </span>
          <span v-if="viewState.sorts?.length" class="view-state-chip">
            排序 {{ viewState.sorts.length }}
          </span>
          <span v-if="viewState.calendarFieldName" class="view-state-chip">
            日期 {{ viewState.calendarFieldName }}
          </span>
          <span v-if="unscheduledRows.length" class="view-state-chip muted">
            未排期 {{ unscheduledRows.length }}
          </span>
        </div>
      </div>
      <span>{{ scheduledRows }} / {{ totalRows }} events</span>
    </div>

    <div v-if="loading" class="basehub-state">正在加载工作区数据…</div>
    <div v-else-if="error" class="basehub-state error">{{ error }}</div>
    <div v-else-if="!currentBase" class="basehub-state">
      创建或选择一个 Base 后即可进入新工作区。
    </div>
    <div v-else-if="!viewState?.calendarFieldId" class="basehub-state">
      当前 Calendar 视图还没有设置日期字段，请先在视图配置里选择一个日期字段。
    </div>
    <div v-else class="basehub-calendar-workspace">
      <div class="calendar-main">
        <div v-if="unscheduledRows.length" class="calendar-side-strip">
          <div class="calendar-side-header">
            <div>
              <strong>未排期记录</strong>
              <p>这些记录还没有填写 {{ viewState.calendarFieldName || '日期字段' }}</p>
            </div>
            <span>{{ unscheduledRows.length }}</span>
          </div>
          <div class="unscheduled-list">
            <button
              v-for="row in unscheduledRows"
              :key="row.id"
              type="button"
              class="unscheduled-item"
              :class="{ 'is-active': Number(activeRecordId) === Number(row.id) }"
              @click="emit('select-record', row.id)"
            >
              <strong>{{ row.displayValue || `记录 #${row.id}` }}</strong>
              <span>#{{ row.id }}</span>
            </button>
          </div>
        </div>

        <div class="calendar-board">
          <FullCalendar class="basehub-fullcalendar" :options="calendarOptions" />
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
  import { computed } from 'vue'
  import FullCalendar from '@fullcalendar/vue3'
  import dayGridPlugin from '@fullcalendar/daygrid'
  import interactionPlugin from '@fullcalendar/interaction'
  import BaseHubRecordCommentPanel from './BaseHubRecordCommentPanel.vue'

  const props = defineProps({
    fields: {
      type: Array,
      default: () => [],
    },
    rows: {
      type: Array,
      default: () => [],
    },
    events: {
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
    canEdit: {
      type: Boolean,
      default: false,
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
    'select-record',
    'update-record',
    'add-comment',
    'reply-comment',
    'delete-comment',
  ])

  const totalRows = computed(() => Number(props.viewState?.totalRows ?? props.rows.length))
  const scheduledRows = computed(() =>
    Number(props.viewState?.scheduledRows ?? props.events.length)
  )
  const unscheduledRows = computed(() => props.viewState?.unscheduledRows || [])
  const hasViewState = computed(() =>
    Boolean(
      props.viewState?.filters?.length ||
      props.viewState?.sorts?.length ||
      props.viewState?.calendarFieldName ||
      unscheduledRows.value.length
    )
  )
  const calendarOptions = computed(() => ({
    plugins: [dayGridPlugin, interactionPlugin],
    initialView: 'dayGridMonth',
    height: 'auto',
    fixedWeekCount: false,
    dayMaxEvents: 3,
    headerToolbar: {
      left: 'prev,next today',
      center: 'title',
      right: '',
    },
    buttonText: {
      today: '今天',
    },
    events: props.events,
    eventClick(info) {
      emit('select-record', Number(info.event.extendedProps?.rowId || info.event.id))
    },
    eventClassNames(info) {
      return Number(info.event.id) === Number(props.activeRecordId) ? ['is-active-event'] : []
    },
  }))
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

  .basehub-section-header,
  .calendar-side-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }

  .basehub-section-header {
    margin-bottom: 12px;
  }

  .basehub-section-header strong,
  .calendar-side-header strong {
    color: #0f172a;
    font-size: 14px;
  }

  .basehub-section-header p,
  .calendar-side-header p {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .basehub-section-header > span,
  .calendar-side-header > span {
    color: #64748b;
    font-size: 12px;
  }

  .view-state-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 8px;
  }

  .view-state-chip {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    background: rgba(37, 99, 235, 0.12);
    color: #1d4ed8;
    font-size: 11px;
    font-weight: 700;
    padding: 4px 8px;
  }

  .view-state-chip.muted {
    background: rgba(226, 232, 240, 0.92);
    color: #475569;
  }

  .basehub-state {
    color: #64748b;
    font-size: 13px;
    padding: 24px 0;
    text-align: center;
  }

  .basehub-state.error {
    color: #b91c1c;
  }

  .basehub-calendar-workspace {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 360px;
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 18px;
    overflow: hidden;
    background: rgba(248, 250, 252, 0.72);
  }

  .calendar-main {
    display: flex;
    flex-direction: column;
    gap: 12px;
    min-width: 0;
    padding: 16px;
  }

  .calendar-side-strip {
    display: flex;
    flex-direction: column;
    gap: 10px;
    border: 1px solid rgba(226, 232, 240, 0.92);
    border-radius: 16px;
    background: rgba(255, 255, 255, 0.88);
    padding: 12px 14px;
  }

  .unscheduled-list {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .unscheduled-item {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    border: 1px solid rgba(191, 219, 254, 0.7);
    border-radius: 999px;
    background: rgba(239, 246, 255, 0.78);
    color: #1e3a8a;
    cursor: pointer;
    font: inherit;
    padding: 8px 12px;
  }

  .unscheduled-item.is-active {
    border-color: rgba(37, 99, 235, 0.42);
    background: #dbeafe;
  }

  .unscheduled-item strong,
  .unscheduled-item span {
    font-size: 12px;
  }

  .calendar-board {
    min-width: 0;
    border: 1px solid rgba(226, 232, 240, 0.92);
    border-radius: 18px;
    background: #fff;
    overflow: hidden;
  }

  .basehub-fullcalendar {
    padding: 12px;
  }

  :deep(.fc .fc-toolbar.fc-header-toolbar) {
    margin-bottom: 12px;
  }

  :deep(.fc .fc-button) {
    border: none;
    border-radius: 12px;
    background: #e2e8f0;
    box-shadow: none;
    color: #0f172a;
    text-transform: none;
  }

  :deep(.fc .fc-button-primary:not(:disabled).fc-button-active),
  :deep(.fc .fc-button-primary:not(:disabled):active) {
    background: #dbeafe;
    color: #1d4ed8;
  }

  :deep(.fc .fc-daygrid-day.fc-day-today) {
    background: rgba(219, 234, 254, 0.35);
  }

  :deep(.fc .fc-event) {
    border: none;
    border-radius: 10px;
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    color: #fff;
    cursor: pointer;
    padding: 1px 2px;
  }

  :deep(.fc .fc-event.is-active-event) {
    box-shadow: 0 0 0 2px rgba(15, 23, 42, 0.12);
    transform: translateY(-1px);
  }

  @media (max-width: 1100px) {
    .basehub-calendar-workspace {
      grid-template-columns: 1fr;
    }

    .calendar-main {
      padding-bottom: 0;
    }
  }
</style>
