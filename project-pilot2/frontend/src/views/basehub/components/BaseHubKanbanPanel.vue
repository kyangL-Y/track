<template>
  <section class="basehub-card basehub-kanban-card">
    <div class="basehub-section-header">
      <div>
        <strong>{{ currentTable?.name || 'Kanban 视图' }}</strong>
        <p>按单选状态字段组织泳道，支持基础拖拽改状态。</p>
        <div v-if="hasViewState" class="view-state-row">
          <span v-if="viewState.filters?.length" class="view-state-chip">
            筛选 {{ viewState.filters.length }}
          </span>
          <span v-if="viewState.sorts?.length" class="view-state-chip">
            排序 {{ viewState.sorts.length }}
          </span>
          <span v-if="viewState.kanbanFieldName" class="view-state-chip">
            泳道 {{ viewState.kanbanFieldName }}
          </span>
        </div>
      </div>
      <span>{{ rows.length }} / {{ totalRows }} cards</span>
    </div>

    <div v-if="loading" class="basehub-state">正在加载工作区数据…</div>
    <div v-else-if="error" class="basehub-state error">{{ error }}</div>
    <div v-else-if="!currentBase" class="basehub-state">
      创建或选择一个 Base 后即可进入新工作区。
    </div>
    <div v-else-if="!viewState?.kanbanFieldId" class="basehub-state">
      当前 Kanban 视图还没有设置泳道字段，请先在视图配置里选择一个单选字段。
    </div>
    <div v-else class="basehub-kanban-workspace">
      <div class="kanban-lane-strip">
        <article
          v-for="lane in lanes"
          :key="lane.key"
          class="kanban-lane"
          :class="{ 'is-drop-target': hoverLaneKey === lane.key && canEdit }"
          @dragover.prevent="handleDragOver(lane)"
          @dragleave="handleDragLeave(lane)"
          @drop.prevent="handleDrop(lane)"
        >
          <header class="kanban-lane-header">
            <div>
              <strong>{{ lane.label }}</strong>
              <p>{{ viewState.kanbanFieldName }}</p>
            </div>
            <span>{{ lane.count }}</span>
          </header>

          <div v-if="!lane.rows.length" class="kanban-lane-empty">
            {{ canEdit ? '拖拽卡片到这里' : '这个泳道还没有卡片' }}
          </div>

          <div v-else class="kanban-card-list">
            <button
              v-for="row in lane.rows"
              :key="row.id"
              type="button"
              class="kanban-card"
              :class="{
                'is-active': Number(activeRecordId) === Number(row.id),
                'is-dragging': draggingRecordId === row.id,
              }"
              :draggable="canEdit"
              @click="$emit('select-record', row.id)"
              @dragstart="handleDragStart(row)"
              @dragend="handleDragEnd"
            >
              <div class="kanban-card-top">
                <strong>
                  {{ row.displayValue || row.values[primaryField?.id] || `记录 #${row.id}` }}
                </strong>
                <span>#{{ row.id }}</span>
              </div>

              <div v-if="getCardSummaryItems(row).length" class="kanban-card-meta">
                <div
                  v-for="item in getCardSummaryItems(row)"
                  :key="`${row.id}-${item.fieldId}`"
                  class="kanban-card-meta-row"
                >
                  <span>{{ item.label }}</span>
                  <strong>{{ item.value }}</strong>
                </div>
              </div>

              <div class="kanban-card-footer">
                <span v-if="getCommentSummary(row.id).mentionCount" class="summary-pill mention">
                  @{{ getCommentSummary(row.id).mentionCount }}
                </span>
                <span v-if="getCommentSummary(row.id).unreadCount" class="summary-pill unread">
                  {{ getCommentSummary(row.id).unreadCount }}
                </span>
                <span
                  v-if="
                    !getCommentSummary(row.id).mentionCount &&
                    !getCommentSummary(row.id).unreadCount
                  "
                  class="summary-muted"
                >
                  点击查看评论
                </span>
              </div>
            </button>
          </div>
        </article>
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
        @update-record="emit('move-record', $event)"
        @add-comment="emit('add-comment', $event)"
        @reply-comment="emit('reply-comment', $event)"
        @delete-comment="emit('delete-comment', $event)"
      />
    </div>
  </section>
</template>

