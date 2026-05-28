<template>
  <div ref="toolbarRef" class="editor-ai-toolbar" @mousedown.stop @click.stop>
    <!-- State 1: Action buttons + inline input -->
    <div v-if="!isProcessing && !result && !error" class="toolbar-main">
      <div class="toolbar-actions">
        <div
          v-for="item in orderedActionItems"
          :key="item.id"
          class="toolbar-action-item"
          :class="{
            dragging: draggingActionId === item.id,
            'drag-over': dragOverActionId === item.id && draggingActionId !== item.id,
          }"
          :draggable="true"
          @dragstart="onActionDragStart($event, item.id)"
          @dragover="onActionDragOver($event, item.id)"
          @drop="onActionDrop($event, item.id)"
          @dragend="onActionDragEnd"
        >
          <button
            class="drag-handle"
            type="button"
            title="拖动排序"
            aria-label="拖动排序"
            @mousedown.stop
            @click.prevent
            @keydown.left.prevent="onActionHandleKeydown(item.id, -1)"
            @keydown.right.prevent="onActionHandleKeydown(item.id, 1)"
            @keydown.up.prevent="onActionHandleKeydown(item.id, -1)"
            @keydown.down.prevent="onActionHandleKeydown(item.id, 1)"
          >
            <i class="fas fa-grip-vertical"></i>
          </button>

          <button
            v-if="item.type === 'action'"
            class="ai-action-btn"
            :title="item.label"
            @click="runAction(item.id)"
          >
            <i :class="item.icon"></i>
            {{ item.label }}
          </button>

          <div v-else-if="item.type === 'translate'" class="ai-dropdown">
            <button
              class="ai-action-btn"
              @click="((showTranslate = !showTranslate), (showTone = false))"
            >
              <i class="fas fa-language"></i>
              翻译
              <i class="fas fa-caret-down text-xs"></i>
            </button>
            <div v-if="showTranslate" class="ai-submenu">
              <button @click="runAction('translate-en')">English</button>
              <button @click="runAction('translate-zh')">中文</button>
              <button @click="runAction('translate-ja')">日本語</button>
            </div>
          </div>

          <div v-else-if="item.type === 'tone'" class="ai-dropdown">
            <button
              class="ai-action-btn"
              @click="((showTone = !showTone), (showTranslate = false))"
            >
              <i class="fas fa-theater-masks"></i>
              语气
              <i class="fas fa-caret-down text-xs"></i>
            </button>
            <div v-if="showTone" class="ai-submenu">
              <button v-for="t in tones" :key="t.id" @click="runAction('tone-' + t.id)">
                {{ t.emoji }} {{ t.name }}
              </button>
            </div>
          </div>

          <button
            v-else-if="item.type === 'more'"
            class="ai-action-btn ai-more-btn"
            title="更多..."
            @click="openCommandPalette"
          >
            <i class="fas fa-ellipsis-h"></i>
          </button>
        </div>
      </div>
      <!-- Inline instruction input (Trea-style) -->
      <div class="inline-input-row">
        <input
          ref="inlineInputRef"
          v-model="inlineInstruction"
          class="inline-input"
          placeholder="输入修改指令，如：改成更正式的语气..."
          @keydown.enter.prevent="runCustomInstruction"
          @keydown.escape="handleCancel"
        />
        <button
          class="inline-send-btn"
          :disabled="!inlineInstruction.trim()"
          @click="runCustomInstruction"
        >
          <i class="fas fa-paper-plane"></i>
        </button>
      </div>
    </div>

    <!-- State 2: Processing -->
    <div v-if="isProcessing" class="toolbar-processing processing-shimmer">
      <span class="dot"></span>
      <span class="dot"></span>
      <span class="dot"></span>
      <span class="processing-text">AI 处理中...</span>
    </div>

    <!-- State 2b: Error -->
    <div v-if="error && !isProcessing && !result" class="toolbar-error">
      <i class="fas fa-exclamation-circle"></i>
      <span>{{ error }}</span>
      <button class="retry-link" @click="handleRetry">重试</button>
      <button class="retry-link" @click="handleCancel">取消</button>
    </div>

    <!-- State 3: Diff preview (Trea-style) -->
    <div v-if="result && !isProcessing" class="toolbar-diff">
      <div class="diff-container">
        <div class="diff-label">
          <i class="fas fa-code-compare"></i>
          修改预览
        </div>
        <div class="diff-content">
          <div class="diff-line diff-remove">
            <span class="diff-marker">-</span>
            <span class="diff-text">{{ originalText }}</span>
          </div>
          <div class="diff-line diff-add">
            <span class="diff-marker">+</span>
            <span class="diff-text">{{ result }}</span>
          </div>
        </div>
      </div>
      <div class="diff-actions">
        <button class="diff-btn accept" title="接受修改 (Enter)" @click="handleReplace">
          <i class="fas fa-check"></i>
          接受
        </button>
        <button class="diff-btn retry" title="重新生成" @click="handleRetry">
          <i class="fas fa-redo"></i>
        </button>
        <button class="diff-btn cancel" title="放弃 (Esc)" @click="handleCancel">
          <i class="fas fa-times"></i>
          放弃
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted, onBeforeUnmount, nextTick, computed } from 'vue'
  import { useAIWriting } from '@/composables/useAIWriting'

  const props = defineProps({
    selectedText: { type: String, default: '' },
    editorType: { type: String, default: 'tiptap' },
  })

  const emit = defineEmits(['replace', 'insert', 'close'])

  const { isProcessing, result, error, executeAction, regenerate, reset } = useAIWriting()

  const showTranslate = ref(false)
  const showTone = ref(false)
  const inlineInstruction = ref('')
  const inlineInputRef = ref(null)
  const toolbarRef = ref(null)
  const originalText = ref('')

  const actionStorageKey = 'editor-ai-toolbar-action-order'
  const defaultActionOrder = [
    'improve',
    'shorten',
    'expand',
    'grammar',
    'translate',
    'tone',
    'more',
  ]
  const actionOrder = ref([...defaultActionOrder])
  const draggingActionId = ref('')
  const dragOverActionId = ref('')

  const actionItems = [
    { id: 'improve', type: 'action', label: '优化', icon: 'fas fa-sparkles' },
    { id: 'shorten', type: 'action', label: '精简', icon: 'fas fa-compress-alt' },
    { id: 'expand', type: 'action', label: '扩展', icon: 'fas fa-expand-alt' },
    { id: 'grammar', type: 'action', label: '语法', icon: 'fas fa-spell-check' },
    { id: 'translate', type: 'translate', label: '翻译' },
    { id: 'tone', type: 'tone', label: '语气' },
    { id: 'more', type: 'more', label: '更多' },
  ]

  const orderedActionItems = computed(() => {
    const itemMap = new Map(actionItems.map(item => [item.id, item]))
    return actionOrder.value.map(id => itemMap.get(id)).filter(Boolean)
  })

  const tones = [
    { id: 'professional', name: '专业', emoji: '💼' },
    { id: 'casual', name: '轻松', emoji: '😊' },
    { id: 'formal', name: '正式', emoji: '🎩' },
    { id: 'friendly', name: '友好', emoji: '🤝' },
    { id: 'confident', name: '自信', emoji: '💪' },
    { id: 'empathetic', name: '共情', emoji: '❤️' },
    { id: 'humorous', name: '幽默', emoji: '😄' },
    { id: 'academic', name: '学术', emoji: '📚' },
  ]

  const saveActionOrder = () => {
    try {
      localStorage.setItem(actionStorageKey, JSON.stringify(actionOrder.value))
    } catch (error) {
      console.error('Failed to persist toolbar action order:', error)
    }
  }

  const loadActionOrder = () => {
    try {
      const stored = localStorage.getItem(actionStorageKey)
      if (!stored) return
      const parsed = JSON.parse(stored)
      if (!Array.isArray(parsed)) return

      const normalized = [...new Set(parsed.filter(id => defaultActionOrder.includes(id)))]
      defaultActionOrder.forEach(id => {
        if (!normalized.includes(id)) normalized.push(id)
      })
      actionOrder.value = normalized
    } catch (error) {
      console.error('Failed to load toolbar action order:', error)
    }
  }

  const reorderActions = (fromId, toId) => {
    if (!fromId || !toId || fromId === toId) return

    const nextOrder = [...actionOrder.value]
    const fromIndex = nextOrder.indexOf(fromId)
    const toIndex = nextOrder.indexOf(toId)
    if (fromIndex < 0 || toIndex < 0) return

    const [moved] = nextOrder.splice(fromIndex, 1)
    nextOrder.splice(toIndex, 0, moved)
    actionOrder.value = nextOrder
    saveActionOrder()
  }

  const moveActionByOffset = (actionId, offset) => {
    const currentIndex = actionOrder.value.indexOf(actionId)
    if (currentIndex < 0) return

    const targetIndex = currentIndex + offset
    if (targetIndex < 0 || targetIndex >= actionOrder.value.length) return

    const nextOrder = [...actionOrder.value]
    const [moved] = nextOrder.splice(currentIndex, 1)
    nextOrder.splice(targetIndex, 0, moved)
    actionOrder.value = nextOrder
    saveActionOrder()
  }

  const onActionHandleKeydown = (actionId, offset) => {
    moveActionByOffset(actionId, offset)
  }

  const onActionDragStart = (event, actionId) => {
    draggingActionId.value = actionId
    dragOverActionId.value = actionId
    event.dataTransfer?.setData('text/plain', actionId)
    if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move'
  }

  const onActionDragOver = (event, actionId) => {
    event.preventDefault()
    dragOverActionId.value = actionId
    if (event.dataTransfer) event.dataTransfer.dropEffect = 'move'
  }

  const onActionDrop = (event, actionId) => {
    event.preventDefault()
    const sourceId = draggingActionId.value || event.dataTransfer?.getData('text/plain')
    reorderActions(sourceId, actionId)
    dragOverActionId.value = ''
  }

  const onActionDragEnd = () => {
    draggingActionId.value = ''
    dragOverActionId.value = ''
  }

  const runAction = actionId => {
    showTranslate.value = false
    showTone.value = false
    if (!props.selectedText) return
    originalText.value = props.selectedText
    executeAction(actionId, props.selectedText)
  }

  const runCustomInstruction = () => {
    const instruction = inlineInstruction.value.trim()
    if (!instruction || !props.selectedText) return
    showTranslate.value = false
    showTone.value = false
    originalText.value = props.selectedText
    executeAction('custom', {
      content: props.selectedText,
      instruction,
    })
  }

  const handleReplace = () => {
    emit('replace', result.value)
    inlineInstruction.value = ''
    reset()
  }

  const handleRetry = () => {
    regenerate()
  }

  const handleCancel = () => {
    inlineInstruction.value = ''
    reset()
    emit('close')
  }

  const openCommandPalette = () => {
    window.emitter?.emit('open-command-palette', {
      selectedText: props.selectedText,
      onInsert: content => emit('insert', content),
      onReplace: content => emit('replace', content),
    })
    emit('close')
  }

  const handleGlobalKeydown = e => {
    if (isProcessing.value) return
    if (!result.value) return
    if (e.isComposing || e.ctrlKey || e.metaKey || e.altKey || e.shiftKey) return

    const toolbarEl = toolbarRef.value
    if (!toolbarEl) return

    const target = e.target
    if (!(target instanceof window.Node) || !toolbarEl.contains(target)) return

    if (target instanceof window.HTMLElement) {
      const tag = target.tagName
      const isTypingTarget =
        tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || target.isContentEditable
      if (isTypingTarget) return
    }

    if (e.key === 'Enter') {
      e.preventDefault()
      handleReplace()
      return
    }

    if (e.key === 'Escape') {
      e.preventDefault()
      handleCancel()
    }
  }

  onMounted(() => {
    loadActionOrder()
    window.addEventListener('keydown', handleGlobalKeydown)
    nextTick(() => inlineInputRef.value?.focus())
  })

  onBeforeUnmount(() => {
    window.removeEventListener('keydown', handleGlobalKeydown)
  })
