<template>
  <Teleport to="body">
    <div class="ai-assistant">
      <!-- Floating trigger button -->
      <button
        v-if="!isOpen && !isTriggerHidden"
        type="button"
        class="assistant-trigger"
        :class="{ 'is-dragging': isTriggerDragging }"
        :style="triggerStyle"
        aria-label="打开 AI 助手"
        @mousedown="startTriggerDrag"
        @click="handleTriggerClick"
      >
        <span class="trigger-pulse"></span>
        <span class="trigger-glow"></span>
        <span class="trigger-inner">
          <i class="fas fa-sparkles trigger-icon"></i>
          <span class="trigger-label">AI</span>
        </span>
        <span
          role="button"
          tabindex="0"
          class="trigger-hide-btn"
          aria-label="隐藏 AI 按钮"
          title="隐藏 AI 按钮"
          @click.stop="hideTrigger"
          @keydown.enter.prevent.stop="hideTrigger"
          @keydown.space.prevent.stop="hideTrigger"
        >
          <i class="fas fa-xmark"></i>
        </span>
      </button>
      <button
        v-if="!isOpen && isTriggerHidden"
        type="button"
        class="assistant-restore"
        aria-label="显示 AI 按钮"
        title="显示 AI 按钮"
        @click="showTrigger"
      >
        <i class="fas fa-robot"></i>
      </button>

      <!-- Panel -->
      <section
        v-if="isOpen"
        class="assistant-panel"
        :class="{ 'is-fullscreen': isFullscreen, 'is-minimized': isMinimized }"
        :style="panelStyle"
        role="dialog"
        aria-label="AI 助手"
        aria-modal="false"
      >
        <!-- Header -->
        <header class="panel-header" @mousedown="startDrag">
          <div class="header-info">
            <div class="assistant-avatar">
              <i class="fas fa-robot"></i>
            </div>
            <div>
              <h3>AI 助手</h3>
              <p class="status-text">
                <span class="status-dot"></span>
                <template v-if="aiStore.contextLabel">{{ aiStore.contextLabel }}</template>
                <template v-else>在线 · 会话 {{ sessionCode }}</template>
              </p>
            </div>
          </div>
          <div class="header-actions">
            <button type="button" class="action-btn" title="历史会话" @click="toggleHistoryPanel">
              <i class="fas fa-clock-rotate-left"></i>
            </button>
            <button
              v-if="messages.length > 0"
              type="button"
              class="action-btn"
              :title="showTemplatePanel ? '收起模板' : '模板与命令'"
              @click="toggleTemplatePanel"
            >
              <i class="fas fa-layer-group"></i>
            </button>
            <button
              type="button"
              class="action-btn"
              :title="isMinimized ? '展开' : '最小化'"
              @click="toggleMinimize"
            >
              <i :class="isMinimized ? 'fas fa-window-maximize' : 'fas fa-window-minimize'"></i>
            </button>
            <button
              type="button"
              class="action-btn"
              :title="isFullscreen ? '还原窗口' : '全屏'"
              @click="toggleFullscreen"
            >
              <i :class="isFullscreen ? 'fas fa-compress' : 'fas fa-expand'"></i>
            </button>
            <button type="button" class="action-btn" title="新对话" @click="startNewChat">
              <i class="fas fa-plus"></i>
            </button>
            <button type="button" class="action-btn" title="清空当前会话" @click="clearHistory">
              <i class="fas fa-trash"></i>
            </button>
            <button type="button" class="action-btn" title="隐藏悬浮按钮" @click="hideTrigger">
              <i class="fas fa-eye-slash"></i>
            </button>
            <button type="button" class="action-btn close-btn" title="关闭" @click="close">
              <i class="fas fa-times"></i>
            </button>
          </div>
        </header>

        <!-- History panel -->
        <div v-if="showHistoryPanel" class="history-panel">
          <div class="history-panel-head">
            <strong>历史会话</strong>
            <button type="button" class="pill-btn" @click="showHistoryPanel = false">收起</button>
          </div>
          <div v-if="historySessions.length === 0" class="history-empty">暂无历史会话</div>
          <div v-else class="history-list">
            <button
              v-for="item in historySessions"
              :key="item.sessionId"
              type="button"
              class="history-item"
              :class="{ active: item.sessionId === sessionId }"
              @click="switchSession(item.sessionId)"
            >
              <div class="history-item-top">
                <span class="history-item-title">{{ item.title || '新对话' }}</span>
                <small>{{ formatHistoryTime(item.updatedAt) }}</small>
              </div>
              <div class="history-item-preview">{{ item.preview || '暂无内容' }}</div>
            </button>
          </div>
        </div>

        <!-- Quick tool panel (shown when has messages) -->
        <div v-if="messages.length > 0 && showTemplatePanel" class="quick-tool-panel">
          <div class="quick-tool-head">
            <h4>模板与快捷命令</h4>
            <div class="quick-tool-head-actions">
              <button type="button" class="pill-btn" @click="openTemplateForm(null)">
                <i class="fas fa-plus" style="font-size: 10px; margin-right: 3px"></i>
                新建
              </button>
              <button type="button" class="pill-btn" @click="showTemplatePanel = false">
                收起
              </button>
            </div>
          </div>
          <div class="template-list">
            <div v-for="cat in templateCategories" :key="cat.key" class="tpl-category">
              <div class="tpl-category-title">{{ cat.title }}</div>
              <div class="tpl-category-grid">
                <div
                  v-for="template in allTemplates.filter(t => t.category === cat.key)"
                  :key="`panel-${template.id}`"
                  role="button"
                  tabindex="0"
                  class="tpl-card"
                  :class="[`tpl-${template.color}`, { 'is-custom': template.isCustom }]"
                  @click="useTemplate(template)"
                  @keydown.enter="useTemplate(template)"
                  @keydown.space.prevent="useTemplate(template)"
                >
                  <div class="tpl-icon-wrap"><i :class="template.icon"></i></div>
                  <div class="tpl-body">
                    <p class="tpl-name">{{ template.name }}</p>
                    <p class="tpl-desc">{{ template.desc }}</p>
                  </div>
                  <i class="fas fa-arrow-right tpl-arrow"></i>
                </div>
              </div>
            </div>
            <div v-if="customTemplates.length" class="tpl-category">
              <div class="tpl-category-title">自定义</div>
              <div class="tpl-category-grid">
                <div
                  v-for="template in customTemplates"
                  :key="`panel-custom-${template.id}`"
                  role="button"
                  tabindex="0"
                  class="tpl-card is-custom"
                  :class="`tpl-${template.color}`"
                  @click="useTemplate(template)"
                  @keydown.enter="useTemplate(template)"
                  @keydown.space.prevent="useTemplate(template)"
                >
                  <div class="tpl-icon-wrap"><i :class="template.icon"></i></div>
                  <div class="tpl-body">
                    <p class="tpl-name">{{ template.name }}</p>
                    <p class="tpl-desc">{{ template.desc }}</p>
                  </div>
                  <div class="tpl-custom-actions" @click.stop>
                    <button
                      type="button"
                      class="tpl-act-btn"
                      aria-label="编辑模板"
                      @click="openTemplateForm(template)"
                    >
                      <i class="fas fa-pen"></i>
                    </button>
                    <button
                      type="button"
                      class="tpl-act-btn tpl-act-del"
                      aria-label="删除模板"
                      @click="deleteCustomTemplate(template.id)"
                    >
                      <i class="fas fa-trash-alt"></i>
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
          <div class="quick-cmd-row is-start">
            <button
              v-for="cmd in quickCommands"
              :key="`panel-${cmd.id}`"
              type="button"
              class="quick-cmd-pill"
              @click="executeQuickCommand(cmd)"
            >
              <i :class="cmd.icon"></i>
              <span>{{ cmd.name }}</span>
            </button>
          </div>
        </div>

        <!-- Empty state (no messages) -->
        <div v-if="messages.length === 0" class="empty-state">
          <!-- Welcome hero -->
          <div class="welcome-hero">
            <div class="welcome-icon-wrap">
              <i class="fas fa-sparkles"></i>
            </div>
            <h3 class="welcome-title">你好，有什么可以帮你？</h3>
            <p class="welcome-sub">选择一个模板快速开始，或直接输入你的问题</p>
          </div>

          <!-- Onboarding tips -->
          <div v-if="showOnboarding" class="onboarding-tips" role="list">
            <div
              v-for="(tip, i) in [
                { icon: 'fas fa-wand-magic-sparkles', text: '用模板快速生成高质量请求' },
                { icon: 'fas fa-comments', text: '点击「新对话」开启独立上下文' },
                { icon: 'fas fa-keyboard', text: '支持命令式与自然语言混合提问' },
              ]"
              :key="i"
              class="tip-item"
              role="listitem"
            >
              <i :class="tip.icon" class="tip-icon"></i>
              <span>{{ tip.text }}</span>
            </div>
            <button type="button" class="pill-btn tip-dismiss" @click="dismissOnboarding">
              知道了
            </button>
          </div>

          <div class="template-list">
            <div v-for="cat in templateCategories" :key="'ob-' + cat.key" class="tpl-category">
              <div class="tpl-category-title">{{ cat.title }}</div>
              <div class="tpl-category-grid">
                <div
                  v-for="template in contextSortedTemplates.filter(t => t.category === cat.key)"
                  :key="template.id"
                  role="button"
                  tabindex="0"
                  class="tpl-card"
                  :class="`tpl-${template.color}`"
                  @click="useTemplate(template)"
                  @keydown.enter="useTemplate(template)"
                  @keydown.space.prevent="useTemplate(template)"
                >
                  <div class="tpl-icon-wrap"><i :class="template.icon"></i></div>
                  <div class="tpl-body">
                    <p class="tpl-name">{{ template.name }}</p>
                    <p class="tpl-desc">{{ template.desc }}</p>
                  </div>
                  <i class="fas fa-arrow-right tpl-arrow"></i>
                </div>
              </div>
            </div>
          </div>

          <!-- Quick commands - horizontal pills -->
          <div class="quick-cmd-row">
            <button
              v-for="cmd in quickCommands"
              :key="cmd.id"
              type="button"
              class="quick-cmd-pill"
              @click="executeQuickCommand(cmd)"
            >
              <i :class="cmd.icon"></i>
              <span>{{ cmd.name }}</span>
            </button>
          </div>
        </div>

        <!-- Messages -->
        <div
          ref="messagesRef"
          class="messages-container"
          :class="{ 'has-empty': messages.length === 0 }"
        >
          <div
            v-for="msg in messages"
            :key="msg.id"
            :class="['message', msg.role, { 'is-error': msg.isError }]"
          >
            <div class="message-avatar">
              <i :class="msg.role === 'user' ? 'fas fa-user' : 'fas fa-robot'"></i>
            </div>
            <div class="message-content">
              <div
                v-safe-html="formatMessage(msg.content)"
                class="message-text"
                :class="{ 'is-streaming': msg.isStreaming }"
              ></div>
              <div v-if="msg.isStreaming" class="stream-stop-row">
                <button type="button" class="stream-stop-btn" @click="cancelStream">
                  <i class="fas fa-stop"></i>
                  停止生成
                </button>
              </div>
              <div v-if="!msg.isStreaming" class="message-time">
                {{ formatTime(msg.timestamp) }}
              </div>

              <div v-if="msg.actions && msg.actions.length > 0" class="message-actions">
                <button
                  v-for="action in msg.actions"
                  :key="action.id"
                  type="button"
                  class="msg-action-btn"
                  @click="executeAction(action)"
                >
                  <i :class="action.icon"></i>
                  {{ action.label }}
                </button>
              </div>

              <div v-if="msg.confirmation" class="message-actions">
                <button
                  type="button"
                  class="msg-action-btn confirm-btn"
                  @click="confirmAction(msg)"
                >
                  <i class="fas fa-check"></i>
                  确认执行
                </button>
                <button
                  type="button"
                  class="msg-action-btn cancel-action-btn"
                  @click="cancelAction(msg)"
                >
                  <i class="fas fa-times"></i>
                  取消
                </button>
              </div>

              <div v-if="msg.uiHints && msg.uiHints.length > 0" class="message-actions">
                <button
                  v-for="(hint, idx) in msg.uiHints.filter(h => h.type === 'navigate')"
                  :key="'hint-' + idx"
                  type="button"
                  class="msg-action-btn navigate-btn"
                  @click="navigateTo(hint.target)"
                >
                  <i class="fas fa-external-link-alt"></i>
                  前往查看
                </button>
              </div>
            </div>
          </div>

          <div
            v-if="isTyping && !messages.some(m => m.isStreaming && m.content)"
            class="message assistant"
          >
            <div class="message-avatar"><i class="fas fa-robot"></i></div>
            <div class="message-content">
              <div class="typing-indicator">
                <span></span>
                <span></span>
                <span></span>
              </div>
            </div>
          </div>
        </div>

        <!-- Suggestions -->
        <div v-if="suggestions.length > 0" class="suggestions">
          <button
            v-for="suggestion in suggestions"
            :key="suggestion"
            type="button"
            class="suggestion-btn"
            @click="sendMessage(suggestion)"
          >
            {{ suggestion }}
          </button>
        </div>

        <!-- Input area -->
        <div class="input-area" :class="{ 'is-expanded': inputExpanded }">
          <div class="input-toolbar">
            <button
              type="button"
              class="input-tool"
              title="模板"
              :disabled="messages.length === 0"
              @click="toggleTemplatePanel"
            >
              <i class="fas fa-grid-2"></i>
            </button>
            <button
              type="button"
              class="input-tool"
              title="存为模板"
              :disabled="!inputText.trim()"
              @click="saveInputAsTemplate"
            >
              <i class="fas fa-bookmark"></i>
            </button>
            <button
              type="button"
              class="input-tool"
              title="清空"
              :disabled="!inputText"
              @click="clearInput"
            >
              <i class="fas fa-xmark"></i>
            </button>
            <div class="input-toolbar-spacer"></div>
            <button
              type="button"
              class="input-tool"
              :title="inputExpanded ? '收起' : '展开'"
              @click="toggleInputExpanded"
            >
              <i :class="inputExpanded ? 'fas fa-compress-alt' : 'fas fa-expand-alt'"></i>
            </button>
          </div>
          <div class="input-wrapper">
            <textarea
              ref="inputRef"
              v-model="inputText"
              placeholder="问我任何事情..."
              :rows="inputExpanded ? 8 : 1"
              @keydown.enter.exact="handleSend"
              @keydown.shift.enter="() => {}"
              @input="autoResizeInput"
            ></textarea>
            <button
              type="button"
              :disabled="!inputText.trim() || isTyping"
              class="send-btn"
              @click="handleSend"
            >
              <i class="fas fa-arrow-up"></i>
            </button>
          </div>
        </div>

        <!-- Custom template form overlay -->
        <Transition name="tpl-form">
          <div v-if="showTemplateForm" class="tpl-form-overlay" @click.self="closeTemplateForm">
            <div
              class="tpl-form-panel"
              role="dialog"
              aria-modal="true"
              aria-labelledby="tpl-form-title"
            >
              <div class="tpl-form-header">
                <h4 id="tpl-form-title">{{ editingTemplate ? '编辑模板' : '新建自定义模板' }}</h4>
                <button
                  type="button"
                  class="tpl-form-close"
                  aria-label="关闭"
                  @click="closeTemplateForm"
                >
                  <i class="fas fa-times"></i>
                </button>
              </div>
              <div class="tpl-form-body">
                <label class="tpl-field">
                  <span class="tpl-label">
                    名称
                    <em>*</em>
                  </span>
                  <input
                    v-model="templateForm.name"
                    type="text"
                    class="tpl-input"
                    placeholder="例：日报模板"
                    maxlength="20"
                  />
                </label>
                <label class="tpl-field">
                  <span class="tpl-label">简介</span>
                  <input
                    v-model="templateForm.desc"
                    type="text"
                    class="tpl-input"
                    placeholder="一句话描述"
                    maxlength="30"
                  />
                </label>
                <label class="tpl-field">
                  <span class="tpl-label">
                    提示词
                    <em>*</em>
                  </span>
                  <textarea
                    v-model="templateForm.prompt"
                    class="tpl-textarea"
                    placeholder="输入模板提示词内容..."
                    rows="4"
                    maxlength="500"
                  ></textarea>
                </label>
                <div class="tpl-field">
                  <span class="tpl-label">颜色</span>
                  <div class="tpl-color-row">
                    <button
                      v-for="c in TEMPLATE_COLORS"
                      :key="c"
                      type="button"
                      class="tpl-color-dot"
                      :class="[`dot-${c}`, { active: templateForm.color === c }]"
                      :aria-pressed="templateForm.color === c"
                      :aria-label="`颜色 ${c}`"
                      @click="templateForm.color = c"
                    ></button>
                  </div>
                </div>
                <div class="tpl-field">
                  <span class="tpl-label">图标</span>
                  <div class="tpl-icon-row">
                    <button
                      v-for="ic in TEMPLATE_ICONS"
                      :key="ic"
                      type="button"
                      class="tpl-icon-pick"
                      :class="{ active: templateForm.icon === ic }"
                      :aria-pressed="templateForm.icon === ic"
                      aria-label="选择图标"
                      @click="templateForm.icon = ic"
                    >
                      <i :class="ic"></i>
                    </button>
                  </div>
                </div>
              </div>
              <div class="tpl-form-footer">
                <button type="button" class="pill-btn" @click="closeTemplateForm">取消</button>
                <button
                  type="button"
                  class="tpl-save-btn"
                  :disabled="!templateForm.name.trim() || !templateForm.prompt.trim()"
                  @click="saveTemplate"
                >
                  {{ editingTemplate ? '保存' : '创建' }}
                </button>
              </div>
            </div>
          </div>
        </Transition>
      </section>
    </div>
  </Teleport>
