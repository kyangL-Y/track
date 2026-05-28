import { ref } from 'vue'
import { extractList } from '../utils.js'
import {
  getDocumentVersions as fetchVersions,
  restoreDocumentVersion,
  getDocument,
} from '@/api/knowledge'

export function useDocumentVersions(currentDocument) {
  const showVersions = ref(false)
  const versionsLoading = ref(false)
  const versions = ref([])

  const toggleVersions = () => {
    showVersions.value = !showVersions.value
    if (showVersions.value && currentDocument.value) {
      loadVersions()
    }
  }

  const loadVersions = async () => {
    if (!currentDocument.value) return
    versionsLoading.value = true
    try {
      const res = await fetchVersions(currentDocument.value.id)
      versions.value = extractList(res)
    } catch (e) {
      console.error('加载版本历史失败:', e)
      versions.value = []
    } finally {
      versionsLoading.value = false
    }
  }

  const restoreVersion = async version => {
    if (!confirm(`确定要恢复到 v${version} 吗？当前内容将被覆盖。`)) return
    try {
      await restoreDocumentVersion(currentDocument.value.id, version)
      const res = await getDocument(currentDocument.value.id)
      currentDocument.value = res?.data || res
      await loadVersions()
      window.$toast.success(`已恢复到 v${version}`)
    } catch (e) {
      console.error('恢复版本失败:', e)
      window.$toast.error('恢复版本失败')
    }
  }

  return {
    showVersions,
    versionsLoading,
    versions,
    toggleVersions,
    loadVersions,
    restoreVersion,
  }
}
