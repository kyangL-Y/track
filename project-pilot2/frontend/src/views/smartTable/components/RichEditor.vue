<template>
  <div class="rich-editor-container" @mousedown.stop @click.stop>
    <!-- 悬浮工具栏 -->
    <div
      class="rich-toolbar flex items-center gap-1 p-1 mb-1 bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-md shadow-lg z-50"
    >
      <button
        v-for="action in actions"
        :key="action.name"
        type="button"
        class="p-1.5 rounded hover:bg-gray-100 dark:hover:bg-gray-700 text-gray-600 dark:text-gray-300 transition-colors"
        :class="{ 'text-brandColor bg-blue-50 dark:bg-blue-900/30': isActive(action.command) }"
        :title="action.label"
        @click.prevent="execCommand(action.command, action.value)"
      >
        <span :class="action.icon" class="text-sm"></span>
      </button>

      <!-- 颜色选择 -->
      <div class="h-4 w-[1px] bg-gray-200 dark:bg-gray-700 mx-1"></div>

      <input
        type="color"
        class="w-6 h-6 p-0 border-0 bg-transparent cursor-pointer rounded overflow-hidden"
        title="文字颜色"
        @input="execCommand('foreColor', $event.target.value)"
      />
    </div>

    <!-- 编辑区域 -->
    <div
      ref="editorRef"
      contenteditable="true"
      class="rich-input p-2 min-h-[40px] outline-none text-sm text-gray-800 dark:text-gray-200"
      @input="onInput"
      @keydown.stop
      @blur="onBlur"
    ></div>
  </div>
</template>

<script setup>
  import { ref, onMounted, nextTick } from 'vue'
  import DOMPurify from 'dompurify'

  const props = defineProps({
    model: { type: [Object, String], default: null },
    save: { type: Function, default: null },
    close: { type: Function, default: null },
    rowIndex: { type: Number, default: null },
    prop: { type: String, default: '' },
    val: { type: [String, Number], default: null },
  })
  const editorRef = ref(null)

  const actions = [
    { name: 'bold', label: '加粗', icon: 'icon-bold', command: 'bold' },
    { name: 'italic', label: '斜体', icon: 'icon-italic', command: 'italic' },
    { name: 'underline', label: '下划线', icon: 'icon-underline', command: 'underline' },
    {
      name: 'strikethrough',
      label: '删除线',
      icon: 'icon-strikethrough',
      command: 'strikeThrough',
    },
  ]

  onMounted(() => {
    if (editorRef.value) {
      // 智能获取初始值
      let initialValue = ''

      // 1. 尝试直接获取 val (某些版本)
      if (props.val !== undefined && props.val !== null) {
        initialValue = props.val
      }
      // 2. 尝试从 model + prop 获取 (RevoGrid 标准)
      else if (props.model && props.prop && typeof props.model === 'object') {
        initialValue = props.model[props.prop] || ''
      }
      // 3. 如果 model 本身是字符串 (某些简单场景)
      else if (typeof props.model === 'string') {
        initialValue = props.model
      }

      editorRef.value.innerHTML = DOMPurify.sanitize(initialValue)

      // 聚焦并光标移到最后
      nextTick(() => {
        editorRef.value.focus()
        placeCaretAtEnd(editorRef.value)
      })
    }
  })

  function onInput() {
    // 实时保存虽好，但 RevoGrid 通常在 close 时保存
    // 这里我们不直接 save，而是等待 blur 或 Enter
  }

  function onBlur() {
    commit()
  }

  function commit() {
    if (props.save && editorRef.value) {
      props.save(DOMPurify.sanitize(editorRef.value.innerHTML))
    }
  }

  function execCommand(command, value = null) {
    document.execCommand(command, false, value)
    editorRef.value.focus()
  }

  function isActive(command) {
    return document.queryCommandState(command)
  }

  function placeCaretAtEnd(el) {
    el.focus()
    if (typeof window.getSelection != 'undefined' && typeof document.createRange != 'undefined') {
      var range = document.createRange()
      range.selectNodeContents(el)
      range.collapse(false)
      var sel = window.getSelection()
      sel.removeAllRanges()
      sel.addRange(range)
    }
  }
</script>

<style scoped>
  .rich-editor-container {
    position: absolute;
    top: -40px; /* 工具栏在上方 */
    left: -10px;
    right: -10px;
    background: white;
    z-index: 1000;
    min-width: 200px;
  }

  .rich-input {
    background: white;
    min-width: 100%;
    height: 100%;
  }

  .dark .rich-input {
    background: var(--st-bg-body);
  }

  /* 图标模拟 */
  .icon-bold::before {
    content: 'B';
  }
  .icon-italic::before {
    content: 'I';
  }
  .icon-underline::before {
    content: 'U';
  }
  .icon-strikethrough::before {
    content: 'S';
  }
</style>
