<template>
  <section class="basehub-card">
    <div class="basehub-section-header">
      <div>
        <strong>字段配置</strong>
        <p>维护字段类型、视图引用关系和顺序。</p>
      </div>
      <span>{{ fields.length }}</span>
    </div>

    <form class="field-form" @submit.prevent="handleCreateSubmit">
      <div class="field-form-title">
        <strong>新增字段</strong>
        <span>新字段会自动加入当前表全部视图</span>
      </div>
      <div class="field-form-grid">
        <input
          v-model.trim="createForm.name"
          class="basehub-input"
          type="text"
          placeholder="字段名称"
          :disabled="!canEdit"
        />
        <select v-model="createForm.fieldType" class="basehub-select" :disabled="!canEdit">
          <option v-for="item in fieldCatalog" :key="item.type" :value="item.type">
            {{ item.label }}
          </option>
        </select>
      </div>

      <textarea
        v-model.trim="createForm.description"
        class="basehub-textarea"
        rows="2"
        placeholder="字段描述（可选）"
        :disabled="!canEdit"
      ></textarea>

      <label class="field-checkbox">
        <input
          v-model="createForm.required"
          type="checkbox"
          :disabled="!canEdit || isReadonlyFieldType(createForm.fieldType)"
        />
        <span>
          {{ isReadonlyFieldType(createForm.fieldType) ? '系统字段默认只读' : '标记为必填字段' }}
        </span>
      </label>

      <FieldConfigEditor :form="createForm" :relation-tables="relationTables" :can-edit="canEdit" />

      <button class="basehub-secondary" type="submit" :disabled="!canEdit || saving">
        {{ saving ? '保存中...' : '添加字段' }}
      </button>
    </form>

    <div class="field-list">
      <article v-for="(field, index) in fields" :key="field.id" class="field-item">
        <div class="field-item-head">
          <div class="field-meta">
            <div class="field-title-row">
              <strong>{{ field.name }}</strong>
              <small>{{ field.fieldType }}</small>
              <span v-if="Number(field.isPrimaryField) === 1" class="field-chip primary">
                主字段
              </span>
              <span v-if="isReadonlyFieldType(field.fieldType)" class="field-chip readonly">
                系统只读
              </span>
              <span class="field-chip usage">视图引用 {{ fieldUsageMap[field.id] || 0 }}</span>
            </div>
            <p>{{ stringifyFieldConfigSummary(field) || field.description || '基础字段' }}</p>
          </div>

          <div class="field-actions">
            <button
              class="field-action"
              type="button"
              :disabled="!canEdit || saving || index === 0"
              @click="moveField(field.id, -1)"
            >
              上移
            </button>
            <button
              class="field-action"
              type="button"
              :disabled="!canEdit || saving || index === fields.length - 1"
              @click="moveField(field.id, 1)"
            >
              下移
            </button>
            <button
              class="field-action"
              type="button"
              :disabled="!canEdit || saving"
              @click="startEditing(field)"
            >
              {{ editingFieldId === field.id ? '编辑中' : '编辑' }}
            </button>
            <button
              class="field-action danger"
              type="button"
              :disabled="!canEdit || saving || Number(field.isPrimaryField) === 1"
              @click="emit('delete-field', field)"
            >
              删除
            </button>
          </div>
        </div>

        <form
          v-if="editingFieldId === field.id"
          class="field-edit-panel"
          @submit.prevent="handleEditSubmit(field)"
        >
          <div class="field-form-grid">
            <input
              v-model.trim="editForm.name"
              class="basehub-input"
              type="text"
              placeholder="字段名称"
              :disabled="!canEdit"
            />
            <select v-model="editForm.fieldType" class="basehub-select" :disabled="!canEdit">
              <option v-for="item in fieldCatalog" :key="item.type" :value="item.type">
                {{ item.label }}
              </option>
            </select>
          </div>

          <textarea
            v-model.trim="editForm.description"
            class="basehub-textarea"
            rows="2"
            placeholder="字段描述（可选）"
            :disabled="!canEdit"
          ></textarea>

          <label class="field-checkbox">
            <input
              v-model="editForm.required"
              type="checkbox"
              :disabled="!canEdit || isReadonlyFieldType(editForm.fieldType)"
            />
            <span>
              {{ isReadonlyFieldType(editForm.fieldType) ? '系统字段默认只读' : '标记为必填字段' }}
            </span>
          </label>

          <FieldConfigEditor
            :form="editForm"
            :relation-tables="relationTables"
            :can-edit="canEdit"
          />

          <div class="field-edit-actions">
            <button class="basehub-secondary" type="submit" :disabled="!canEdit || saving">
              {{ saving ? '保存中...' : '保存字段' }}
            </button>
            <button class="field-action" type="button" :disabled="saving" @click="cancelEditing">
              取消
            </button>
          </div>
        </form>
      </article>
    </div>
  </section>