</template>

<script setup>
  import { ref, computed, nextTick, watch, onMounted, onBeforeUnmount } from 'vue'
  import { aiAssistantApi } from '@/api'
  import { escapeHtml } from '@/utils/html'
  import { useRouter, useRoute } from 'vue-router'
  import { useAiStore } from '@/stores/ai'

  const router = useRouter()
  const route = useRoute()
  const aiStore = useAiStore()
  const streamController = ref(null)

  const STORAGE_KEYS = {
    sessionId: 'ai_assistant_session_id',
    onboardingSeen: 'ai_assistant_onboarding_seen',
    sessionIndex: 'ai_assistant_session_index',
    sessionPrefix: 'ai_assistant_messages_',
    customTemplates: 'ai_assistant_custom_templates',
    triggerHidden: 'ai_assistant_trigger_hidden',
    triggerPosition: 'ai_assistant_trigger_position',
  }

  const isOpen = ref(false)
  const inputText = ref('')
  const messages = ref([])
  const isTyping = ref(false)
  const suggestions = ref([])
  const isFullscreen = ref(false)
  const isMinimized = ref(false)
  const showHistoryPanel = ref(false)
  const showTemplatePanel = ref(false)
  const historySessions = ref([])
  const messagesRef = ref(null)
  const inputRef = ref(null)
  const inputExpanded = ref(false)
  const historyLoadedFor = ref('')

  // Drag state
  const dragPos = ref({ x: null, y: null })
  const isDragging = ref(false)
  const dragOffset = ref({ x: 0, y: 0 })
  const isTriggerDragging = ref(false)
  const triggerDragMoved = ref(false)
  const triggerDragOffset = ref({ x: 0, y: 0 })
  const isTriggerHidden = ref(localStorage.getItem(STORAGE_KEYS.triggerHidden) === '1')
  const triggerPos = ref(readTriggerPosition())

  const panelStyle = computed(() => {
    if (isFullscreen.value || dragPos.value.x === null) return {}
    return {
      right: 'auto',
      bottom: 'auto',
      left: dragPos.value.x + 'px',
      top: dragPos.value.y + 'px',
    }
  })

  const triggerStyle = computed(() => {
    if (isSmallViewport() || triggerPos.value.x === null) return {}
    return {
      right: 'auto',
      bottom: 'auto',
      left: `${triggerPos.value.x}px`,
      top: `${triggerPos.value.y}px`,
    }
  })

  const startDrag = e => {
    // Don't drag if clicking buttons
    if (e.target.closest('button') || isFullscreen.value) return
    isDragging.value = true
    const panel = e.currentTarget.closest('.assistant-panel')
    const rect = panel.getBoundingClientRect()
    dragOffset.value = { x: e.clientX - rect.left, y: e.clientY - rect.top }
    // Initialize position if first drag
    if (dragPos.value.x === null) {
      dragPos.value = { x: rect.left, y: rect.top }
    }
    document.addEventListener('mousemove', onDrag)
    document.addEventListener('mouseup', stopDrag)
    e.preventDefault()
  }

  const onDrag = e => {
    if (!isDragging.value) return
    const x = Math.max(0, Math.min(window.innerWidth - 200, e.clientX - dragOffset.value.x))
    const y = Math.max(0, Math.min(window.innerHeight - 60, e.clientY - dragOffset.value.y))
    dragPos.value = { x, y }
  }

  const stopDrag = () => {
    isDragging.value = false
    document.removeEventListener('mousemove', onDrag)
    document.removeEventListener('mouseup', stopDrag)
  }

  function isSmallViewport() {
    return typeof window !== 'undefined' && window.innerWidth <= 640
  }

  function clampTriggerPosition(x, y) {
    if (typeof window === 'undefined') return { x, y }
    const triggerSize = 48
    const margin = 8
    const maxX = Math.max(margin, window.innerWidth - triggerSize - margin)
    const maxY = Math.max(margin, window.innerHeight - triggerSize - margin)
    return {
      x: Math.min(Math.max(margin, x), maxX),
      y: Math.min(Math.max(margin, y), maxY),
    }
  }

  function readTriggerPosition() {
    try {
      const raw = JSON.parse(localStorage.getItem(STORAGE_KEYS.triggerPosition) || 'null')
      if (!raw || !Number.isFinite(raw.x) || !Number.isFinite(raw.y)) {
        return { x: null, y: null }
      }
      return clampTriggerPosition(raw.x, raw.y)
    } catch (_error) {
      return { x: null, y: null }
    }
  }

  const persistTriggerPosition = position => {
    if (!position || position.x === null || position.y === null) {
      localStorage.removeItem(STORAGE_KEYS.triggerPosition)
      return
    }
    localStorage.setItem(
      STORAGE_KEYS.triggerPosition,
      JSON.stringify({ x: Math.round(position.x), y: Math.round(position.y) })
    )
  }

  const persistTriggerHidden = hidden => {
    localStorage.setItem(STORAGE_KEYS.triggerHidden, hidden ? '1' : '0')
  }

  const startTriggerDrag = e => {
    if (e.button !== 0 || isSmallViewport()) return
    if (e.target.closest('.trigger-hide-btn')) return
    const trigger = e.currentTarget
    const rect = trigger.getBoundingClientRect()
    isTriggerDragging.value = true
    triggerDragMoved.value = false
    triggerDragOffset.value = { x: e.clientX - rect.left, y: e.clientY - rect.top }
    if (triggerPos.value.x === null || triggerPos.value.y === null) {
      triggerPos.value = { x: rect.left, y: rect.top }
    }
    document.addEventListener('mousemove', onTriggerDrag)
    document.addEventListener('mouseup', stopTriggerDrag)
  }

  const onTriggerDrag = e => {
    if (!isTriggerDragging.value) return
    const nextX = e.clientX - triggerDragOffset.value.x
    const nextY = e.clientY - triggerDragOffset.value.y
    const nextPos = clampTriggerPosition(nextX, nextY)
    const movedDistance =
      Math.abs(nextPos.x - (triggerPos.value.x ?? nextPos.x)) +
      Math.abs(nextPos.y - (triggerPos.value.y ?? nextPos.y))
    if (movedDistance > 3) triggerDragMoved.value = true
    triggerPos.value = nextPos
  }

  const stopTriggerDrag = () => {
    if (!isTriggerDragging.value) return
    isTriggerDragging.value = false
    document.removeEventListener('mousemove', onTriggerDrag)
    document.removeEventListener('mouseup', stopTriggerDrag)
    if (triggerDragMoved.value) {
      persistTriggerPosition(triggerPos.value)
    }
  }

  const handleTriggerClick = () => {
    if (triggerDragMoved.value) {
      triggerDragMoved.value = false
      return
    }
    open()
  }

  const hideTrigger = () => {
    isTriggerHidden.value = true
    persistTriggerHidden(true)
    close()
  }

  const showTrigger = () => {
    isTriggerHidden.value = false
    persistTriggerHidden(false)
  }

  const syncTriggerPositionOnResize = () => {
    if (isSmallViewport() || triggerPos.value.x === null || triggerPos.value.y === null) return
    triggerPos.value = clampTriggerPosition(triggerPos.value.x, triggerPos.value.y)
    persistTriggerPosition(triggerPos.value)
  }

  const showOnboarding = ref(localStorage.getItem(STORAGE_KEYS.onboardingSeen) !== '1')
  const sessionId = ref(localStorage.getItem(STORAGE_KEYS.sessionId) || createSessionId())
  localStorage.setItem(STORAGE_KEYS.sessionId, sessionId.value)

  const sessionCode = computed(() => sessionId.value.slice(-6).toUpperCase())

  const getSessionStorageKey = sid => `${STORAGE_KEYS.sessionPrefix}${sid}`

  const quickCommands = [
    {
      id: 'status',
      name: '项目状态总览',
      icon: 'fas fa-chart-pie',
      command: '请给我当前所有项目的状态总览',
    },
    { id: 'tasks', name: '我的待办任务', icon: 'fas fa-list-check', command: '列出我的待办任务' },
    {
      id: 'risks',
      name: '风险预警',
      icon: 'fas fa-triangle-exclamation',
      command: '有哪些项目存在风险？',
    },
    { id: 'report', name: '生成周报', icon: 'fas fa-file-lines', command: '帮我生成本周工作周报' },
  ]

  const templateCategories = [
    { key: 'report', title: '工作汇报' },
    { key: 'analysis', title: '数据分析' },
    { key: 'content', title: '内容生成' },
    { key: 'ops', title: '系统操作' },
  ]

  const starterTemplates = [
    {
      id: 'daily-report',
      name: '日报',
      desc: '今日进展与明日计划',
      icon: 'fas fa-sun',
      color: 'blue',
      category: 'report',
      prompt: '请基于当前数据生成今日工作日报，包含：1）今日完成事项 2）遇到的问题 3）明日计划。',
    },
    {
      id: 'weekly-report',
      name: '周报',
      desc: '本周进展与下周计划',
      icon: 'fas fa-newspaper',
      color: 'blue',
      category: 'report',
      prompt:
        '请基于当前项目数据生成本周周报，包含：1）关键进展 2）风险与阻塞 3）下周计划 4）需要协作支持。',
    },
    {
      id: 'monthly-report',
      name: '月报',
      desc: '月度总结与目标回顾',
      icon: 'fas fa-calendar-check',
      color: 'blue',
      category: 'report',
      prompt:
        '请生成本月工作月报，包含：1）月度目标达成情况 2）关键里程碑 3）数据指标变化 4）下月重点。',
    },
    {
      id: 'project-report',
      name: '项目汇报',
      desc: '项目进度与风险',
      icon: 'fas fa-chart-gantt',
      color: 'blue',
      category: 'report',
      prompt:
        '请生成项目进度汇报，包含：1）整体进度百分比 2）各阶段完成情况 3）关键风险 4）资源需求 5）里程碑时间线。',
    },
    {
      id: 'sales-analysis',
      name: '销售分析',
      desc: '营收与线索分析',
      icon: 'fas fa-chart-line',
      color: 'emerald',
      category: 'analysis',
      prompt:
        '请分析当前销售数据，包含：1）营收趋势 2）线索转化率 3）Top客户贡献 4）同比/环比变化 5）改进建议。',
    },
    {
      id: 'client-analysis',
      name: '客户分析',
      desc: '客户健康度与画像',
      icon: 'fas fa-users',
      color: 'emerald',
      category: 'analysis',
      prompt:
        '请分析客户数据，包含：1）客户健康度分布 2）流失风险客户 3）高价值客户特征 4）客户增长趋势 5）维护建议。',
    },
    {
      id: 'lead-funnel',
      name: '线索漏斗',
      desc: '各阶段转化分析',
      icon: 'fas fa-filter',
      color: 'emerald',
      category: 'analysis',
      prompt:
        '请分析线索漏斗，包含：1）各阶段线索数量 2）阶段间转化率 3）平均停留时长 4）瓶颈阶段识别 5）优化建议。',
    },
    {
      id: 'progress-analysis',
      name: '项目进度分析',
      desc: '偏差与预警',
      icon: 'fas fa-gauge-high',
      color: 'emerald',
      category: 'analysis',
      prompt:
        '请分析所有项目进度，包含：1）按时/延期项目清单 2）延期原因分析 3）资源占用情况 4）风险预警 5）建议调整。',
    },
    {
      id: 'email-draft',
      name: '邮件草稿',
      desc: '专业商务邮件',
      icon: 'fas fa-envelope',
      color: 'purple',
      category: 'content',
      prompt:
        '请帮我起草一封商务邮件，场景：\n收件人：\n主题：\n要求：专业简洁，包含问候、正文、行动项、结束语。',
    },
    {
      id: 'meeting-note',
      name: '会议纪要',
      desc: '摘要与行动项',
      icon: 'fas fa-clipboard-list',
      color: 'purple',
      category: 'content',
      prompt:
        '请生成会议纪要，包含：会议背景、核心决策、待办清单（负责人+截止日）、风险提示、同步对象。',
    },
    {
      id: 'proposal-outline',
      name: '提案大纲',
      desc: '结构化方案框架',
      icon: 'fas fa-file-lines',
      color: 'purple',
      category: 'content',
      prompt:
        '请生成一份提案大纲，主题：\n包含：1）背景与目标 2）现状分析 3）方案设计 4）实施计划 5）预期效果 6）资源需求。',
    },
    {
      id: 'followup-plan',
      name: '客户跟进计划',
      desc: '跟进策略与时间线',
      icon: 'fas fa-route',
      color: 'purple',
      category: 'content',
      prompt:
        '请为当前客户生成跟进计划，包含：1）客户现状评估 2）跟进目标 3）具体行动步骤 4）时间节点 5）预期成果。',
    },
    {
      id: 'risk-scan',
      name: '风险扫描',
      desc: '全局风险评估',
      icon: 'fas fa-shield-halved',
      color: 'amber',
      category: 'ops',
      prompt: '请做一次风险扫描，按高/中/低分级列出当前项目风险，并给出每项的应对建议和优先级。',
    },
    {
      id: 'task-plan',
      name: '任务拆解',
      desc: '目标转可执行任务',
      icon: 'fas fa-sitemap',
      color: 'amber',
      category: 'ops',
      prompt:
        '把这个目标拆成可执行任务列表：\n目标：\n要求：每项包含负责人建议、预计工时、截止日期建议、依赖关系。',
    },
    {
      id: 'data-clean',
      name: '数据清洗建议',
      desc: '异常数据识别',
      icon: 'fas fa-broom',
      color: 'amber',
      category: 'ops',
      prompt:
        '请检查数据质量，识别：1）重复记录 2）缺失字段 3）格式异常 4）不一致数据 5）清洗建议和优先级。',
    },
    {
      id: 'auto-classify',
      name: '智能分类',
      desc: 'AI 辅助数据分类',
      icon: 'fas fa-tags',
      color: 'amber',
      category: 'ops',
      prompt: '请对当前数据进行智能分类，给出分类依据、建议的分组方式和每组的特征描述。',
    },
  ]

  // ─── Custom Templates ───
  const TEMPLATE_COLORS = ['blue', 'amber', 'emerald', 'purple']
  const TEMPLATE_ICONS = [
    'fas fa-file-alt',
    'fas fa-bullseye',
    'fas fa-lightbulb',
    'fas fa-code',
    'fas fa-chart-bar',
    'fas fa-users',
    'fas fa-calendar',
    'fas fa-flag',
  ]

  const customTemplates = ref(loadCustomTemplates())
  const showTemplateForm = ref(false)
  const editingTemplate = ref(null)
  const templateForm = ref(createEmptyForm())

  function loadCustomTemplates() {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.customTemplates)
      if (!raw) return []
      const parsed = JSON.parse(raw)
      if (!Array.isArray(parsed)) return []
      const seen = new Set()
      return parsed.filter(t => {
        if (!t || typeof t !== 'object' || !t.id || !t.name || !t.prompt) return false
        if (seen.has(t.id)) return false
        seen.add(t.id)
        t.color = TEMPLATE_COLORS.includes(t.color) ? t.color : 'blue'
        t.icon = TEMPLATE_ICONS.includes(t.icon) ? t.icon : 'fas fa-file-alt'
        t.desc = typeof t.desc === 'string' ? t.desc : ''
        return true
      })
    } catch {
      return []
    }
  }

  function saveCustomTemplates() {
    localStorage.setItem(STORAGE_KEYS.customTemplates, JSON.stringify(customTemplates.value))
  }

  function createEmptyForm() {
    return { name: '', desc: '', prompt: '', icon: 'fas fa-file-alt', color: 'blue' }
  }

  const allTemplates = computed(() => [
    ...starterTemplates,
    ...customTemplates.value.map(t => ({ ...t, isCustom: true })),
  ])

  const contextSortedTemplates = computed(() => {
    const pt = aiStore.currentContext?.pageType?.toLowerCase() || ''
    const CONTEXT_BOOST = {
      客户: ['client-analysis', 'followup-plan', 'email-draft', 'sales-analysis'],
      线索: ['lead-funnel', 'sales-analysis', 'followup-plan', 'auto-classify'],
      项目: ['project-report', 'progress-analysis', 'risk-scan', 'task-plan'],
      任务: ['task-plan', 'daily-report', 'weekly-report', 'progress-analysis'],
      总览: ['weekly-report', 'risk-scan', 'sales-analysis', 'progress-analysis'],
      智能表格: ['data-clean', 'auto-classify', 'sales-analysis', 'client-analysis'],
    }
    const boosted = Object.entries(CONTEXT_BOOST).find(([k]) => pt.includes(k))?.[1] || []
    return [...allTemplates.value].sort((a, b) => {
      const ai = boosted.indexOf(a.id)
      const bi = boosted.indexOf(b.id)
      if (ai >= 0 && bi < 0) return -1
      if (ai < 0 && bi >= 0) return 1
      return 0
    })
  })

  function openTemplateForm(template) {
    if (template) {
      editingTemplate.value = template.id
      templateForm.value = {
        name: template.name,
        desc: template.desc,
        prompt: template.prompt,
        icon: template.icon,
        color: template.color,
      }
    } else {
      editingTemplate.value = null
      templateForm.value = createEmptyForm()
    }
    showTemplateForm.value = true
  }

  function closeTemplateForm() {
    showTemplateForm.value = false
    editingTemplate.value = null
    templateForm.value = createEmptyForm()
  }

  function saveTemplate() {
    const f = templateForm.value
    if (!f.name.trim() || !f.prompt.trim()) return
    const color = TEMPLATE_COLORS.includes(f.color) ? f.color : 'blue'
    const icon = TEMPLATE_ICONS.includes(f.icon) ? f.icon : 'fas fa-file-alt'
    if (editingTemplate.value) {
      const idx = customTemplates.value.findIndex(t => t.id === editingTemplate.value)
      if (idx !== -1) {
        customTemplates.value[idx] = {
          ...customTemplates.value[idx],
          name: f.name.trim(),
          desc: f.desc.trim(),
          prompt: f.prompt.trim(),
          icon,
          color,
        }
      }
    } else {
      customTemplates.value.push({
        id: `custom-${Date.now()}`,
        name: f.name.trim(),
        desc: f.desc.trim(),
        prompt: f.prompt.trim(),
        icon,
        color,
      })
    }
    saveCustomTemplates()
    closeTemplateForm()
  }

  function deleteCustomTemplate(id) {
    customTemplates.value = customTemplates.value.filter(t => t.id !== id)
    saveCustomTemplates()
  }

  function createSessionId() {
    return `ai-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
  }

  const getHistoryRecordTitle = messageList => {
    const firstUser = messageList.find(item => item.role === 'user' && item.content)
    if (!firstUser) return '新对话'
    const text = String(firstUser.content).trim()
    return text.length > 20 ? `${text.slice(0, 20)}...` : text
  }

  const getHistoryRecordPreview = messageList => {
    if (!Array.isArray(messageList) || messageList.length === 0) return ''
    const last = messageList[messageList.length - 1]
    const text = String(last?.content || '')
      .replace(/\s+/g, ' ')
      .trim()
    return text.length > 38 ? `${text.slice(0, 38)}...` : text
  }

  const loadSessionIndex = () => {
    try {
      const raw = JSON.parse(localStorage.getItem(STORAGE_KEYS.sessionIndex) || '[]')
      historySessions.value = Array.isArray(raw) ? raw : []
    } catch (_e) {
      historySessions.value = []
    }
  }

  const saveSessionIndex = () => {
    localStorage.setItem(
      STORAGE_KEYS.sessionIndex,
      JSON.stringify(historySessions.value.slice(0, 30))
    )
  }

  const updateSessionIndex = (sid, messageList) => {
    const now = new Date().toISOString()
    const list = Array.isArray(messageList) ? messageList : []
    const record = {
      sessionId: sid,
      title: getHistoryRecordTitle(list),
      preview: getHistoryRecordPreview(list),
      updatedAt: now,
    }
    const next = historySessions.value.filter(item => item.sessionId !== sid)
    next.unshift(record)
    historySessions.value = next.slice(0, 30)
    saveSessionIndex()
  }

  const saveSessionMessages = (sid, messageList) => {
    const safeMessages = (messageList || []).map(item => ({
      role: item.role,
      content: item.content,
      timestamp: item.timestamp ? new Date(item.timestamp).toISOString() : new Date().toISOString(),
    }))
    localStorage.setItem(getSessionStorageKey(sid), JSON.stringify(safeMessages.slice(-200)))
  }

  const loadSessionMessages = sid => {
    try {
      const raw = JSON.parse(localStorage.getItem(getSessionStorageKey(sid)) || '[]')
      if (!Array.isArray(raw)) return []
      return raw.map((item, idx) => normalizeHistoryMessage(item, idx, sid)).filter(Boolean)
    } catch (_e) {
      return []
    }
  }

  const open = async () => {
    isOpen.value = true
    await ensureHistoryLoaded()
    nextTick(() => inputRef.value?.focus())
  }

  const close = () => {
    isOpen.value = false
    showHistoryPanel.value = false
    isFullscreen.value = false
    isMinimized.value = false
    dragPos.value = { x: null, y: null }
  }

  const dismissOnboarding = () => {
    showOnboarding.value = false
    localStorage.setItem(STORAGE_KEYS.onboardingSeen, '1')
  }

  const startNewChat = () => {
    sessionId.value = createSessionId()
    localStorage.setItem(STORAGE_KEYS.sessionId, sessionId.value)
    historyLoadedFor.value = ''
    messages.value = []
    suggestions.value = []
    inputText.value = ''
    updateSessionIndex(sessionId.value, [])
    showHistoryPanel.value = false
    nextTick(() => inputRef.value?.focus())
  }

  const switchSession = async sid => {
    if (!sid || sid === sessionId.value) {
      showHistoryPanel.value = false
      return
    }
    sessionId.value = sid
    localStorage.setItem(STORAGE_KEYS.sessionId, sid)
    historyLoadedFor.value = ''
    messages.value = []
    suggestions.value = []
    await ensureHistoryLoaded()
    showHistoryPanel.value = false
    nextTick(() => inputRef.value?.focus())
  }

  const toggleTemplatePanel = () => {
    showTemplatePanel.value = !showTemplatePanel.value
  }

  const toggleHistoryPanel = () => {
    showHistoryPanel.value = !showHistoryPanel.value
  }

  const toggleFullscreen = () => {
    isFullscreen.value = !isFullscreen.value
    isMinimized.value = false
    dragPos.value = { x: null, y: null }
  }

  const toggleMinimize = () => {
    isMinimized.value = !isMinimized.value
    if (isMinimized.value) isFullscreen.value = false
  }

  const ensureHistoryLoaded = async () => {
    if (historyLoadedFor.value === sessionId.value) return
    try {
      const history = await aiAssistantApi.getHistory(sessionId.value, 50)
      if (Array.isArray(history) && history.length > 0) {
        messages.value = history
          .map((item, idx) => normalizeHistoryMessage(item, idx, sessionId.value))
          .filter(Boolean)
          .sort((a, b) => new Date(a.timestamp).getTime() - new Date(b.timestamp).getTime())
      } else {
        messages.value = loadSessionMessages(sessionId.value)
      }
      scrollToBottom()
    } catch (_error) {
      messages.value = loadSessionMessages(sessionId.value)
    } finally {
      historyLoadedFor.value = sessionId.value
      updateSessionIndex(sessionId.value, messages.value)
    }
  }

  const normalizeHistoryMessage = (item, idx, sid = sessionId.value) => {
    if (!item) return null
    const roleRaw = String(item.role || item.type || item.messageType || 'assistant').toLowerCase()
    const role = roleRaw.includes('user') ? 'user' : 'assistant'
    return {
      id: `${sid}-${idx}-${new Date(item.timestamp || Date.now()).getTime()}`,
      role,
      content: item.content || '',
      timestamp: item.timestamp ? new Date(item.timestamp) : new Date(),
      actions: [],
    }
  }

  const clearHistory = async () => {
    if (messages.value.length === 0) return
    try {
      await aiAssistantApi.clearHistory(sessionId.value)
      messages.value = []
      suggestions.value = []
      localStorage.removeItem(getSessionStorageKey(sessionId.value))
      updateSessionIndex(sessionId.value, [])
      window.$toast?.success?.('当前会话已清空')
    } catch (_e) {
      window.$toast?.error?.('清空失败，请稍后重试')
    }
  }

  const useTemplate = template => {
    if (!template?.prompt) return
    dismissOnboarding()
    inputText.value = template.prompt
    showTemplatePanel.value = false
    nextTick(() => inputRef.value?.focus())
  }

  const extractAssistantText = data => {
    if (!data) return ''
    if (typeof data === 'string') return data
    return data.response || data.message || data.content || ''
  }

  const normalizeActions = actions => {
    if (!Array.isArray(actions)) return []
    return actions.map((action, index) => {
      if (typeof action === 'string') {
        return {
          id: `action-${index}`,
          label: action,
          command: action,
          params: {},
          icon: 'fas fa-bolt',
        }
      }
      return {
        id: action.id || `action-${index}`,
        label: action.label || action.command || `操作 ${index + 1}`,
        command: action.command || '',
        params: action.params || {},
        icon: action.icon || 'fas fa-bolt',
      }
    })
  }

  const normalizeListText = text =>
    String(text || '')
      .replace(/^(?:[-*•·▪◦]\s*)+/, '')
      .trim()

  const stripStandaloneBulletLines = text =>
    String(text || '')
      // Remove lines that only contain bullet markers (no content).
      .replace(/^[ \t]*(?:[-*•·▪◦][ \t]*)+$/gm, '')
      // Collapse redundant blank lines created by cleanup.
      .replace(/\n{3,}/g, '\n\n')
      .trim()

  const normalizePunctuationSpacing = text =>
    String(text || '')
      .replace(/\s+([，。！？；：、,.!?:;）】》」)\]])/g, '$1')
      .replace(/([[（【《「(])\s+/g, '$1')
      .replace(/([\u4e00-\u9fff]),(?=\s*[\u4e00-\u9fff])/g, '$1，')
      .replace(/([\u4e00-\u9fff]):(?=\s*[\u4e00-\u9fff])/g, '$1：')
      .replace(/([\u4e00-\u9fff]);(?=\s*[\u4e00-\u9fff])/g, '$1；')
      .replace(/([\u4e00-\u9fff])\?(?=\s*[\u4e00-\u9fff]|$)/g, '$1？')
      .replace(/([\u4e00-\u9fff])!(?=\s*[\u4e00-\u9fff]|$)/g, '$1！')
      .replace(/([，；：！？,.!?])\1+/g, '$1')

  const formatMessage = content => {
    if (!content) return ''
    const cleanedContent = stripStandaloneBulletLines(content)
    const safe = normalizePunctuationSpacing(escapeHtml(cleanedContent))
    return (
      safe
        .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
        .replace(/\*(.*?)\*/g, '<em>$1</em>')
        .replace(/`(.*?)`/g, '<code>$1</code>')
        // Convert numbered lists: "1. xxx" → proper list item styling
        .replace(/^(\d+)\.\s+(.+)$/gm, (_m, num, item) => {
          const cleanItem = normalizePunctuationSpacing(normalizeListText(item))
          return `<div class="ai-list-item"><span class="ai-list-num">${num}.</span> ${cleanItem}</div>`
        })
        // Convert bullet lists: supports "- xxx", "• xxx", "· xxx", and mixed prefixes
        .replace(/^\s*(?:[-*•·▪◦]\s*)+(.+)$/gm, (_m, item) => {
          const cleanItem = normalizePunctuationSpacing(normalizeListText(item))
          return `<div class="ai-list-item"><span class="ai-list-bullet">•</span> ${cleanItem}</div>`
        })
        .replace(/\n/g, '<br>')
    )
  }

  const formatTime = timestamp => {
    if (!timestamp) return ''
    return new Date(timestamp).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }

  const scrollToBottom = () => {
    nextTick(() => {
      if (messagesRef.value) {
        messagesRef.value.scrollTop = messagesRef.value.scrollHeight
      }
    })
  }

  const handleSend = e => {
    e.preventDefault()
    if (!inputText.value.trim() || isTyping.value) return
    sendMessage(inputText.value.trim())
    inputText.value = ''
    nextTick(() => {
      if (inputRef.value) inputRef.value.style.height = 'auto'
    })
  }

  const autoResizeInput = () => {
    const el = inputRef.value
    if (!el) return
    el.style.height = 'auto'
    el.style.height = Math.min(el.scrollHeight, inputExpanded.value ? 320 : 200) + 'px'
  }

  const toggleInputExpanded = () => {
    inputExpanded.value = !inputExpanded.value
    nextTick(() => {
      if (!inputRef.value) return
      if (!inputExpanded.value) {
        inputRef.value.style.height = 'auto'
      }
      autoResizeInput()
      inputRef.value.focus()
    })
  }

  const clearInput = () => {
    inputText.value = ''
    nextTick(() => {
      if (inputRef.value) {
        inputRef.value.style.height = 'auto'
        inputRef.value.focus()
      }
    })
  }

  const saveInputAsTemplate = () => {
    const text = inputText.value.trim()
    if (!text) return
    const name = text.length > 10 ? text.slice(0, 10) + '...' : text
    templateForm.value = { name, desc: '', prompt: text, icon: 'fas fa-bookmark', color: 'blue' }
    editingTemplate.value = null
    showTemplateForm.value = true
  }

  const sendMessage = async text => {
    dismissOnboarding()
    messages.value.push({
      id: `${Date.now()}-u`,
      role: 'user',
      content: text,
      timestamp: new Date(),
    })
    scrollToBottom()

    isTyping.value = true
    suggestions.value = []

    const assistantMsg = {
      id: `${Date.now()}-a`,
      role: 'assistant',
      content: '',
      timestamp: new Date(),
      isStreaming: true,
    }
    messages.value.push(assistantMsg)

    const contextPayload = aiStore.contextForAI || JSON.stringify({ currentPage: route.path })

    try {
      const ctrl = await aiAssistantApi.chatStream(text, contextPayload, sessionId.value, {
        onToken: token => {
          assistantMsg.content += token
          scrollToBottom()
        },
        onDone: () => {
          assistantMsg.isStreaming = false
          if (!assistantMsg.content) assistantMsg.content = '抱歉，我暂时无法回答这个问题。'
          isTyping.value = false
          scrollToBottom()
          saveSessionMessages(sessionId.value, messages.value)
          updateSessionIndex(sessionId.value, messages.value)
        },
        onError: err => {
          assistantMsg.isStreaming = false
          if (!assistantMsg.content) {
            assistantMsg.content = err?.includes?.('用户未登录')
              ? '请先登录后再使用 AI 助手。'
              : '抱歉，服务暂时不可用，请稍后重试。'
            assistantMsg.isError = true
          }
          isTyping.value = false
          scrollToBottom()
        },
      })
      streamController.value = ctrl
    } catch (error) {
      assistantMsg.isStreaming = false
      assistantMsg.content = '抱歉，服务暂时不可用，请稍后重试。'
      assistantMsg.isError = true
      isTyping.value = false
      scrollToBottom()
    }
  }

  const cancelStream = () => {
    if (streamController.value) {
      streamController.value.abort()
      streamController.value = null
      isTyping.value = false
      const last = messages.value[messages.value.length - 1]
      if (last?.isStreaming) last.isStreaming = false
    }
  }

  const executeQuickCommand = cmd => {
    if (!cmd?.command) return
    showTemplatePanel.value = false
    sendMessage(cmd.command)
  }

  const executeAction = async action => {
    if (!action?.command) return
    try {
      const result = await aiAssistantApi.executeCommand(action.command, action.params)
      const msg = {
        id: `${Date.now()}-exec`,
        role: 'assistant',
        content: result?.message || `已执行: ${action.label}`,
        timestamp: new Date(),
      }
      if (result?.uiHints) {
        msg.uiHints = result.uiHints
        for (const hint of result.uiHints) {
          if (hint.type === 'refresh') window.emitter?.emit('ai-data-refresh', hint.target)
        }
      }
      messages.value.push(msg)
    } catch (error) {
      console.error('Execute action failed:', error)
      messages.value.push({
        id: `${Date.now()}-exec-err`,
        role: 'assistant',
        content: '操作执行失败，请稍后重试。',
        timestamp: new Date(),
        isError: true,
      })
    }
    scrollToBottom()
  }

  const confirmAction = async msg => {
    if (!msg.confirmation) return
    try {
      const response = await aiAssistantApi.confirm(msg.confirmation.pendingAction, sessionId.value)
      msg.confirmation = null
      messages.value.push({
        id: `${Date.now()}-confirm`,
        role: 'assistant',
        content: response?.message || '操作已执行',
        timestamp: new Date(),
        uiHints: response?.uiHints,
      })
      if (response?.uiHints) {
        for (const hint of response.uiHints) {
          if (hint.type === 'refresh') window.emitter?.emit('ai-data-refresh', hint.target)
        }
      }
    } catch (_error) {
      messages.value.push({
        id: `${Date.now()}-confirm-err`,
        role: 'assistant',
        content: '确认执行失败，请重试',
        timestamp: new Date(),
        isError: true,
      })
    }
    scrollToBottom()
  }

  const cancelAction = msg => {
    msg.confirmation = null
    messages.value.push({
      id: `${Date.now()}-cancel`,
      role: 'assistant',
      content: '已取消操作',
      timestamp: new Date(),
    })
    scrollToBottom()
  }

  const navigateTo = target => {
    if (target) router.push(target)
  }

  const handleShortcut = e => {
    if (e.key === 'Escape' && isFullscreen.value) {
      isFullscreen.value = false
      return
    }
    if ((e.ctrlKey || e.metaKey) && e.shiftKey && e.key.toLowerCase() === 'a') {
      e.preventDefault()
      isOpen.value ? close() : open()
    }
  }

  const handleExternalOpen = () => {
    if (isTriggerHidden.value) {
      showTrigger()
    }
    open()
  }

  const formatHistoryTime = value => {
    if (!value) return ''
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return ''
    return date.toLocaleString('zh-CN', {
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    })
  }

  watch(inputText, () => {
    nextTick(() => {
      if (!inputRef.value) return
      if (!inputText.value) {
        inputRef.value.style.height = 'auto'
        return
      }
      autoResizeInput()
    })
  })

  watch(
    messages,
    value => {
      if (!isOpen.value || !sessionId.value) return
      saveSessionMessages(sessionId.value, value)
      updateSessionIndex(sessionId.value, value)
    },
    { deep: true }
  )

  onMounted(() => {
    loadSessionIndex()
    if (!historySessions.value.find(item => item.sessionId === sessionId.value)) {
      updateSessionIndex(sessionId.value, [])
    }
    document.addEventListener('keydown', handleShortcut)
    window.addEventListener('resize', syncTriggerPositionOnResize)
    window.emitter?.on('open-ai-assistant', handleExternalOpen)
  })

  onBeforeUnmount(() => {
    document.removeEventListener('keydown', handleShortcut)
    document.removeEventListener('mousemove', onDrag)
    document.removeEventListener('mouseup', stopDrag)
    document.removeEventListener('mousemove', onTriggerDrag)
    document.removeEventListener('mouseup', stopTriggerDrag)
    window.removeEventListener('resize', syncTriggerPositionOnResize)
    window.emitter?.off('open-ai-assistant', handleExternalOpen)
  })
</script>

<style scoped>
  /* ─── Design Tokens ─── */
  .ai-assistant {
    --ai-font:
      -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif;
    --ai-radius: 20px;
    --ai-radius-sm: 12px;
    --ai-radius-xs: 10px;

    /* Light palette — softer, warmer tones */
    --ai-bg: #fafbfd;
    --ai-surface: #ffffff;
    --ai-surface-hover: #f5f7fa;
    --ai-border: rgba(0, 0, 0, 0.06);
    --ai-border-light: rgba(0, 0, 0, 0.03);
    --ai-text: #334155;
    --ai-text-secondary: #78859b;
    --ai-text-muted: #8896ab;

    --ai-primary: #6366f1;
    --ai-primary-soft: #eef2ff;
    --ai-secondary: #a78bfa;

    --ai-gradient: linear-gradient(135deg, #6366f1 0%, #818cf8 45%, #a78bfa 100%);

    position: fixed;
    right: 24px;
    bottom: 24px;
    z-index: 9990;
    font-family: var(--ai-font);
  }

  /* ─── Trigger Button ─── */
  .assistant-trigger {
    position: fixed;
    right: 20px;
    bottom: 20px;
    z-index: 1000;
    width: 48px;
    height: 48px;
    border: none;
    border-radius: 14px;
    background: #18181b;
    color: white;
    cursor: pointer;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;
    box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
    transition: all 0.2s ease;
    overflow: hidden;
    cursor: grab;
  }
  .assistant-trigger.is-dragging {
    cursor: grabbing;
  }
  .assistant-trigger:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.2);
  }
  .assistant-trigger:active {
    transform: translateY(-1px) scale(0.98);
  }
  .trigger-glow {
    position: absolute;
    top: -30%;
    left: -30%;
    width: 160%;
    height: 160%;
    background: radial-gradient(circle at 30% 30%, rgba(255, 255, 255, 0.2) 0%, transparent 60%);
    pointer-events: none;
  }
  .trigger-inner {
    position: relative;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;
    z-index: 1;
  }
  .trigger-icon {
    font-size: 18px;
    filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.1));
    animation: icon-float 3s ease-in-out infinite;
  }
  .trigger-label {
    font-size: 9px;
    font-weight: 700;
    letter-spacing: 0.08em;
    opacity: 0.85;
    text-transform: uppercase;
  }
  .trigger-pulse {
    position: absolute;
    inset: -6px;
    border: 1.5px solid var(--color-primary-300, #93c5fd);
    border-radius: 20px;
    opacity: 0;
    animation: pulse-ring 3s cubic-bezier(0.4, 0, 0.2, 1) infinite;
    pointer-events: none;
  }
  .trigger-hide-btn {
    position: absolute;
    top: 3px;
    right: 3px;
    width: 15px;
    height: 15px;
    border: none;
    border-radius: 999px;
    display: grid;
    place-items: center;
    font-size: 9px;
    color: rgba(255, 255, 255, 0.9);
    background: rgba(0, 0, 0, 0.32);
    cursor: pointer;
    opacity: 0;
    transition: opacity 0.18s ease;
    z-index: 3;
  }
  .assistant-trigger:hover .trigger-hide-btn,
  .assistant-trigger:focus-within .trigger-hide-btn {
    opacity: 1;
  }
  .trigger-hide-btn:hover {
    background: rgba(0, 0, 0, 0.5);
  }
  .assistant-restore {
    position: fixed;
    right: 12px;
    bottom: 20px;
    z-index: 999;
    width: 30px;
    height: 30px;
    border: none;
    border-radius: 999px;
    display: grid;
    place-items: center;
    background: rgba(24, 24, 27, 0.82);
    color: rgba(255, 255, 255, 0.9);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.18);
    cursor: pointer;
    transition: all 0.18s ease;
  }
  .assistant-restore:hover {
    background: rgba(24, 24, 27, 0.95);
    transform: translateY(-1px);
  }

  /* ─── Panel ─── */
  .assistant-panel {
    position: fixed;
    right: 20px;
    bottom: 20px;
    width: min(420px, calc(100vw - 24px));
    height: min(660px, calc(100vh - 32px));
    background: #ffffff;
    border: 1px solid #e4e4e7;
    border-radius: 16px;
    box-shadow:
      0 24px 48px -12px rgba(0, 0, 0, 0.15),
      0 0 0 1px rgba(0, 0, 0, 0.03);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    animation: panel-in 0.2s ease-out;
  }
  .assistant-panel.is-fullscreen {
    top: 10px;
    right: 10px;
    bottom: 10px;
    left: 10px;
    width: auto;
    height: auto;
    max-height: none;
    border-radius: var(--ai-radius);
  }
  .assistant-panel.is-minimized {
    height: auto;
    min-height: 0;
    width: min(320px, calc(100vw - 24px));
    border-radius: 16px;
  }
  .assistant-panel.is-minimized .messages-container,
  .assistant-panel.is-minimized .input-area,
  .assistant-panel.is-minimized .suggestions,
  .assistant-panel.is-minimized .history-panel,
  .assistant-panel.is-minimized .quick-tool-panel,
  .assistant-panel.is-minimized .onboarding-tips,
  .assistant-panel.is-minimized .empty-state {
    display: none;
  }

  /* ─── Header ─── */
  .panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 14px;
    background: #18181b;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
    cursor: grab;
    user-select: none;
  }
  .panel-header:active {
    cursor: grabbing;
  }
  .header-info {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .assistant-avatar {
    width: 32px;
    height: 32px;
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.12);
    display: grid;
    place-items: center;
    font-size: 14px;
  }
  .panel-header h3 {
    margin: 0;
    font-size: 14px;
    font-weight: 600;
    letter-spacing: -0.01em;
  }
  .status-text {
    margin: 0;
    font-size: 11px;
    opacity: 0.75;
    display: flex;
    align-items: center;
    gap: 5px;
  }
  .status-dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #86efac;
    box-shadow: 0 0 6px rgba(134, 239, 172, 0.4);
    flex-shrink: 0;
  }
  .header-actions {
    display: flex;
    gap: 3px;
  }
  .action-btn {
    width: 32px;
    height: 32px;
    border: none;
    border-radius: var(--ai-radius-xs);
    background: rgba(255, 255, 255, 0.1);
    color: rgba(255, 255, 255, 0.8);
    cursor: pointer;
    font-size: 12px;
    transition: background 0.2s ease;
  }
  .action-btn:hover {
    background: rgba(255, 255, 255, 0.22);
    color: rgba(255, 255, 255, 0.95);
  }
  .close-btn:hover {
    background: rgba(248, 113, 113, 0.4);
  }

  /* ─── Shared pill button ─── */
  .pill-btn {
    border: none;
    background: rgba(0, 0, 0, 0.03);
    color: var(--ai-text-muted);
    border-radius: 999px;
    font-size: 11px;
    font-weight: 500;
    height: 26px;
    padding: 0 12px;
    cursor: pointer;
    transition: all 0.2s ease;
  }
  .pill-btn:hover {
    background: var(--ai-primary-soft);
    color: var(--ai-primary);
  }

  /* ─── History Panel ─── */
  .history-panel {
    border-bottom: none;
    background: var(--ai-surface);
    padding: 10px 14px 8px;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.03);
    flex-shrink: 0;
  }
  .history-panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;
    color: var(--ai-text);
    font-size: 12px;
  }
  .history-empty {
    color: var(--ai-text-muted);
    font-size: 12px;
    padding: 8px 2px;
  }
  .history-list {
    max-height: 160px;
    overflow-y: auto;
    display: grid;
    gap: 4px;
  }
  .history-item {
    border: none;
    background: var(--ai-surface);
    border-radius: var(--ai-radius-sm);
    text-align: left;
    cursor: pointer;
    padding: 8px 10px;
    box-shadow:
      0 1px 3px rgba(0, 0, 0, 0.03),
      0 0 1px rgba(0, 0, 0, 0.04);
    transition: all 0.2s ease;
  }
  .history-item:hover {
    background: var(--ai-primary-soft);
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  }
  .history-item.active {
    background: var(--ai-primary-soft);
    box-shadow: 0 1px 4px rgba(59, 130, 246, 0.1);
  }
  .history-item-top {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 8px;
  }
  .history-item-title {
    color: var(--ai-text);
    font-size: 12px;
    font-weight: 600;
  }
  .history-item-top small {
    color: var(--ai-text-muted);
    font-size: 11px;
    flex-shrink: 0;
  }
  .history-item-preview {
    color: var(--ai-text-secondary);
    font-size: 12px;
    margin-top: 3px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  /* ─── Empty State ─── */
  .empty-state {
    display: flex;
    flex-direction: column;
    gap: 16px;
    padding: 20px 16px 12px;
    background: var(--ai-bg);
    flex: 1;
    min-height: 0;
    overflow-y: auto;
  }

  /* ─── Welcome Hero ─── */
  .welcome-hero {
    text-align: center;
    padding: 8px 0 4px;
  }
  .welcome-icon-wrap {
    width: 48px;
    height: 48px;
    margin: 0 auto 12px;
    border-radius: 16px;
    background: #18181b;
    display: grid;
    place-items: center;
    color: rgba(255, 255, 255, 0.95);
    font-size: 20px;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }
  .welcome-title {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: var(--ai-text);
    letter-spacing: -0.01em;
  }
  .welcome-sub {
    margin: 4px 0 0;
    font-size: 12px;
    color: var(--ai-text-muted);
  }

  /* ─── Onboarding Tips ─── */
  .onboarding-tips {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    padding: 10px 12px;
    border-radius: var(--ai-radius);
    background: linear-gradient(135deg, rgba(239, 246, 255, 0.6), rgba(250, 245, 255, 0.4));
    align-items: center;
  }
  .tip-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 11px;
    color: var(--ai-text-secondary);
    white-space: nowrap;
  }
  .tip-item::after {
    content: '·';
    color: var(--ai-text-muted);
    margin-left: 2px;
  }
  .tip-item:last-of-type::after {
    display: none;
  }
  .tip-icon {
    font-size: 10px;
    color: var(--color-primary-400, #60a5fa);
  }
  .tip-dismiss {
    margin-left: auto;
  }

  /* ─── Template List (full-width cards) ─── */
  .template-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .tpl-category {
    margin-bottom: 8px;
  }
  .tpl-category-title {
    font-size: 10px;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    color: #94a3b8;
    padding: 4px 0 4px 4px;
  }
  .tpl-category-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 6px;
  }
  .tpl-card {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px 14px;
    border: none;
    border-radius: var(--ai-radius);
    background: var(--ai-surface);
    box-shadow:
      0 1px 3px rgba(0, 0, 0, 0.04),
      0 0 1px rgba(0, 0, 0, 0.05);
    cursor: pointer;
    text-align: left;
    transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
  }
  .tpl-card:hover {
    transform: translateY(-2px);
    box-shadow: 0 6px 20px rgba(0, 0, 0, 0.06);
  }
  .tpl-icon-wrap {
    width: 40px;
    height: 40px;
    border-radius: 12px;
    display: grid;
    place-items: center;
    font-size: 16px;
    flex-shrink: 0;
    transition: transform 0.2s ease;
  }
  .tpl-card:hover .tpl-icon-wrap {
    transform: scale(1.08);
  }
  .tpl-body {
    flex: 1;
    min-width: 0;
  }
  .tpl-name {
    margin: 0;
    font-size: 13px;
    font-weight: 600;
    color: var(--ai-text);
    line-height: 1.3;
  }
  .tpl-desc {
    margin: 2px 0 0;
    font-size: 11px;
    color: var(--ai-text-muted);
    line-height: 1.3;
  }
  .tpl-arrow {
    font-size: 11px;
    color: var(--ai-text-muted);
    opacity: 0;
    transform: translateX(-4px);
    transition: all 0.2s ease;
    flex-shrink: 0;
  }
  .tpl-card:hover .tpl-arrow {
    opacity: 0.6;
    transform: translateX(0);
  }

  /* Template color variants */
  .tpl-blue .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(219, 234, 254, 0.8), rgba(191, 219, 254, 0.6));
    color: #3b82f6;
  }
  .tpl-amber .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(254, 243, 199, 0.8), rgba(253, 230, 138, 0.5));
    color: #d97706;
  }
  .tpl-emerald .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(209, 250, 229, 0.8), rgba(167, 243, 208, 0.5));
    color: #059669;
  }
  .tpl-purple .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(243, 232, 255, 0.8), rgba(233, 213, 255, 0.5));
    color: #7c3aed;
  }

  /* Hover color tint on card */
  .tpl-blue:hover {
    background: rgba(239, 246, 255, 0.5);
  }
  .tpl-amber:hover {
    background: rgba(255, 251, 235, 0.5);
  }
  .tpl-emerald:hover {
    background: rgba(236, 253, 245, 0.5);
  }
  .tpl-purple:hover {
    background: rgba(250, 245, 255, 0.5);
  }

  /* ─── Custom template card actions ─── */
  .tpl-custom-actions {
    display: flex;
    gap: 2px;
    opacity: 0;
    transition: opacity 0.2s ease;
    flex-shrink: 0;
  }
  .tpl-card.is-custom:hover .tpl-custom-actions,
  .tpl-card.is-custom:focus-within .tpl-custom-actions {
    opacity: 1;
  }
  .tpl-act-btn {
    width: 26px;
    height: 26px;
    border: none;
    border-radius: 6px;
    background: rgba(0, 0, 0, 0.04);
    color: var(--ai-text-muted);
    cursor: pointer;
    font-size: 10px;
    transition: all 0.15s ease;
    display: grid;
    place-items: center;
  }
  .tpl-act-btn:hover {
    background: var(--ai-primary-soft);
    color: var(--ai-primary);
  }
  .tpl-act-del:hover {
    background: rgba(239, 68, 68, 0.08);
    color: #ef4444;
  }

  /* ─── Add-template card ─── */
  .tpl-add-card {
    border: 1.5px dashed rgba(0, 0, 0, 0.1);
    background: transparent;
    box-shadow: none;
  }
  .tpl-add-card:hover {
    border-color: var(--ai-primary);
    background: var(--ai-primary-soft);
    box-shadow: none;
    transform: none;
  }
  .tpl-add-icon {
    background: rgba(0, 0, 0, 0.03);
    color: var(--ai-text-muted);
  }
  .tpl-add-card:hover .tpl-add-icon {
    background: rgba(59, 130, 246, 0.1);
    color: var(--ai-primary);
  }

  /* ─── Template Form Overlay ─── */
  .tpl-form-overlay {
    position: absolute;
    inset: 0;
    z-index: 20;
    background: rgba(0, 0, 0, 0.25);
    backdrop-filter: blur(4px);
    display: grid;
    place-items: center;
    padding: 16px;
  }
  .tpl-form-panel {
    width: 100%;
    max-width: 360px;
    max-height: calc(100% - 32px);
    overflow-y: auto;
    background: var(--ai-bg);
    border-radius: var(--ai-radius);
    box-shadow:
      0 16px 48px rgba(0, 0, 0, 0.12),
      0 0 1px rgba(0, 0, 0, 0.1);
    animation: panel-in 0.2s ease;
  }
  .tpl-form-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 16px 10px;
  }
  .tpl-form-header h4 {
    margin: 0;
    font-size: 14px;
    font-weight: 600;
    color: var(--ai-text);
  }
  .tpl-form-close {
    width: 28px;
    height: 28px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: var(--ai-text-muted);
    cursor: pointer;
    font-size: 12px;
    transition: all 0.15s ease;
    display: grid;
    place-items: center;
  }
  .tpl-form-close:hover {
    background: rgba(239, 68, 68, 0.08);
    color: #ef4444;
  }
  .tpl-form-body {
    padding: 0 16px;
    display: grid;
    gap: 12px;
  }
  .tpl-field {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }
  .tpl-label {
    font-size: 12px;
    font-weight: 500;
    color: var(--ai-text-secondary);
  }
  .tpl-label em {
    color: #ef4444;
    font-style: normal;
  }
  .tpl-input {
    height: 34px;
    padding: 0 10px;
    border: 1px solid var(--ai-border);
    border-radius: 8px;
    background: var(--ai-surface);
    color: var(--ai-text);
    font-size: 13px;
    font-family: inherit;
    outline: none;
    transition: border-color 0.2s ease;
  }
  .tpl-input:focus {
    border-color: var(--ai-primary);
  }
  .tpl-textarea {
    padding: 8px 10px;
    border: 1px solid var(--ai-border);
    border-radius: 8px;
    background: var(--ai-surface);
    color: var(--ai-text);
    font-size: 13px;
    font-family: inherit;
    outline: none;
    resize: vertical;
    min-height: 64px;
    transition: border-color 0.2s ease;
  }
  .tpl-textarea:focus {
    border-color: var(--ai-primary);
  }
  .tpl-color-row {
    display: flex;
    gap: 8px;
  }
  .tpl-color-dot {
    width: 24px;
    height: 24px;
    border: 2px solid transparent;
    border-radius: 50%;
    cursor: pointer;
    transition: all 0.15s ease;
    padding: 0;
  }
  .tpl-color-dot.active {
    transform: scale(1.15);
    box-shadow:
      0 0 0 2px var(--ai-bg),
      0 0 0 4px currentColor;
  }
  .dot-blue {
    background: #3b82f6;
    color: #3b82f6;
  }
  .dot-amber {
    background: #d97706;
    color: #d97706;
  }
  .dot-emerald {
    background: #059669;
    color: #059669;
  }
  .dot-purple {
    background: #7c3aed;
    color: #7c3aed;
  }
  .tpl-icon-row {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  .tpl-icon-pick {
    width: 32px;
    height: 32px;
    border: 1px solid var(--ai-border);
    border-radius: 8px;
    background: var(--ai-surface);
    color: var(--ai-text-muted);
    cursor: pointer;
    font-size: 13px;
    display: grid;
    place-items: center;
    transition: all 0.15s ease;
    padding: 0;
  }
  .tpl-icon-pick:hover {
    border-color: var(--ai-primary);
    color: var(--ai-primary);
  }
  .tpl-icon-pick.active {
    background: var(--ai-primary-soft);
    border-color: var(--ai-primary);
    color: var(--ai-primary);
  }
  .tpl-form-footer {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    padding: 12px 16px;
  }
  .tpl-save-btn {
    height: 30px;
    padding: 0 16px;
    border: none;
    border-radius: 999px;
    background: var(--ai-primary);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
    transition: all 0.2s ease;
  }
  .tpl-save-btn:hover:not(:disabled) {
    opacity: 0.9;
    transform: translateY(-1px);
  }
  .tpl-save-btn:disabled {
    opacity: 0.4;
    cursor: not-allowed;
  }

  /* Template form transition */
  .tpl-form-enter-active,
  .tpl-form-leave-active {
    transition: opacity 0.2s ease;
  }
  .tpl-form-enter-active .tpl-form-panel,
  .tpl-form-leave-active .tpl-form-panel {
    transition: transform 0.2s ease;
  }
  .tpl-form-enter-from,
  .tpl-form-leave-to {
    opacity: 0;
  }
  .tpl-form-enter-from .tpl-form-panel {
    transform: scale(0.95) translateY(8px);
  }
  .tpl-form-leave-to .tpl-form-panel {
    transform: scale(0.95) translateY(8px);
  }

  /* ─── Quick Tool Head ─── */
  .quick-tool-head-actions {
    display: flex;
    gap: 6px;
    align-items: center;
  }

  /* ─── Quick Command Pills ─── */
  .quick-cmd-row {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    justify-content: center;
  }
  .quick-cmd-row.is-start {
    justify-content: flex-start;
  }
  .quick-cmd-pill {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 30px;
    padding: 0 14px;
    border: none;
    border-radius: 999px;
    background: rgba(0, 0, 0, 0.03);
    color: var(--ai-text-secondary);
    font-size: 12px;
    font-weight: 500;
    cursor: pointer;
    transition: all 0.2s ease;
  }
  .quick-cmd-pill i {
    font-size: 11px;
    color: var(--ai-primary);
  }
  .quick-cmd-pill:hover {
    background: var(--ai-primary-soft);
    color: var(--ai-primary);
    transform: translateY(-1px);
  }

  /* ─── Quick Tool Panel ─── */
  .quick-tool-panel {
    padding: 10px 12px;
    background: var(--ai-surface);
    border-bottom: none;
    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.03);
    display: grid;
    gap: 8px;
    flex-shrink: 0;
  }
  .quick-tool-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }
  .quick-tool-head h4 {
    margin: 0;
    font-size: 13px;
    font-weight: 600;
    color: var(--ai-text);
  }

  /* ─── Messages ─── */
  .messages-container {
    flex: 1;
    overflow-y: auto;
    padding: 16px 14px 6px;
    background: linear-gradient(180deg, var(--ai-bg) 0%, rgba(250, 248, 255, 0.3) 100%);
  }
  .messages-container.has-empty {
    display: none;
  }
  .message {
    display: flex;
    gap: 8px;
    margin-bottom: 14px;
  }
  .message.user {
    flex-direction: row-reverse;
  }
  .message-avatar {
    width: 30px;
    height: 30px;
    border-radius: 50%;
    flex-shrink: 0;
    display: grid;
    place-items: center;
    font-size: 12px;
  }
  .message.assistant .message-avatar {
    background: linear-gradient(135deg, rgba(219, 234, 254, 0.6), rgba(243, 232, 255, 0.5));
    color: var(--color-primary-400, #60a5fa);
  }
  .message.user .message-avatar {
    background: linear-gradient(135deg, rgba(241, 245, 249, 0.8), rgba(226, 232, 240, 0.5));
    color: var(--ai-text-secondary);
  }
  .message-content {
    max-width: 82%;
  }
  .message-text {
    border-radius: var(--ai-radius);
    padding: 0;
    font-size: 13px;
    line-height: 1.65;
    word-break: break-word;
  }
  .message-text .ai-list-item {
    display: flex;
    gap: 4px;
    padding: 1px 0;
    list-style: none;
  }
  .message-text .ai-list-num,
  .message-text .ai-list-bullet {
    color: var(--ai-primary);
    font-weight: 600;
    flex-shrink: 0;
    list-style: none;
  }
  .message-text strong {
    color: var(--ai-primary);
    font-weight: 600;
  }
  .message-text code {
    background: rgba(0, 0, 0, 0.06);
    padding: 1px 5px;
    border-radius: 3px;
    font-size: 12px;
    font-family: 'Fira Code', monospace;
  }
  .message.user .message-content {
    background: #312e81;
    color: #e0e7ff;
    border-radius: 14px 14px 4px 14px;
    padding: 10px 14px;
  }
  .message.assistant .message-content {
    background: #f1f3f8;
    color: #1e293b;
    border-radius: 14px 14px 14px 4px;
    padding: 10px 14px;
  }
  .message.assistant .message-text {
    background: transparent;
    color: var(--ai-text);
    border: none;
    box-shadow: none;
    border-bottom-left-radius: 6px;
  }
  .message.user .message-text {
    background: transparent;
    color: rgba(255, 255, 255, 0.95);
    border-bottom-right-radius: 6px;
    box-shadow: none;
  }
  .message.is-error .message-text {
    background: rgba(239, 68, 68, 0.08);
    color: #b91c1c;
    border-left: 3px solid #ef4444;
  }
  .message.is-error .message-avatar {
    background: rgba(239, 68, 68, 0.12);
    color: #ef4444;
  }
  :global(.dark) .message.is-error .message-text {
    background: rgba(239, 68, 68, 0.12);
    color: #fca5a5;
  }
  :global(.dark) .message.is-error .message-avatar {
    background: rgba(239, 68, 68, 0.18);
    color: #f87171;
  }
  .message-time {
    margin-top: 4px;
    font-size: 11px;
    color: var(--ai-text-muted);
  }
  .message.user .message-time {
    text-align: right;
  }

  /* ─── Message Actions ─── */
  .message-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 8px;
  }
  .msg-action-btn {
    border: none;
    background: rgba(0, 0, 0, 0.03);
    color: var(--ai-text-secondary);
    border-radius: 999px;
    height: 28px;
    padding: 0 12px;
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    gap: 5px;
    cursor: pointer;
    transition: all 0.2s ease;
  }
  .msg-action-btn:hover {
    color: var(--ai-primary);
    background: var(--ai-primary-soft);
  }
  .confirm-btn {
    color: #22c55e;
    background: rgba(240, 253, 244, 0.7);
  }
  .confirm-btn:hover {
    background: rgba(220, 252, 231, 0.8);
  }
  .cancel-action-btn {
    color: #f87171;
    background: rgba(254, 242, 242, 0.7);
  }
  .cancel-action-btn:hover {
    background: rgba(254, 226, 226, 0.8);
  }
  .navigate-btn {
    color: #38bdf8;
    background: rgba(240, 249, 255, 0.7);
  }
  .navigate-btn:hover {
    background: rgba(224, 242, 254, 0.8);
  }

  /* ─── Typing Indicator ─── */
  .typing-indicator {
    padding: 10px 14px;
    border-radius: var(--ai-radius);
    border: none;
    background: var(--ai-surface);
    box-shadow:
      0 1px 4px rgba(0, 0, 0, 0.04),
      0 0 1px rgba(0, 0, 0, 0.06);
    width: fit-content;
    display: flex;
    gap: 5px;
  }
  .typing-indicator span {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--ai-text-muted);
    opacity: 0.6;
    animation: typing 1.4s infinite ease-in-out both;
  }
  .typing-indicator span:nth-child(1) {
    animation-delay: -0.32s;
  }
  .typing-indicator span:nth-child(2) {
    animation-delay: -0.16s;
  }

  /* ─── Suggestions ─── */
  .suggestions {
    padding: 8px 12px;
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    border-top: none;
    background: var(--ai-surface);
    flex-shrink: 0;
  }
  .suggestion-btn {
    height: 28px;
    padding: 0 14px;
    border-radius: 999px;
    border: none;
    background: rgba(0, 0, 0, 0.03);
    color: var(--ai-primary);
    font-size: 12px;
    cursor: pointer;
    transition: all 0.2s ease;
  }
  .suggestion-btn:hover {
    background: var(--ai-primary-soft);
  }

  /* ─── Input Area ─── */
  .input-area {
    padding: 8px 12px 10px;
    border-top: 1px solid rgba(0, 0, 0, 0.04);
    background: #fafbfc;
    flex-shrink: 0;
  }
  .input-toolbar {
    display: flex;
    align-items: center;
    gap: 2px;
    margin-bottom: 6px;
  }
  .input-toolbar-spacer {
    flex: 1;
  }
  .input-tool {
    width: 28px;
    height: 28px;
    border: none;
    border-radius: 6px;
    background: transparent;
    color: #94a3b8;
    font-size: 12px;
    cursor: pointer;
    display: grid;
    place-items: center;
    transition: all 0.15s;
  }
  .input-tool:hover:not(:disabled) {
    background: #f1f5f9;
    color: #475569;
  }
  .input-tool:disabled {
    opacity: 0.3;
    cursor: default;
  }
  .input-tools-inline {
    display: none;
  }
  .toolbar-icon-btn {
    width: 26px;
    height: 26px;
    border: none;
    border-radius: 7px;
    background: transparent;
    color: var(--ai-text-muted);
    font-size: 11px;
    display: grid;
    place-items: center;
    cursor: pointer;
    transition: all 0.15s ease;
  }
  .toolbar-icon-btn:hover:not(:disabled) {
    background: var(--ai-primary-soft);
    color: var(--ai-primary);
  }
  .toolbar-icon-btn:disabled {
    opacity: 0.35;
    cursor: not-allowed;
  }
  .input-wrapper {
    display: flex;
    align-items: flex-end;
    gap: 8px;
    background: #fff;
    border: none;
    border-radius: 10px;
    padding: 6px 6px 6px 14px;
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.08);
    transition: box-shadow 0.15s;
    outline: none;
  }
  .input-wrapper:focus-within {
    box-shadow:
      0 0 0 1px rgba(0, 0, 0, 0.12),
      0 1px 4px rgba(0, 0, 0, 0.04);
  }
  .input-wrapper textarea {
    flex: 1;
    border: none !important;
    background: transparent;
    font-size: 13px;
    line-height: 1.5;
    color: #1e293b;
    resize: none;
    padding: 6px 0;
    outline: none !important;
    box-shadow: none !important;
    min-height: 22px;
    max-height: 200px;
    overflow-y: auto;
    font-family: var(--ai-font);
    -webkit-appearance: none;
  }
  .input-wrapper textarea::placeholder {
    color: var(--ai-text-muted);
  }
  .input-wrapper textarea::-webkit-scrollbar {
    width: 4px;
  }
  .input-wrapper textarea::-webkit-scrollbar-track {
    background: transparent;
  }
  .input-wrapper textarea::-webkit-scrollbar-thumb {
    background: rgba(0, 0, 0, 0.1);
    border-radius: 4px;
  }
  .input-wrapper textarea {
    scrollbar-width: thin;
    scrollbar-color: rgba(0, 0, 0, 0.1) transparent;
  }
  .send-btn {
    width: 32px;
    height: 32px;
    border: none;
    border-radius: 10px;
    background: #18181b;
    color: white;
    cursor: pointer;
    font-size: 13px;
    display: grid;
    place-items: center;
    transition: all 0.15s;
    flex-shrink: 0;
  }
  .send-btn:hover:not(:disabled) {
    background: #3f3f46;
  }
  .send-btn:disabled {
    background: #e2e8f0;
    color: #94a3b8;
    cursor: default;
  }
  .expand-btn {
    width: 30px;
    height: 30px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: var(--ai-text-muted);
    cursor: pointer;
    font-size: 12px;
    display: grid;
    place-items: center;
    transition: all 0.15s ease;
  }
  .expand-btn:hover {
    background: var(--ai-primary-soft);
    color: var(--ai-primary);
  }
  .input-area.is-expanded .input-wrapper textarea {
    min-height: 160px;
    max-height: 320px;
  }

  /* ─── Dark Mode ─── */
  :global(.dark) .ai-assistant {
    --ai-bg: #0f172a;
    --ai-surface: #1e293b;
    --ai-surface-hover: #334155;
    --ai-border: rgba(255, 255, 255, 0.06);
    --ai-border-light: rgba(255, 255, 255, 0.03);
    --ai-text: #e2e8f0;
    --ai-text-secondary: #94a3b8;
    --ai-text-muted: #64748b;
    --ai-primary-soft: rgba(96, 165, 250, 0.08);
  }
  :global(.dark) .onboarding-tips {
    background: linear-gradient(135deg, rgba(37, 99, 235, 0.06), rgba(139, 92, 246, 0.04));
  }
  :global(.dark) .tpl-card {
    box-shadow:
      0 1px 3px rgba(0, 0, 0, 0.15),
      0 0 1px rgba(0, 0, 0, 0.1);
  }
  :global(.dark) .tpl-blue .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(59, 130, 246, 0.15), rgba(96, 165, 250, 0.1));
  }
  :global(.dark) .tpl-amber .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(217, 119, 6, 0.15), rgba(251, 191, 36, 0.08));
  }
  :global(.dark) .tpl-emerald .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(5, 150, 105, 0.15), rgba(52, 211, 153, 0.08));
  }
  :global(.dark) .tpl-purple .tpl-icon-wrap {
    background: linear-gradient(135deg, rgba(124, 58, 237, 0.15), rgba(192, 132, 252, 0.08));
  }
  :global(.dark) .tpl-blue:hover {
    background: rgba(59, 130, 246, 0.06);
  }
  :global(.dark) .tpl-amber:hover {
    background: rgba(217, 119, 6, 0.06);
  }
  :global(.dark) .tpl-emerald:hover {
    background: rgba(5, 150, 105, 0.06);
  }
  :global(.dark) .tpl-purple:hover {
    background: rgba(124, 58, 237, 0.06);
  }
  :global(.dark) .tpl-add-card {
    border-color: rgba(255, 255, 255, 0.08);
  }
  :global(.dark) .tpl-add-card:hover {
    border-color: var(--ai-primary);
  }
  :global(.dark) .tpl-add-icon {
    background: rgba(255, 255, 255, 0.04);
  }
  :global(.dark) .tpl-act-btn {
    background: rgba(255, 255, 255, 0.04);
  }
  :global(.dark) .tpl-form-panel {
    box-shadow:
      0 16px 48px rgba(0, 0, 0, 0.4),
      0 0 1px rgba(0, 0, 0, 0.3);
  }
  :global(.dark) .quick-cmd-pill {
    background: rgba(255, 255, 255, 0.04);
  }
  :global(.dark) .confirm-btn {
    background: rgba(34, 197, 94, 0.1);
    color: #86efac;
  }
  :global(.dark) .cancel-action-btn {
    background: rgba(248, 113, 113, 0.1);
    color: #fca5a5;
  }
  :global(.dark) .navigate-btn {
    background: rgba(56, 189, 248, 0.1);
    color: #7dd3fc;
  }
  :global(.dark) .tpl-card,
  :global(.dark) .history-item {
    box-shadow:
      0 1px 3px rgba(0, 0, 0, 0.15),
      0 0 1px rgba(0, 0, 0, 0.1);
  }
  :global(.dark) .pill-btn {
    background: rgba(255, 255, 255, 0.05);
  }
  :global(.dark) .suggestion-btn,
  :global(.dark) .msg-action-btn {
    background: rgba(255, 255, 255, 0.04);
  }
  :global(.dark) .input-wrapper textarea {
    border-color: rgba(255, 255, 255, 0.08);
  }
  :global(.dark) .messages-container {
    background: linear-gradient(180deg, #0f172a 0%, rgba(15, 23, 42, 0.95) 100%);
  }
  :global(.dark) .message.assistant .message-text {
    box-shadow:
      0 1px 4px rgba(0, 0, 0, 0.15),
      0 0 1px rgba(0, 0, 0, 0.2);
  }
  :global(.dark) .input-area {
    box-shadow: 0 -1px 8px rgba(0, 0, 0, 0.1);
  }

  /* ─── Mobile ─── */
  @media (max-width: 640px) {
    .ai-assistant {
      right: 12px;
      bottom: 12px;
    }
    .assistant-trigger {
      cursor: pointer;
    }
    .assistant-restore {
      right: 12px;
      bottom: 12px;
    }
    .assistant-panel {
      left: 0;
      right: 0;
      bottom: 0;
      width: 100%;
      height: calc(100vh - 8px);
      border-radius: 20px 20px 0 0;
    }
    .assistant-panel.is-fullscreen {
      top: 0;
      left: 0;
      right: 0;
      bottom: 0;
      border-radius: 0;
    }
    .input-hint {
      flex-direction: column;
      gap: 2px;
    }
  }

  /* ─── Streaming ─── */
  .message-text.is-streaming::after {
    content: '▊';
    display: inline;
    animation: blink-cursor 0.8s step-end infinite;
    color: #a78bfa;
    font-weight: bold;
    margin-left: 1px;
  }
  .stream-stop-row {
    margin-top: 6px;
  }
  .stream-stop-btn {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 3px 10px;
    border-radius: 6px;
    font-size: 11px;
    color: #ef4444;
    background: rgba(239, 68, 68, 0.08);
    border: 1px solid rgba(239, 68, 68, 0.2);
    cursor: pointer;
    transition: background 0.15s;
  }
  .stream-stop-btn:hover {
    background: rgba(239, 68, 68, 0.15);
  }
  @keyframes blink-cursor {
    50% {
      opacity: 0;
    }
  }

  /* ─── Animations ─── */
  @keyframes panel-in {
    from {
      opacity: 0;
      transform: translateY(12px) scale(0.96);
    }
    to {
      opacity: 1;
      transform: translateY(0) scale(1);
    }
  }
  @keyframes pulse-ring {
    0% {
      transform: scale(0.95);
      opacity: 0.4;
    }
    70% {
      transform: scale(1.08);
      opacity: 0;
    }
    100% {
      opacity: 0;
    }
  }
  @keyframes typing {
    0%,
    80%,
    100% {
      transform: scale(0.6);
      opacity: 0.4;
    }
    40% {
      transform: scale(1);
      opacity: 1;
    }
  }
  @keyframes icon-float {
    0%,
    100% {
      transform: translateY(0);
    }
    50% {
      transform: translateY(-2px);
    }
  }
</style>
