import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useAiStore = defineStore('ai', () => {
  const currentContext = ref({
    route: '',
    pageType: '',
    pageTitle: '',
    entityId: null,
    entityName: '',
    summary: '',
  })

  const insightsDismissed = ref(false)
  const insights = ref([])

  const contextLabel = computed(() => {
    if (!currentContext.value.pageTitle) return ''
    return currentContext.value.pageTitle
  })

  const contextForAI = computed(() => {
    const ctx = currentContext.value
    if (!ctx.route) return ''
    const parts = [`当前页面: ${ctx.pageType || ctx.route}`]
    if (ctx.pageTitle) parts.push(`页面标题: ${ctx.pageTitle}`)
    if (ctx.entityName) parts.push(`实体: ${ctx.entityName}`)
    if (ctx.summary) parts.push(`摘要: ${ctx.summary}`)
    return parts.join('\n')
  })

  function updateContext(data) {
    currentContext.value = { ...currentContext.value, ...data }
  }

  function setInsights(data) {
    insights.value = data
    insightsDismissed.value = false
  }

  function dismissInsights() {
    insightsDismissed.value = true
  }

  return {
    currentContext,
    contextLabel,
    contextForAI,
    insights,
    insightsDismissed,
    updateContext,
    setInsights,
    dismissInsights,
  }
})
