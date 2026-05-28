<template>
  <div class="form-collection-view">
    <!-- Tab 切换 -->
    <div class="collection-tabs">
      <button :class="['tab-btn', { active: activeTab === 'form' }]" @click="activeTab = 'form'">
        <i class="fas fa-edit"></i>
        填写表单
      </button>
      <button
        :class="['tab-btn', { active: activeTab === 'responses' }]"
        @click="activeTab = 'responses'"
      >
        <i class="fas fa-list-alt"></i>
        提交记录
        <span v-if="responses.length" class="tab-badge">{{ responses.length }}</span>
      </button>
    </div>

    <!-- 表单填写区 -->
    <div v-if="activeTab === 'form'" class="form-area">
      <div class="form-container">
        <!-- 表单标题 -->
        <div class="form-banner">
          <h2 class="form-title">{{ formConfig.title || '表单' }}</h2>
          <p v-if="formConfig.description" class="form-description">{{ formConfig.description }}</p>
        </div>

        <!-- 字段列表 -->
        <div class="form-fields">
          <div v-for="field in formConfig.fields" :key="field.id" class="field-group">
            <label class="field-label">
              {{ field.name }}
              <span v-if="field.required" class="field-required">*</span>
            </label>
            <p v-if="field.helpText" class="field-help">{{ field.helpText }}</p>

            <!-- 文本输入 -->
            <input
              v-if="field.type === 'text' || field.type === 'email' || field.type === 'url'"
              v-model="formValues[field.id]"
              :type="field.type"
              :placeholder="field.placeholder || ''"
              class="field-input"
            />

            <!-- 数字 -->
            <input
              v-else-if="field.type === 'number'"
              v-model.number="formValues[field.id]"
              type="number"
              :placeholder="field.placeholder || ''"
              class="field-input"
            />

            <!-- 多行文本 -->
            <textarea
              v-else-if="field.type === 'textarea'"
              v-model="formValues[field.id]"
              :placeholder="field.placeholder || ''"
              rows="4"
              class="field-textarea"
            ></textarea>

            <!-- 单选 -->
            <select
              v-else-if="field.type === 'select'"
              v-model="formValues[field.id]"
              class="field-select"
            >
              <option value="">请选择</option>
              <option v-for="opt in field.options" :key="opt.value" :value="opt.value">
                {{ opt.label }}
              </option>
            </select>

            <!-- 多选 -->
            <div v-else-if="field.type === 'checkbox'" class="checkbox-group">
              <label v-for="opt in field.options" :key="opt.value" class="checkbox-item">
                <input v-model="formValues[field.id]" type="checkbox" :value="opt.value" />
                <span class="checkbox-label">{{ opt.label }}</span>
              </label>
            </div>

            <!-- 日期 -->
            <input
              v-else-if="field.type === 'date'"
              v-model="formValues[field.id]"
              type="date"
              class="field-input"
            />

            <!-- 文件上传占位 -->
            <div v-else-if="field.type === 'file'" class="file-upload">
              <i class="fas fa-cloud-upload-alt"></i>
              <span>点击或拖拽上传</span>
            </div>
          </div>
        </div>

        <!-- 提交按钮 -->
        <div class="form-submit">
          <button class="submit-btn" :disabled="submitting" @click="handleSubmit">
            <i v-if="submitting" class="fas fa-spinner fa-spin"></i>
            <i v-else class="fas fa-paper-plane"></i>
            {{ submitting ? '提交中...' : '提交' }}
          </button>
        </div>

        <!-- 成功提示 -->
        <div v-if="submitted" class="submit-success">
          <i class="fas fa-check-circle"></i>
          <h3>提交成功</h3>
          <p>感谢你的填写！</p>
          <button class="again-btn" @click="resetForm">再填一份</button>
        </div>
      </div>
    </div>

    <!-- 提交记录区 -->
    <div v-else class="responses-area">
      <div v-if="responses.length > 0" class="responses-table-wrap">
        <table class="responses-table">
          <thead>
            <tr>
              <th class="row-num">#</th>
              <th v-for="field in formConfig.fields" :key="field.id">{{ field.name }}</th>
              <th>提交时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(resp, index) in responses" :key="resp.id || index">
              <td class="row-num">{{ index + 1 }}</td>
              <td v-for="field in formConfig.fields" :key="field.id">
                {{ formatValue(resp.values?.[field.id], field) }}
              </td>
              <td class="time-cell">{{ resp.submittedAt || '--' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-else class="empty-responses">
        <i class="fas fa-inbox"></i>
        <h3>暂无提交记录</h3>
        <p>分享表单链接收集数据</p>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, reactive } from 'vue'

  const props = defineProps({
    formConfig: {
      type: Object,
      default: () => ({
        title: '数据收集',
        description: '',
        fields: [],
      }),
    },
    responses: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['submit'])

  const activeTab = ref('form')
  const submitting = ref(false)
  const submitted = ref(false)
  const formValues = reactive({})

  // Initialize form values
  if (props.formConfig.fields) {
    props.formConfig.fields.forEach(f => {
      formValues[f.id] = f.type === 'checkbox' ? [] : ''
    })
  }

  async function handleSubmit() {
    submitting.value = true
    try {
      emit('submit', { ...formValues })
      submitted.value = true
    } finally {
      submitting.value = false
    }
  }

  function resetForm() {
    Object.keys(formValues).forEach(k => {
      const field = props.formConfig.fields?.find(f => f.id === k)
      formValues[k] = field?.type === 'checkbox' ? [] : ''
    })
    submitted.value = false
  }

  function formatValue(value, field) {
    if (value == null || value === '') return '--'
    if (Array.isArray(value)) return value.join(', ')
    return String(value)
  }
</script>

<style scoped>
  .form-collection-view {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--st-bg-body);
    border-radius: var(--st-radius-lg);
    overflow: hidden;
  }

  /* ── Tab ── */
  .collection-tabs {
    display: flex;
    background: var(--st-bg-surface);
    border-bottom: 1px solid var(--st-border-light);
    padding: 0 var(--st-space-4);
    flex-shrink: 0;
  }

  .tab-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-2);
    padding: var(--st-space-3) var(--st-space-4);
    border: none;
    background: transparent;
    color: var(--st-text-secondary);
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    border-bottom: 2px solid transparent;
    transition: all var(--st-transition-fast);
  }

  .tab-btn:hover {
    color: var(--st-text-primary);
  }

  .tab-btn.active {
    color: var(--st-brand);
    border-bottom-color: var(--st-brand);
  }

  .tab-badge {
    background: var(--st-tag-blue-bg);
    color: var(--st-tag-blue-text);
    font-size: var(--st-text-xs);
    padding: 0 var(--st-space-1);
    border-radius: var(--st-radius-full);
    min-width: 18px;
    text-align: center;
  }

  /* ── 表单区 ── */
  .form-area {
    flex: 1;
    overflow-y: auto;
    display: flex;
    justify-content: center;
    padding: var(--st-space-6) var(--st-space-4);
  }

  .form-container {
    width: 100%;
    max-width: 640px;
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    box-shadow: var(--st-shadow-sm);
    overflow: hidden;
  }

  .form-banner {
    padding: var(--st-space-6) var(--st-space-6) var(--st-space-4);
    border-bottom: 1px solid var(--st-border-light);
  }

  .form-title {
    margin: 0;
    font-size: var(--st-text-xl);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .form-description {
    margin: var(--st-space-2) 0 0;
    font-size: var(--st-text-md);
    color: var(--st-text-muted);
  }

  /* ── 字段 ── */
  .form-fields {
    padding: var(--st-space-4) var(--st-space-6);
    display: flex;
    flex-direction: column;
    gap: var(--st-space-4);
  }

  .field-group {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-1);
  }

  .field-label {
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
  }

  .field-required {
    color: var(--st-danger);
    margin-left: 2px;
  }

  .field-help {
    margin: 0;
    font-size: var(--st-text-sm);
    color: var(--st-text-muted);
  }

  .field-input,
  .field-textarea,
  .field-select {
    width: 100%;
    padding: var(--st-space-2) var(--st-space-3);
    background: var(--st-bg-sunken);
    border: 1px solid transparent;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    color: var(--st-text-primary);
    outline: none;
    transition: all var(--st-transition-fast);
    font-family: inherit;
    box-sizing: border-box;
  }

  .field-input:focus,
  .field-textarea:focus,
  .field-select:focus {
    background: var(--st-bg-surface);
    border-color: var(--st-border-focus);
    box-shadow: var(--st-shadow-brand);
  }

  .field-input::placeholder,
  .field-textarea::placeholder {
    color: var(--st-text-disabled);
  }

  .field-textarea {
    resize: vertical;
    min-height: 80px;
  }

  /* ── 多选 ── */
  .checkbox-group {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-2);
  }

  .checkbox-item {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
    cursor: pointer;
  }

  .checkbox-item input[type='checkbox'] {
    accent-color: var(--st-brand);
  }

  .checkbox-label {
    font-size: var(--st-text-md);
    color: var(--st-text-primary);
  }

  /* ── 文件上传 ── */
  .file-upload {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-2);
    padding: var(--st-space-6);
    border: 2px dashed var(--st-border);
    border-radius: var(--st-radius-md);
    color: var(--st-text-muted);
    font-size: var(--st-text-sm);
    cursor: pointer;
    transition: all var(--st-transition-fast);
  }

  .file-upload:hover {
    border-color: var(--st-brand);
    color: var(--st-brand);
    background: var(--st-brand-light);
  }

  .file-upload i {
    font-size: 24px;
  }

  /* ── 提交 ── */
  .form-submit {
    padding: var(--st-space-4) var(--st-space-6) var(--st-space-6);
  }

  .submit-btn {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-2);
    padding: var(--st-space-3);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    border: none;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .submit-btn:hover:not(:disabled) {
    background: var(--st-brand-hover);
  }

  .submit-btn:disabled {
    opacity: 0.6;
    cursor: not-allowed;
  }

  /* ── 成功提示 ── */
  .submit-success {
    text-align: center;
    padding: var(--st-space-8) var(--st-space-6);
  }

  .submit-success i {
    font-size: 48px;
    color: var(--st-success);
  }

  .submit-success h3 {
    margin: var(--st-space-3) 0 var(--st-space-1);
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .submit-success p {
    margin: 0;
    font-size: var(--st-text-md);
    color: var(--st-text-muted);
  }

  .again-btn {
    margin-top: var(--st-space-4);
    padding: var(--st-space-2) var(--st-space-5);
    background: var(--st-bg-surface);
    color: var(--st-brand);
    border: 1px solid var(--st-brand);
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: all var(--st-transition-fast);
  }

  .again-btn:hover {
    background: var(--st-brand-light);
  }

  /* ── 提交记录表 ── */
  .responses-area {
    flex: 1;
    overflow: auto;
    padding: var(--st-space-4);
  }

  .responses-table-wrap {
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    box-shadow: var(--st-shadow-sm);
    overflow: hidden;
  }

  .responses-table {
    width: 100%;
    border-collapse: collapse;
  }

  .responses-table th {
    background: var(--st-bg-sunken);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-secondary);
    padding: var(--st-space-2) var(--st-space-3);
    text-align: left;
    border-bottom: 1px solid var(--st-border-light);
    white-space: nowrap;
  }

  .responses-table td {
    padding: var(--st-space-2) var(--st-space-3);
    font-size: var(--st-text-base);
    color: var(--st-text-primary);
    border-bottom: 1px solid var(--st-border-light);
  }

  .responses-table tbody tr:hover {
    background: var(--st-bg-hover);
  }

  .row-num {
    width: 48px;
    text-align: center;
    color: var(--st-text-muted);
    font-size: var(--st-text-sm);
  }

  .time-cell {
    color: var(--st-text-muted);
    font-size: var(--st-text-sm);
    white-space: nowrap;
  }

  /* ── 空记录 ── */
  .empty-responses {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-3);
    padding: var(--st-space-8);
    color: var(--st-text-muted);
  }

  .empty-responses i {
    font-size: 48px;
    color: var(--st-text-disabled);
  }

  .empty-responses h3 {
    margin: 0;
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-secondary);
  }

  .empty-responses p {
    margin: 0;
    font-size: var(--st-text-md);
  }
</style>
