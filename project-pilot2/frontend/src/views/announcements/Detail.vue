<template>
  <div class="mx-auto max-w-4xl py-4">
    <div class="mb-4 flex items-center gap-2 text-sm text-gray-500">
      <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
      <span>/</span>
      <span class="text-gray-800 dark:text-gray-200">公告详情</span>
    </div>

    <div
      class="rounded-xl border border-gray-200 bg-white p-5 shadow-sm dark:border-gray-800 dark:bg-gray-900"
    >
      <div v-if="loading" class="py-10 text-center text-gray-400">加载中...</div>

      <div v-else-if="!announcement" class="py-10 text-center text-gray-400">
        公告不存在或不可访问
      </div>

      <template v-else>
        <div class="mb-2 text-2xl font-bold text-gray-900 dark:text-white">
          {{ announcement.title }}
        </div>

        <div class="mb-4 text-xs text-gray-500 dark:text-gray-400">
          <span v-if="announcement.startAt">生效：{{ formatDateTime(announcement.startAt) }}</span>
          <span v-if="announcement.endAt" class="ml-3">
            截止：{{ formatDateTime(announcement.endAt) }}
          </span>
          <span v-if="announcement.updatedAt" class="ml-3">
            更新：{{ formatDateTime(announcement.updatedAt) }}
          </span>
        </div>

        <div
          class="rounded-lg bg-gray-50 p-4 text-sm leading-7 whitespace-pre-wrap text-gray-800 dark:bg-gray-800 dark:text-gray-100"
        >
          {{ announcement.content || '（无内容）' }}
        </div>

        <div class="mt-5 flex justify-end">
          <button
            class="rounded-md border border-gray-300 px-4 py-2 text-sm hover:bg-gray-50 dark:border-gray-600 dark:text-gray-200 dark:hover:bg-gray-800"
            @click="goBack"
          >
            返回
          </button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { announcementApi } from '@/api/announcements'
  import { formatDateTime as _formatDateTime } from '@/utils/formatters'

  const route = useRoute()
  const router = useRouter()

  const loading = ref(false)
  const announcement = ref(null)

  const formatDateTime = value => (value ? _formatDateTime(value) : '')

  const loadDetail = async () => {
    const id = Number(route.params.id)
    if (!id) {
      announcement.value = null
      return
    }

    loading.value = true
    try {
      const data = await announcementApi.getDetail(id)
      announcement.value = data || null
      if (announcement.value) {
        try {
          await announcementApi.markRead(id)
        } catch (_error) {
          // Read receipt failure does not block detail display.
        }
      }
    } catch (_error) {
      announcement.value = null
    } finally {
      loading.value = false
    }
  }

  const goBack = () => {
    if (window.history.length > 1) {
      router.back()
      return
    }
    router.push('/dashboard')
  }

  onMounted(loadDetail)
</script>
