<template>
  <div class="record-editor">
    <div class="modal-overlay" @click="handleClose">
      <div class="modal" @click.stop>
        <div class="modal-header">
          <h2>{{ isNew ? '创建记录' : '编辑记录' }}</h2>
          <button class="close-btn" @click="handleClose">
            <i class="fas fa-times"></i>
          </button>
        </div>

        <div class="modal-body">
          <form class="record-form" @submit.prevent="handleSave">
            <div v-for="field in editableFields" :key="field.id" class="form-field">
              <label :class="{ required: field.required }">
                {{ field.name }}
                <span v-if="field.description" class="field-description">
                  {{ field.description }}
                </span>
              </label>

              <!-- Text Input -->
              <template v-if="field.type === 'text'">
                <input
                  v-model="formData.values[field.id]"
                  type="text"
                  :required="field.required"
                  :placeholder="field.description"
                />
              </template>

              <!-- Number Input -->
              <template v-else-if="field.type === 'number'">
                <input
                  v-model.number="formData.values[field.id]"
                  type="number"
                  :required="field.required"
                  :step="field.format.decimals > 0 ? '0.01' : '1'"
                />
              </template>

              <!-- Select -->
              <template v-else-if="field.type === 'select'">
                <select v-model="formData.values[field.id]" :required="field.required">
                  <option value=""></option>
                  <option v-for="option in field.options" :key="option.value" :value="option.value">
                    {{ option.label }}
                  </option>
                </select>
              </template>

              <!-- Multi-select -->
              <template v-else-if="field.type === 'multiSelect'">
                <div class="checkbox-group">
                  <div v-for="option in field.options" :key="option.value" class="checkbox-item">
                    <input
                      :id="`checkbox-${field.id}-${option.value}`"
                      v-model="formData.values[field.id]"
                      type="checkbox"
                      :value="option.value"
                    />
                    <label :for="`checkbox-${field.id}-${option.value}`">
                      {{ option.label }}
                    </label>
                  </div>
                </div>
              </template>

              <!-- Date -->
              <template v-else-if="field.type === 'date'">
                <input v-model="formData.values[field.id]" type="date" :required="field.required" />
              </template>

              <!-- Checkbox -->
              <template v-else-if="field.type === 'checkbox'">
                <input v-model="formData.values[field.id]" type="checkbox" />
              </template>

              <!-- URL -->
              <template v-else-if="field.type === 'url'">
                <input
                  v-model="formData.values[field.id]"
                  type="url"
                  :required="field.required"
                  placeholder="https://"
                />
              </template>

              <!-- Email -->
              <template v-else-if="field.type === 'email'">
                <input
                  v-model="formData.values[field.id]"
                  type="email"
                  :required="field.required"
                  placeholder="user@example.com"
                />
              </template>

              <!-- Phone -->
              <template v-else-if="field.type === 'phone'">
                <input
                  v-model="formData.values[field.id]"
                  type="tel"
                  :required="field.required"
                  placeholder="+86 138 0000 0000"
                />
              </template>

              <!-- Rich Text -->
              <template v-else-if="field.type === 'richText'">
                <textarea
                  v-model="formData.values[field.id]"
                  :required="field.required"
                  rows="4"
                  :placeholder="field.description"
                ></textarea>
              </template>

              <!-- Image -->
              <template v-else-if="field.type === 'image'">
                <div class="image-upload">
                  <img
                    v-if="formData.values[field.id]"
                    :src="formData.values[field.id]"
                    :alt="field.name"
                    class="preview-image"
                  />
                  <div v-else class="upload-placeholder" @click="uploadImage(field.id)">
                    <i class="fas fa-cloud-upload-alt"></i>
                    <span>点击上传图片</span>
                  </div>
                  <button
                    v-if="formData.values[field.id]"
                    type="button"
                    class="remove-btn"
                    @click="removeImage(field.id)"
                  >
                    删除图片
                  </button>
                </div>
              </template>

              <!-- File -->
              <template v-else-if="field.type === 'file'">
                <div class="file-upload">
                  <div v-if="formData.values[field.id]" class="file-item">
                    <i class="fas fa-paperclip"></i>
                    <span>{{ formData.values[field.id].name }}</span>
                    <button type="button" class="remove-btn" @click="removeFile(field.id)">
                      <i class="fas fa-times"></i>
                    </button>
                  </div>
                  <button v-else type="button" class="upload-btn" @click="uploadFile(field.id)">
                    <i class="fas fa-upload"></i>
                    选择文件
                  </button>
                </div>
              </template>

              <!-- Rating -->
              <template v-else-if="field.type === 'rating'">
                <div class="rating-input">
                  <i
                    v-for="i in field.maxRating || 5"
                    :key="i"
                    :class="['fas', 'fa-star', { active: i <= (formData.values[field.id] || 0) }]"
                    @click="formData.values[field.id] = i"
                  ></i>
                </div>
              </template>

              <!-- Progress -->
              <template v-else-if="field.type === 'progress'">
                <div class="progress-input">
                  <input
                    v-model.number="formData.values[field.id]"
                    type="range"
                    min="0"
                    max="100"
                    class="progress-slider"
                  />
                  <span class="progress-text">{{ formData.values[field.id] || 0 }}%</span>
                </div>
              </template>

              <!-- Relation -->
              <template v-else-if="field.type === 'relation'">
                <select v-model="formData.values[field.id]" :required="field.required">
                  <option value=""></option>
                  <option
                    v-for="option in relationOptions[field.id]"
                    :key="option.id"
                    :value="option.id"
                  >
                    {{ option.title }}
                  </option>
                </select>
              </template>

              <!-- AI Field - Show generated value -->
              <template v-else-if="field.type === 'ai'">
                <div class="ai-field">
                  <div v-if="formData.values[field.id]" class="ai-content">
                    {{ formData.values[field.id] }}
                  </div>
                  <div v-else class="ai-placeholder">AI 将自动生成内容</div>
                  <button
                    type="button"
                    class="ai-generate-btn"
                    :disabled="isGenerating"
                    @click="generateAI(field)"
                  >
                    <i class="fas fa-magic"></i>
                    {{ isGenerating ? '生成中...' : '生成' }}
                  </button>
                </div>
              </template>

              <!-- Read-only fields -->
              <template
                v-else-if="
                  [
                    'formula',
                    'rollup',
                    'creator',
                    'lastEditor',
                    'createdTime',
                    'lastModified',
                  ].includes(field.type)
                "
              >
                <div class="readonly-field">
                  {{ getReadOnlyValue(field) }}
                </div>
              </template>
            </div>

            <!-- Form Actions -->
            <div class="form-actions">
              <button type="submit" class="save-btn" :disabled="isSaving">
                <i class="fas fa-save"></i>
                {{ isSaving ? '保存中...' : isNew ? '创建' : '保存' }}
              </button>
              <button type="button" class="cancel-btn" @click="handleClose">取消</button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, watch } from 'vue'
  import { smartTableApi } from '@/api'
  import { aiApi } from '@/api'
  import { evaluateFormula } from '@/utils/formula'

  // Props
  const props = defineProps({
    record: {
      type: Object,
      default: null,
    },
    fields: {
      type: Array,
      required: true,
    },
    isNew: {
      type: Boolean,
      default: false,
    },
  })

  // Emits
  const emit = defineEmits(['close', 'save'])

  // Refs
  const formData = ref({
    values: {},
  })
  const isSaving = ref(false)
  const isGenerating = ref(false)
  const relationOptions = ref({})

  // Computed
  const editableFields = computed(() => {
    return props.fields.filter(
      field =>
        !['formula', 'rollup', 'creator', 'lastEditor', 'createdTime', 'lastModified'].includes(
          field.type
        )
    )
  })

  // Initialize form data
  const initFormData = () => {
    formData.value.values = {}

    props.fields.forEach(field => {
      if (props.record && props.record.values[field.id] !== undefined) {
        formData.value.values[field.id] = props.record.values[field.id]
      } else {
        // Set default values
        switch (field.type) {
          case 'multiSelect':
            formData.value.values[field.id] = []
            break
          case 'checkbox':
            formData.value.values[field.id] = false
            break
          case 'rating':
          case 'progress':
            formData.value.values[field.id] = 0
            break
          default:
            formData.value.values[field.id] = ''
        }
      }
    })
  }

  // Load relation options
  const loadRelationOptions = async () => {
    const relationFields = props.fields.filter(f => f.type === 'relation')

    for (const field of relationFields) {
      try {
        const response = await smartTableApi.getRecords(field.relationTableId)
        relationOptions.value[field.id] = response.records.map(record => ({
          id: record.id,
          title: record.values[field.relationTitleField] || 'Untitled',
        }))
      } catch (error) {
        console.error(`Failed to load relation options for ${field.name}:`, error)
        relationOptions.value[field.id] = []
      }
    }
  }

  // Generate AI content
  const generateAI = async field => {
    isGenerating.value = true
    try {
      const context = {
        tableName: 'record',
        fields: formData.value.values,
        prompt: field.aiPrompt,
      }

      const response = await aiApi.generateContent({
        type: 'autofill',
        context,
      })

      formData.value.values[field.id] = response.content
    } catch (error) {
      console.error('Failed to generate AI content:', error)
      alert('AI 生成失败，请稍后重试')
    } finally {
      isGenerating.value = false
    }
  }

  // Upload image
  const uploadImage = fieldId => {
    const input = document.createElement('input')
    input.type = 'file'
    input.accept = 'image/*'
    input.onchange = async e => {
      const file = e.target.files[0]
      if (file) {
        // In a real implementation, upload to server
        console.log('Upload image:', file)
        // For demo, use object URL
        formData.value.values[fieldId] = URL.createObjectURL(file)
      }
    }
    input.click()
  }

  // Remove image
  const removeImage = fieldId => {
    formData.value.values[fieldId] = ''
  }

  // Upload file
  const uploadFile = fieldId => {
    const input = document.createElement('input')
    input.type = 'file'
    input.onchange = async e => {
      const file = e.target.files[0]
      if (file) {
        // In a real implementation, upload to server
        console.log('Upload file:', file)
        formData.value.values[fieldId] = {
          name: file.name,
          size: file.size,
          type: file.type,
        }
      }
    }
    input.click()
  }

  // Remove file
  const removeFile = fieldId => {
    formData.value.values[fieldId] = null
  }

  // Get read-only field value
  const getReadOnlyValue = field => {
    if (!props.record) return ''

    const value = props.record.values[field.id]

    switch (field.type) {
      case 'formula':
        return calculateFormula(field.formula, props.record.values)
      case 'rollup':
        return 'Rollup value...'
      case 'creator':
      case 'lastEditor':
        return `User ${value}`
      case 'createdTime':
      case 'lastModified':
        return value ? new Date(value).toLocaleString('zh-CN') : ''
      default:
        return value || ''
    }
  }

  // Calculate formula (simplified)
  const calculateFormula = (formula, context) => {
    if (!formula) return ''
    try {
      return evaluateFormula(formula, context || {})
    } catch (_error) {
      return 'Error'
    }
  }

  // Validate form
  const validateForm = () => {
    const requiredFields = editableFields.value.filter(f => f.required)

    for (const field of requiredFields) {
      const value = formData.value.values[field.id]
      if (value === null || value === undefined || value === '') {
        alert(`${field.name} 是必填字段`)
        return false
      }
    }

    return true
  }

  // Handle save
  const handleSave = async () => {
    if (!validateForm()) return

    isSaving.value = true
    try {
      const data = {
        ...props.record,
        values: formData.value.values,
      }

      emit('save', data)
    } catch (error) {
      console.error('Failed to save record:', error)
      alert('保存失败，请稍后重试')
    } finally {
      isSaving.value = false
    }
  }

  // Handle close
  const handleClose = () => {
    emit('close')
  }

  // Watch for record changes
  watch(
    () => props.record,
    () => {
      initFormData()
    },
    { immediate: true }
  )

  // Watch for fields changes
  watch(
    () => props.fields,
    () => {
      initFormData()
      loadRelationOptions()
    },
    { immediate: true }
  )

  // Lifecycle
  onMounted(() => {
    loadRelationOptions()
  })
