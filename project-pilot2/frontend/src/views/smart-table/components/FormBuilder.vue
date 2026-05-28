<template>
  <div class="form-builder">
    <!-- 工具栏 -->
    <div class="builder-toolbar">
      <div class="toolbar-left">
        <h2 class="builder-title">表单设计</h2>
      </div>
      <div class="toolbar-right">
        <button class="toolbar-btn" @click="showPreview = !showPreview">
          <i :class="showPreview ? 'fas fa-eye-slash' : 'fas fa-eye'"></i>
          {{ showPreview ? '隐藏预览' : '预览' }}
        </button>
        <button class="toolbar-btn primary" @click="$emit('save', formData)">
          <i class="fas fa-save"></i>
          保存
        </button>
      </div>
    </div>

    <div class="builder-body">
      <!-- 左侧：字段列表 + 编辑区 -->
      <div class="editor-panel">
        <!-- 表单基本信息 -->
        <div class="form-info-card">
          <div class="info-field">
            <label class="info-label">表单标题</label>
            <input v-model="formData.title" type="text" class="info-input" placeholder="表单标题" />
          </div>
          <div class="info-field">
            <label class="info-label">描述</label>
            <textarea
              v-model="formData.description"
              rows="2"
              class="info-textarea"
              placeholder="表单描述（可选）"
            ></textarea>
          </div>
        </div>

        <!-- 字段列表 -->
        <div class="fields-section">
          <div class="section-header">
            <h3 class="section-title">字段列表</h3>
            <button class="add-field-btn" @click="addField">
              <i class="fas fa-plus"></i>
              添加字段
            </button>
          </div>

          <div class="field-list">
            <div
              v-for="(field, index) in formData.fields"
              :key="field.id"
              :class="['field-card', { active: selectedFieldId === field.id }]"
              @click="selectedFieldId = field.id"
            >
              <!-- 拖拽手柄 -->
              <div
                class="field-drag-handle"
                draggable="true"
                @dragstart="onDragStart($event, index)"
                @dragover.prevent
                @drop="onDrop($event, index)"
              >
                <i class="fas fa-grip-vertical"></i>
              </div>

              <!-- 字段信息 -->
              <div class="field-main">
                <div class="field-top">
                  <i :class="getFieldTypeIcon(field.type)" class="field-type-icon"></i>
                  <span class="field-name">{{ field.name || '未命名字段' }}</span>
                  <span class="field-type-label">{{ getFieldTypeLabel(field.type) }}</span>
                </div>

                <!-- 展开的编辑区 -->
                <div v-if="selectedFieldId === field.id" class="field-edit">
                  <div class="edit-row">
                    <label>字段名称</label>
                    <input v-model="field.name" type="text" class="edit-input" />
                  </div>
                  <div class="edit-row">
                    <label>字段类型</label>
                    <select v-model="field.type" class="edit-select">
                      <option v-for="ft in fieldTypes" :key="ft.value" :value="ft.value">
                        {{ ft.label }}
                      </option>
                    </select>
                  </div>
                  <div class="edit-row">
                    <label>提示文字</label>
                    <input
                      v-model="field.placeholder"
                      type="text"
                      class="edit-input"
                      placeholder="占位提示"
                    />
                  </div>
                  <div class="edit-row">
                    <label>帮助文本</label>
                    <input
                      v-model="field.helpText"
                      type="text"
                      class="edit-input"
                      placeholder="字段下方说明"
                    />
                  </div>
                  <!-- 选项（select/checkbox） -->
                  <div v-if="field.type === 'select' || field.type === 'checkbox'" class="edit-row">
                    <label>选项</label>
                    <div class="options-editor">
                      <div v-for="(opt, oi) in field.options" :key="oi" class="option-row">
                        <input
                          v-model="opt.label"
                          type="text"
                          class="edit-input small"
                          placeholder="选项标签"
                        />
                        <button class="remove-option-btn" @click="field.options.splice(oi, 1)">
                          <i class="fas fa-times"></i>
                        </button>
                      </div>
                      <button
                        class="add-option-btn"
                        @click="field.options.push({ value: `opt_${Date.now()}`, label: '' })"
                      >
                        <i class="fas fa-plus"></i>
                        添加选项
                      </button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 右侧控件 -->
              <div class="field-controls">
                <label class="required-toggle" :title="field.required ? '必填' : '选填'">
                  <input v-model="field.required" type="checkbox" class="toggle-input" />
                  <span class="toggle-label">必填</span>
                </label>
                <button class="delete-field-btn" title="删除字段" @click.stop="removeField(index)">
                  <i class="fas fa-trash-alt"></i>
                </button>
              </div>
            </div>

            <!-- 空状态 -->
            <div v-if="formData.fields.length === 0" class="empty-fields">
              <i class="fas fa-puzzle-piece"></i>
              <span>点击"添加字段"开始构建表单</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：实时预览 -->
      <div v-if="showPreview" class="preview-panel">
        <div class="preview-header">
          <i class="fas fa-mobile-alt"></i>
          <span>预览</span>
        </div>
        <div class="preview-body">
          <div class="preview-form">
            <h3 class="preview-title">{{ formData.title || '表单标题' }}</h3>
            <p v-if="formData.description" class="preview-desc">{{ formData.description }}</p>

            <div v-for="field in formData.fields" :key="field.id" class="preview-field">
              <label class="preview-label">
                {{ field.name || '未命名字段' }}
                <span v-if="field.required" class="preview-required">*</span>
              </label>
              <p v-if="field.helpText" class="preview-help">{{ field.helpText }}</p>

              <input
                v-if="['text', 'email', 'url', 'number'].includes(field.type)"
                :type="field.type === 'number' ? 'number' : 'text'"
                :placeholder="field.placeholder"
                class="preview-input"
                disabled
              />
              <textarea
                v-else-if="field.type === 'textarea'"
                :placeholder="field.placeholder"
                rows="3"
                class="preview-input"
                disabled
              ></textarea>
              <select v-else-if="field.type === 'select'" class="preview-input" disabled>
                <option>请选择</option>
                <option v-for="opt in field.options" :key="opt.value">{{ opt.label }}</option>
              </select>
              <div v-else-if="field.type === 'checkbox'" class="preview-checkboxes">
                <label v-for="opt in field.options" :key="opt.value" class="preview-checkbox">
                  <input type="checkbox" disabled />
                  <span>{{ opt.label }}</span>
                </label>
              </div>
              <input v-else-if="field.type === 'date'" type="date" class="preview-input" disabled />
              <div v-else-if="field.type === 'file'" class="preview-upload">
                <i class="fas fa-cloud-upload-alt"></i>
                <span>点击上传</span>
              </div>
            </div>

            <button class="preview-submit" disabled>提交</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, reactive } from 'vue'

  const props = defineProps({
    initialData: {
      type: Object,
      default: () => ({
        title: '',
        description: '',
        fields: [],
      }),
    },
  })

  defineEmits(['save'])

  const showPreview = ref(true)
  const selectedFieldId = ref(null)
  const dragIndex = ref(null)

  const formData = reactive({
    title: props.initialData.title || '',
    description: props.initialData.description || '',
    fields: props.initialData.fields?.length ? [...props.initialData.fields] : [],
  })

  const fieldTypes = [
    { value: 'text', label: '文本', icon: 'fas fa-font' },
    { value: 'textarea', label: '多行文本', icon: 'fas fa-align-left' },
    { value: 'number', label: '数字', icon: 'fas fa-hashtag' },
    { value: 'select', label: '单选', icon: 'fas fa-list' },
    { value: 'checkbox', label: '多选', icon: 'fas fa-check-square' },
    { value: 'date', label: '日期', icon: 'fas fa-calendar' },
    { value: 'email', label: '邮箱', icon: 'fas fa-envelope' },
    { value: 'url', label: '网址', icon: 'fas fa-link' },
    { value: 'file', label: '文件', icon: 'fas fa-paperclip' },
  ]

  function getFieldTypeIcon(type) {
    return fieldTypes.find(f => f.value === type)?.icon || 'fas fa-font'
  }

  function getFieldTypeLabel(type) {
    return fieldTypes.find(f => f.value === type)?.label || '文本'
  }

  function addField() {
    const newField = {
      id: `field_${Date.now()}`,
      name: '',
      type: 'text',
      required: false,
      placeholder: '',
      helpText: '',
      options: [],
    }
    formData.fields.push(newField)
    selectedFieldId.value = newField.id
  }

  function removeField(index) {
    const removed = formData.fields.splice(index, 1)[0]
    if (selectedFieldId.value === removed.id) {
      selectedFieldId.value = null
    }
  }

  function onDragStart(event, index) {
    dragIndex.value = index
    event.dataTransfer.effectAllowed = 'move'
  }

  function onDrop(event, targetIndex) {
    if (dragIndex.value === null || dragIndex.value === targetIndex) return
    const item = formData.fields.splice(dragIndex.value, 1)[0]
    formData.fields.splice(targetIndex, 0, item)
    dragIndex.value = null
  }
