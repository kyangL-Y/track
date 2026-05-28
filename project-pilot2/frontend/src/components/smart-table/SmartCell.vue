<template>
  <div
    class="smart-cell"
    tabindex="0"
    @click="handleClick"
    @contextmenu="onCellContextMenu"
    @keydown="onCellKeydown"
    @copy="onCopy"
    @paste="onPaste"
  >
    <!-- Text Field -->
    <template v-if="field.type === 'text'">
      <input
        v-if="isEditing"
        ref="inputRef"
        v-model="editValue"
        class="cell-input"
        @blur="save"
        @keydown.enter="save"
        @keydown.esc="cancel"
      />
      <span v-else class="cell-value">{{ displayValue || '点击编辑' }}</span>
    </template>

    <!-- Number Field -->
    <template v-else-if="field.type === 'number'">
      <input
        v-if="isEditing"
        ref="inputRef"
        v-model.number="editValue"
        type="number"
        class="cell-input number-input"
        @blur="save"
        @keydown.enter="save"
        @keydown.esc="cancel"
      />
      <span v-else class="cell-value number-value">{{ formatNumber(displayValue) }}</span>
    </template>

    <!-- Currency Field -->
    <template v-else-if="field.type === 'currency'">
      <input
        v-if="isEditing"
        ref="inputRef"
        v-model.number="editValue"
        type="number"
        class="cell-input number-input"
        @blur="save"
        @keydown.enter="save"
        @keydown.esc="cancel"
      />
      <span v-else class="cell-value cell-currency">{{ formatCurrencyValue(displayValue) }}</span>
    </template>

    <!-- Select Field -->
    <template v-else-if="field.type === 'select'">
      <div v-if="isEditing" class="cell-dropdown-wrapper">
        <div class="cell-dropdown">
          <div
            v-for="option in field.options"
            :key="option.value"
            :class="['cell-dropdown-item', { 'is-selected': editValue === option.value }]"
            @mousedown.prevent="selectOption(option.value)"
          >
            <span :class="['st-tag', `st-tag--${option.color || 'gray'}`]">{{ option.label }}</span>
            <i v-if="editValue === option.value" class="fas fa-check cell-dropdown-check"></i>
          </div>
        </div>
      </div>
      <span v-else-if="editValue" :class="['st-tag', `st-tag--${getOptionColor(editValue)}`]">
        {{ getOptionLabel(editValue) }}
      </span>
      <span v-else class="cell-value cell-empty"></span>
    </template>

    <!-- Multi-select Field -->
    <template v-else-if="field.type === 'multiSelect'">
      <div v-if="isEditing" class="cell-dropdown-wrapper">
        <div class="cell-dropdown">
          <div
            v-for="option in field.options"
            :key="option.value"
            :class="[
              'cell-dropdown-item',
              { 'is-selected': (editValue || []).includes(option.value) },
            ]"
            @mousedown.prevent="toggleMultiOption(option.value)"
          >
            <span :class="['st-tag', `st-tag--${option.color || 'gray'}`]">{{ option.label }}</span>
            <i
              v-if="(editValue || []).includes(option.value)"
              class="fas fa-check cell-dropdown-check"
            ></i>
          </div>
        </div>
      </div>
      <div v-else class="cell-tags">
        <span
          v-for="val in editValue || []"
          :key="val"
          :class="['st-tag', `st-tag--${getOptionColor(val)}`]"
        >
          {{ getOptionLabel(val) }}
        </span>
      </div>
    </template>

    <!-- Date Field -->
    <template v-else-if="field.type === 'date'">
      <input
        v-if="isEditing"
        ref="dateRef"
        v-model="editValue"
        type="date"
        class="cell-input cell-date-input"
        @blur="save"
        @change="save"
      />
      <span v-else class="cell-value cell-date">{{ formatDate(displayValue) }}</span>
    </template>

    <!-- Datetime Field -->
    <template v-else-if="field.type === 'datetime'">
      <input
        v-if="isEditing"
        ref="dateRef"
        v-model="editValue"
        type="datetime-local"
        class="cell-input cell-date-input"
        @blur="save"
        @change="save"
      />
      <span v-else class="cell-value cell-date">{{ formatDateTime(displayValue) }}</span>
    </template>

    <!-- Checkbox Field -->
    <template v-else-if="field.type === 'checkbox'">
      <div class="cell-checkbox-wrapper" @click.stop="toggleCheckbox">
        <div :class="['cell-checkbox-box', { checked: editValue }]">
          <i v-if="editValue" class="fas fa-check"></i>
        </div>
      </div>
    </template>

    <!-- URL Field -->
    <template v-else-if="field.type === 'url'">
      <input
        v-if="isEditing"
        ref="inputRef"
        v-model="editValue"
        class="cell-input"
        placeholder="https://"
        @blur="save"
        @keydown.enter="save"
        @keydown.esc="cancel"
      />
      <a v-else-if="editValue" :href="editValue" target="_blank" class="cell-link" @click.stop>
        {{ displayValue }}
        <i class="fas fa-external-link-alt cell-link-icon"></i>
      </a>
      <span v-else class="cell-value cell-empty"></span>
    </template>

    <!-- Email Field -->
    <template v-else-if="field.type === 'email'">
      <input
        v-if="isEditing"
        ref="inputRef"
        v-model="editValue"
        type="email"
        class="cell-input"
        @blur="save"
        @keydown.enter="save"
        @keydown.esc="cancel"
      />
      <a v-else-if="editValue" :href="`mailto:${editValue}`" class="cell-link" @click.stop>
        {{ editValue }}
      </a>
      <span v-else class="cell-value cell-empty"></span>
    </template>

    <!-- Phone Field -->
    <template v-else-if="field.type === 'phone'">
      <input
        v-if="isEditing"
        ref="inputRef"
        v-model="editValue"
        class="cell-input"
        @blur="save"
        @keydown.enter="save"
        @keydown.esc="cancel"
      />
      <a v-else-if="editValue" :href="`tel:${editValue}`" class="cell-link" @click.stop>
        {{ formatPhone(displayValue) }}
      </a>
      <span v-else class="cell-value cell-empty"></span>
    </template>

    <!-- Rich Text Field -->
    <template v-else-if="field.type === 'richText'">
      <div v-if="isEditing" class="rich-text-editor">
        <textarea
          ref="textareaRef"
          v-model="editValue"
          class="cell-textarea"
          @blur="save"
        ></textarea>
      </div>
      <div v-else v-safe-html="previewHtml" class="rich-text-preview"></div>
    </template>

    <!-- Formula Field -->
    <template v-else-if="field.type === 'formula'">
      <span class="cell-value">{{ calculateFormula() }}</span>
    </template>

    <!-- Rollup Field -->
    <template v-else-if="field.type === 'rollup'">
      <span class="cell-value cell-muted">{{ calculateRollup() }}</span>
    </template>

    <!-- Relation Field -->
    <template v-else-if="field.type === 'relation'">
      <div v-if="isEditing" class="relation-picker">
        <select
          ref="relationRef"
          v-model="editValue"
          class="cell-select"
          @blur="save"
          @change="save"
        >
          <option value=""></option>
          <option v-for="option in relationOptions" :key="option.id" :value="option.id">
            {{ option.title }}
          </option>
        </select>
      </div>
      <span v-else-if="relatedRecord" class="cell-relation">
        {{ relatedRecord.title }}
      </span>
      <span v-else class="cell-value cell-empty"></span>
    </template>

    <!-- AI Field -->
    <template v-else-if="field.type === 'ai'">
      <div class="ai-field">
        <span v-if="editValue" class="cell-value">{{ editValue }}</span>
        <span v-else class="cell-value cell-empty">AI 生成内容</span>
        <button :disabled="isGenerating" class="ai-generate-btn" @click.stop="generateAI">
          <i class="fas fa-magic"></i>
        </button>
      </div>
    </template>

    <!-- Image Field -->
    <template v-else-if="field.type === 'image'">
      <div class="image-field">
        <img
          v-if="editValue"
          :src="editValue"
          :alt="field.name"
          class="cell-image"
          @click.stop="previewImage"
        />
        <div v-else class="image-placeholder" @click.stop="uploadImage">
          <i class="fas fa-image"></i>
        </div>
      </div>
    </template>

    <!-- File Field -->
    <template v-else-if="field.type === 'file'">
      <div v-if="editValue" class="file-field">
        <i class="fas fa-paperclip"></i>
        <a :href="editValue.url" @click.stop>{{ editValue.name }}</a>
      </div>
      <div v-else class="file-upload" @click.stop="uploadFile">
        <i class="fas fa-upload"></i>
        <span>上传文件</span>
      </div>
    </template>

    <!-- Rating Field -->
    <template v-else-if="field.type === 'rating'">
      <div class="rating-field">
        <i
          v-for="i in field.maxRating || 5"
          :key="i"
          :class="['fas', 'fa-star', { active: i <= (editValue || 0) }]"
          @click.stop="setRating(i)"
        ></i>
      </div>
    </template>

    <!-- Progress Field -->
    <template v-else-if="field.type === 'progress'">
      <div class="progress-field">
        <div class="progress-bar">
          <div class="progress-fill" :style="{ width: `${editValue || 0}%` }"></div>
        </div>
        <span class="progress-text">{{ editValue || 0 }}%</span>
      </div>
    </template>

    <!-- Person Field -->
    <template v-else-if="field.type === 'person'">
      <div class="person-field">
        <div class="person-avatar">
          <img :src="getUserAvatar(displayValue)" :alt="getUser(displayValue)" />
        </div>
        <span class="person-name">{{ getUser(displayValue) }}</span>
      </div>
    </template>

    <!-- Creator/Last Editor Fields -->
    <template v-else-if="field.type === 'creator' || field.type === 'lastEditor'">
      <div class="person-field">
        <div class="person-avatar">
          <img :src="getUserAvatar(displayValue)" :alt="getUser(displayValue)" />
        </div>
        <span class="person-name">{{ getUser(displayValue) }}</span>
      </div>
    </template>

    <!-- Created Time/Last Modified Fields -->
    <template v-else-if="field.type === 'createdTime' || field.type === 'lastModified'">
      <span class="cell-value cell-date">{{ formatDateTime(displayValue) }}</span>
    </template>

    <!-- Default Text Display -->
    <template v-else>
      <span class="cell-value">{{ displayValue }}</span>
    </template>

    <!-- Context Menu -->
    <Teleport to="body">
      <div
        v-if="contextMenu.show"
        class="cell-context-menu"
        :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }"
      >
        <div class="cell-context-menu-item" @mousedown.prevent="onContextCopy">
          <i class="fas fa-copy"></i>
          <span>复制值</span>
        </div>
        <div class="cell-context-menu-item" @mousedown.prevent="onContextPaste">
          <i class="fas fa-paste"></i>
          <span>粘贴</span>
        </div>
        <div
          class="cell-context-menu-item cell-context-menu-item--danger"
          @mousedown.prevent="onContextClear"
        >
          <i class="fas fa-eraser"></i>
          <span>清空</span>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
  import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
  import { aiApi, smartTableApi } from '@/api'
  import { escapeHtml } from '@/utils/html'
  import { evaluateFormula } from '@/utils/formula'

  // Props
  const props = defineProps({
    field: {
      type: Object,
      required: true,
    },
    value: {
      type: [String, Number, Boolean, Array, Object],
      default: null,
    },
    record: {
      type: Object,
      required: true,
    },
    compact: {
      type: Boolean,
      default: false,
    },
    rowIndex: {
      type: Number,
      default: -1,
    },
    colIndex: {
      type: Number,
      default: -1,
    },
  })

  // Emits
  const emit = defineEmits(['update', 'navigate', 'start-edit', 'end-edit', 'paste-value'])

  // Refs
  const inputRef = ref(null)
  const selectRef = ref(null)
  const dateRef = ref(null)
  const textareaRef = ref(null)
  const relationRef = ref(null)

  // State
  const isEditing = ref(false)
  const editValue = ref(props.value)
  const isGenerating = ref(false)
  const relatedRecord = ref(null)
  const relationOptions = ref([])

  // Context Menu
  const contextMenu = ref({ show: false, x: 0, y: 0 })

  // Computed
  const displayValue = computed(() => {
    return editValue.value
  })

  const previewHtml = computed(() => {
    if (!editValue.value) return ''
    const safe = escapeHtml(String(editValue.value))
    return safe
      .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
      .replace(/\*(.*?)\*/g, '<em>$1</em>')
      .replace(/\n/g, '<br>')
  })

  // Watch for value changes
  watch(
    () => props.value,
    newValue => {
      editValue.value = newValue
    }
  )

  // Watch for relation field changes
  watch(
    () => props.field.type,
    type => {
      if (type === 'relation' && props.field.relationTableId) {
        loadRelationOptions()
      }
    },
    { immediate: true }
  )

  // Close context menu on outside click
  const closeContextMenu = () => {
    contextMenu.value.show = false
  }

  onMounted(() => {
    document.addEventListener('click', closeContextMenu)
    document.addEventListener('contextmenu', closeContextMenu)
  })

  onBeforeUnmount(() => {
    document.removeEventListener('click', closeContextMenu)
    document.removeEventListener('contextmenu', closeContextMenu)
  })

  // --- Context Menu ---
  const onCellContextMenu = event => {
    event.preventDefault()
    event.stopPropagation()
    contextMenu.value = {
      show: true,
      x: event.clientX,
      y: event.clientY,
    }
  }

  const getDisplayText = () => {
    const val = editValue.value
    if (val === null || val === undefined) return ''
    if (Array.isArray(val)) return val.map(v => getOptionLabel(v)).join(', ')
    if (typeof val === 'object') return JSON.stringify(val)
    return String(val)
  }

  const onContextCopy = () => {
    navigator.clipboard.writeText(getDisplayText())
    contextMenu.value.show = false
  }

  const onContextPaste = async () => {
    try {
      const text = await navigator.clipboard.readText()
      emit('paste-value', text)
    } catch (_err) {
      // clipboard permission denied
    }
    contextMenu.value.show = false
  }

  const onContextClear = () => {
    const defaultVal = Array.isArray(editValue.value)
      ? []
      : props.field.type === 'checkbox'
        ? false
        : props.field.type === 'number' ||
            props.field.type === 'rating' ||
            props.field.type === 'progress'
          ? 0
          : ''
    editValue.value = defaultVal
    emit('update', defaultVal)
    contextMenu.value.show = false
  }

  // --- Keyboard Navigation ---
  const onCellKeydown = event => {
    if (isEditing.value) return // let editor handle keys
    switch (event.key) {
      case 'ArrowUp':
        event.preventDefault()
        emit('navigate', props.rowIndex - 1, props.colIndex)
        break
      case 'ArrowDown':
        event.preventDefault()
        emit('navigate', props.rowIndex + 1, props.colIndex)
        break
      case 'ArrowLeft':
        event.preventDefault()
        emit('navigate', props.rowIndex, props.colIndex - 1)
        break
      case 'ArrowRight':
        event.preventDefault()
        emit('navigate', props.rowIndex, props.colIndex + 1)
        break
      case 'Enter':
        event.preventDefault()
        handleClick()
        break
      case 'Escape':
        event.preventDefault()
        emit('end-edit')
        break
      case 'Tab':
        event.preventDefault()
        emit('navigate', props.rowIndex, props.colIndex + (event.shiftKey ? -1 : 1))
        break
    }
  }

  // --- Copy / Paste ---
  const onCopy = event => {
    if (isEditing.value) return
    event.preventDefault()
    event.clipboardData.setData('text/plain', getDisplayText())
  }

  const onPaste = event => {
    if (isEditing.value) return
    event.preventDefault()
    const text = event.clipboardData.getData('text')
    emit('paste-value', text)
  }

  // --- Select helpers ---
  const selectOption = value => {
    editValue.value = value
    save()
  }

  const toggleMultiOption = value => {
    const arr = Array.isArray(editValue.value) ? [...editValue.value] : []
    const idx = arr.indexOf(value)
    if (idx > -1) {
      arr.splice(idx, 1)
    } else {
      arr.push(value)
    }
    editValue.value = arr
    emit('update', arr)
  }

  const toggleCheckbox = () => {
    editValue.value = !editValue.value
    emit('update', editValue.value)
  }

  const formatCurrencyValue = value => {
    if (value === null || value === undefined) return ''
    const symbol = props.field.format?.symbol || '¥'
    return `${symbol} ${Number(value).toLocaleString()}`
  }

  // Methods
  const handleClick = () => {
    if (
      props.field.type === 'formula' ||
      props.field.type === 'rollup' ||
      props.field.type === 'creator' ||
      props.field.type === 'lastEditor' ||
      props.field.type === 'createdTime' ||
      props.field.type === 'lastModified' ||
      props.field.type === 'person'
    ) {
      return // These fields are not editable
    }

    isEditing.value = true
    nextTick(() => {
      switch (props.field.type) {
        case 'text':
        case 'number':
        case 'currency':
        case 'url':
        case 'email':
        case 'phone':
          inputRef.value?.focus()
          inputRef.value?.select()
          break
        case 'select':
        case 'multiSelect':
          // dropdown opens automatically
          break
        case 'relation':
          selectRef.value?.focus()
          break
        case 'date':
        case 'datetime':
          dateRef.value?.focus()
          break
        case 'richText':
          textareaRef.value?.focus()
          break
      }
    })
  }

  const save = () => {
    isEditing.value = false
    emit('update', editValue.value)
  }

  const cancel = () => {
    isEditing.value = false
    editValue.value = props.value
  }

  const getOptionLabel = value => {
    const options = Array.isArray(props.field.options)
      ? props.field.options
      : Array.isArray(props.field.options?.options)
        ? props.field.options.options
        : []
    if (!value || !options.length) return ''
    const option = options.find(opt => opt.value === value)
    return option ? option.label : value
  }

  const getOptionColor = value => {
    const options = Array.isArray(props.field.options)
      ? props.field.options
      : Array.isArray(props.field.options?.options)
        ? props.field.options.options
        : []
    if (!value || !options.length) return 'gray'
    const option = options.find(opt => opt.value === value)
    return option ? option.color || 'gray' : 'gray'
  }

  const formatNumber = value => {
    if (value === null || value === undefined) return ''
    return Number(value).toLocaleString()
  }

  const formatDate = value => {
    if (!value) return ''
    return new Date(value).toLocaleDateString('zh-CN')
  }

  const formatDateTime = value => {
    if (!value) return ''
    return new Date(value).toLocaleString('zh-CN')
  }

  const formatPhone = value => {
    if (!value) return ''
    return value.replace(/(\d{3})(\d{4})(\d{4})/, '$1-$2-$3')
  }

  const calculateFormula = () => {
    if (!props.field.formula) return ''
    try {
      return evaluateFormula(props.field.formula, props.record.values || {})
    } catch (error) {
      console.error('Formula error:', error)
      return 'Error'
    }
  }

  const calculateRollup = () => {
    return 'Rollup...'
  }

  const loadRelationOptions = async () => {
    try {
      const response = await smartTableApi.getRecords(props.field.relationTableId)
      relationOptions.value = response.records.map(record => ({
        id: record.id,
        title: record.values[props.field.relationTitleField] || 'Untitled',
      }))

      if (editValue.value) {
        relatedRecord.value = relationOptions.value.find(r => r.id === editValue.value)
      }
    } catch (error) {
      console.error('Failed to load relation options:', error)
    }
  }

  const generateAI = async () => {
    isGenerating.value = true
    try {
      const context = {
        tableName: props.record.tableName,
        fields: props.record.values,
        prompt: props.field.aiPrompt,
      }

      const response = await aiApi.generateContent({
        type: 'autofill',
        context,
      })

      editValue.value = response.content
      emit('update', editValue.value)
    } catch (error) {
      console.error('Failed to generate AI content:', error)
    } finally {
      isGenerating.value = false
    }
  }

  const setRating = value => {
    editValue.value = value
    emit('update', value)
  }

  const getUser = userId => {
    return 'User ' + userId
  }

  const getUserAvatar = userId => {
    return `https://api.dicebear.com/7.x/avataaars/svg?seed=${userId}`
  }

  const previewImage = () => {
    window.open(editValue.value, '_blank')
  }

  const uploadImage = () => {
    const input = document.createElement('input')
    input.type = 'file'
    input.accept = 'image/*'
    input.onchange = e => {
      const file = e.target.files[0]
      if (file) {
        console.log('Upload image:', file)
      }
    }
    input.click()
  }

  const uploadFile = () => {
    const input = document.createElement('input')
    input.type = 'file'
    input.onchange = e => {
      const file = e.target.files[0]
      if (file) {
        console.log('Upload file:', file)
      }
    }
    input.click()
  }
