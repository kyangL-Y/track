import { ref, computed } from 'vue'
import { extractList, getCurrentUserId } from '../utils.js'
import {
  getDocumentComments as fetchComments,
  addComment,
  replyComment,
  resolveComment as resolveCommentApi,
  reopenComment as reopenCommentApi,
  deleteComment as deleteCommentApi,
} from '@/api/knowledge'

export function useDocumentComments(currentDocument) {
  const showComments = ref(false)
  const commentsLoading = ref(false)
  const comments = ref([])
  const newComment = ref('')
  const replyTarget = ref(null)
  const replyContent = ref('')
  const commentFilter = ref('all')

  const filteredComments = computed(() => {
    const topLevel = comments.value.filter(c => !c.parentId)
    const replies = comments.value.filter(c => c.parentId)
    const threaded = topLevel.map(c => ({
      ...c,
      replies: replies.filter(r => r.parentId === c.id),
    }))
    if (commentFilter.value === 'all') return threaded
    return threaded.filter(c => c.status === commentFilter.value)
  })

  const toggleComments = () => {
    showComments.value = !showComments.value
    if (showComments.value && currentDocument.value) {
      loadComments()
    }
  }

  const loadComments = async () => {
    if (!currentDocument.value) return
    commentsLoading.value = true
    try {
      const res = await fetchComments(currentDocument.value.id)
      comments.value = extractList(res)
    } catch (e) {
      console.error('加载评论失败:', e)
      comments.value = []
    } finally {
      commentsLoading.value = false
    }
  }

  const submitComment = async () => {
    if (!newComment.value.trim() || !currentDocument.value) return
    try {
      await addComment(currentDocument.value.id, getCurrentUserId(), newComment.value.trim())
      newComment.value = ''
      await loadComments()
      window.$toast.success('评论已发表')
    } catch (e) {
      console.error('发表评论失败:', e)
      window.$toast.error('发表评论失败')
    }
  }

  const startReply = comment => {
    replyTarget.value = comment
    replyContent.value = ''
  }

  const cancelReply = () => {
    replyTarget.value = null
    replyContent.value = ''
  }

  const submitReply = async commentId => {
    if (!replyContent.value.trim()) return
    try {
      await replyComment(commentId, getCurrentUserId(), replyContent.value.trim())
      replyTarget.value = null
      replyContent.value = ''
      await loadComments()
      window.$toast.success('回复成功')
    } catch (e) {
      console.error('回复失败:', e)
      window.$toast.error('回复失败')
    }
  }

  const resolveComment = async commentId => {
    try {
      await resolveCommentApi(commentId)
      await loadComments()
    } catch (e) {
      console.error('操作失败:', e)
      window.$toast.error('操作失败')
    }
  }

  const reopenComment = async commentId => {
    try {
      await reopenCommentApi(commentId)
      await loadComments()
    } catch (e) {
      console.error('操作失败:', e)
      window.$toast.error('操作失败')
    }
  }

  const deleteComment = async commentId => {
    if (!confirm('确定要删除此评论吗？')) return
    try {
      await deleteCommentApi(commentId, getCurrentUserId())
      await loadComments()
      window.$toast.success('评论已删除')
    } catch (e) {
      console.error('删除评论失败:', e)
      window.$toast.error('删除评论失败')
    }
  }

  return {
    showComments,
    commentsLoading,
    comments,
    newComment,
    replyTarget,
    replyContent,
    commentFilter,
    filteredComments,
    toggleComments,
    loadComments,
    submitComment,
    startReply,
    cancelReply,
    submitReply,
    resolveComment,
    reopenComment,
    deleteComment,
  }
}
