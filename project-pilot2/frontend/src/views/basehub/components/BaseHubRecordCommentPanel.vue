<template>
  <aside class="comment-panel">
    <div class="comment-panel-header">
      <div>
        <strong>记录详情</strong>
        <p v-if="activeRow">当前记录：{{ activeRow.displayValue || `记录 #${activeRow.id}` }}</p>
        <p v-else>选择一条记录后，可在这里查看详情并发送评论。</p>
      </div>
      <span>{{ threads.length }}</span>
    </div>

    <div v-if="!activeRow" class="comment-empty">点击表格中的任意记录，打开右侧评论线程。</div>

    <template v-else>
      <section class="detail-card">
        <div class="detail-card-header">
          <strong>字段详情</strong>
          <button
            v-if="canEdit && editableFields.length"
            class="comment-primary inline"
            type="button"
            :disabled="saving"
            @click="submitDetail"
          >
            {{ saving ? '保存中...' : '保存记录' }}
          </button>
        </div>

        <div class="detail-field-list">
          <label v-for="field in editableFields" :key="field.id" class="detail-field">
            <span>{{ field.name }}</span>

            <div v-if="!canEdit" class="detail-readonly-value">
              {{ getReadonlyFieldValue(field) }}
            </div>

            <select
              v-else-if="field.fieldType === 'select'"
              v-model="detailForm[field.fieldKey]"
              class="detail-input"
              :disabled="saving || !canEdit"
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
              v-model="detailForm[field.fieldKey]"
              class="detail-input"
              multiple
              :disabled="saving || !canEdit"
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
              v-model="detailForm[field.fieldKey]"
              class="detail-input"
              multiple
              :disabled="saving || !canEdit"
            >
              <option
                v-for="option in relationOptionsMap[field.id] || []"
                :key="option.recordId"
                :value="String(option.recordId)"
              >
                {{ option.label }}
              </option>
            </select>

            <label v-else-if="field.fieldType === 'checkbox'" class="detail-checkbox">
              <input
                v-model="detailForm[field.fieldKey]"
                type="checkbox"
                :disabled="saving || !canEdit"
              />
              <span>{{ detailForm[field.fieldKey] ? '已勾选' : '未勾选' }}</span>
            </label>

            <FileUpload
              v-else-if="field.fieldType === 'attachment'"
              v-model="detailForm[field.fieldKey]"
              entity-type="basehub"
              :entity-id="activeRow?.id || 0"
              :hint="`最多 ${getAttachmentMaxCount(field)} 个文件`"
              :accept="getAttachmentAccept(field)"
              :multiple="true"
            />

            <textarea
              v-else-if="field.fieldType === 'text'"
              v-model="detailForm[field.fieldKey]"
              class="detail-input detail-textarea"
              rows="2"
              :disabled="saving || !canEdit"
            ></textarea>

            <input
              v-else
              v-model="detailForm[field.fieldKey]"
              class="detail-input"
              :type="
                field.fieldType === 'number'
                  ? 'number'
                  : field.fieldType === 'date'
                    ? 'date'
                    : 'text'
              "
              :disabled="saving || !canEdit"
            />
          </label>
        </div>

        <div v-if="readonlyFields.length" class="readonly-block">
          <strong>系统字段</strong>
          <div class="readonly-list">
            <div v-for="field in readonlyFields" :key="field.id" class="readonly-item">
              <span>{{ field.name }}</span>
              <strong>{{ activeRow.values?.[field.id] || '—' }}</strong>
            </div>
          </div>
        </div>
      </section>

      <div class="comment-panel-divider"></div>

      <div class="comment-panel-header secondary">
        <div>
          <strong>记录评论</strong>
          <p>围绕当前记录进行讨论与回复。</p>
        </div>
        <span>{{ threads.length }}</span>
      </div>

      <form v-if="canComment" class="comment-editor" @submit.prevent="submitComment">
        <textarea
          v-model.trim="newComment"
          class="comment-textarea"
          rows="3"
          placeholder="输入评论，可使用 @昵称 或 @用户名 提及成员"
          :disabled="saving"
        ></textarea>
        <button class="comment-primary" type="submit" :disabled="saving || !newComment">
          {{ saving ? '提交中...' : '发表评论' }}
        </button>
      </form>

      <div v-if="commentsLoading" class="comment-empty">评论加载中...</div>
      <div v-else-if="!threads.length" class="comment-empty">还没有评论，先发表第一条讨论。</div>

      <div v-else class="comment-thread-list">
        <article v-for="comment in threads" :key="comment.id" class="comment-card">
          <div class="comment-meta">
            <div>
              <strong>{{ displayUser(comment) }}</strong>
              <span>{{ formatTime(comment.createdAt) }}</span>
            </div>
            <div class="comment-actions">
              <button
                v-if="canComment"
                class="comment-link"
                type="button"
                @click="startReply(comment)"
              >
                回复
              </button>
              <button
                v-if="canDelete(comment)"
                class="comment-link danger"
                type="button"
                @click="$emit('delete-comment', comment)"
              >
                删除
              </button>
            </div>
          </div>
          <div class="comment-flags">
            <span v-if="comment.mentioned" class="comment-flag mention">@我</span>
            <span v-if="comment.read === false" class="comment-flag unread">未读</span>
          </div>
          <p class="comment-content" v-html="renderCommentContent(comment)"></p>

          <form
            v-if="replyTargetId === comment.id && canComment"
            class="reply-editor"
            @submit.prevent="submitReply(comment.id)"
          >
            <textarea
              v-model.trim="replyContent"
              class="comment-textarea"
              rows="2"
              placeholder="回复评论，可使用 @昵称 或 @用户名 提及成员"
              :disabled="saving"
            ></textarea>
            <div class="reply-actions">
              <button class="comment-link" type="button" @click="cancelReply">取消</button>
              <button
                class="comment-primary inline"
                type="submit"
                :disabled="saving || !replyContent"
              >
                发送回复
              </button>
            </div>
          </form>

          <div v-if="comment.replies?.length" class="reply-list">
            <article v-for="reply in comment.replies" :key="reply.id" class="reply-card">
              <div class="comment-meta">
                <div>
                  <strong>{{ displayUser(reply) }}</strong>
                  <span>{{ formatTime(reply.createdAt) }}</span>
                </div>
                <button
                  v-if="canDelete(reply)"
                  class="comment-link danger"
                  type="button"
                  @click="$emit('delete-comment', reply)"
                >
                  删除
                </button>
              </div>
              <div class="comment-flags">
                <span v-if="reply.mentioned" class="comment-flag mention">@我</span>
                <span v-if="reply.read === false" class="comment-flag unread">未读</span>
              </div>
              <p class="comment-content" v-html="renderCommentContent(reply)"></p>
            </article>
          </div>
        </article>
      </div>
    </template>
  </aside>
