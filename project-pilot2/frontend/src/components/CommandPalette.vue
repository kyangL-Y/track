<template>
  <Teleport to="body">
    <Transition name="cmd-fade">
      <div v-if="isOpen" class="cmd-overlay" @click.self="close">
        <div class="cmd-panel" @keydown="handleKeydown">
          <div class="cmd-input-row">
            <span class="cmd-icon icon-search"></span>
            <input
              ref="inputRef"
              v-model="query"
              type="text"
              class="cmd-input"
              placeholder="搜索页面、执行命令、或输入 ? 提问 AI..."
              autocomplete="off"
              @input="handleInput"
            />
            <kbd class="cmd-kbd">ESC</kbd>
          </div>

          <div v-if="!query.trim()" class="cmd-section">
            <div class="cmd-section-title">最近访问</div>
            <button
              v-for="(item, i) in recentPages"
              :key="'recent-' + i"
              type="button"
              class="cmd-item"
              :class="{ 'is-active': activeIndex === i }"
              @click="navigate(item.path)"
              @mouseenter="activeIndex = i"
            >
              <span :class="item.icon" class="cmd-item-icon"></span>
              <span class="cmd-item-label">{{ item.name }}</span>
              <span class="cmd-item-hint">跳转</span>
            </button>
          </div>

          <div v-if="query.trim() && !isAiQuery" class="cmd-results">
            <div v-if="filteredNav.length" class="cmd-section">
              <div class="cmd-section-title">页面</div>
              <button
                v-for="(item, i) in filteredNav"
                :key="'nav-' + i"
                type="button"
                class="cmd-item"
                :class="{ 'is-active': activeIndex === i }"
                @click="navigate(item.path)"
                @mouseenter="activeIndex = i"
              >
                <span :class="item.icon" class="cmd-item-icon"></span>
                <span class="cmd-item-label">{{ item.name }}</span>
                <span v-if="item.section" class="cmd-item-section">{{ item.section }}</span>
              </button>
            </div>
            <div v-if="filteredActions.length" class="cmd-section">
              <div class="cmd-section-title">操作</div>
              <button
                v-for="(item, i) in filteredActions"
                :key="'act-' + i"
                type="button"
                class="cmd-item"
                :class="{ 'is-active': activeIndex === filteredNav.length + i }"
                @click="executeAction(item)"
                @mouseenter="activeIndex = filteredNav.length + i"
              >
                <span :class="item.icon" class="cmd-item-icon text-indigo-500"></span>
                <span class="cmd-item-label">{{ item.name }}</span>
                <span class="cmd-item-hint">{{ item.hint || '执行' }}</span>
              </button>
            </div>
            <div v-if="!filteredNav.length && !filteredActions.length" class="cmd-empty">
              无匹配结果 — 输入
              <strong>?</strong>
              前缀可向 AI 提问
            </div>
          </div>

          <div v-if="isAiQuery" class="cmd-ai-section">
            <div class="cmd-ai-indicator">
              <span class="cmd-ai-dot"></span>
              AI 回答
            </div>
            <div v-if="aiLoading" class="cmd-ai-loading">
              <span class="typing-dot"></span>
              <span class="typing-dot"></span>
              <span class="typing-dot"></span>
            </div>
            <div v-else-if="aiAnswer" class="cmd-ai-answer" v-text="aiAnswer"></div>
            <div v-else class="cmd-ai-hint">按 Enter 发送问题</div>
          </div>

          <div class="cmd-footer">
            <span>
              <kbd>↑↓</kbd>
              导航
            </span>
            <span>
              <kbd>Enter</kbd>
              选择
            </span>
            <span>
              <kbd>?</kbd>
              AI 提问
            </span>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
  import { ref, computed, nextTick, onMounted, onBeforeUnmount } from 'vue'
  import { useRouter } from 'vue-router'
  import { aiAssistantApi } from '@/api'

  const router = useRouter()
  const isOpen = ref(false)
  const query = ref('')
  const activeIndex = ref(0)
  const inputRef = ref(null)
  const aiLoading = ref(false)
  const aiAnswer = ref('')

  const allNav = [
    { name: '总览', path: '/dashboard', icon: 'icon-dashboard', section: '工作区' },
    { name: '活动', path: '/activities', icon: 'icon-activity', section: '工作区' },
    { name: '任务', path: '/tasks', icon: 'icon-activity', section: '工作区' },
    { name: '项目', path: '/projects', icon: 'icon-folder', section: '工作区' },
    { name: '知识库', path: '/knowledge', icon: 'icon-note', section: '工作区' },
    { name: '线索', path: '/leads', icon: 'icon-leads', section: '业务' },
    { name: '客户', path: '/clients', icon: 'icon-contact', section: '业务' },
    { name: '产品', path: '/products', icon: 'icon-product', section: '业务' },
    { name: '报价', path: '/quotes', icon: 'icon-quote', section: '业务' },
    { name: '智能表格 2.0', path: '/basehub', icon: 'icon-table', section: '业务' },
    { name: '智能表格', path: '/smart-tables', icon: 'icon-table', section: '业务' },
    { name: '工作流', path: '/workflows', icon: 'icon-notification', section: '业务' },
    { name: '设置', path: '/settings', icon: 'icon-setting', section: '系统' },
  ]

  const allActions = [
    { name: '新建客户', path: '/clients/create', icon: 'icon-add', hint: '创建' },
    { name: '新建项目', path: '/projects/create', icon: 'icon-add', hint: '创建' },
    { name: '新建任务', path: '/tasks/create', icon: 'icon-add', hint: '创建' },
    { name: '新建线索', path: '/leads/create', icon: 'icon-add', hint: '创建' },
    { name: '新建活动', path: '/activities/create', icon: 'icon-add', hint: '创建' },
    { name: '新建文档', path: '/knowledge/create', icon: 'icon-add', hint: '创建' },
    { name: '切换深色模式', action: 'toggle-dark', icon: 'icon-dark', hint: '主题' },
    { name: '打开 AI 助手', action: 'open-ai', icon: 'icon-notification', hint: 'AI' },
  ]

  const recentPages = computed(() => allNav.slice(0, 6))

  const isAiQuery = computed(
    () => query.value.trimStart().startsWith('?') || query.value.trimStart().startsWith('ai:')
  )

  const filteredNav = computed(() => {
    const q = query.value.toLowerCase().trim()
    if (!q || isAiQuery.value) return []
    return allNav.filter(
      item => item.name.toLowerCase().includes(q) || item.section?.toLowerCase().includes(q)
    )
  })

  const filteredActions = computed(() => {
    const q = query.value.toLowerCase().trim()
    if (!q || isAiQuery.value) return []
    return allActions.filter(item => item.name.toLowerCase().includes(q))
  })

  function open() {
    isOpen.value = true
    query.value = ''
    activeIndex.value = 0
    aiAnswer.value = ''
    aiLoading.value = false
    nextTick(() => inputRef.value?.focus())
  }

  function close() {
    isOpen.value = false
    query.value = ''
  }

  function navigate(path) {
    router.push(path)
    close()
  }

  function executeAction(item) {
    if (item.path) {
      navigate(item.path)
    } else if (item.action === 'toggle-dark') {
      document.documentElement.classList.toggle('dark')
      close()
    } else if (item.action === 'open-ai') {
      close()
      nextTick(() => window.emitter?.emit('open-ai-assistant'))
    }
  }

  function handleInput() {
    activeIndex.value = 0
    aiAnswer.value = ''
  }

  async function askAI() {
    const q = query.value.replace(/^\?|^ai:/i, '').trim()
    if (!q) return
    aiLoading.value = true
    aiAnswer.value = ''
    try {
      const res = await aiAssistantApi.chat(q, { source: 'command-palette' }, null)
      aiAnswer.value = res?.response || res?.message || res?.content || '暂无回答'
    } catch {
      aiAnswer.value = '请求失败，请稍后重试'
    } finally {
      aiLoading.value = false
    }
  }

  function handleKeydown(e) {
    if (e.key === 'Escape') {
      close()
      return
    }
    if (e.key === 'Enter') {
      if (isAiQuery.value) {
        askAI()
        return
      }
      const allItems = [...filteredNav.value, ...filteredActions.value]
      if (!query.value.trim()) {
        const item = recentPages.value[activeIndex.value]
        if (item) navigate(item.path)
        return
      }
      const item = allItems[activeIndex.value]
      if (item) {
        if (item.action) executeAction(item)
        else navigate(item.path)
      }
      return
    }
    const total = query.value.trim()
      ? filteredNav.value.length + filteredActions.value.length
      : recentPages.value.length
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      activeIndex.value = (activeIndex.value + 1) % Math.max(total, 1)
    } else if (e.key === 'ArrowUp') {
      e.preventDefault()
      activeIndex.value = (activeIndex.value - 1 + Math.max(total, 1)) % Math.max(total, 1)
    }
  }

  function onGlobalKeydown(e) {
    if ((e.metaKey || e.ctrlKey) && e.key === 'k') {
      e.preventDefault()
      if (isOpen.value) close()
      else open()
    }
  }

  onMounted(() => {
    document.addEventListener('keydown', onGlobalKeydown)
  })
  onBeforeUnmount(() => {
    document.removeEventListener('keydown', onGlobalKeydown)
  })