</template>

<script setup>
  import { computed, defineComponent, h, reactive, ref, watch } from 'vue'
  import {
    buildFieldUsageMap,
    parseConfigJson,
    stringifyFieldConfigSummary,
  } from '@/views/basehub/utils'
  import { isReadonlyFieldType } from '@/views/basehub/fieldMeta'

  const FieldConfigEditor = defineComponent({
    name: 'FieldConfigEditor',
    props: {
      form: {
        type: Object,
        required: true,
      },
      relationTables: {
        type: Array,
        default: () => [],
      },
      canEdit: {
        type: Boolean,
        default: true,
      },
    },
    setup(childProps) {
      return () => {
        if (
          childProps.form.fieldType === 'select' ||
          childProps.form.fieldType === 'multi_select'
        ) {
          return h('div', { class: 'field-config-block' }, [
            h(
              'label',
              { class: 'field-label' },
              childProps.form.fieldType === 'multi_select' ? '多选项列表' : '选项列表'
            ),
            h('input', {
              value: childProps.form.optionsText,
              class: 'basehub-input',
              type: 'text',
              placeholder: '如：待处理, 进行中, 完成',
              disabled: !childProps.canEdit,
              onInput: event => {
                childProps.form.optionsText = event.target.value
              },
            }),
          ])
        }

        if (childProps.form.fieldType === 'relation') {
          return h('div', { class: 'field-config-grid' }, [
            h('label', {}, [
              h('span', { class: 'field-label' }, '目标表'),
              h(
                'select',
                {
                  value: childProps.form.relationTargetTableId,
                  class: 'basehub-select',
                  disabled: !childProps.canEdit,
                  onChange: event => {
                    childProps.form.relationTargetTableId = event.target.value
                  },
                },
                [
                  h('option', { value: '' }, '选择目标表'),
                  ...childProps.relationTables.map(table =>
                    h('option', { value: String(table.id) }, table.name)
                  ),
                ]
              ),
            ]),
            h('label', { class: 'field-checkbox inline' }, [
              h('input', {
                checked: childProps.form.relationMultiple,
                type: 'checkbox',
                disabled: !childProps.canEdit,
                onChange: event => {
                  childProps.form.relationMultiple = event.target.checked
                },
              }),
              h('span', {}, '允许多选关联'),
            ]),
          ])
        }

        if (childProps.form.fieldType === 'checkbox') {
          return h('div', { class: 'field-config-grid' }, [
            h('label', {}, [
              h('span', { class: 'field-label' }, '选中文案'),
              h('input', {
                value: childProps.form.checkedLabel,
                class: 'basehub-input',
                type: 'text',
                placeholder: '已勾选',
                disabled: !childProps.canEdit,
                onInput: event => {
                  childProps.form.checkedLabel = event.target.value
                },
              }),
            ]),
            h('label', {}, [
              h('span', { class: 'field-label' }, '未选中文案'),
              h('input', {
                value: childProps.form.uncheckedLabel,
                class: 'basehub-input',
                type: 'text',
                placeholder: '未勾选',
                disabled: !childProps.canEdit,
                onInput: event => {
                  childProps.form.uncheckedLabel = event.target.value
                },
              }),
            ]),
          ])
        }

        if (childProps.form.fieldType === 'attachment') {
          return h('div', { class: 'field-config-grid' }, [
            h('label', {}, [
              h('span', { class: 'field-label' }, '最大数量'),
              h('input', {
                value: childProps.form.attachmentMaxCount,
                class: 'basehub-input',
                type: 'number',
                min: '1',
                max: '20',
                disabled: !childProps.canEdit,
                onInput: event => {
                  childProps.form.attachmentMaxCount = event.target.value
                },
              }),
            ]),
            h('label', {}, [
              h('span', { class: 'field-label' }, '允许类型'),
              h('input', {
                value: childProps.form.attachmentAccept,
                class: 'basehub-input',
                type: 'text',
                placeholder: '如：image/*,.pdf,.docx',
                disabled: !childProps.canEdit,
                onInput: event => {
                  childProps.form.attachmentAccept = event.target.value
                },
              }),
            ]),
          ])
        }

        if (childProps.form.fieldType === 'formula') {
          return h('div', { class: 'field-config-grid' }, [
            h('label', {}, [
              h('span', { class: 'field-label' }, '表达式'),
              h('input', {
                value: childProps.form.formulaExpression,
                class: 'basehub-input',
                type: 'text',
                placeholder: '例如：{{name}} / {{status}}',
                disabled: !childProps.canEdit,
                onInput: event => {
                  childProps.form.formulaExpression = event.target.value
                },
              }),
            ]),
            h('label', {}, [
              h('span', { class: 'field-label' }, '结果类型'),
              h(
                'select',
                {
                  value: childProps.form.formulaResultType,
                  class: 'basehub-select',
                  disabled: !childProps.canEdit,
                  onChange: event => {
                    childProps.form.formulaResultType = event.target.value
                  },
                },
                [
                  h('option', { value: 'text' }, '文本'),
                  h('option', { value: 'number' }, '数字'),
                  h('option', { value: 'date' }, '日期'),
                ]
              ),
            ]),
          ])
        }

        if (isReadonlyFieldType(childProps.form.fieldType)) {
          return h(
            'div',
            { class: 'config-note' },
            '系统字段直接映射记录元数据，只读展示，不参与手动录入。'
          )
        }

        return null
      }
    },
  })

  const props = defineProps({
    fields: {
      type: Array,
      default: () => [],
    },
    views: {
      type: Array,
      default: () => [],
    },
    tables: {
      type: Array,
      default: () => [],
    },
    currentTableId: {
      type: Number,
      default: null,
    },
    fieldCatalog: {
      type: Array,
      default: () => [],
    },
    saving: {
      type: Boolean,
      default: false,
    },
    canEdit: {
      type: Boolean,
      default: true,
    },
  })

  const emit = defineEmits(['create-field', 'update-field', 'delete-field', 'reorder-fields'])

  const editingFieldId = ref(null)
  const createForm = reactive(createFormModel())
  const editForm = reactive(createFormModel())

  const relationTables = computed(() =>
    props.tables.filter(table => table.id !== props.currentTableId)
  )
  const fieldUsageMap = computed(() => buildFieldUsageMap(props.fields, props.views))

  watch(
    () => props.fields.map(field => field.id).join('|'),
    () => {
      if (editingFieldId.value && !props.fields.some(field => field.id === editingFieldId.value)) {
        cancelEditing()
      }
    }
  )

  watch(
    () => createForm.fieldType,
    value => {
      if (isReadonlyFieldType(value)) {
        createForm.required = false
      }
    }
  )

  watch(
    () => editForm.fieldType,
    value => {
      if (isReadonlyFieldType(value)) {
        editForm.required = false
      }
    }
  )

  function createFormModel() {
    return {
      name: '',
      fieldType: 'text',
      description: '',
      required: false,
      optionsText: '',
      relationTargetTableId: '',
      relationMultiple: true,
      checkedLabel: '已勾选',
      uncheckedLabel: '未勾选',
      attachmentMaxCount: 5,
      attachmentAccept: '',
      formulaExpression: '',
      formulaResultType: 'text',
    }
  }

  function resetForm(form) {
    Object.assign(form, createFormModel())
  }

  function applyFieldToForm(form, field) {
    const config = parseConfigJson(field?.configJson)
    Object.assign(form, {
      name: field?.name || '',
      fieldType: field?.fieldType || 'text',
      description: field?.description || '',
      required: Number(field?.required) === 1,
      optionsText: (config.select?.options || [])
        .map(option => option?.label || option?.value)
        .filter(Boolean)
        .join(', '),
      relationTargetTableId: config.relation?.targetTableId
        ? String(config.relation.targetTableId)
        : '',
      relationMultiple: config.relation?.multiple !== false,
      checkedLabel: config.checkbox?.checkedLabel || '已勾选',
      uncheckedLabel: config.checkbox?.uncheckedLabel || '未勾选',
      attachmentMaxCount: config.attachment?.maxCount || 5,
      attachmentAccept: config.attachment?.accept || '',
      formulaExpression: config.formula?.expression || '',
      formulaResultType: config.formula?.resultType || 'text',
    })
  }

  function buildFieldPayload(form, fallbackFieldKey = '') {
    return {
      name: form.name,
      fieldType: form.fieldType,
      fieldKey: fallbackFieldKey || undefined,
      description: form.description,
      required: isReadonlyFieldType(form.fieldType) ? 0 : form.required ? 1 : 0,
      configJson: JSON.stringify(buildConfig(form)),
    }
  }

  function buildConfig(form) {
    if (form.fieldType === 'select' || form.fieldType === 'multi_select') {
      return {
        select: {
          options: form.optionsText
            .split(',')
            .map(item => item.trim())
            .filter(Boolean)
            .map(item => ({ label: item, value: item })),
        },
      }
    }
    if (form.fieldType === 'relation') {
      return {
        relation: {
          targetTableId: form.relationTargetTableId ? Number(form.relationTargetTableId) : null,
          multiple: form.relationMultiple,
        },
      }
    }
    if (form.fieldType === 'checkbox') {
      return {
        checkbox: {
          checkedLabel: form.checkedLabel || '已勾选',
          uncheckedLabel: form.uncheckedLabel || '未勾选',
        },
      }
    }
    if (form.fieldType === 'attachment') {
      return {
        attachment: {
          multiple: true,
          maxCount: Math.max(1, Number(form.attachmentMaxCount) || 5),
          accept: form.attachmentAccept || '',
        },
      }
    }
    if (form.fieldType === 'formula') {
      return {
        formula: {
          expression: form.formulaExpression,
          resultType: form.formulaResultType,
        },
      }
    }
    return {}
  }

  function handleCreateSubmit() {
    if (!props.canEdit || !createForm.name) return
    emit('create-field', buildFieldPayload(createForm))
    resetForm(createForm)
  }

  function startEditing(field) {
    if (!props.canEdit) return
    editingFieldId.value = field.id
    applyFieldToForm(editForm, field)
  }

  function cancelEditing() {
    editingFieldId.value = null
    resetForm(editForm)
  }

  function handleEditSubmit(field) {
    if (!props.canEdit || !field?.id || !editForm.name) return
    emit('update-field', {
      fieldId: field.id,
      data: buildFieldPayload(editForm, field.fieldKey),
    })
    cancelEditing()
  }

  function moveField(fieldId, direction) {
    const currentIndex = props.fields.findIndex(field => Number(field.id) === Number(fieldId))
    const targetIndex = currentIndex + direction
    if (currentIndex < 0 || targetIndex < 0 || targetIndex >= props.fields.length) {
      return
    }
    const nextFieldIds = props.fields.map(field => field.id)
    const [moved] = nextFieldIds.splice(currentIndex, 1)
    nextFieldIds.splice(targetIndex, 0, moved)
    emit('reorder-fields', nextFieldIds)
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

  .basehub-section-header strong,
  .field-form-title strong {
    color: #0f172a;
    font-size: 14px;
  }

  .basehub-section-header p,
  .field-meta p,
  .field-form-title span {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .basehub-section-header span {
    color: #64748b;
    font-size: 12px;
  }

  .field-form,
  .field-edit-panel {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .field-form {
    padding: 14px;
    border: 1px solid rgba(226, 232, 240, 0.9);
    border-radius: 18px;
    background: linear-gradient(180deg, rgba(248, 250, 252, 0.92), rgba(255, 255, 255, 0.96));
  }

  .field-form-title {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .field-form-grid,
  .field-config-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }

  .field-config-block,
  .field-config-grid label {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .field-label {
    color: #334155;
    font-size: 12px;
    font-weight: 600;
  }

  .field-checkbox {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    color: #334155;
    font-size: 12px;
    font-weight: 600;
  }

  .field-checkbox.inline {
    padding-top: 24px;
  }

  .basehub-input,
  .basehub-select,
  .basehub-textarea {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
  }

  .basehub-secondary,
  .field-action {
    border: 1px solid rgba(148, 163, 184, 0.24);
    border-radius: 12px;
    background: #f8fafc;
    color: #0f172a;
    cursor: pointer;
    font: inherit;
    font-size: 12px;
    font-weight: 600;
    padding: 8px 12px;
  }

  .field-action.danger {
    color: #b91c1c;
    background: #fff1f2;
    border-color: rgba(244, 63, 94, 0.18);
  }

  .field-action:disabled,
  .basehub-secondary:disabled,
  .basehub-input:disabled,
  .basehub-select:disabled,
  .basehub-textarea:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  .field-list {
    display: grid;
    gap: 12px;
    margin-top: 14px;
  }

  .field-item {
    border: 1px solid rgba(226, 232, 240, 0.9);
    border-radius: 18px;
    background: #fff;
    padding: 14px;
  }

  .field-item-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }

  .field-meta {
    min-width: 0;
  }

  .field-title-row,
  .field-actions,
  .field-edit-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  .field-title-row strong {
    color: #0f172a;
    font-size: 14px;
  }

  .field-title-row small {
    color: #2563eb;
    font-size: 12px;
  }

  .field-chip {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    padding: 4px 8px;
    font-size: 11px;
    font-weight: 700;
  }

  .field-chip.primary {
    background: rgba(245, 158, 11, 0.15);
    color: #b45309;
  }

  .field-chip.usage {
    background: rgba(219, 234, 254, 0.8);
    color: #1d4ed8;
  }

  .field-chip.readonly {
    background: rgba(226, 232, 240, 0.92);
    color: #475569;
  }

  .field-edit-panel {
    margin-top: 12px;
    padding-top: 12px;
    border-top: 1px solid rgba(226, 232, 240, 0.9);
  }

  .config-note {
    border: 1px dashed rgba(148, 163, 184, 0.5);
    border-radius: 14px;
    background: rgba(248, 250, 252, 0.72);
    color: #64748b;
    font-size: 12px;
    line-height: 1.6;
    padding: 12px;
  }

  @media (max-width: 860px) {
    .field-form-title,
    .field-item-head {
      flex-direction: column;
      align-items: stretch;
    }

    .field-form-grid,
    .field-config-grid {
      grid-template-columns: 1fr;
    }

    .field-checkbox.inline {
      padding-top: 0;
    }
  }
</style>
