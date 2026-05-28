<template>
  <div class="field-manager">
    <div class="modal-overlay" @click="$emit('close')">
      <div class="modal" @click.stop>
        <div class="modal-header">
          <h2>字段管理</h2>
          <button class="close-btn" @click="$emit('close')">
            <i class="fas fa-times"></i>
          </button>
        </div>

        <div class="modal-body">
          <!-- Field List -->
          <div class="field-list">
            <div class="list-header">
              <h3>字段列表</h3>
              <button class="add-btn" @click="addField">
                <i class="fas fa-plus"></i>
                添加字段
              </button>
            </div>

            <draggable
              v-model="localFields"
              handle=".drag-handle"
              item-key="id"
              @end="onFieldReorder"
            >
              <template #item="{ element: field }">
                <div
                  :class="['field-item', { active: selectedField?.id === field.id }]"
                  @click="selectField(field)"
                >
                  <div class="drag-handle">
                    <i class="fas fa-grip-vertical"></i>
                  </div>
                  <div class="field-info">
                    <div class="field-name">{{ field.name }}</div>
                    <div class="field-type">{{ getFieldTypeLabel(field.type) }}</div>
                  </div>
                  <div class="field-actions">
                    <button
                      :class="['visibility-btn', { hidden: field.hidden }]"
                      @click.stop="toggleFieldVisibility(field)"
                    >
                      <i :class="field.hidden ? 'fas fa-eye-slash' : 'fas fa-eye'"></i>
                    </button>
                    <button class="action-btn" @click.stop="duplicateField(field)">
                      <i class="fas fa-copy"></i>
                    </button>
                    <button class="action-btn danger" @click.stop="deleteField(field.id)">
                      <i class="fas fa-trash"></i>
                    </button>
                  </div>
                </div>
              </template>
            </draggable>
          </div>

          <!-- Field Configuration -->
          <div class="field-config">
            <div v-if="!selectedField" class="no-selection">
              <i class="fas fa-mouse-pointer"></i>
              <p>选择一个字段进行配置</p>
            </div>

            <div v-else class="config-form">
              <h3>{{ selectedField.id ? '编辑字段' : '新建字段' }}</h3>

              <!-- Basic Configuration -->
              <div class="config-section">
                <h4>基本配置</h4>

                <div class="form-group">
                  <label>字段名称</label>
                  <input v-model="selectedField.name" type="text" />
                </div>

                <div class="form-group">
                  <label>字段类型</label>
                  <select
                    v-model="selectedField.type"
                    :disabled="!!selectedField.id"
                    @change="onFieldTypeChange"
                  >
                    <option value="text">单行文本</option>
                    <option value="number">数字</option>
                    <option value="select">单选</option>
                    <option value="multiSelect">多选</option>
                    <option value="date">日期</option>
                    <option value="checkbox">复选框</option>
                    <option value="url">URL</option>
                    <option value="email">邮箱</option>
                    <option value="phone">电话</option>
                    <option value="richText">多行文本</option>
                    <option value="image">图片</option>
                    <option value="file">附件</option>
                    <option value="rating">评分</option>
                    <option value="progress">进度</option>
                    <option value="formula">公式</option>
                    <option value="rollup">汇总</option>
                    <option value="relation">关联</option>
                    <option value="ai">AI 自动填充</option>
                  </select>
                </div>

                <div class="form-group">
                  <label>描述</label>
                  <textarea v-model="selectedField.description" rows="3"></textarea>
                </div>
              </div>

              <!-- Type-specific Configuration -->
              <div v-if="hasTypeConfig" class="config-section">
                <h4>字段配置</h4>

                <!-- Select/Multi-select Options -->
                <template
                  v-if="selectedField.type === 'select' || selectedField.type === 'multiSelect'"
                >
                  <div class="form-group">
                    <label>选项</label>
                    <div class="options-list">
                      <div
                        v-for="(option, index) in selectedField.options"
                        :key="index"
                        class="option-item"
                      >
                        <input v-model="option.label" type="text" placeholder="标签" />
                        <input v-model="option.value" type="text" placeholder="值" />
                        <select v-model="option.color">
                          <option value="blue">蓝色</option>
                          <option value="green">绿色</option>
                          <option value="yellow">黄色</option>
                          <option value="red">红色</option>
                          <option value="purple">紫色</option>
                          <option value="pink">粉色</option>
                          <option value="gray">灰色</option>
                        </select>
                        <button class="remove-btn" @click="removeOption(index)">
                          <i class="fas fa-times"></i>
                        </button>
                      </div>
                      <button class="add-option-btn" @click="addOption">
                        <i class="fas fa-plus"></i>
                        添加选项
                      </button>
                    </div>
                  </div>
                </template>

                <!-- Number Configuration -->
                <template v-if="selectedField.type === 'number'">
                  <div class="form-group">
                    <label>
                      <input v-model="selectedField.format.currency" type="checkbox" />
                      货币格式
                    </label>
                  </div>
                  <div v-if="selectedField.format.currency" class="form-group">
                    <label>货币符号</label>
                    <select v-model="selectedField.format.symbol">
                      <option value="¥">¥ 人民币</option>
                      <option value="$">$ 美元</option>
                      <option value="€">€ 欧元</option>
                    </select>
                  </div>
                  <div class="form-group">
                    <label>小数位数</label>
                    <input
                      v-model.number="selectedField.format.decimals"
                      type="number"
                      min="0"
                      max="10"
                    />
                  </div>
                </template>

                <!-- Formula Configuration -->
                <template v-if="selectedField.type === 'formula'">
                  <div class="form-group">
                    <label>公式</label>
                    <textarea
                      v-model="selectedField.formula"
                      placeholder="例如: {price} * {quantity}"
                      rows="3"
                    ></textarea>
                    <div class="formula-help">
                      <p>使用 {字段名} 引用其他字段</p>
                      <p>支持运算符: +, -, *, /, (, )</p>
                    </div>
                  </div>
                </template>

                <!-- Rollup Configuration -->
                <template v-if="selectedField.type === 'rollup'">
                  <div class="form-group">
                    <label>关联表</label>
                    <select v-model="selectedField.relationTableId">
                      <option value="">选择关联表</option>
                      <option v-for="tbl in availableTables" :key="tbl.id" :value="tbl.id">
                        {{ tbl.name }}
                      </option>
                    </select>
                  </div>
                  <div class="form-group">
                    <label>汇总字段</label>
                    <select v-model="selectedField.rollupFieldId">
                      <option value="">选择字段</option>
                    </select>
                  </div>
                  <div class="form-group">
                    <label>计算方式</label>
                    <select v-model="selectedField.rollupFunction">
                      <option value="count">计数</option>
                      <option value="sum">求和</option>
                      <option value="average">平均值</option>
                      <option value="min">最小值</option>
                      <option value="max">最大值</option>
                    </select>
                  </div>
                </template>

                <!-- Relation Configuration -->
                <template v-if="selectedField.type === 'relation'">
                  <div class="form-group">
                    <label>关联表</label>
                    <select v-model="selectedField.relationTableId">
                      <option value="">选择关联表</option>
                      <option v-for="tbl in availableTables" :key="tbl.id" :value="tbl.id">
                        {{ tbl.name }}
                      </option>
                    </select>
                  </div>
                  <div class="form-group">
                    <label>显示字段</label>
                    <select v-model="selectedField.relationTitleField">
                      <option value="">选择字段</option>
                    </select>
                  </div>
                </template>

                <!-- AI Configuration -->
                <template v-if="selectedField.type === 'ai'">
                  <div class="form-group">
                    <label>AI 提示词</label>
                    <textarea
                      v-model="selectedField.aiPrompt"
                      placeholder="描述 AI 应该生成什么内容..."
                      rows="4"
                    ></textarea>
                  </div>
                  <div class="form-group">
                    <label>生成方式</label>
                    <select v-model="selectedField.aiTrigger">
                      <option value="manual">手动生成</option>
                      <option value="onCreate">创建记录时</option>
                      <option value="onUpdate">更新记录时</option>
                    </select>
                  </div>
                </template>

                <!-- Rating Configuration -->
                <template v-if="selectedField.type === 'rating'">
                  <div class="form-group">
                    <label>最高评分</label>
                    <input
                      v-model.number="selectedField.maxRating"
                      type="number"
                      min="1"
                      max="10"
                    />
                  </div>
                </template>
              </div>

              <!-- Advanced Configuration -->
              <div class="config-section">
                <h4>高级选项</h4>

                <div class="form-group">
                  <label>
                    <input v-model="selectedField.required" type="checkbox" />
                    必填字段
                  </label>
                </div>

                <div class="form-group">
                  <label>
                    <input v-model="selectedField.unique" type="checkbox" />
                    唯一值
                  </label>
                </div>

                <div class="form-group">
                  <label>
                    <input v-model="selectedField.isTitleField" type="checkbox" />
                    用作记录标题
                  </label>
                </div>

                <div v-if="selectedField.type === 'select'" class="form-group">
                  <label>
                    <input v-model="selectedField.isKanbanField" type="checkbox" />
                    看板分组字段
                  </label>
                </div>

                <div v-if="selectedField.type === 'date'" class="form-group">
                  <label>
                    <input v-model="selectedField.isStartDate" type="checkbox" />
                    开始日期
                  </label>
                </div>

                <div v-if="selectedField.type === 'date'" class="form-group">
                  <label>
                    <input v-model="selectedField.isEndDate" type="checkbox" />
                    结束日期
                  </label>
                </div>
              </div>

              <!-- Actions -->
              <div class="config-actions">
                <button class="save-btn" @click="saveField">
                  {{ selectedField.id ? '保存' : '创建' }}
                </button>
                <button class="cancel-btn" @click="cancelEdit">取消</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, watch } from 'vue'
  import draggable from 'vuedraggable'

  // Props
  const props = defineProps({
    table: {
      type: Object,
      required: true,
    },
    fields: {
      type: Array,
      required: true,
    },
  })

  // Emits
  const emit = defineEmits(['close', 'update'])

  // Refs
  const localFields = ref([...props.fields])
  const selectedField = ref(null)
  const availableTables = ref([]) // Would fetch from API

  // Computed
  const hasTypeConfig = computed(() => {
    return [
      'select',
      'multiSelect',
      'number',
      'formula',
      'rollup',
      'relation',
      'ai',
      'rating',
    ].includes(selectedField.value?.type)
  })

  // Watch
  watch(
    () => props.fields,
    newFields => {
      localFields.value = [...newFields]
    }
  )

  // Methods
  const getFieldTypeLabel = type => {
    const labels = {
      text: '单行文本',
      number: '数字',
      select: '单选',
      multiSelect: '多选',
      date: '日期',
      checkbox: '复选框',
      url: 'URL',
      email: '邮箱',
      phone: '电话',
      richText: '多行文本',
      image: '图片',
      file: '附件',
      rating: '评分',
      progress: '进度',
      formula: '公式',
      rollup: '汇总',
      relation: '关联',
      ai: 'AI 自动填充',
    }
    return labels[type] || type
  }

  const selectField = field => {
    selectedField.value = { ...field }
    if (!selectedField.value.options) {
      selectedField.value.options = []
    }
    if (!selectedField.value.format) {
      selectedField.value.format = {}
    }
  }

  const addField = () => {
    const newField = {
      id: null,
      name: '新字段',
      type: 'text',
      description: '',
      required: false,
      unique: false,
      hidden: false,
      isTitleField: false,
      options: [],
      format: {},
      formula: '',
      aiPrompt: '',
      aiTrigger: 'manual',
      maxRating: 5,
      relationTableId: '',
      relationTitleField: '',
      rollupFieldId: '',
      rollupFunction: 'count',
    }
    selectField(newField)
  }

  const duplicateField = field => {
    const duplicated = {
      ...field,
      id: null,
      name: field.name + ' (副本)',
    }
    localFields.value.push(duplicated)
    emit('update', localFields.value)
  }

  const deleteField = fieldId => {
    if (confirm('确定要删除这个字段吗？')) {
      const index = localFields.value.findIndex(f => f.id === fieldId)
      if (index > -1) {
        localFields.value.splice(index, 1)
        if (selectedField.value?.id === fieldId) {
          selectedField.value = null
        }
        emit('update', localFields.value)
      }
    }
  }

  const toggleFieldVisibility = field => {
    field.hidden = !field.hidden
    emit('update', localFields.value)
  }

  const onFieldReorder = () => {
    emit('update', localFields.value)
  }

  const onFieldTypeChange = () => {
    // Reset type-specific properties
    selectedField.value.options = []
    selectedField.value.format = {}
    selectedField.value.formula = ''
    selectedField.value.aiPrompt = ''
  }

  const addOption = () => {
    selectedField.value.options.push({
      label: '',
      value: '',
      color: 'blue',
    })
  }

  const removeOption = index => {
    selectedField.value.options.splice(index, 1)
  }

  const saveField = () => {
    if (!selectedField.value.id) {
      // Add new field
      selectedField.value.id = Date.now().toString()
      localFields.value.push(selectedField.value)
    } else {
      // Update existing field
      const index = localFields.value.findIndex(f => f.id === selectedField.value.id)
      if (index > -1) {
        localFields.value[index] = selectedField.value
      }
    }
    emit('update', localFields.value)
    selectedField.value = null
  }

  const cancelEdit = () => {
    selectedField.value = null
  }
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
    max-width: 1200px;
    height: 80vh;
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
    display: flex;
    overflow: hidden;
  }

  .field-list {
    width: 350px;
    border-right: 1px solid #e5e7eb;
    display: flex;
    flex-direction: column;
  }

  .list-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 20px;
    border-bottom: 1px solid #e5e7eb;
  }

  .list-header h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
  }

  .add-btn {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 6px 12px;
    background: #3b82f6;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    transition: background-color 0.2s;
  }

  .add-btn:hover {
    background: #2563eb;
  }

  .field-list-content {
    flex: 1;
    overflow-y: auto;
    padding: 8px;
  }

  .field-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    border-radius: 8px;
    cursor: pointer;
    transition: background-color 0.2s;
  }

  .field-item:hover {
    background: #f3f4f6;
  }

  .field-item.active {
    background: #eff6ff;
  }

  .drag-handle {
    color: #9ca3af;
    cursor: grab;
  }

  .drag-handle:active {
    cursor: grabbing;
  }

  .field-info {
    flex: 1;
  }

  .field-name {
    font-weight: 500;
    color: #111827;
  }

  .field-type {
    font-size: 12px;
    color: #6b7280;
  }

  .field-actions {
    display: flex;
    gap: 4px;
    opacity: 0;
    transition: opacity 0.2s;
  }

  .field-item:hover .field-actions {
    opacity: 1;
  }

  .visibility-btn,
  .action-btn {
    width: 28px;
    height: 28px;
    border: none;
    background: none;
    color: #6b7280;
    cursor: pointer;
    border-radius: 4px;
    transition: all 0.2s;
  }

  .visibility-btn:hover,
  .action-btn:hover {
    background: #e5e7eb;
  }

  .visibility-btn.hidden {
    color: #9ca3af;
  }

  .action-btn.danger:hover {
    background: #fef2f2;
    color: #ef4444;
  }

  .field-config {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .no-selection {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: #9ca3af;
  }

  .no-selection i {
    font-size: 48px;
    margin-bottom: 16px;
  }

  .config-form {
    flex: 1;
    overflow-y: auto;
    padding: 20px 24px;
  }

  .config-form h3 {
    margin: 0 0 20px 0;
    font-size: 16px;
    font-weight: 600;
  }

  .config-section {
    margin-bottom: 24px;
    padding-bottom: 24px;
    border-bottom: 1px solid #e5e7eb;
  }

  .config-section:last-child {
    border-bottom: none;
  }

  .config-section h4 {
    margin: 0 0 16px 0;
    font-size: 14px;
    font-weight: 600;
    color: #374151;
  }

  .form-group {
    margin-bottom: 16px;
  }

  .form-group label {
    display: block;
    margin-bottom: 6px;
    font-size: 14px;
    font-weight: 500;
    color: #374151;
  }

  .form-group input,
  .form-group select,
  .form-group textarea {
    width: 100%;
    padding: 8px 12px;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    outline: none;
  }

  .form-group input:focus,
  .form-group select:focus,
  .form-group textarea:focus {
    border-color: #3b82f6;
    box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.1);
  }

  .form-group input[type='checkbox'] {
    width: auto;
    margin-right: 8px;
  }

  .options-list {
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    padding: 8px;
  }

  .option-item {
    display: flex;
    gap: 8px;
    margin-bottom: 8px;
  }

  .option-item:last-child {
    margin-bottom: 0;
  }

  .option-item input,
  .option-item select {
    padding: 4px 8px;
    font-size: 13px;
  }

  .option-item input[type='text'] {
    flex: 1;
  }

  .remove-btn {
    width: 28px;
    height: 28px;
    border: none;
    background: #ef4444;
    color: white;
    border-radius: 4px;
    cursor: pointer;
    transition: background-color 0.2s;
  }

  .remove-btn:hover {
    background: #dc2626;
  }

  .add-option-btn {
    width: 100%;
    padding: 8px;
    border: 1px dashed #d1d5db;
    background: none;
    color: #6b7280;
    border-radius: 4px;
    cursor: pointer;
    transition: all 0.2s;
  }

  .add-option-btn:hover {
    border-color: #3b82f6;
    color: #3b82f6;
  }

  .formula-help {
    margin-top: 8px;
    padding: 8px 12px;
    background: #f3f4f6;
    border-radius: 6px;
    font-size: 12px;
    color: #6b7280;
  }

  .formula-help p {
    margin: 0;
    line-height: 1.5;
  }

  .config-actions {
    display: flex;
    gap: 12px;
    padding-top: 20px;
    border-top: 1px solid #e5e7eb;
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
  }

  .save-btn:hover {
    background: #2563eb;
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