</script>

<style scoped>
  .cmd-overlay {
    position: fixed;
    inset: 0;
    z-index: 9999;
    display: flex;
    justify-content: center;
    padding-top: 15vh;
    background: rgba(0, 0, 0, 0.4);
    backdrop-filter: blur(4px);
  }
  .cmd-panel {
    width: 560px;
    max-height: 460px;
    background: white;
    border-radius: 12px;
    box-shadow: 0 20px 60px rgba(0, 0, 0, 0.2);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    animation: cmd-slide 0.15s ease-out;
  }
  :global(.dark) .cmd-panel {
    background: #1e293b;
    box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
  }
  .cmd-input-row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 12px 16px;
    border-bottom: 1px solid #e2e8f0;
  }
  :global(.dark) .cmd-input-row {
    border-color: #334155;
  }
  .cmd-icon {
    color: #94a3b8;
    font-size: 16px;
    flex-shrink: 0;
  }
  .cmd-input {
    flex: 1;
    border: none;
    outline: none;
    font-size: 15px;
    background: transparent;
    color: #0f172a;
  }
  :global(.dark) .cmd-input {
    color: #f1f5f9;
  }
  .cmd-input::placeholder {
    color: #94a3b8;
  }
  .cmd-kbd {
    flex-shrink: 0;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 10px;
    font-family: inherit;
    background: #f1f5f9;
    color: #64748b;
    border: 1px solid #e2e8f0;
  }
  :global(.dark) .cmd-kbd {
    background: #334155;
    color: #94a3b8;
    border-color: #475569;
  }
  .cmd-section {
    padding: 6px 0;
  }
  .cmd-section-title {
    padding: 4px 16px;
    font-size: 10px;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    color: #94a3b8;
  }
  .cmd-results {
    overflow-y: auto;
    flex: 1;
  }
  .cmd-item {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    padding: 8px 16px;
    font-size: 13px;
    color: #334155;
    background: transparent;
    border: none;
    cursor: pointer;
    text-align: left;
    transition: background 0.1s;
  }
  :global(.dark) .cmd-item {
    color: #e2e8f0;
  }
  .cmd-item.is-active,
  .cmd-item:hover {
    background: #f1f5f9;
  }
  :global(.dark) .cmd-item.is-active,
  :global(.dark) .cmd-item:hover {
    background: #334155;
  }
  .cmd-item-icon {
    font-size: 15px;
    color: #64748b;
    width: 20px;
    text-align: center;
  }
  .cmd-item-label {
    flex: 1;
  }
  .cmd-item-section {
    font-size: 11px;
    color: #94a3b8;
  }
  .cmd-item-hint {
    font-size: 11px;
    color: #94a3b8;
    padding: 1px 6px;
    border-radius: 4px;
    background: #f1f5f9;
  }
  :global(.dark) .cmd-item-hint {
    background: #1e293b;
  }
  .cmd-empty {
    padding: 24px 16px;
    text-align: center;
    font-size: 13px;
    color: #94a3b8;
  }
  .cmd-ai-section {
    padding: 12px 16px;
    flex: 1;
    overflow-y: auto;
  }
  .cmd-ai-indicator {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 11px;
    font-weight: 600;
    color: #6366f1;
    margin-bottom: 8px;
  }
  .cmd-ai-dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #6366f1;
    animation: pulse-ai 1.5s infinite;
  }
  .cmd-ai-loading {
    display: flex;
    gap: 4px;
    padding: 8px 0;
  }
  .typing-dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #94a3b8;
    animation: typing 1.4s infinite;
  }
  .typing-dot:nth-child(2) {
    animation-delay: 0.2s;
  }
  .typing-dot:nth-child(3) {
    animation-delay: 0.4s;
  }
  .cmd-ai-answer {
    font-size: 13px;
    line-height: 1.6;
    color: #334155;
    white-space: pre-wrap;
  }
  :global(.dark) .cmd-ai-answer {
    color: #e2e8f0;
  }
  .cmd-ai-hint {
    font-size: 12px;
    color: #94a3b8;
  }
  .cmd-footer {
    display: flex;
    gap: 16px;
    padding: 8px 16px;
    border-top: 1px solid #e2e8f0;
    font-size: 11px;
    color: #94a3b8;
  }
  :global(.dark) .cmd-footer {
    border-color: #334155;
  }
  .cmd-footer kbd {
    padding: 1px 4px;
    border-radius: 3px;
    background: #f1f5f9;
    border: 1px solid #e2e8f0;
    font-size: 10px;
    font-family: inherit;
  }
  :global(.dark) .cmd-footer kbd {
    background: #334155;
    border-color: #475569;
  }
  @keyframes cmd-slide {
    from {
      opacity: 0;
      transform: translateY(-8px) scale(0.98);
    }
    to {
      opacity: 1;
      transform: translateY(0) scale(1);
    }
  }
  @keyframes pulse-ai {
    0%,
    100% {
      opacity: 1;
    }
    50% {
      opacity: 0.4;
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
  .cmd-fade-enter-active {
    transition: opacity 0.15s;
  }
  .cmd-fade-leave-active {
    transition: opacity 0.1s;
  }
  .cmd-fade-enter-from,
  .cmd-fade-leave-to {
    opacity: 0;
  }
</style>
