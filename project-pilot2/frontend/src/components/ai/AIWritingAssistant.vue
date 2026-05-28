<template>
  <div class="ai-writing-assistant">
    <!-- Command Palette -->
    <div v-if="isOpen" ref="commandPaletteRef" class="command-palette" :style="commandPaletteStyle">
      <div class="palette-header" @mousedown="startDrag">
        <div class="search-wrapper">
          <i class="fas fa-magic"></i>
          <input
            ref="searchInput"
            v-model="query"
            placeholder="描述你想要的内容，AI 将为你生成..."
            @keydown.enter="executeCommand"
            @keydown.escape="close"
            @keydown.down.prevent="highlightNextAction"
            @keydown.up.prevent="highlightPrevAction"
            @keydown.tab="handleTabNavigation"
            @input="onQueryChange"
          />
          <kbd>ESC</kbd>
        </div>
      </div>

      <!-- Command List -->
      <div v-if="showCommandList" class="quick-actions">
        <template v-if="filteredWriteActions.length > 0">
          <div class="action-group">
            <div class="group-title">写作</div>
            <div
              v-for="action in filteredWriteActions"
              :key="action.id"
              :class="['action-item', { highlighted: highlightedIndex === action.index }]"
              @click="selectAction(action)"
            >
              <i :class="action.icon"></i>
              <div class="action-info">
                <span class="action-name">{{ action.name }}</span>
                <span class="action-desc">{{ action.description }}</span>
              </div>
              <kbd v-if="action.shortcut">{{ action.shortcut }}</kbd>
            </div>
          </div>
        </template>

        <template v-if="filteredEditActions.length > 0">
          <div class="action-group">
            <div class="group-title">编辑</div>
            <div
              v-for="action in filteredEditActions"
              :key="action.id"
              :class="['action-item', { highlighted: highlightedIndex === action.index }]"
              @click="selectAction(action)"
            >
              <i :class="action.icon"></i>
              <div class="action-info">
                <span class="action-name">{{ action.name }}</span>
                <span class="action-desc">{{ action.description }}</span>
              </div>
            </div>
          </div>
        </template>

        <template v-if="filteredTranslateActions.length > 0">
          <div class="action-group">
            <div class="group-title">翻译</div>
            <div
              v-for="action in filteredTranslateActions"
              :key="action.id"
              :class="['action-item', { highlighted: highlightedIndex === action.index }]"
              @click="selectAction(action)"
            >
              <i :class="action.icon"></i>
              <div class="action-info">
                <span class="action-name">{{ action.name }}</span>
                <span class="action-desc">{{ action.description }}</span>
              </div>
            </div>
          </div>
        </template>

        <div v-if="query.trim() && !hasFilteredActions" class="empty-commands">
          <div class="empty-title">未找到匹配命令</div>
          <div class="empty-subtitle">按 Enter 直接按你的描述生成内容</div>
        </div>
      </div>

      <!-- Processing State -->
      <div v-if="isProcessing" class="processing-state">
        <div class="processing-animation">
          <div class="dot"></div>
          <div class="dot"></div>
          <div class="dot"></div>
        </div>
        <span>AI 正在思考...</span>
      </div>

      <!-- Result Preview -->
      <div v-if="result && !isProcessing" class="result-preview">
        <div class="result-header">
          <span class="result-label">AI 生成结果</span>
          <div class="result-actions">
            <button class="result-btn" title="重新生成" @click="regenerate">
              <i class="fas fa-redo"></i>
            </button>
            <button class="result-btn" title="复制" @click="copyResult">
              <i class="fas fa-copy"></i>
            </button>
          </div>
        </div>
        <div v-safe-html="formattedResult" class="result-content"></div>
        <div class="result-footer">
          <button class="insert-btn" @click="insertResult">
            <i class="fas fa-check"></i>
            插入内容
          </button>
          <button v-if="hasSelection" class="replace-btn" @click="replaceSelection">
            <i class="fas fa-exchange-alt"></i>
            替换选中
          </button>
          <button class="cancel-btn" @click="close">取消</button>
        </div>
      </div>

      <!-- Tone Selector -->
      <div v-if="showToneSelector" class="tone-selector">
        <div class="tone-header">选择语气风格</div>
        <div class="tone-grid">
          <button
            v-for="tone in tones"
            :key="tone.id"
            :class="['tone-btn', { active: selectedTone === tone.id }]"
            @click="applyTone(tone)"
          >
            <span class="tone-emoji">{{ tone.emoji }}</span>
            <span class="tone-name">{{ tone.name }}</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Overlay -->
    <div v-if="isOpen" class="overlay" @click="close"></div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
  import { escapeHtml } from '@/utils/html'
  import { useAIWriting } from '@/composables/useAIWriting'

  // Props
  const props = defineProps({
    selectedText: { type: String, default: '' },
    context: { type: Object, default: () => ({}) },
  })

  // Emits
  const emit = defineEmits(['insert', 'replace', 'close'])

  // Composable
  const {
    isProcessing,
    result: aiResult,
    executeAction: aiExecuteAction,
    reset: aiReset,
  } = useAIWriting()

  // Refs
  const searchInput = ref(null)
  const commandPaletteRef = ref(null)
  const isOpen = ref(false)
  const query = ref('')
  const result = ref('')
  const highlightedIndex = ref(-1)
  const showToneSelector = ref(false)
  const selectedTone = ref('')
  const lastAction = ref(null)
  const activeRequestId = ref(null)
  const editorCallback = ref(null)
  const dragPosition = ref({ x: null, y: null })
  const isMobileView = ref(window.innerWidth <= 640)
  const dragState = ref({
    dragging: false,
    startX: 0,
    startY: 0,
    originX: 0,
    originY: 0,
  })

  // Computed
  const hasSelection = computed(() => !!props.selectedText)
  const normalizedQuery = computed(() => query.value.trim().toLowerCase())

  const matchAction = action => {
    if (!normalizedQuery.value) return true
    const searchText = [action.name, action.description, action.id].join(' ').toLowerCase()
    return searchText.includes(normalizedQuery.value)
  }

  const filteredWriteActions = computed(() => writeActions.filter(matchAction))
  const filteredEditActions = computed(() => editActions.filter(matchAction))
  const filteredTranslateActions = computed(() => translateActions.filter(matchAction))
  const filteredActions = computed(() => [
    ...filteredWriteActions.value,
    ...filteredEditActions.value,
    ...filteredTranslateActions.value,
  ])
  const hasFilteredActions = computed(() => filteredActions.value.length > 0)
  const showCommandList = computed(
    () => !isProcessing.value && !result.value && !showToneSelector.value
  )

  const formattedResult = computed(() => {
    if (!result.value) return ''
    const safe = escapeHtml(result.value)
    return safe
      .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
      .replace(/\*(.*?)\*/g, '<em>$1</em>')
      .replace(/\n/g, '<br>')
  })

  const commandPaletteStyle = computed(() => {
    if (isMobileView.value) {
      return {}
    }
    if (dragPosition.value.x == null || dragPosition.value.y == null) {
      return {}
    }
    return {
      left: `${dragPosition.value.x}px`,
      top: `${dragPosition.value.y}px`,
      transform: 'none',
    }
  })

  // Actions
  const writeActions = [
    {
      id: 'continue',
      name: '续写',
      description: '基于当前内容继续写作',
      icon: 'fas fa-pen',
      shortcut: 'Tab',
      index: 0,
    },
    {
      id: 'generate',
      name: '生成内容',
      description: '根据描述生成新内容',
      icon: 'fas fa-wand-magic-sparkles',
      index: 1,
    },
    {
      id: 'outline',
      name: '生成大纲',
      description: '为主题生成结构化大纲',
      icon: 'fas fa-list-ol',
      index: 2,
    },
    {
      id: 'brainstorm',
      name: '头脑风暴',
      description: '生成创意和想法',
      icon: 'fas fa-lightbulb',
      index: 3,
    },
  ]

  const editActions = [
    {
      id: 'improve',
      name: '优化文本',
      description: '改善表达和可读性',
      icon: 'fas fa-sparkles',
      index: 4,
    },
    {
      id: 'shorten',
      name: '精简内容',
      description: '缩短文本保留核心',
      icon: 'fas fa-compress-alt',
      index: 5,
    },
    {
      id: 'expand',
      name: '扩展内容',
      description: '丰富细节和论述',
      icon: 'fas fa-expand-alt',
      index: 6,
    },
    {
      id: 'tone',
      name: '调整语气',
      description: '改变文本的语气风格',
      icon: 'fas fa-theater-masks',
      index: 7,
    },
    {
      id: 'grammar',
      name: '语法检查',
      description: '修正语法和拼写错误',
      icon: 'fas fa-spell-check',
      index: 8,
    },
    {
      id: 'summarize',
      name: '总结摘要',
      description: '生成内容摘要',
      icon: 'fas fa-file-alt',
      index: 9,
    },
  ]

  const translateActions = [
    {
      id: 'translate-en',
      name: '翻译为英文',
      description: 'Translate to English',
      icon: 'fas fa-language',
      index: 10,
    },
    {
      id: 'translate-zh',
      name: '翻译为中文',
      description: '翻译为简体中文',
      icon: 'fas fa-language',
      index: 11,
    },
    {
      id: 'translate-ja',
      name: '翻译为日文',
      description: '日本語に翻訳',
      icon: 'fas fa-language',
      index: 12,
    },
  ]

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

  // Methods
  const selectAction = async action => {
    lastAction.value = action

    if (action.id === 'tone') {
      showToneSelector.value = true
      return
    }

    await executeAction(action.id)
  }

  const executeCommand = async () => {
    if (showToneSelector.value || isProcessing.value) return

    if (highlightedIndex.value >= 0) {
      const selected = filteredActions.value.find(action => action.index === highlightedIndex.value)
      if (selected) {
        await selectAction(selected)
        return
      }
    }

    if (!query.value.trim()) return
    lastAction.value = { id: 'generate' }
    await executeAction('generate', query.value)
  }

  const executeAction = async (actionId, customPrompt) => {
    showToneSelector.value = false
    result.value = ''

    const requestId = Symbol(actionId)
    activeRequestId.value = requestId

    const hasCustomPrompt = typeof customPrompt === 'string' && customPrompt.trim().length > 0
    const hasQueryPrompt = query.value.trim().length > 0
    const useQueryAsPrimary = ['generate', 'outline', 'brainstorm', 'continue'].includes(actionId)

    const content = hasCustomPrompt
      ? customPrompt
      : useQueryAsPrimary && hasQueryPrompt
        ? query.value
        : props.selectedText || query.value

    await aiExecuteAction(actionId, content, props.context)

    if (activeRequestId.value !== requestId || !isOpen.value) {
      return
    }

    result.value = aiResult.value
  }

  const applyTone = async tone => {
    selectedTone.value = tone.id
    await executeAction(`tone-${tone.id}`)
    if (!isOpen.value) return
    lastAction.value = { id: `tone-${tone.id}` }
  }

  const regenerate = () => {
    if (lastAction.value) {
      executeAction(lastAction.value.id)
    }
  }

  const copyResult = async () => {
    try {
      await navigator.clipboard.writeText(result.value)
    } catch (error) {
      console.error('Copy failed:', error)
    }
  }

  const insertResult = () => {
    if (editorCallback.value?.onInsert) {
      editorCallback.value.onInsert(result.value)
    } else if (editorCallback.value?.callback) {
      editorCallback.value.callback(result.value)
    } else {
      emit('insert', result.value)
    }
    // Also copy to clipboard as fallback
    navigator.clipboard?.writeText(result.value).catch(() => {})
    close()
  }

  const replaceSelection = () => {
    if (editorCallback.value?.onReplace) {
      editorCallback.value.onReplace(result.value)
    } else if (editorCallback.value?.callback) {
      editorCallback.value.callback(result.value)
    } else {
      emit('replace', result.value)
    }
    close()
  }

  const close = () => {
    isOpen.value = false
    query.value = ''
    result.value = ''
    aiReset()
    showToneSelector.value = false
    highlightedIndex.value = -1
    activeRequestId.value = null
    editorCallback.value = null
    dragPosition.value = { x: null, y: null }
    stopDrag()
    emit('close')
  }

  const onQueryChange = () => {
    highlightedIndex.value = filteredActions.value[0]?.index ?? -1
  }

  const highlightNextAction = () => {
    const items = filteredActions.value
    if (items.length === 0) {
      highlightedIndex.value = -1
      return
    }

    const currentIndex = items.findIndex(action => action.index === highlightedIndex.value)
    const nextIndex =
      currentIndex === -1 || currentIndex === items.length - 1 ? 0 : currentIndex + 1
    highlightedIndex.value = items[nextIndex].index
  }

  const highlightPrevAction = () => {
    const items = filteredActions.value
    if (items.length === 0) {
      highlightedIndex.value = -1
      return
    }

    const currentIndex = items.findIndex(action => action.index === highlightedIndex.value)
    const prevIndex = currentIndex <= 0 ? items.length - 1 : currentIndex - 1
    highlightedIndex.value = items[prevIndex].index
  }

  const handleTabNavigation = event => {
    if (!query.value.trim()) return
    event.preventDefault()
    highlightNextAction()
  }

  const clampPalettePosition = (x, y) => {
    const palette = commandPaletteRef.value
    if (!palette) return { x, y }

    const rect = palette.getBoundingClientRect()
    const maxX = Math.max(8, window.innerWidth - rect.width - 8)
    const maxY = Math.max(8, window.innerHeight - rect.height - 8)

    return {
      x: Math.min(Math.max(8, x), maxX),
      y: Math.min(Math.max(8, y), maxY),
    }
  }

  const startDrag = e => {
    if (isMobileView.value) return
    if (e.button !== 0) return

    const target = e.target
    if (target instanceof window.HTMLElement) {
      const noDragTarget = target.closest('input, textarea, button, kbd, select')
      if (noDragTarget) return
    }

    const palette = commandPaletteRef.value
    if (!palette) return

    const rect = palette.getBoundingClientRect()
    dragState.value.dragging = true
    dragState.value.startX = e.clientX
    dragState.value.startY = e.clientY
    dragState.value.originX = dragPosition.value.x ?? rect.left
    dragState.value.originY = dragPosition.value.y ?? rect.top

    e.preventDefault()
  }

  const handleDrag = e => {
    if (!dragState.value.dragging) return

    const dx = e.clientX - dragState.value.startX
    const dy = e.clientY - dragState.value.startY
    const nextX = dragState.value.originX + dx
    const nextY = dragState.value.originY + dy
    dragPosition.value = clampPalettePosition(nextX, nextY)
  }

  const stopDrag = () => {
    dragState.value.dragging = false
  }

  const syncViewportMode = () => {
    isMobileView.value = window.innerWidth <= 640
    if (isMobileView.value) {
      dragPosition.value = { x: null, y: null }
      return
    }

    const palette = commandPaletteRef.value
    if (!palette) return

    const rect = palette.getBoundingClientRect()
    dragPosition.value = clampPalettePosition(
      dragPosition.value.x ?? rect.left,
      dragPosition.value.y ?? rect.top
    )
  }

  // Keyboard shortcut — skip when inside editor contexts
  const handleKeydown = e => {
    if ((e.ctrlKey || e.metaKey) && e.key === 'k') {
      const active = document.activeElement
      const isTypingContext =
        active instanceof window.HTMLInputElement ||
        active instanceof window.HTMLTextAreaElement ||
        active?.isContentEditable ||
        !!active?.closest('.ProseMirror')

      if (isTypingContext) {
        return // Let the editor/input handle it
      }
      e.preventDefault()
      isOpen.value = !isOpen.value
      if (isOpen.value) {
        nextTick(() => {
          syncViewportMode()
          if (!isMobileView.value) {
            const palette = commandPaletteRef.value
            if (palette) {
              const rect = palette.getBoundingClientRect()
              dragPosition.value = clampPalettePosition(rect.left, rect.top)
            }
          }
          searchInput.value?.focus()
        })
      }
    }
  }

  // Listen for open-command-palette from editor toolbar "more" button
  const handleOpenFromEditor = payload => {
    editorCallback.value = {
      callback: payload?.callback || null,
      onInsert: payload?.onInsert || null,
      onReplace: payload?.onReplace || null,
    }
    if (payload?.selectedText) {
      query.value = payload.selectedText
    }
    isOpen.value = true
    nextTick(() => {
      syncViewportMode()
      if (!isMobileView.value) {
        const palette = commandPaletteRef.value
        if (palette) {
          const rect = palette.getBoundingClientRect()
          dragPosition.value = clampPalettePosition(rect.left, rect.top)
        }
      }
      searchInput.value?.focus()
    })
  }

  onMounted(() => {
    document.addEventListener('keydown', handleKeydown)
    document.addEventListener('mousemove', handleDrag)
    document.addEventListener('mouseup', stopDrag)
    window.addEventListener('resize', syncViewportMode)
    window.emitter?.on('open-command-palette', handleOpenFromEditor)
    syncViewportMode()
  })

  onBeforeUnmount(() => {
    document.removeEventListener('keydown', handleKeydown)
    document.removeEventListener('mousemove', handleDrag)
    document.removeEventListener('mouseup', stopDrag)
    window.removeEventListener('resize', syncViewportMode)
    window.emitter?.off('open-command-palette', handleOpenFromEditor)
  })