<script setup>
  import { computed, ref } from 'vue'
  import { getPrimaryField } from '@/views/basehub/utils'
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
    lanes: {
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
    'move-record',
    'add-comment',
    'reply-comment',
    'delete-comment',
  ])

  const draggingRecordId = ref(null)
  const hoverLaneKey = ref('')

  const primaryField = computed(() => getPrimaryField(props.fields))
  const totalRows = computed(() => Number(props.viewState?.totalRows ?? props.rows.length))
  const hasViewState = computed(() =>
    Boolean(
      props.viewState?.filters?.length ||
      props.viewState?.sorts?.length ||
      props.viewState?.kanbanFieldName
    )
  )
  const summaryFields = computed(() =>
    props.fields
      .filter(
        field =>
          Number(field.id) !== Number(primaryField.value?.id) &&
          Number(field.id) !== Number(props.viewState?.kanbanFieldId) &&
          field.fieldType !== 'formula'
      )
      .slice(0, 3)
  )

  function getCardSummaryItems(row) {
    return summaryFields.value
      .map(field => ({
        fieldId: field.id,
        label: field.name,
        value: row?.values?.[field.id] || '',
      }))
      .filter(item => item.value)
  }

  function getCommentSummary(recordId) {
    return props.commentSummary?.[recordId] || props.commentSummary?.[String(recordId)] || {}
  }

  function handleDragStart(row) {
    if (!props.canEdit) return
    draggingRecordId.value = row.id
  }

  function handleDragEnd() {
    draggingRecordId.value = null
    hoverLaneKey.value = ''
  }

  function handleDragOver(lane) {
    if (!props.canEdit || !draggingRecordId.value) return
    hoverLaneKey.value = lane.key
  }

  function handleDragLeave(lane) {
    if (hoverLaneKey.value === lane.key) {
      hoverLaneKey.value = ''
    }
  }

  function handleDrop(lane) {
    if (!props.canEdit || !draggingRecordId.value || !props.viewState?.kanbanFieldKey) {
      handleDragEnd()
      return
    }

    const record = props.rows.find(item => Number(item.id) === Number(draggingRecordId.value))
    if (!record) {
      handleDragEnd()
      return
    }

    const currentValue = String(record?.values?.[props.viewState.kanbanFieldId] ?? '')
    if (currentValue === String(lane.value ?? '')) {
      handleDragEnd()
      return
    }

    emit('move-record', {
      recordId: record.id,
      values: {
        [props.viewState.kanbanFieldKey]: lane.value,
      },
    })
    handleDragEnd()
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

  .basehub-section-header p {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .basehub-section-header > span,
  .summary-muted {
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
    background: rgba(250, 204, 21, 0.18);
    color: #a16207;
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

  .basehub-kanban-workspace {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 360px;
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 18px;
    overflow: hidden;
    background: rgba(248, 250, 252, 0.72);
  }

  .kanban-lane-strip {
    display: grid;
    grid-auto-flow: column;
    grid-auto-columns: minmax(260px, 1fr);
    gap: 14px;
    min-width: 0;
    overflow-x: auto;
    padding: 16px;
  }

  .kanban-lane {
    display: flex;
    flex-direction: column;
    gap: 12px;
    min-height: 420px;
    border: 1px solid rgba(191, 219, 254, 0.55);
    border-radius: 18px;
    background: linear-gradient(
      180deg,
      rgba(239, 246, 255, 0.9) 0%,
      rgba(255, 255, 255, 0.98) 100%
    );
    padding: 12px;
    transition:
      border-color 0.18s ease,
      box-shadow 0.18s ease,
      transform 0.18s ease;
  }

  .kanban-lane.is-drop-target {
    border-color: rgba(37, 99, 235, 0.45);
    box-shadow: inset 0 0 0 1px rgba(37, 99, 235, 0.18);
    transform: translateY(-2px);
  }

  .kanban-lane-header,
  .kanban-card-top,
  .kanban-card-footer,
  .kanban-card-meta-row {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
  }

  .kanban-lane-header strong,
  .kanban-card-top strong,
  .kanban-card-meta-row strong {
    color: #0f172a;
  }

  .kanban-lane-header strong {
    font-size: 13px;
  }

  .kanban-lane-header p,
  .kanban-card-top span,
  .kanban-card-meta-row span {
    margin: 4px 0 0;
    color: #64748b;
    font-size: 11px;
  }

  .kanban-lane-header > span {
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.92);
    color: #1d4ed8;
    font-size: 11px;
    font-weight: 700;
    padding: 5px 9px;
  }

  .kanban-card-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .kanban-lane-empty {
    display: flex;
    align-items: center;
    justify-content: center;
    min-height: 120px;
    border: 1px dashed rgba(148, 163, 184, 0.5);
    border-radius: 14px;
    background: rgba(255, 255, 255, 0.72);
    color: #64748b;
    font-size: 12px;
    text-align: center;
    padding: 12px;
  }

  .kanban-card {
    display: flex;
    flex-direction: column;
    gap: 12px;
    width: 100%;
    border: 1px solid rgba(226, 232, 240, 0.92);
    border-radius: 16px;
    background: #fff;
    box-shadow: 0 12px 24px -22px rgba(15, 23, 42, 0.55);
    cursor: pointer;
    padding: 12px 14px;
    text-align: left;
  }

  .kanban-card.is-active {
    border-color: rgba(37, 99, 235, 0.35);
    background: #eff6ff;
  }

  .kanban-card.is-dragging {
    opacity: 0.5;
  }

  .kanban-card-meta {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  @media (max-width: 1100px) {
    .basehub-kanban-workspace {
      grid-template-columns: 1fr;
    }
  }
</style>