</script>

<style scoped>
  .modal-overlay {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.5);
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 2000;
  }

  .modal {
    background: white;
    border-radius: 12px;
    width: 90%;
    max-width: 600px;
    max-height: 90vh;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .modal-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 20px 24px;
    border-bottom: 1px solid #e5e7eb;
  }

  .modal-header h2 {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
  }

  .close-btn {
    width: 32px;
    height: 32px;
    border: none;
    background: none;
    color: #6b7280;
    cursor: pointer;
    border-radius: 6px;
    transition: all 0.2s;
  }

  .close-btn:hover {
    background: #f3f4f6;
  }

  .modal-body {
    flex: 1;
    overflow-y: auto;
    padding: 24px;
  }

  .record-form {
    display: flex;
    flex-direction: column;
    gap: 20px;
  }

  .form-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .form-field label {
    font-size: 14px;
    font-weight: 500;
    color: #374151;
    display: flex;
    align-items: center;
    gap: 4px;
  }

  .form-field label.required::after {
    content: '*';
    color: #ef4444;
  }

  .field-description {
    font-size: 12px;
    color: #6b7280;
    font-weight: normal;
  }

  .form-field input,
  .form-field select,
  .form-field textarea {
    padding: 8px 12px;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    outline: none;
    transition: all 0.2s;
  }

  .form-field input:focus,
  .form-field select:focus,
  .form-field textarea:focus {
    border-color: #3b82f6;
    box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.1);
  }

  .checkbox-group {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .checkbox-item {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .checkbox-item input[type='checkbox'] {
    width: auto;
  }

  .checkbox-item label {
    cursor: pointer;
    font-weight: normal;
  }

  .image-upload {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .preview-image {
    max-width: 200px;
    max-height: 200px;
    object-fit: cover;
    border-radius: 6px;
    border: 1px solid #e5e7eb;
  }

  .upload-placeholder {
    width: 200px;
    height: 120px;
    border: 2px dashed #d1d5db;
    border-radius: 6px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: #6b7280;
    cursor: pointer;
    transition: all 0.2s;
  }

  .upload-placeholder:hover {
    border-color: #3b82f6;
    color: #3b82f6;
  }

  .remove-btn {
    padding: 4px 12px;
    background: #ef4444;
    color: white;
    border: none;
    border-radius: 4px;
    font-size: 12px;
    cursor: pointer;
    align-self: flex-start;
    transition: background-color 0.2s;
  }

  .remove-btn:hover {
    background: #dc2626;
  }

  .file-upload {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .file-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    background: #f9fafb;
    border-radius: 6px;
    font-size: 14px;
  }

  .file-item i {
    color: #6b7280;
  }

  .upload-btn {
    padding: 8px 16px;
    background: #f3f4f6;
    color: #374151;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    transition: all 0.2s;
    align-self: flex-start;
  }

  .upload-btn:hover {
    background: #e5e7eb;
  }

  .rating-input {
    display: flex;
    gap: 4px;
  }

  .rating-input .fa-star {
    font-size: 20px;
    color: #d1d5db;
    cursor: pointer;
    transition: color 0.2s;
  }

  .rating-input .fa-star.active {
    color: #fbbf24;
  }

  .rating-input .fa-star:hover {
    color: #fbbf24;
  }

  .progress-input {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .progress-slider {
    flex: 1;
    height: 6px;
    -webkit-appearance: none;
    appearance: none;
    background: #e5e7eb;
    border-radius: 3px;
    outline: none;
  }

  .progress-slider::-webkit-slider-thumb {
    -webkit-appearance: none;
    appearance: none;
    width: 18px;
    height: 18px;
    background: #3b82f6;
    border-radius: 50%;
    cursor: pointer;
  }

  .progress-text {
    font-size: 14px;
    color: #6b7280;
    min-width: 40px;
    text-align: right;
  }

  .ai-field {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .ai-content {
    padding: 8px 12px;
    background: #f9fafb;
    border-radius: 6px;
    font-size: 14px;
  }

  .ai-placeholder {
    padding: 8px 12px;
    color: #9ca3af;
    font-style: italic;
  }

  .ai-generate-btn {
    padding: 6px 12px;
    background: #3b82f6;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    transition: background-color 0.2s;
    align-self: flex-start;
  }

  .ai-generate-btn:hover:not(:disabled) {
    background: #2563eb;
  }

  .ai-generate-btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  .readonly-field {
    padding: 8px 12px;
    background: #f9fafb;
    border-radius: 6px;
    color: #6b7280;
    font-size: 14px;
  }

  .form-actions {
    display: flex;
    gap: 12px;
    padding-top: 20px;
    border-top: 1px solid #e5e7eb;
    margin-top: 20px;
  }

  .save-btn {
    flex: 1;
    padding: 10px 20px;
    background: #3b82f6;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 14px;
    font-weight: 500;
    cursor: pointer;
    transition: background-color 0.2s;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
  }

  .save-btn:hover:not(:disabled) {
    background: #2563eb;
  }

  .save-btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  .cancel-btn {
    padding: 10px 20px;
    background: white;
    color: #6b7280;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    font-weight: 500;
    cursor: pointer;
    transition: all 0.2s;
  }

  .cancel-btn:hover {
    background: #f3f4f6;
  }
</style>