</script>

<style scoped>
  .ai-writing-assistant {
    position: relative;
    z-index: 9999;
  }

  .overlay {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.3);
    z-index: 9998;
  }

  .command-palette {
    position: fixed;
    top: 20%;
    left: 50%;
    transform: translateX(-50%);
    width: 90%;
    max-width: 640px;
    max-height: min(80vh, 760px);
    display: flex;
    flex-direction: column;
    background: white;
    border-radius: 12px;
    box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
    z-index: 9999;
    overflow: hidden;
  }

  @media (max-width: 640px) {
    .command-palette {
      top: 0;
      left: 0;
      transform: none;
      width: 100%;
      height: 100%;
      max-width: 100%;
      max-height: none;
      border-radius: 0;
    }
    .palette-header {
      cursor: default;
    }
  }

  .palette-header {
    padding: 16px;
    border-bottom: 1px solid #e5e7eb;
    cursor: move;
    user-select: none;
  }
  .search-wrapper {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 8px 12px;
    background: #f9fafb;
    border-radius: 8px;
  }
  .search-wrapper i {
    color: #6b7280;
  }
  .search-wrapper input {
    flex: 1;
    border: none;
    background: none;
    font-size: 16px;
    outline: none;
  }
  .search-wrapper kbd {
    padding: 2px 6px;
    background: #e5e7eb;
    border-radius: 4px;
    font-size: 12px;
    color: #6b7280;
  }

  .quick-actions {
    flex: 1;
    min-height: 0;
    max-height: none;
    overflow-y: auto;
    padding: 8px;
  }
  .action-group {
    margin-bottom: 8px;
  }
  .group-title {
    padding: 8px 12px;
    font-size: 12px;
    font-weight: 600;
    color: #6b7280;
    text-transform: uppercase;
    letter-spacing: 0.05em;
  }
  .action-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 12px;
    border-radius: 8px;
    cursor: pointer;
    transition: background 0.15s;
  }
  .action-item:hover,
  .action-item.highlighted {
    background: #f3f4f6;
  }
  .action-item i {
    width: 20px;
    text-align: center;
    color: #6b7280;
  }
  .action-info {
    flex: 1;
  }
  .action-name {
    font-size: 14px;
    font-weight: 500;
    color: #111827;
    display: block;
  }
  .action-desc {
    font-size: 12px;
    color: #6b7280;
  }
  .action-item kbd {
    padding: 2px 6px;
    background: #f3f4f6;
    border-radius: 4px;
    font-size: 11px;
    color: #9ca3af;
  }

  .processing-state {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12px;
    padding: 40px;
    color: #6b7280;
  }
  .processing-animation {
    display: flex;
    gap: 4px;
  }
  .dot {
    width: 8px;
    height: 8px;
    background: #3b82f6;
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

  .result-preview {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    padding: 16px;
  }
  .result-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
  }
  .result-label {
    font-size: 12px;
    font-weight: 600;
    color: #6b7280;
    text-transform: uppercase;
  }
  .result-actions {
    display: flex;
    gap: 4px;
  }
  .result-btn {
    width: 28px;
    height: 28px;
    border: 1px solid rgba(139, 92, 246, 0.2);
    background: linear-gradient(135deg, rgba(255, 255, 255, 0.9), #f9fafb);
    color: #6b7280;
    border-radius: 8px;
    cursor: pointer;
    transition: all 0.2s;
  }
  .result-btn:hover {
    background: linear-gradient(135deg, rgba(139, 92, 246, 0.08), rgba(20, 184, 166, 0.08));
    border-color: rgba(139, 92, 246, 0.4);
    color: #6d28d9;
  }
  .result-content {
    position: relative;
    padding: 16px;
    padding-left: 15px;
    background: #f9fafb;
    border-radius: 8px;
    font-size: 14px;
    line-height: 1.6;
    max-height: 300px;
    overflow-y: auto;
    font-family: inherit;
    letter-spacing: 0.01em;
  }
  .result-content::before {
    content: '';
    position: absolute;
    left: 0;
    top: 0;
    bottom: 0;
    width: 3px;
    background: linear-gradient(to bottom, #6366f1, #a78bfa);
    border-radius: 8px 0 0 8px;
  }
  .result-footer {
    display: flex;
    gap: 8px;
    margin-top: 16px;
    padding-top: 16px;
    border-top: 1px solid #e5e7eb;
  }
  .insert-btn {
    flex: 1;
    padding: 8px 16px;
    background: #3b82f6;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    transition: background 0.2s;
  }
  .insert-btn:hover {
    background: #2563eb;
  }
  .replace-btn {
    padding: 8px 16px;
    background: #f59e0b;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 6px;
    transition: background 0.2s;
  }
  .replace-btn:hover {
    background: #d97706;
  }
  .cancel-btn {
    padding: 8px 16px;
    background: white;
    color: #6b7280;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    transition: all 0.2s;
  }
  .cancel-btn:hover {
    background: #f3f4f6;
  }

  .tone-selector {
    padding: 16px;
  }
  .tone-header {
    font-size: 14px;
    font-weight: 600;
    margin-bottom: 12px;
  }
  .tone-grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 8px;
  }
  .tone-btn {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    padding: 12px 8px;
    border: 2px solid #e5e7eb;
    border-radius: 8px;
    background: white;
    cursor: pointer;
    transition: all 0.2s;
  }
  .tone-btn:hover {
    border-color: #d1d5db;
  }
  .tone-btn.active {
    border-color: #3b82f6;
    background: #eff6ff;
  }
  .tone-emoji {
    font-size: 24px;
  }
  .tone-name {
    font-size: 12px;
    color: #374151;
  }

  /* Dark mode overrides */
  :global(.dark) .command-palette {
    background: #1f2937;
  }
  :global(.dark) .palette-header {
    border-color: #374151;
  }
  :global(.dark) .search-wrapper {
    background: #374151;
  }
  :global(.dark) .search-wrapper input {
    color: #e5e7eb;
  }
  :global(.dark) .search-wrapper kbd {
    background: #4b5563;
    color: #9ca3af;
  }
  :global(.dark) .search-wrapper i {
    color: #9ca3af;
  }
  :global(.dark) .group-title {
    color: #9ca3af;
  }
  :global(.dark) .action-item:hover,
  :global(.dark) .action-item.highlighted {
    background: #374151;
  }
  :global(.dark) .action-item i {
    color: #9ca3af;
  }
  :global(.dark) .action-name {
    color: #e5e7eb;
  }
  :global(.dark) .action-desc {
    color: #9ca3af;
  }
  :global(.dark) .action-item kbd {
    background: #374151;
    color: #6b7280;
  }
  :global(.dark) .processing-state {
    color: #9ca3af;
  }
  :global(.dark) .result-label {
    color: #9ca3af;
  }
  :global(.dark) .result-btn {
    background: #374151;
    color: #9ca3af;
  }
  :global(.dark) .result-btn:hover {
    background: #4b5563;
    color: #e5e7eb;
  }
  :global(.dark) .result-content {
    background: #374151;
    color: #e5e7eb;
  }
  :global(.dark) .result-footer {
    border-color: #374151;
  }
  :global(.dark) .cancel-btn {
    background: #374151;
    color: #9ca3af;
    border-color: #4b5563;
  }
  :global(.dark) .cancel-btn:hover {
    background: #4b5563;
  }
  :global(.dark) .tone-btn {
    background: #374151;
    border-color: #4b5563;
  }
  :global(.dark) .tone-btn:hover {
    border-color: #6b7280;
  }
  :global(.dark) .tone-btn.active {
    background: #1e3a5f;
    border-color: #3b82f6;
  }
  :global(.dark) .tone-name {
    color: #d1d5db;
  }
  :global(.dark) .tone-header {
    color: #e5e7eb;
  }
</style>