</script>

<style scoped>
  .form-builder {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--st-bg-body);
    border-radius: var(--st-radius-lg);
    overflow: hidden;
  }

  /* ── 工具栏 ── */
  .builder-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-3) var(--st-space-4);
    background: var(--st-bg-surface);
    border-bottom: 1px solid var(--st-border-light);
    flex-shrink: 0;
  }

  .builder-title {
    margin: 0;
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .toolbar-right {
    display: flex;
    gap: var(--st-space-2);
  }

  .toolbar-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    padding: var(--st-space-1) var(--st-space-3);
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-primary);
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .toolbar-btn:hover {
    background: var(--st-bg-hover);
  }

  .toolbar-btn.primary {
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    border-color: transparent;
  }

  .toolbar-btn.primary:hover {
    background: var(--st-brand-hover);
  }

  /* ── 主体 ── */
  .builder-body {
    flex: 1;
    display: flex;
    overflow: hidden;
  }

  /* ── 编辑面板 ── */
  .editor-panel {
    flex: 1;
    overflow-y: auto;
    padding: var(--st-space-4);
    display: flex;
    flex-direction: column;
    gap: var(--st-space-4);
  }

  .form-info-card {
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    padding: var(--st-space-4);
    box-shadow: var(--st-shadow-sm);
    display: flex;
    flex-direction: column;
    gap: var(--st-space-3);
  }

  .info-field {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-1);
  }

  .info-label {
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-secondary);
  }

  .info-input,
  .info-textarea {
    width: 100%;
    padding: var(--st-space-2) var(--st-space-3);
    background: var(--st-bg-sunken);
    border: 1px solid transparent;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    color: var(--st-text-primary);
    outline: none;
    font-family: inherit;
    box-sizing: border-box;
    transition: all var(--st-transition-fast);
  }

  .info-input:focus,
  .info-textarea:focus {
    background: var(--st-bg-surface);
    border-color: var(--st-border-focus);
    box-shadow: var(--st-shadow-brand);
  }

  .info-textarea {
    resize: vertical;
  }

  /* ── 字段列表 ── */
  .fields-section {
    flex: 1;
  }

  .section-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: var(--st-space-3);
  }

  .section-title {
    margin: 0;
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .add-field-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    padding: var(--st-space-1) var(--st-space-3);
    background: var(--st-brand-light);
    color: var(--st-brand);
    border: none;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .add-field-btn:hover {
    background: var(--st-brand-light-hover);
  }

  .field-list {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-2);
  }

  .field-card {
    display: flex;
    align-items: flex-start;
    gap: var(--st-space-2);
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-md);
    padding: var(--st-space-3);
    box-shadow: var(--st-shadow-sm);
    border: 1px solid transparent;
    cursor: pointer;
    transition: all var(--st-transition-fast);
  }

  .field-card:hover {
    box-shadow: var(--st-shadow-md);
  }

  .field-card.active {
    border-color: var(--st-brand);
    box-shadow: var(--st-shadow-brand);
  }

  /* ── 拖拽手柄 ── */
  .field-drag-handle {
    padding: var(--st-space-1);
    color: var(--st-text-disabled);
    cursor: grab;
    flex-shrink: 0;
    border-radius: var(--st-radius-xs);
    transition: color var(--st-transition-fast);
  }

  .field-drag-handle:hover {
    color: var(--st-text-muted);
  }

  .field-drag-handle:active {
    cursor: grabbing;
  }

  /* ── 字段主体 ── */
  .field-main {
    flex: 1;
    min-width: 0;
  }

  .field-top {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
  }

  .field-type-icon {
    color: var(--st-text-muted);
    font-size: var(--st-text-sm);
  }

  .field-name {
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .field-type-label {
    font-size: var(--st-text-xs);
    color: var(--st-text-muted);
    background: var(--st-bg-sunken);
    padding: 1px var(--st-space-2);
    border-radius: var(--st-radius-full);
    flex-shrink: 0;
  }

  /* ── 字段编辑区 ── */
  .field-edit {
    margin-top: var(--st-space-3);
    padding-top: var(--st-space-3);
    border-top: 1px solid var(--st-border-light);
    display: flex;
    flex-direction: column;
    gap: var(--st-space-3);
  }

  .edit-row {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-1);
  }

  .edit-row label {
    font-size: var(--st-text-sm);
    color: var(--st-text-secondary);
    font-weight: var(--st-font-weight-medium);
  }

  .edit-input,
  .edit-select {
    width: 100%;
    padding: var(--st-space-1) var(--st-space-2);
    background: var(--st-bg-sunken);
    border: 1px solid transparent;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-sm);
    color: var(--st-text-primary);
    outline: none;
    box-sizing: border-box;
    transition: all var(--st-transition-fast);
  }

  .edit-input:focus,
  .edit-select:focus {
    background: var(--st-bg-surface);
    border-color: var(--st-border-focus);
    box-shadow: var(--st-shadow-brand);
  }

  .edit-input.small {
    flex: 1;
  }

  /* ── 选项编辑器 ── */
  .options-editor {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-2);
  }

  .option-row {
    display: flex;
    gap: var(--st-space-2);
    align-items: center;
  }

  .remove-option-btn {
    width: 24px;
    height: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: none;
    background: transparent;
    color: var(--st-text-muted);
    border-radius: var(--st-radius-sm);
    cursor: pointer;
    flex-shrink: 0;
    transition: all var(--st-transition-fast);
  }

  .remove-option-btn:hover {
    background: var(--st-tag-red-bg);
    color: var(--st-danger);
  }

  .add-option-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    padding: var(--st-space-1) var(--st-space-2);
    border: 1px dashed var(--st-border);
    background: transparent;
    color: var(--st-text-muted);
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-xs);
    cursor: pointer;
    transition: all var(--st-transition-fast);
  }

  .add-option-btn:hover {
    border-color: var(--st-brand);
    color: var(--st-brand);
  }

  /* ── 右侧控件 ── */
  .field-controls {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: var(--st-space-2);
    flex-shrink: 0;
  }

  .required-toggle {
    display: flex;
    align-items: center;
    gap: var(--st-space-1);
    cursor: pointer;
    font-size: var(--st-text-xs);
    color: var(--st-text-muted);
  }

  .toggle-input {
    accent-color: var(--st-brand);
  }

  .delete-field-btn {
    width: 24px;
    height: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: none;
    background: transparent;
    color: var(--st-text-disabled);
    border-radius: var(--st-radius-sm);
    cursor: pointer;
    font-size: var(--st-text-xs);
    transition: all var(--st-transition-fast);
  }

  .delete-field-btn:hover {
    background: var(--st-tag-red-bg);
    color: var(--st-danger);
  }

  /* ── 空字段 ── */
  .empty-fields {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: var(--st-space-2);
    padding: var(--st-space-8);
    color: var(--st-text-disabled);
    font-size: var(--st-text-sm);
  }

  .empty-fields i {
    font-size: 32px;
  }

  /* ── 预览面板 ── */
  .preview-panel {
    width: 360px;
    flex-shrink: 0;
    border-left: 1px solid var(--st-border-light);
    background: var(--st-bg-sunken);
    display: flex;
    flex-direction: column;
  }

  .preview-header {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
    padding: var(--st-space-3) var(--st-space-4);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-secondary);
    border-bottom: 1px solid var(--st-border-light);
    background: var(--st-bg-surface);
  }

  .preview-body {
    flex: 1;
    overflow-y: auto;
    padding: var(--st-space-4);
  }

  .preview-form {
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    padding: var(--st-space-5);
    box-shadow: var(--st-shadow-sm);
  }

  .preview-title {
    margin: 0;
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .preview-desc {
    margin: var(--st-space-1) 0 0;
    font-size: var(--st-text-sm);
    color: var(--st-text-muted);
  }

  .preview-field {
    margin-top: var(--st-space-4);
  }

  .preview-label {
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
    display: block;
    margin-bottom: var(--st-space-1);
  }

  .preview-required {
    color: var(--st-danger);
  }

  .preview-help {
    margin: 0 0 var(--st-space-1);
    font-size: var(--st-text-xs);
    color: var(--st-text-muted);
  }

  .preview-input {
    width: 100%;
    padding: var(--st-space-2) var(--st-space-3);
    background: var(--st-bg-sunken);
    border: 1px solid transparent;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    color: var(--st-text-primary);
    box-sizing: border-box;
    font-family: inherit;
  }

  .preview-input:disabled {
    opacity: 0.8;
  }

  .preview-checkboxes {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-1);
  }

  .preview-checkbox {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
    font-size: var(--st-text-sm);
    color: var(--st-text-primary);
  }

  .preview-upload {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: var(--st-space-1);
    padding: var(--st-space-4);
    border: 2px dashed var(--st-border);
    border-radius: var(--st-radius-sm);
    color: var(--st-text-muted);
    font-size: var(--st-text-sm);
  }

  .preview-submit {
    width: 100%;
    margin-top: var(--st-space-5);
    padding: var(--st-space-2);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    border: none;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    opacity: 0.7;
  }
</style>