</script>

<style scoped>
  /* ── Feishu Cell Base ── */
  .smart-cell {
    min-height: var(--st-row-height-standard, 36px);
    padding: var(--st-cell-padding-y, 4px) var(--st-cell-padding-x, 8px);
    display: flex;
    align-items: center;
    cursor: pointer;
    position: relative;
    font-size: var(--st-text-base, 13px);
    color: var(--st-text-primary, #1f2329);
    line-height: var(--st-line-height, 1.5);
    outline: none;
  }

  .smart-cell:focus {
    box-shadow: inset 0 0 0 2px var(--st-brand, #3370ff);
  }

  /* ── Cell Values ── */
  .cell-value {
    width: 100%;
    color: var(--st-text-primary, #1f2329);
    font-size: var(--st-text-base, 13px);
  }

  .cell-empty {
    color: var(--st-text-disabled, #bbbfc4);
    font-size: var(--st-text-base, 13px);
  }

  .cell-muted {
    color: var(--st-text-secondary, #646a73);
  }

  /* ── Input / Editor ── */
  .cell-input {
    width: 100%;
    padding: var(--st-space-1, 4px) var(--st-space-2, 8px);
    border: 1px solid var(--st-border, #dee0e3);
    border-radius: var(--st-radius-sm, 4px);
    font-size: var(--st-text-base, 13px);
    color: var(--st-text-primary, #1f2329);
    background: var(--st-bg-surface, #ffffff);
    outline: none;
    transition:
      border-color var(--st-transition-fast, 100ms ease),
      box-shadow var(--st-transition-fast, 100ms ease);
  }

  .cell-input:focus {
    border-color: var(--st-border-focus, #3370ff);
    box-shadow: var(--st-shadow-brand, 0 0 0 3px rgba(51, 112, 255, 0.15));
  }

  .number-input {
    text-align: right;
  }

  .cell-date-input {
    color: var(--st-text-secondary, #646a73);
  }

  .cell-select {
    width: 100%;
    padding: var(--st-space-1, 4px) var(--st-space-2, 8px);
    border: 1px solid var(--st-border, #dee0e3);
    border-radius: var(--st-radius-sm, 4px);
    font-size: var(--st-text-base, 13px);
    color: var(--st-text-primary, #1f2329);
    background: var(--st-bg-surface, #ffffff);
    outline: none;
    cursor: pointer;
  }

  .cell-select:focus {
    border-color: var(--st-border-focus, #3370ff);
    box-shadow: var(--st-shadow-brand, 0 0 0 3px rgba(51, 112, 255, 0.15));
  }

  /* ── Dropdown (select/multi-select) ── */
  .cell-dropdown-wrapper {
    position: absolute;
    left: 0;
    top: 100%;
    width: 100%;
    min-width: 180px;
    z-index: var(--st-z-dropdown, 100);
  }

  .cell-dropdown {
    background: var(--st-bg-elevated, #ffffff);
    border-radius: var(--st-radius-md, 6px);
    box-shadow: var(--st-shadow-md, 0 4px 14px rgba(0, 0, 0, 0.1));
    padding: var(--st-space-1, 4px) 0;
    max-height: 240px;
    overflow-y: auto;
  }

  .cell-dropdown-item {
    padding: var(--st-space-2, 8px) var(--st-space-3, 12px);
    display: flex;
    align-items: center;
    justify-content: space-between;
    cursor: pointer;
    transition: background var(--st-transition-fast, 100ms ease);
  }

  .cell-dropdown-item:hover {
    background: var(--st-bg-hover, #f0f1f2);
  }

  .cell-dropdown-item.is-selected {
    background: var(--st-bg-active, #e8f0ff);
  }

  .cell-dropdown-check {
    color: var(--st-brand, #3370ff);
    font-size: var(--st-text-sm, 12px);
  }

  /* ── Tags (select badges) ── */
  .cell-tags {
    display: flex;
    flex-wrap: wrap;
    gap: var(--st-space-1, 4px);
  }

  /* Use global .st-tag from feishu.css — scoped aliases */
  .st-tag {
    display: inline-flex;
    align-items: center;
    border-radius: var(--st-radius-full, 999px);
    padding: 2px var(--st-space-2, 8px);
    font-size: var(--st-text-sm, 12px);
    font-weight: var(--st-font-weight-medium, 500);
    line-height: var(--st-line-height-tight, 1.25);
    white-space: nowrap;
  }

  .st-tag--blue {
    background: var(--st-tag-blue-bg, #e8f0ff);
    color: var(--st-tag-blue-text, #245bdb);
  }
  .st-tag--green {
    background: var(--st-tag-green-bg, #e8fae8);
    color: var(--st-tag-green-text, #1f8c1f);
  }
  .st-tag--yellow {
    background: var(--st-tag-yellow-bg, #fff7e0);
    color: var(--st-tag-yellow-text, #cc7a00);
  }
  .st-tag--red {
    background: var(--st-tag-red-bg, #ffece8);
    color: var(--st-tag-red-text, #cc3833);
  }
  .st-tag--purple {
    background: var(--st-tag-purple-bg, #f0e8ff);
    color: var(--st-tag-purple-text, #6b3fc2);
  }
  .st-tag--cyan {
    background: var(--st-tag-cyan-bg, #e0f7fa);
    color: var(--st-tag-cyan-text, #0e7a8a);
  }
  .st-tag--orange {
    background: var(--st-tag-orange-bg, #fff0e0);
    color: var(--st-tag-orange-text, #cc6600);
  }
  .st-tag--pink {
    background: var(--st-tag-pink-bg, #ffe8f0);
    color: var(--st-tag-pink-text, #cc2266);
  }
  .st-tag--gray {
    background: var(--st-tag-gray-bg, #f0f1f2);
    color: var(--st-tag-gray-text, #646a73);
  }
  .st-tag--indigo {
    background: var(--st-tag-indigo-bg, #e8e8ff);
    color: var(--st-tag-indigo-text, #4040bf);
  }

  /* ── Date ── */
  .cell-date {
    color: var(--st-text-secondary, #646a73);
  }

  /* ── Checkbox ── */
  .cell-checkbox-wrapper {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .cell-checkbox-box {
    width: 16px;
    height: 16px;
    border: 1.5px solid var(--st-checkbox-border, #c4c6ca);
    border-radius: var(--st-radius-xs, 2px);
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: all var(--st-transition-fast, 100ms ease);
    font-size: 10px;
    color: var(--st-text-on-brand, #ffffff);
  }

  .cell-checkbox-box.checked {
    background: var(--st-checkbox-checked, #3370ff);
    border-color: var(--st-checkbox-checked, #3370ff);
  }

  /* ── Links (url/email/phone) ── */
  .cell-link {
    color: var(--st-text-link, #3370ff);
    text-decoration: none;
    display: flex;
    align-items: center;
    gap: var(--st-space-1, 4px);
    font-size: var(--st-text-base, 13px);
  }

  .cell-link:hover {
    text-decoration: underline;
  }

  .cell-link-icon {
    font-size: var(--st-text-xs, 11px);
    opacity: 0.6;
  }

  /* ── Currency ── */
  .cell-currency {
    text-align: left;
    font-variant-numeric: tabular-nums;
  }

  /* ── Rich Text ── */
  .rich-text-editor {
    width: 100%;
  }

  .cell-textarea {
    width: 100%;
    min-height: 80px;
    padding: var(--st-space-2, 8px);
    border: 1px solid var(--st-border, #dee0e3);
    border-radius: var(--st-radius-sm, 4px);
    font-size: var(--st-text-base, 13px);
    color: var(--st-text-primary, #1f2329);
    background: var(--st-bg-surface, #ffffff);
    outline: none;
    resize: vertical;
  }

  .cell-textarea:focus {
    border-color: var(--st-border-focus, #3370ff);
    box-shadow: var(--st-shadow-brand, 0 0 0 3px rgba(51, 112, 255, 0.15));
  }

  .rich-text-preview {
    width: 100%;
    font-size: var(--st-text-base, 13px);
    line-height: var(--st-line-height, 1.5);
    color: var(--st-text-primary, #1f2329);
  }

  /* ── Relation ── */
  .cell-relation {
    color: var(--st-text-link, #3370ff);
    font-weight: var(--st-font-weight-medium, 500);
    font-size: var(--st-text-base, 13px);
  }

  /* ── AI Field ── */
  .ai-field {
    display: flex;
    align-items: center;
    gap: var(--st-space-2, 8px);
    width: 100%;
  }

  .ai-generate-btn {
    width: 24px;
    height: 24px;
    border: none;
    background: var(--st-bg-hover, #f0f1f2);
    color: var(--st-text-muted, #8f959e);
    border-radius: var(--st-radius-sm, 4px);
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    transition: all var(--st-transition-fast, 100ms ease);
    flex-shrink: 0;
  }

  .ai-generate-btn:hover:not(:disabled) {
    background: var(--st-brand, #3370ff);
    color: var(--st-text-on-brand, #ffffff);
  }

  .ai-generate-btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  /* ── Image ── */
  .image-field {
    width: 100%;
    height: 100%;
  }

  .cell-image {
    max-width: 100%;
    max-height: 200px;
    object-fit: cover;
    border-radius: var(--st-radius-sm, 4px);
    cursor: pointer;
  }

  .image-placeholder {
    width: 100%;
    height: 100px;
    background: var(--st-bg-sunken, #f5f6f7);
    border: 2px dashed var(--st-border, #dee0e3);
    border-radius: var(--st-radius-sm, 4px);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--st-text-muted, #8f959e);
    cursor: pointer;
    transition: all var(--st-transition-fast, 100ms ease);
  }

  .image-placeholder:hover {
    background: var(--st-bg-hover, #f0f1f2);
    border-color: var(--st-brand, #3370ff);
  }

  /* ── File ── */
  .file-field {
    display: flex;
    align-items: center;
    gap: var(--st-space-2, 8px);
    color: var(--st-text-link, #3370ff);
    font-size: var(--st-text-base, 13px);
  }

  .file-upload {
    display: flex;
    align-items: center;
    gap: var(--st-space-2, 8px);
    color: var(--st-text-muted, #8f959e);
    font-size: var(--st-text-base, 13px);
    cursor: pointer;
  }

  .file-upload:hover {
    color: var(--st-text-link, #3370ff);
  }

  /* ── Rating ── */
  .rating-field {
    display: flex;
    gap: 2px;
  }

  .rating-field .fa-star {
    color: var(--st-rating-empty, #dee0e3);
    cursor: pointer;
    transition: color var(--st-transition-fast, 100ms ease);
    font-size: var(--st-text-md, 14px);
  }

  .rating-field .fa-star.active {
    color: var(--st-rating-color, #ffaa00);
  }

  .rating-field .fa-star:hover {
    color: var(--st-rating-color, #ffaa00);
  }

  /* ── Progress ── */
  .progress-field {
    display: flex;
    align-items: center;
    gap: var(--st-space-2, 8px);
    width: 100%;
  }

  .progress-bar {
    flex: 1;
    height: 4px;
    background: var(--st-progress-bg, #e8e9eb);
    border-radius: var(--st-radius-xs, 2px);
    overflow: hidden;
  }

  .progress-fill {
    height: 100%;
    background: var(--st-progress-fill, #3370ff);
    transition: width var(--st-transition-normal, 200ms ease);
    border-radius: var(--st-radius-xs, 2px);
  }

  .progress-text {
    font-size: var(--st-text-sm, 12px);
    color: var(--st-text-secondary, #646a73);
    min-width: 36px;
    text-align: right;
  }

  /* ── Person / User ── */
  .person-field {
    display: flex;
    align-items: center;
    gap: var(--st-space-2, 8px);
  }

  .person-avatar {
    width: 24px;
    height: 24px;
    border-radius: 50%;
    overflow: hidden;
    flex-shrink: 0;
  }

  .person-avatar img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .person-name {
    font-size: var(--st-text-base, 13px);
    color: var(--st-text-primary, #1f2329);
  }

  /* ── Context Menu ── */
  .cell-context-menu {
    position: fixed;
    z-index: var(--st-z-popover, 300);
    background: var(--st-bg-elevated, #ffffff);
    border-radius: var(--st-radius-md, 6px);
    box-shadow: var(--st-shadow-lg, 0 8px 28px rgba(0, 0, 0, 0.12));
    padding: var(--st-space-1, 4px) 0;
    min-width: 140px;
  }

  .cell-context-menu-item {
    padding: var(--st-space-2, 8px) var(--st-space-3, 12px);
    display: flex;
    align-items: center;
    gap: var(--st-space-2, 8px);
    cursor: pointer;
    font-size: var(--st-text-md, 14px);
    color: var(--st-text-primary, #1f2329);
    transition: background var(--st-transition-fast, 100ms ease);
  }

  .cell-context-menu-item:hover {
    background: var(--st-bg-hover, #f0f1f2);
  }

  .cell-context-menu-item i {
    width: 16px;
    text-align: center;
    color: var(--st-text-muted, #8f959e);
    font-size: var(--st-text-sm, 12px);
  }

  .cell-context-menu-item--danger {
    color: var(--st-danger, #f54a45);
  }

  .cell-context-menu-item--danger i {
    color: var(--st-danger, #f54a45);
  }
</style>
