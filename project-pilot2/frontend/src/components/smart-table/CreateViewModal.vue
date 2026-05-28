<template>
  <div class="create-view-modal">
    <div class="modal-overlay" @click="$emit('close')">
      <div class="modal" @click.stop>
        <div class="modal-header">
          <h2>创建新视图</h2>
          <button class="close-btn" @click="$emit('close')">
            <i class="fas fa-times"></i>
          </button>
        </div>

        <div class="modal-body">
          <form class="view-form" @submit.prevent="handleCreate">
            <!-- Basic Info -->
            <div class="form-section">
              <h3>基本信息</h3>

              <div class="form-group">
                <label>视图名称</label>
                <input v-model="viewData.name" type="text" required placeholder="例如：任务看板" />
              </div>

              <div class="form-group">
                <label>视图类型</label>
                <div class="view-types">
                  <div
                    v-for="type in viewTypes"
                    :key="type.value"
                    :class="['view-type-item', { active: viewData.type === type.value }]"
                    @click="viewData.type = type.value"
                  >
                    <i :class="type.icon"></i>
                    <div class="type-info">
                      <div class="type-name">{{ type.name }}</div>
                      <div class="type-description">{{ type.description }}</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- View-specific Configuration -->
            <div v-if="viewData.type" class="form-section">
              <h3>视图配置</h3>

              <!-- Kanban Configuration -->
              <template v-if="viewData.type === 'kanban'">
                <div class="form-group">
                  <label>分组字段</label>
                  <select v-model="viewData.config.groupFieldId" required>
                    <option value="">选择字段</option>
                    <option v-for="field in selectFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>显示字段</label>
                  <div class="field-selector">
                    <div v-for="field in visibleFields" :key="field.id" class="field-checkbox">
                      <input
                        :id="`kanban-field-${field.id}`"
                        v-model="viewData.config.fieldIds"
                        type="checkbox"
                        :value="field.id"
                      />
                      <label :for="`kanban-field-${field.id}`">
                        {{ field.name }}
                      </label>
                    </div>
                  </div>
                </div>
              </template>

              <!-- Calendar Configuration -->
              <template v-else-if="viewData.type === 'calendar'">
                <div class="form-group">
                  <label>日期字段</label>
                  <select v-model="viewData.config.dateFieldId" required>
                    <option value="">选择日期字段</option>
                    <option v-for="field in dateFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>标题字段</label>
                  <select v-model="viewData.config.titleFieldId" required>
                    <option value="">选择字段</option>
                    <option v-for="field in textFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>颜色字段</label>
                  <select v-model="viewData.config.colorFieldId">
                    <option value="">无</option>
                    <option v-for="field in selectFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>
              </template>

              <!-- Gantt Configuration -->
              <template v-else-if="viewData.type === 'gantt'">
                <div class="form-group">
                  <label>开始日期字段</label>
                  <select v-model="viewData.config.startDateFieldId" required>
                    <option value="">选择字段</option>
                    <option v-for="field in dateFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>结束日期字段</label>
                  <select v-model="viewData.config.endDateFieldId" required>
                    <option value="">选择字段</option>
                    <option v-for="field in dateFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>进度字段</label>
                  <select v-model="viewData.config.progressFieldId">
                    <option value="">无</option>
                    <option v-for="field in progressFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>依赖字段</label>
                  <select v-model="viewData.config.dependencyFieldId">
                    <option value="">无</option>
                    <option v-for="field in relationFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>
              </template>

              <!-- Gallery Configuration -->
              <template v-else-if="viewData.type === 'gallery'">
                <div class="form-group">
                  <label>图片字段</label>
                  <select v-model="viewData.config.imageFieldId" required>
                    <option value="">选择图片字段</option>
                    <option v-for="field in imageFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>标题字段</label>
                  <select v-model="viewData.config.titleFieldId" required>
                    <option value="">选择字段</option>
                    <option v-for="field in textFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>描述字段</label>
                  <select v-model="viewData.config.descriptionFieldId">
                    <option value="">无</option>
                    <option v-for="field in textFields" :key="field.id" :value="field.id">
                      {{ field.name }}
                    </option>
                  </select>
                </div>

                <div class="form-group">
                  <label>卡片大小</label>
                  <select v-model="viewData.config.cardSize">
                    <option value="small">小</option>
                    <option value="medium">中</option>
                    <option value="large">大</option>
                  </select>
                </div>
              </template>

              <!-- Table Configuration -->
              <template v-else-if="viewData.type === 'table'">
                <div class="form-group">
                  <label>显示字段</label>
                  <div class="field-selector">
                    <div class="field-selector-header">
                      <label>
                        <input v-model="selectAll" type="checkbox" @change="toggleAllFields" />
                        全选
                      </label>
                    </div>
                    <div v-for="field in visibleFields" :key="field.id" class="field-checkbox">
                      <input
                        :id="`table-field-${field.id}`"
                        v-model="viewData.config.fieldIds"
                        type="checkbox"
                        :value="field.id"
                      />
                      <label :for="`table-field-${field.id}`">
                        {{ field.name }}
                      </label>
                    </div>
                  </div>
                </div>

                <div class="form-group">
                  <label>默认排序</label>
                  <div class="sort-config">
                    <select v-model="viewData.config.sortFieldId">
                      <option value="">选择字段</option>
                      <option v-for="field in sortableFields" :key="field.id" :value="field.id">
                        {{ field.name }}
                      </option>
                    </select>
                    <select v-model="viewData.config.sortOrder">
                      <option value="asc">升序</option>
                      <option value="desc">降序</option>
                    </select>
                  </div>
                </div>
              </template>
            </div>

            <!-- Advanced Options -->
            <div class="form-section">
              <h3>高级选项</h3>

              <div class="form-group">
                <label>
                  <input v-model="viewData.isDefault" type="checkbox" />
                  设为默认视图
                </label>
              </div>

              <div class="form-group">
                <label>
                  <input v-model="viewData.isLocked" type="checkbox" />
                  锁定视图（不可编辑）
                </label>
              </div>

              <div class="form-group">
                <label>描述</label>
                <textarea
                  v-model="viewData.description"
                  rows="3"
                  placeholder="视图描述..."
                ></textarea>
              </div>
            </div>

            <!-- Actions -->
            <div class="form-actions">
              <button type="submit" class="create-btn">
                <i class="fas fa-plus"></i>
                创建视图
              </button>
              <button type="button" class="cancel-btn" @click="$emit('close')">取消</button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, watch } from 'vue'
  import { viewApi } from '@/api'

  // Props
  const props = defineProps({
    table: {
      type: Object,
      required: true,
    },
  })

  // Emits
  const emit = defineEmits(['close', 'create'])

  // Refs
  const selectAll = ref(false)
  const viewData = ref({
    name: '',
    type: '',
    description: '',
    isDefault: false,
    isLocked: false,
    config: {
      fieldIds: [],
      groupFieldId: '',
      dateFieldId: '',
      titleFieldId: '',
      colorFieldId: '',
      startDateFieldId: '',
      endDateFieldId: '',
      progressFieldId: '',
      dependencyFieldId: '',
      imageFieldId: '',
      descriptionFieldId: '',
      cardSize: 'medium',
      sortFieldId: '',
      sortOrder: 'asc',
    },
  })

  // View types
  const viewTypes = [
    {
      value: 'table',
      name: '表格',
      icon: 'fas fa-table',
      description: '以表格形式展示数据',
    },
    {
      value: 'kanban',
      name: '看板',
      icon: 'fas fa-columns',
      description: '按状态分组展示任务',
    },
    {
      value: 'calendar',
      name: '日历',
      icon: 'fas fa-calendar',
      description: '以日历形式展示事件',
    },
    {
      value: 'gantt',
      name: '甘特图',
      icon: 'fas fa-chart-gantt',
      description: '展示项目时间线和依赖关系',
    },
    {
      value: 'gallery',
      name: '画廊',
      icon: 'fas fa-images',
      description: '以卡片形式展示图片和内容',
    },
  ]

  // Computed
  const visibleFields = computed(() => {
    // In a real implementation, this would come from props.table.fields
    return [
      { id: '1', name: '标题', type: 'text' },
      { id: '2', name: '状态', type: 'select' },
      { id: '3', name: '负责人', type: 'relation' },
      { id: '4', name: '开始日期', type: 'date' },
      { id: '5', name: '结束日期', type: 'date' },
      { id: '6', name: '进度', type: 'progress' },
      { id: '7', name: '描述', type: 'richText' },
      { id: '8', name: '图片', type: 'image' },
    ]
  })

  const selectFields = computed(() => {
    return visibleFields.value.filter(f => f.type === 'select')
  })

  const dateFields = computed(() => {
    return visibleFields.value.filter(f => f.type === 'date')
  })

  const textFields = computed(() => {
    return visibleFields.value.filter(f => ['text', 'richText'].includes(f.type))
  })

  const imageFields = computed(() => {
    return visibleFields.value.filter(f => f.type === 'image')
  })

  const progressFields = computed(() => {
    return visibleFields.value.filter(f => f.type === 'progress')
  })

  const relationFields = computed(() => {
    return visibleFields.value.filter(f => f.type === 'relation')
  })

  const sortableFields = computed(() => {
    return visibleFields.value.filter(f => ['text', 'number', 'date', 'select'].includes(f.type))
  })

  // Watch for view type change
  watch(
    () => viewData.value.type,
    () => {
      // Reset config when type changes
      viewData.value.config.fieldIds = []
      viewData.value.config.groupFieldId = ''
      viewData.value.config.dateFieldId = ''
      viewData.value.config.titleFieldId = ''
      // ... reset other config fields
    }
  )

  // Watch for select all changes
  watch(selectAll, value => {
    if (value) {
      viewData.value.config.fieldIds = visibleFields.value.map(f => f.id)
    } else {
      viewData.value.config.fieldIds = []
    }
  })

  // Watch for fieldIds changes
  watch(
    () => viewData.value.config.fieldIds,
    value => {
      selectAll.value = value.length === visibleFields.value.length
    }
  )

  // Methods
  const toggleAllFields = () => {
    if (selectAll.value) {
      viewData.value.config.fieldIds = visibleFields.value.map(f => f.id)
    } else {
      viewData.value.config.fieldIds = []
    }
  }

  const handleCreate = async () => {
    try {
      const newView = {
        ...viewData.value,
        tableId: props.table.id,
      }

      const response = await viewApi.createView(props.table.id, newView)
      emit('create', response.data)
      emit('close')
    } catch (error) {
      console.error('Failed to create view:', error)
      alert('创建视图失败，请稍后重试')
    }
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
    max-width: 700px;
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

  .view-form {
    display: flex;
    flex-direction: column;
    gap: 24px;
  }

  .form-section {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .form-section h3 {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: #111827;
  }

  .form-group {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .form-group label {
    font-size: 14px;
    font-weight: 500;
    color: #374151;
  }

  .form-group input,
  .form-group select,
  .form-group textarea {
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

  .view-types {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
    gap: 12px;
  }

  .view-type-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    border: 2px solid #e5e7eb;
    border-radius: 8px;
    cursor: pointer;
    transition: all 0.2s;
  }

  .view-type-item:hover {
    border-color: #d1d5db;
  }

  .view-type-item.active {
    border-color: #3b82f6;
    background: #eff6ff;
  }

  .view-type-item i {
    font-size: 20px;
    color: #6b7280;
  }

  .view-type-item.active i {
    color: #3b82f6;
  }

  .type-info {
    flex: 1;
  }

  .type-name {
    font-weight: 500;
    color: #111827;
  }

  .type-description {
    font-size: 12px;
    color: #6b7280;
    margin-top: 2px;
  }

  .field-selector {
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    padding: 12px;
    max-height: 200px;
    overflow-y: auto;
  }

  .field-selector-header {
    padding-bottom: 8px;
    border-bottom: 1px solid #f3f4f6;
    margin-bottom: 8px;
  }

  .field-checkbox {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 6px;
  }

  .field-checkbox:last-child {
    margin-bottom: 0;
  }

  .field-checkbox input[type='checkbox'] {
    width: auto;
  }

  .field-checkbox label {
    cursor: pointer;
    font-weight: normal;
  }

  .sort-config {
    display: flex;
    gap: 8px;
  }

  .sort-config select {
    flex: 1;
  }

  .form-actions {
    display: flex;
    gap: 12px;
    padding-top: 20px;
    border-top: 1px solid #e5e7eb;
    margin-top: 20px;
  }

  .create-btn {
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

  .create-btn:hover {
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
