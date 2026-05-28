<template>
  <section class="basehub-card basehub-form-card">
    <div class="basehub-section-header">
      <div>
        <strong>{{ formTitle }}</strong>
        <p>{{ formDescription }}</p>
      </div>
      <span>{{ formFields.length }} fields</span>
    </div>

    <div v-if="!currentBase" class="basehub-state">创建或选择一个 Base 后即可进入新工作区。</div>
    <div v-else-if="!currentTable" class="basehub-state">请先选择数据表。</div>
    <div v-else-if="!formFields.length" class="basehub-state">
      当前 Form 视图还没有可填写字段，请先在视图配置中选择表单字段。
    </div>
    <div v-else-if="!canEdit" class="basehub-readonly-banner">
      当前角色为只读模式，暂时不能通过 Form 视图提交记录。
    </div>
    <form v-else class="basehub-form-shell" @submit.prevent="handleSubmit">
      <div class="form-copy">
        <span class="form-pill">Form View</span>
        <h3>{{ currentTable?.name || '记录收集' }}</h3>
        <p>使用这个表单面板快速提交一条新记录，适合在工作区中收集需求、线索和任务更新。</p>
      </div>

      <div class="basehub-form-grid">
        <label v-for="field in formFields" :key="field.id" class="basehub-form-field">
          <div class="field-heading">
            <span>{{ field.name }}</span>
            <small>{{ field.fieldType }}</small>
          </div>
          <p v-if="field.description" class="field-description">{{ field.description }}</p>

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

          <label v-else-if="field.fieldType === 'checkbox'" class="form-checkbox">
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

          <textarea
            v-else-if="field.fieldType === 'text'"
            v-model="form[field.fieldKey]"
            class="basehub-input basehub-textarea"
            rows="3"
            :placeholder="`填写${field.name}`"
          ></textarea>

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

      <div class="form-footer">
        <span class="form-footnote">
          提交后会沿用当前 BaseHub 的记录创建链路和字段类型写入规则。
        </span>
        <button class="basehub-primary" type="submit" :disabled="saving">
          {{ saving ? '提交中...' : submitLabel }}
        </button>
      </div>
    </form>
  </section>
</template>

<script setup>
  import { computed, reactive, watch } from 'vue'
  import { getFieldConfig } from '@/views/basehub/utils'
  import { isEditableField } from '@/views/basehub/fieldMeta'
  import FileUpload from '@/components/common/FileUpload.vue'

  const props = defineProps({
    fields: {
      type: Array,
      default: () => [],
    },
    viewConfig: {
      type: Object,
      default: () => ({}),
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
    relationOptionsMap: {
      type: Object,
      default: () => ({}),
    },
    canEdit: {
      type: Boolean,
      default: false,
    },
  })

  const emit = defineEmits(['create-record'])

  const form = reactive({})

  const formFieldIds = computed(() => {
    const candidateIds =
      Array.isArray(props.viewConfig?.formFieldIds) && props.viewConfig.formFieldIds.length
        ? props.viewConfig.formFieldIds
        : props.viewConfig?.visibleFieldIds || []
    return candidateIds.map(item => Number(item)).filter(Boolean)
  })
  const formFields = computed(() => {
    const supportedFields = props.fields.filter(field => isEditableField(field))
    if (!formFieldIds.value.length) {
      return supportedFields
    }
    return formFieldIds.value
      .map(fieldId => supportedFields.find(field => Number(field.id) === Number(fieldId)))
      .filter(Boolean)
  })
  const formTitle = computed(
    () => props.viewConfig?.formTitle || currentTableTitle.value || '表单收集'
  )
  const currentTableTitle = computed(() => props.currentTable?.name || '')
  const formDescription = computed(
    () => props.viewConfig?.formDescription || '填写下列字段后即可提交一条新记录。'
  )
  const submitLabel = computed(() => props.viewConfig?.formSubmitLabel || '提交记录')

  watch(
    () => formFields.value.map(field => `${field.id}:${field.fieldType}`).join('|'),
    () => {
      Object.keys(form).forEach(key => {
        delete form[key]
      })
      formFields.value.forEach(field => {
        form[field.fieldKey] =
          field.fieldType === 'relation' ||
          field.fieldType === 'attachment' ||
          field.fieldType === 'multi_select'
            ? []
            : field.fieldType === 'checkbox'
              ? false
              : ''
      })
    },
    { immediate: true }
  )

  function getSelectOptions(field) {
    return getFieldConfig(field).select?.options || []
  }

  function getAttachmentMaxCount(field) {
    return Math.max(1, Number(getFieldConfig(field).attachment?.maxCount) || 5)
  }

  function getAttachmentAccept(field) {
    return getFieldConfig(field).attachment?.accept || ''
  }

  function handleSubmit() {
    if (!props.canEdit) return
    const payload = {}
    formFields.value.forEach(field => {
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
    formFields.value.forEach(field => {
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
  .field-heading,
  .form-footer {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }

  .basehub-section-header {
    margin-bottom: 12px;
  }

  .basehub-section-header strong,
  .field-heading span,
  .form-copy h3 {
    color: #0f172a;
  }

  .basehub-section-header strong {
    font-size: 14px;
  }

  .basehub-section-header p,
  .basehub-section-header > span,
  .basehub-state,
  .basehub-readonly-banner,
  .field-description,
  .field-heading small,
  .form-copy p,
  .form-footnote {
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .basehub-section-header p {
    margin: 6px 0 0;
  }

  .basehub-readonly-banner,
  .basehub-state {
    border: 1px dashed rgba(148, 163, 184, 0.5);
    border-radius: 16px;
    background: rgba(248, 250, 252, 0.72);
    padding: 18px 16px;
  }

  .basehub-readonly-banner {
    border-style: solid;
    border-color: rgba(251, 191, 36, 0.35);
    background: rgba(254, 249, 195, 0.65);
    color: #854d0e;
  }

  .basehub-form-shell {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .form-copy {
    border: 1px solid rgba(191, 219, 254, 0.7);
    border-radius: 18px;
    background: linear-gradient(
      135deg,
      rgba(219, 234, 254, 0.75) 0%,
      rgba(255, 255, 255, 0.96) 100%
    );
    padding: 18px;
  }

  .form-copy h3 {
    margin: 10px 0 0;
    font-size: 24px;
  }

  .form-copy p {
    margin: 10px 0 0;
    max-width: 640px;
  }

  .form-pill {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    background: rgba(37, 99, 235, 0.12);
    color: #1d4ed8;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.06em;
    padding: 5px 9px;
    text-transform: uppercase;
  }

  .basehub-form-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px;
  }

  .basehub-form-field {
    display: flex;
    flex-direction: column;
    gap: 8px;
    border: 1px solid rgba(226, 232, 240, 0.92);
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.96);
    padding: 14px;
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

  .form-checkbox {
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

  .basehub-textarea {
    min-height: 96px;
    resize: vertical;
  }

  .basehub-primary {
    border: none;
    border-radius: 14px;
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    color: #fff;
    cursor: pointer;
    font: inherit;
    font-weight: 600;
    padding: 10px 14px;
  }

  .basehub-primary:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  @media (max-width: 960px) {
    .basehub-form-grid {
      grid-template-columns: 1fr;
    }

    .form-footer {
      flex-direction: column;
      align-items: stretch;
    }
  }
</style>