</template>

<script setup>
  import { computed, reactive, ref, watch } from 'vue'
  import { getCurrentUserId } from '@/views/knowledge/utils'
  import FileUpload from '@/components/common/FileUpload.vue'
  import { isEditableField, isReadonlyFieldType } from '@/views/basehub/fieldMeta'
  import {
    buildCommentThreads,
    extractMentionUserIds,
    getFieldConfig,
    highlightCommentMentions,
  } from '@/views/basehub/utils'

  const props = defineProps({
    activeRow: {
      type: Object,
      default: null,
    },
    comments: {
      type: Array,
      default: () => [],
    },
    commentsLoading: {
      type: Boolean,
      default: false,
    },
    fields: {
      type: Array,
      default: () => [],
    },
    relationOptionsMap: {
      type: Object,
      default: () => ({}),
    },
    canEdit: {
      type: Boolean,
      default: false,
    },
    saving: {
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
    members: {
      type: Array,
      default: () => [],
    },
  })

  const emit = defineEmits(['add-comment', 'reply-comment', 'delete-comment', 'update-record'])

  const newComment = ref('')
  const replyTargetId = ref(null)
  const replyContent = ref('')
  const detailForm = reactive({})
  const currentUserId = getCurrentUserId()
  const threads = computed(() => buildCommentThreads(props.comments))
  const editableFields = computed(() => props.fields.filter(field => isEditableField(field)))
  const readonlyFields = computed(() =>
    props.fields.filter(field => isReadonlyFieldType(field.fieldType))
  )

  watch(
    () => [
      props.activeRow?.id,
      editableFields.value.map(field => `${field.id}:${field.fieldType}`).join('|'),
    ],
    () => {
      resetDetailForm()
    },
    { immediate: true }
  )

  function displayUser(comment) {
    return comment.nickname || comment.username || `用户 #${comment.userId}`
  }

  function formatTime(value) {
    return value ? new Date(value).toLocaleString() : ''
  }

  function startReply(comment) {
    replyTargetId.value = comment.id
    replyContent.value = ''
  }

  function cancelReply() {
    replyTargetId.value = null
    replyContent.value = ''
  }

  function submitComment() {
    if (!newComment.value) return
    emit('add-comment', {
      content: newComment.value,
      mentions: extractMentionUserIds(newComment.value, props.members),
    })
    newComment.value = ''
  }

  function submitReply(commentId) {
    if (!replyContent.value) return
    emit('reply-comment', {
      commentId,
      payload: {
        content: replyContent.value,
        mentions: extractMentionUserIds(replyContent.value, props.members),
      },
    })
    cancelReply()
  }

  function getSelectOptions(field) {
    return getFieldConfig(field).select?.options || []
  }

  function getReadonlyFieldValue(field) {
    const value = props.activeRow?.values?.[field.id]
    return value == null || value === '' ? '—' : value
  }

  function getAttachmentMaxCount(field) {
    return Math.max(1, Number(getFieldConfig(field).attachment?.maxCount) || 5)
  }

  function getAttachmentAccept(field) {
    return getFieldConfig(field).attachment?.accept || ''
  }

  function resetDetailForm() {
    Object.keys(detailForm).forEach(key => {
      delete detailForm[key]
    })
    editableFields.value.forEach(field => {
      detailForm[field.fieldKey] = resolveFieldInitialValue(field)
    })
  }

  function resolveFieldInitialValue(field) {
    const cell = props.activeRow?.raw?.cells?.find(
      item => Number(item.fieldId) === Number(field.id)
    )
    if (
      field.fieldType === 'relation' ||
      field.fieldType === 'attachment' ||
      field.fieldType === 'multi_select'
    ) {
      if (!cell?.valueJson) return []
      try {
        const parsed = JSON.parse(cell.valueJson)
        if (field.fieldType === 'relation') {
          return Array.isArray(parsed)
            ? parsed.map(item => String(item.recordId)).filter(Boolean)
            : []
        }
        if (field.fieldType === 'multi_select') {
          return Array.isArray(parsed)
            ? parsed.map(item => String(item?.value ?? item?.label ?? '')).filter(Boolean)
            : []
        }
        return Array.isArray(parsed) ? parsed : []
      } catch {
        return []
      }
    }
    if (field.fieldType === 'checkbox') {
      return cell?.valueText === 'true' || cell?.valueText === '1'
    }
    return cell?.valueText ?? ''
  }

  function submitDetail() {
    if (!props.activeRow?.id || !props.canEdit) return
    const payload = {}
    editableFields.value.forEach(field => {
      const currentValue = detailForm[field.fieldKey]
      if (field.fieldType === 'relation') {
        const options = props.relationOptionsMap[field.id] || []
        payload[field.fieldKey] =
          Array.isArray(currentValue) && currentValue.length
            ? currentValue
                .map(selectedId =>
                  options.find(option => String(option.recordId) === String(selectedId))
                )
                .filter(Boolean)
                .map(option => ({ recordId: option.recordId, label: option.label }))
            : ''
        return
      }
      if (field.fieldType === 'multi_select') {
        const options = getSelectOptions(field)
        payload[field.fieldKey] =
          Array.isArray(currentValue) && currentValue.length
            ? currentValue
                .map(selectedValue =>
                  options.find(option => String(option.value) === String(selectedValue))
                )
                .filter(Boolean)
                .map(option => ({ value: option.value, label: option.label }))
            : ''
        return
      }
      if (field.fieldType === 'attachment') {
        payload[field.fieldKey] =
          Array.isArray(currentValue) && currentValue.length ? currentValue : ''
        return
      }
      if (field.fieldType === 'number') {
        payload[field.fieldKey] = currentValue === '' ? '' : Number(currentValue)
        return
      }
      payload[field.fieldKey] = currentValue
    })
    emit('update-record', {
      recordId: props.activeRow.id,
      values: payload,
    })
  }

  function canDelete(comment) {
    return props.canManageMembers || Number(comment.userId) === Number(currentUserId)
  }

  function renderCommentContent(comment) {
    return highlightCommentMentions(comment?.content || '')
  }
</script>

<style scoped>
  .comment-panel {
    display: flex;
    flex-direction: column;
    gap: 12px;
    min-width: 320px;
    max-width: 360px;
    border-left: 1px solid rgba(226, 232, 240, 0.9);
    background: linear-gradient(
      180deg,
      rgba(248, 250, 252, 0.96) 0%,
      rgba(255, 255, 255, 0.98) 100%
    );
    padding: 16px;
  }

  .comment-panel-header,
  .comment-meta,
  .reply-actions {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
  }

  .comment-panel-header strong,
  .comment-meta strong {
    color: #0f172a;
    font-size: 14px;
  }

  .comment-panel-header p,
  .comment-meta span,
  .comment-empty {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .comment-panel-header > span {
    color: #64748b;
    font-size: 12px;
  }

  .comment-editor,
  .reply-editor,
  .comment-thread-list,
  .reply-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .comment-empty {
    border: 1px dashed rgba(148, 163, 184, 0.5);
    border-radius: 16px;
    background: rgba(255, 255, 255, 0.72);
    padding: 18px 16px;
  }

  .comment-card,
  .reply-card {
    border: 1px solid rgba(226, 232, 240, 0.9);
    border-radius: 16px;
    background: #fff;
    padding: 12px 14px;
  }

  .reply-list {
    margin-top: 10px;
    padding-left: 14px;
    border-left: 2px solid rgba(191, 219, 254, 0.9);
  }

  .comment-content {
    margin: 8px 0 0;
    color: #334155;
    font-size: 13px;
    line-height: 1.6;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .comment-flags {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 8px;
  }

  .comment-flag {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 700;
    padding: 3px 8px;
  }

  .comment-flag.mention {
    background: rgba(250, 204, 21, 0.18);
    color: #a16207;
  }

  .comment-flag.unread {
    background: rgba(37, 99, 235, 0.12);
    color: #1d4ed8;
  }

  :deep(.mention-token) {
    border-radius: 8px;
    background: rgba(37, 99, 235, 0.12);
    color: #1d4ed8;
    font-weight: 700;
    padding: 0 4px;
  }

  .comment-actions {
    display: inline-flex;
    align-items: center;
    gap: 10px;
  }

  .comment-textarea {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
    resize: vertical;
  }

  .comment-primary,
  .comment-link {
    border: none;
    background: none;
    cursor: pointer;
    font: inherit;
  }

  .comment-primary {
    align-self: flex-end;
    border-radius: 12px;
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    color: #fff;
    font-weight: 600;
    padding: 10px 14px;
  }

  .comment-primary.inline {
    padding: 8px 12px;
  }

  .detail-card,
  .readonly-block {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .detail-card-header,
  .readonly-item {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
  }

  .detail-card-header strong,
  .readonly-block strong,
  .readonly-item strong {
    color: #0f172a;
    font-size: 13px;
  }

  .detail-field-list,
  .readonly-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .detail-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .detail-field > span,
  .readonly-item span {
    color: #475569;
    font-size: 12px;
    font-weight: 600;
  }

  .detail-input {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
  }

  .detail-textarea {
    resize: vertical;
  }

  .detail-readonly-value {
    min-height: 42px;
    border: 1px solid rgba(226, 232, 240, 0.92);
    border-radius: 14px;
    background: rgba(248, 250, 252, 0.76);
    color: #334155;
    font-size: 13px;
    line-height: 1.6;
    padding: 10px 12px;
    word-break: break-word;
  }

  .detail-checkbox {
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

  .readonly-item {
    border: 1px solid rgba(226, 232, 240, 0.9);
    border-radius: 14px;
    background: rgba(248, 250, 252, 0.76);
    padding: 10px 12px;
  }

  .comment-panel-divider {
    border-top: 1px solid rgba(226, 232, 240, 0.9);
  }

  .comment-panel-header.secondary {
    margin-top: 2px;
  }

  .comment-link {
    color: #2563eb;
    font-size: 12px;
    padding: 0;
  }

  .comment-link.danger {
    color: #dc2626;
  }

  .comment-textarea:disabled,
  .comment-primary:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  @media (max-width: 1100px) {
    .comment-panel {
      min-width: 100%;
      max-width: none;
      border-left: none;
      border-top: 1px solid rgba(226, 232, 240, 0.9);
    }
  }
</style>