</script>

<style scoped>
  .editor-ai-toolbar {
    background: rgba(255, 255, 255, 0.95);
    backdrop-filter: blur(16px);
    border: 1px solid rgba(226, 232, 240, 0.8);
    border-radius: 12px;
    box-shadow:
      0 8px 32px rgba(0, 0, 0, 0.1),
      0 2px 8px rgba(0, 0, 0, 0.04);
    padding: 8px;
    min-width: 320px;
    max-width: 540px;
    z-index: 1000;
  }

  .toolbar-main {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .toolbar-actions {
    display: flex;
    align-items: center;
    gap: 4px;
    flex-wrap: wrap;
  }

  .toolbar-action-item {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    border-radius: 7px;
    transition: background 0.15s;
  }

  .toolbar-action-item.dragging {
    opacity: 0.45;
  }

  .toolbar-action-item.drag-over {
    background: #ede9fe;
  }

  .drag-handle {
    width: 18px;
    height: 22px;
    border: none;
    border-radius: 5px;
    background: transparent;
    color: #9ca3af;
    cursor: grab;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 0;
  }

  .drag-handle:active {
    cursor: grabbing;
  }

  .drag-handle:hover {
    background: #f3f4f6;
    color: #6b7280;
  }

  /* Inline instruction input */
  .inline-input-row {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 4px 6px;
    background: #f3f4f6;
    border-radius: 8px;
  }
  .inline-input {
    flex: 1;
    border: none;
    background: transparent;
    font-size: 12px;
    color: #374151;
    outline: none;
    padding: 5px 4px;
    min-width: 0;
  }
  .inline-input::placeholder {
    color: #9ca3af;
  }
  .inline-send-btn {
    width: 28px;
    height: 28px;
    border: none;
    border-radius: 6px;
    background: #8b5cf6;
    color: white;
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 11px;
    flex-shrink: 0;
    transition: background 0.15s;
  }
  .inline-send-btn:hover {
    background: #7c3aed;
  }
  .inline-send-btn:disabled {
    opacity: 0.4;
    cursor: not-allowed;
  }

  .ai-action-btn {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 5px 10px;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    background: white;
    color: #475569;
    font-size: 12px;
    cursor: pointer;
    transition: all 0.15s;
    white-space: nowrap;
  }
  .ai-action-btn:hover {
    background: linear-gradient(135deg, rgba(139, 92, 246, 0.08), rgba(20, 184, 166, 0.08));
    border-color: rgba(139, 92, 246, 0.3);
    color: #6d28d9;
  }
  .ai-action-btn i:first-child {
    color: #6b7280;
    font-size: 11px;
  }
  .ai-more-btn {
    color: #8b5cf6;
  }

  .ai-dropdown {
    position: relative;
  }
  .ai-submenu {
    position: absolute;
    top: 100%;
    left: 0;
    margin-top: 4px;
    background: white;
    border-radius: 8px;
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
    padding: 4px;
    min-width: 120px;
    z-index: 60;
  }
  .ai-submenu button {
    display: block;
    width: 100%;
    text-align: left;
    padding: 6px 12px;
    border: none;
    border-radius: 4px;
    background: none;
    font-size: 12px;
    color: #374151;
    cursor: pointer;
  }
  .ai-submenu button:hover {
    background: #f3f4f6;
  }

  .toolbar-processing {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 10px 16px;
    color: #6b7280;
    font-size: 13px;
  }
  .processing-shimmer {
    background: linear-gradient(
      90deg,
      rgba(139, 92, 246, 0.05) 25%,
      rgba(139, 92, 246, 0.15) 50%,
      rgba(139, 92, 246, 0.05) 75%
    );
    background-size: 200% 100%;
    animation: shimmer 1.5s infinite;
    border-radius: 8px;
    padding: 12px;
  }
  @keyframes shimmer {
    0% {
      background-position: 200% 0;
    }
    100% {
      background-position: -200% 0;
    }
  }
  .dot {
    width: 6px;
    height: 6px;
    background: #8b5cf6;
    border-radius: 50%;
    animation: bounce 1.4s infinite ease-in-out both;
  }
  .dot:nth-child(1) {
    animation-delay: -0.32s;
  }
  .dot:nth-child(2) {
    animation-delay: -0.16s;
  }
  @keyframes bounce {
    0%,
    80%,
    100% {
      transform: scale(0);
    }
    40% {
      transform: scale(1);
    }
  }

  /* Diff preview (Trea-style) */
  .toolbar-diff {
    padding: 8px;
  }
  .diff-container {
    position: relative;
    border: 1px solid #e5e7eb;
    border-radius: 8px;
    overflow: hidden;
    margin-bottom: 8px;
    padding-left: 12px;
  }
  .diff-container::before {
    content: '';
    position: absolute;
    left: 0;
    top: 0;
    bottom: 0;
    width: 3px;
    background: linear-gradient(to bottom, #6366f1, #a78bfa);
    border-radius: 8px 0 0 8px;
  }
  .diff-label {
    padding: 6px 10px;
    font-size: 11px;
    font-weight: 600;
    color: #6b7280;
    background: #f9fafb;
    border-bottom: 1px solid #e5e7eb;
    display: flex;
    align-items: center;
    gap: 6px;
  }
  .diff-content {
    max-height: 200px;
    overflow-y: auto;
  }
  .diff-line {
    display: flex;
    gap: 8px;
    padding: 6px 10px;
    font-size: 13px;
    line-height: 1.5;
  }
  .diff-marker {
    flex-shrink: 0;
    width: 16px;
    font-weight: 700;
    font-family: monospace;
  }
  .diff-text {
    white-space: pre-wrap;
    word-break: break-word;
  }
  .diff-remove {
    background: #fef2f2;
    color: #991b1b;
  }
  .diff-remove .diff-marker {
    color: #ef4444;
  }
  .diff-remove .diff-text {
    text-decoration: line-through;
    text-decoration-color: #fca5a5;
  }
  .diff-add {
    background: #f0fdf4;
    color: #166534;
  }
  .diff-add .diff-marker {
    color: #22c55e;
  }

  .diff-actions {
    display: flex;
    gap: 6px;
  }
  .diff-btn {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 6px 14px;
    border: none;
    border-radius: 6px;
    font-size: 12px;
    cursor: pointer;
    transition: background 0.15s;
  }
  .diff-btn.accept {
    background: #22c55e;
    color: white;
  }
  .diff-btn.accept:hover {
    background: #16a34a;
  }
  .diff-btn.retry {
    background: #f3f4f6;
    color: #374151;
  }
  .diff-btn.retry:hover {
    background: #e5e7eb;
  }
  .diff-btn.cancel {
    background: #f3f4f6;
    color: #6b7280;
  }
  .diff-btn.cancel:hover {
    background: #e5e7eb;
  }

  .toolbar-error {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 16px;
    color: #ef4444;
    font-size: 13px;
  }
  .toolbar-error i {
    font-size: 14px;
  }
  .retry-link {
    border: none;
    background: none;
    color: #3b82f6;
    cursor: pointer;
    font-size: 12px;
    text-decoration: underline;
    padding: 0;
  }

  /* Dark mode */
  :global(.dark) .editor-ai-toolbar {
    background: #1f2937;
    box-shadow: 0 4px 24px rgba(0, 0, 0, 0.4);
  }
  :global(.dark) .ai-action-btn {
    color: #d1d5db;
  }
  :global(.dark) .ai-action-btn:hover {
    background: #374151;
  }
  :global(.dark) .ai-action-btn i:first-child {
    color: #9ca3af;
  }
  :global(.dark) .ai-submenu {
    background: #1f2937;
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.3);
  }
  :global(.dark) .ai-submenu button {
    color: #d1d5db;
  }
  :global(.dark) .ai-submenu button:hover {
    background: #374151;
  }
  :global(.dark) .toolbar-processing {
    color: #9ca3af;
  }
  :global(.dark) .inline-input-row {
    background: #374151;
  }
  :global(.dark) .toolbar-action-item.drag-over {
    background: #4c1d95;
  }
  :global(.dark) .drag-handle {
    color: #6b7280;
  }
  :global(.dark) .drag-handle:hover {
    background: #374151;
    color: #9ca3af;
  }
  :global(.dark) .diff-container {
    border-color: #374151;
  }
  :global(.dark) .diff-label {
    background: #374151;
    color: #9ca3af;
    border-color: #4b5563;
  }
  :global(.dark) .diff-remove {
    background: #450a0a;
    color: #fca5a5;
  }
  :global(.dark) .diff-add {
    background: #052e16;
    color: #86efac;
  }
  :global(.dark) .diff-btn.retry {
    background: #374151;
    color: #d1d5db;
  }
  :global(.dark) .diff-btn.retry:hover {
    background: #4b5563;
  }
  :global(.dark) .diff-btn.cancel {
    background: #374151;
    color: #9ca3af;
  }
  :global(.dark) .diff-btn.cancel:hover {
    background: #4b5563;
  }
</style>
