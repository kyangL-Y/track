import { ref } from 'vue'
import { aiApi } from '@/api'

export function useAIWriting() {
  const isProcessing = ref(false)
  const result = ref('')
  const error = ref('')
  const lastActionId = ref(null)
  const lastContent = ref('')

  const extractResultText = payload => {
    if (!payload) return ''
    if (typeof payload === 'string') return payload

    // Grammar check returns {content, hasErrors}
    if (payload.content && typeof payload.content === 'string') return payload.content

    const text = payload.response || payload.message
    if (typeof text === 'string' && text.trim()) return text

    if (Array.isArray(payload.suggestions) && payload.suggestions.length > 0) {
      return payload.suggestions.join('\n')
    }
    if (Array.isArray(payload.errors) && payload.errors.length > 0) {
      return payload.errors.join('\n')
    }
    if (typeof payload === 'object' && Object.keys(payload).length > 0) {
      return JSON.stringify(payload, null, 2)
    }
    return ''
  }

  const executeAction = async (actionId, content, context = {}) => {
    isProcessing.value = true
    error.value = ''
    result.value = ''

    let resolvedActionId = actionId
    let resolvedContent = content
    let resolvedContext = context

    if (actionId === 'custom' && content && typeof content === 'object') {
      resolvedActionId = 'custom'
      resolvedContent = content.content || ''
      resolvedContext = { instruction: content.instruction || '' }
    }

    lastActionId.value = resolvedActionId
    lastContent.value =
      resolvedActionId === 'custom'
        ? { content: resolvedContent, instruction: resolvedContext?.instruction || '' }
        : resolvedContent

    try {
      let response
      switch (resolvedActionId) {
        case 'continue':
          response = await aiApi.continueWriting(resolvedContent, resolvedContext)
          break
        case 'generate':
          response = await aiApi.generateContent({
            type: 'write',
            prompt: resolvedContent,
            context: resolvedContext,
          })
          break
        case 'outline':
          response = await aiApi.generateContent({
            type: 'outline',
            prompt: resolvedContent,
            context: resolvedContext,
          })
          break
        case 'brainstorm':
          response = await aiApi.generateContent({
            type: 'brainstorm',
            prompt: resolvedContent,
            context: resolvedContext,
          })
          break
        case 'improve':
          response = await aiApi.improveWriting(resolvedContent, 'general')
          break
        case 'custom':
          response = await aiApi.customInstruction(
            resolvedContent,
            resolvedContext?.instruction || ''
          )
          break
        case 'shorten':
          response = await aiApi.summarize(resolvedContent, 'short')
          break
        case 'expand':
          response = await aiApi.expand(resolvedContent, 'detailed')
          break
        case 'grammar':
          response = await aiApi.checkGrammar(resolvedContent)
          break
        case 'summarize':
          response = await aiApi.summarize(resolvedContent, 'medium')
          break
        case 'translate-en':
          response = await aiApi.translate(resolvedContent, 'en')
          break
        case 'translate-zh':
          response = await aiApi.translate(resolvedContent, 'zh')
          break
        case 'translate-ja':
          response = await aiApi.translate(resolvedContent, 'ja')
          break
        default:
          if (resolvedActionId.startsWith('tone-')) {
            response = await aiApi.changeTone(
              resolvedContent,
              resolvedActionId.replace('tone-', '')
            )
          } else {
            response = await aiApi.generateContent({
              type: resolvedActionId,
              prompt: resolvedContent,
              context: resolvedContext,
            })
          }
      }
      result.value = extractResultText(response)
    } catch (err) {
      console.error('AI action failed:', err)
      error.value = '生成失败，请稍后重试。'
      result.value = ''
    } finally {
      isProcessing.value = false
    }
  }

  const regenerate = () => {
    if (lastActionId.value && lastContent.value) {
      if (lastActionId.value === 'custom' && typeof lastContent.value === 'object') {
        executeAction('custom', lastContent.value)
      } else {
        executeAction(lastActionId.value, lastContent.value)
      }
    }
  }

  const reset = () => {
    isProcessing.value = false
    result.value = ''
    error.value = ''
    lastActionId.value = null
    lastContent.value = ''
  }

  return { isProcessing, result, error, executeAction, regenerate, reset }
}
