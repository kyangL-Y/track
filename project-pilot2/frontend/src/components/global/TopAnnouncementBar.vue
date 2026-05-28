<template>
  <div
    v-if="announcements.length"
    class="border-b border-gray-200 bg-amber-50 dark:border-gray-800 dark:bg-amber-900/20"
  >
    <div class="mx-auto flex w-full max-w-[1440px] items-center gap-2 px-4 py-1.5 text-sm">
      <span class="shrink-0 text-amber-700 dark:text-amber-300">
        <i class="fa fa-bullhorn mr-1"></i>
        公告
      </span>

      <div class="flex min-w-0 flex-1 flex-wrap items-center gap-2">
        <button
          v-for="item in announcements"
          :key="item.id"
          class="max-w-full truncate rounded bg-white/80 px-2 py-0.5 text-left text-amber-800 hover:bg-white dark:bg-amber-900/30 dark:text-amber-200 dark:hover:bg-amber-900/50"
          :title="item.title"
          @click="goDetail(item.id)"
        >
          {{ item.title }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRouter } from 'vue-router'
  import { announcementApi } from '@/api/announcements'

  const router = useRouter()
  const announcements = ref([])

  const loadAnnouncements = async () => {
    try {
      const data = await announcementApi.getActive()
      announcements.value = Array.isArray(data) ? data.slice(0, 5) : []
    } catch (_error) {
      announcements.value = []
    }
  }

  const goDetail = id => {
    router.push(`/announcements/${id}`)
  }

  onMounted(loadAnnouncements)
</script>
