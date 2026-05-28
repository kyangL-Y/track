import { ref } from 'vue'
import { extractList, getCurrentUserId } from '../utils.js'
import {
  favoriteDocument,
  unfavoriteDocument,
  followDocument,
  unfollowDocument,
  getUserFavorites,
  getUserFollowedDocuments,
} from '@/api/knowledge'

export function useDocumentActions(currentDocument) {
  const isFavorited = ref(false)
  const isFollowed = ref(false)

  const toggleFavorite = async () => {
    try {
      const userId = getCurrentUserId()
      if (isFavorited.value) {
        await unfavoriteDocument(currentDocument.value.id, userId)
        isFavorited.value = false
        window.$toast.success('已取消收藏')
      } else {
        await favoriteDocument(currentDocument.value.id, userId)
        isFavorited.value = true
        window.$toast.success('已收藏')
      }
    } catch (e) {
      console.error('收藏操作失败:', e)
      window.$toast.error('操作失败')
    }
  }

  const toggleFollow = async () => {
    try {
      const userId = getCurrentUserId()
      if (isFollowed.value) {
        await unfollowDocument(currentDocument.value.id, userId)
        isFollowed.value = false
        window.$toast.success('已取消关注')
      } else {
        await followDocument(currentDocument.value.id, userId)
        isFollowed.value = true
        window.$toast.success('已关注')
      }
    } catch (e) {
      console.error('关注操作失败:', e)
      window.$toast.error('操作失败')
    }
  }

  const checkDocumentStatus = async () => {
    if (!currentDocument.value) return
    const userId = getCurrentUserId()
    try {
      const favRes = await getUserFavorites(userId)
      const favList = extractList(favRes)
      isFavorited.value = favList.some(d => d.id === currentDocument.value.id)
    } catch {
      isFavorited.value = false
    }
    try {
      const followRes = await getUserFollowedDocuments(userId)
      const followList = extractList(followRes)
      isFollowed.value = followList.some(d => d.id === currentDocument.value.id)
    } catch {
      isFollowed.value = false
    }
  }

  return {
    isFavorited,
    isFollowed,
    toggleFavorite,
    toggleFollow,
    checkDocumentStatus,
  }
}
