<template>
  <Transition name="insights-slide">
    <div v-if="visible && insights.length > 0" class="insights-bar">
      <div class="insights-inner">
        <div class="insights-icon">
          <span class="pulse-dot"></span>
          AI
        </div>
        <div class="insights-content">
          <span class="insight-text">{{ currentInsight.text }}</span>
          <span
            v-if="currentInsight.severity"
            class="insight-badge"
            :class="'badge-' + currentInsight.severity"
          >
            {{
              currentInsight.severity === 'high'
                ? '紧急'
                : currentInsight.severity === 'medium'
                  ? '注意'
                  : '提示'
            }}
          </span>
        </div>
        <div class="insights-actions">
          <button v-if="insights.length > 1" type="button" class="insight-nav" @click="nextInsight">
            {{ currentIndex + 1 }}/{{ insights.length }}
            <span class="icon-right-arrow text-[10px]"></span>
          </button>
          <button type="button" class="insight-action" @click="askAI">深入分析</button>
          <button type="button" class="insight-close" @click="dismiss">
            <span class="icon-cross text-xs"></span>
          </button>
        </div>
      </div>
    </div>
  </Transition>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { useAiStore } from '@/stores/ai'
  import { aiAssistantApi } from '@/api'

  const aiStore = useAiStore()
  const currentIndex = ref(0)
  const loading = ref(false)

  const insights = computed(() => aiStore.insights)
  const visible = computed(() => !aiStore.insightsDismissed && insights.value.length > 0)

  const currentInsight = computed(
    () => insights.value[currentIndex.value] || { text: '', severity: 'low' }
  )

  function nextInsight() {
    currentIndex.value = (currentIndex.value + 1) % insights.value.length
  }

  function dismiss() {
    aiStore.dismissInsights()
  }

  function askAI() {
    window.emitter?.emit('open-ai-assistant')
    dismiss()
  }

  async function fetchInsights() {
    if (loading.value) return
    loading.value = true
    try {
      const userId = aiAssistantApi.getUserId()
      if (!userId) return
      const res = await aiAssistantApi.getSuggestions('proactive')
      if (Array.isArray(res)) {
        aiStore.setInsights(
          res.slice(0, 3).map(item => ({
            text: typeof item === 'string' ? item : item.text || item.message || '',
            severity: item.severity || 'low',
            action: item.action || null,
          }))
        )
      } else if (res?.recommendations) {
        const items = String(res.recommendations)
          .split(/\d+\.\s+/)
          .filter(Boolean)
          .slice(0, 3)
        aiStore.setInsights(items.map(text => ({ text: text.trim(), severity: 'low' })))
      }
    } catch {
      // silently fail - insights are non-critical
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    setTimeout(fetchInsights, 3000)
    setInterval(fetchInsights, 5 * 60 * 1000)
  })
</script>

<style scoped>
  .insights-bar {
    background: linear-gradient(90deg, #f0fdfa 0%, #ecfdf5 50%, #f0fdf4 100%);
    border-bottom: 1px solid rgba(20, 184, 166, 0.15);
    font-size: 12px;
  }
  :global(.dark) .insights-bar {
    background: linear-gradient(90deg, rgba(20, 184, 166, 0.08) 0%, rgba(16, 185, 129, 0.06) 100%);
    border-color: rgba(20, 184, 166, 0.1);
  }
  .insights-inner {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 5px 16px;
    max-width: 1600px;
    margin: 0 auto;
  }
  .insights-icon {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 10px;
    font-weight: 700;
    color: #4f46e5;
    letter-spacing: 0.05em;
    flex-shrink: 0;
  }
  .pulse-dot {
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: #6366f1;
    animation: pulse-insight 2s infinite;
  }
  .insights-content {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }
  .insight-text {
    color: #4338ca;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  :global(.dark) .insight-text {
    color: #5eead4;
  }
  .insight-badge {
    flex-shrink: 0;
    padding: 1px 6px;
    border-radius: 4px;
    font-size: 10px;
    font-weight: 600;
  }
  .badge-high {
    background: #fef2f2;
    color: #dc2626;
  }
  .badge-medium {
    background: #fffbeb;
    color: #d97706;
  }
  .badge-low {
    background: #f0fdf4;
    color: #16a34a;
  }
  .insights-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-shrink: 0;
  }
  .insight-nav {
    display: flex;
    align-items: center;
    gap: 2px;
    font-size: 10px;
    color: #64748b;
    padding: 2px 6px;
    border-radius: 4px;
    border: none;
    background: rgba(0, 0, 0, 0.04);
    cursor: pointer;
  }
  .insight-action {
    font-size: 11px;
    font-weight: 500;
    color: #4f46e5;
    padding: 2px 8px;
    border-radius: 4px;
    border: 1px solid rgba(20, 184, 166, 0.3);
    background: transparent;
    cursor: pointer;
    transition: background 0.15s;
  }
  .insight-action:hover {
    background: rgba(20, 184, 166, 0.1);
  }
  .insight-close {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    border-radius: 4px;
    border: none;
    background: transparent;
    color: #94a3b8;
    cursor: pointer;
  }
  .insight-close:hover {
    background: rgba(0, 0, 0, 0.06);
    color: #64748b;
  }
  @keyframes pulse-insight {
    0%,
    100% {
      opacity: 1;
      transform: scale(1);
    }
    50% {
      opacity: 0.5;
      transform: scale(0.8);
    }
  }
  .insights-slide-enter-active {
    transition: all 0.3s ease;
  }
  .insights-slide-leave-active {
    transition: all 0.2s ease;
  }
  .insights-slide-enter-from {
    opacity: 0;
    transform: translateY(-100%);
  }
  .insights-slide-leave-to {
    opacity: 0;
    height: 0;
    padding: 0;
    overflow: hidden;
  }
</style>
