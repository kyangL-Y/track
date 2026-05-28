import { ref, reactive, computed, nextTick, onUnmounted } from 'vue'
import { updateDocument } from '@/api/knowledge'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import hljs from 'highlight.js/lib/core'
import javascript from 'highlight.js/lib/languages/javascript'
import python from 'highlight.js/lib/languages/python'
import java from 'highlight.js/lib/languages/java'
import sql from 'highlight.js/lib/languages/sql'
import xml from 'highlight.js/lib/languages/xml'
import css from 'highlight.js/lib/languages/css'
import json from 'highlight.js/lib/languages/json'
import bash from 'highlight.js/lib/languages/bash'
import typescript from 'highlight.js/lib/languages/typescript'
import 'highlight.js/styles/github-dark.css'
import { serializeRichTextToMarkdown } from './richTextMarkdown.js'

hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('js', javascript)
hljs.registerLanguage('python', python)
hljs.registerLanguage('java', java)
hljs.registerLanguage('sql', sql)
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('html', xml)
hljs.registerLanguage('css', css)
hljs.registerLanguage('json', json)
hljs.registerLanguage('bash', bash)
hljs.registerLanguage('sh', bash)
hljs.registerLanguage('typescript', typescript)
hljs.registerLanguage('ts', typescript)

marked.setOptions({
  highlight(code, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return hljs.highlight(code, { language: lang }).value
      } catch (_) {
        // fall back to raw code
      }
    }
    return code
  },
  breaks: true,
  gfm: true,
})

const EMPTY_CONTENT_HTML = '<p class="text-gray-400">暂无内容</p>'

export function useMarkdownEditor(currentDocument, spaceId, treeData) {
  const isEditing = ref(false)
  const isFullscreen = ref(false)
  const autoSaveStatus = ref('')
  const editorRef = ref(null)
  let autoSaveTimer = null

  const editForm = reactive({
    title: '',
    content: '',
    html: '',
    json: null,
  })

  const renderMd = content => {
    if (!content) return EMPTY_CONTENT_HTML
    return DOMPurify.sanitize(marked(content))
  }

  const renderedContent = computed(() => renderMd(currentDocument.value?.content))

  const syncTreeMeta = updatedAt => {
    const idx = treeData.value.findIndex(node => node.id === currentDocument.value?.id)
    if (idx !== -1) {
      treeData.value[idx].title = editForm.title
      treeData.value[idx].updatedAt = updatedAt
    }
  }

  const applyDocumentDraft = updatedAt => {
    currentDocument.value.title = editForm.title
    currentDocument.value.content = editForm.content
    currentDocument.value.contentHtml = editForm.content ? renderMd(editForm.content) : ''
    currentDocument.value.updatedAt = updatedAt
    syncTreeMeta(updatedAt)
  }

  const persistDocument = async ({ silent = false } = {}) => {
    await updateDocument(currentDocument.value.id, {
      title: editForm.title,
      content: editForm.content,
      spaceId: spaceId.value,
    })

    const updatedAt = new Date().toISOString()
    applyDocumentDraft(updatedAt)

    if (silent) {
      autoSaveStatus.value = '已自动保存'
      setTimeout(() => {
        if (autoSaveStatus.value === '已自动保存') autoSaveStatus.value = ''
      }, 2000)
    } else {
      autoSaveStatus.value = ''
      window.$toast.success('文档保存成功')
    }
  }

  const scheduleAutoSave = () => {
    autoSaveStatus.value = '未保存'
    if (autoSaveTimer) clearTimeout(autoSaveTimer)

    autoSaveTimer = setTimeout(async () => {
      if (!isEditing.value || !currentDocument.value) return

      try {
        await persistDocument({ silent: true })
      } catch (_) {
        autoSaveStatus.value = '自动保存失败'
      }
    }, 3000)
  }

  const handleEditorUpdate = payload => {
    editForm.html = DOMPurify.sanitize(payload?.html || '')
    editForm.json = payload?.json || null
    editForm.content = payload?.json ? serializeRichTextToMarkdown(payload.json) : editForm.content
    scheduleAutoSave()
  }

  const handleGlobalKeydown = event => {
    if (event.key === 'Escape' && isFullscreen.value) {
      isFullscreen.value = false
    }

    if ((event.ctrlKey || event.metaKey) && event.key === 's' && isEditing.value) {
      event.preventDefault()
      saveDocument()
    }
  }

  const handleEdit = () => {
    if (!currentDocument.value) return

    editForm.title = currentDocument.value.title || ''
    editForm.content = currentDocument.value.content || ''
    editForm.html = currentDocument.value.content ? renderMd(currentDocument.value.content) : ''
    editForm.json = null
    autoSaveStatus.value = ''
    isEditing.value = true

    nextTick(() => {
      editorRef.value?.focus?.()
    })
  }

  const cancelEdit = () => {
    const hasUnsavedChanges =
      editForm.title !== (currentDocument.value?.title || '') ||
      editForm.content !== (currentDocument.value?.content || '')

    if (hasUnsavedChanges && !confirm('有未保存的修改，确定要放弃吗？')) {
      return
    }

    isEditing.value = false
    isFullscreen.value = false
    autoSaveStatus.value = ''
  }

  const saveDocument = async () => {
    if (!editForm.title) {
      window.$toast.error('请输入文档标题')
      return
    }

    try {
      if (autoSaveTimer) clearTimeout(autoSaveTimer)
      await persistDocument()
      isEditing.value = false
      isFullscreen.value = false
    } catch (error) {
      console.error('保存失败:', error)
      window.$toast.error('保存失败')
    }
  }

  const cleanup = () => {
    if (autoSaveTimer) clearTimeout(autoSaveTimer)
  }

  onUnmounted(cleanup)

  return {
    isEditing,
    isFullscreen,
    autoSaveStatus,
    editorRef,
    editForm,
    renderedContent,
    renderMd,
    handleEditorUpdate,
    handleGlobalKeydown,
    handleEdit,
    cancelEdit,
    saveDocument,
    cleanup,
  }
}
