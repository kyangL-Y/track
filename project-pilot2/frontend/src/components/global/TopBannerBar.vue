<template>
  <div v-if="banners.length" class="top-banner-bar">
    <div
      v-for="banner in banners"
      :key="banner.id"
      class="flex items-center justify-between px-4 py-2 text-sm"
      :class="levelBg(banner.level)"
    >
      <div class="flex flex-1 items-center gap-2">
        <span class="font-medium">{{ banner.title }}</span>
        <span v-if="banner.message">— {{ banner.message }}</span>
      </div>
      <button
        v-if="banner.closable"
        class="ml-3 rounded p-0.5 opacity-70 hover:opacity-100"
        @click="dismiss(banner)"
      >
        <span class="fa fa-times text-xs"></span>
      </button>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { bannerApi } from '@/api/banners'

  const banners = ref([])

  const levelBg = level =>
    ({
      INFO: 'bg-blue-50 text-blue-800 dark:bg-blue-900/40 dark:text-blue-200',
      WARNING: 'bg-amber-50 text-amber-800 dark:bg-amber-900/40 dark:text-amber-200',
      ERROR: 'bg-red-50 text-red-800 dark:bg-red-900/40 dark:text-red-200',
      SUCCESS: 'bg-green-50 text-green-800 dark:bg-green-900/40 dark:text-green-200',
    })[level] ?? 'bg-blue-50 text-blue-800 dark:bg-blue-900/40 dark:text-blue-200'

  const loadBanners = async () => {
    try {
      const res = await bannerApi.getActive()
      banners.value = Array.isArray(res) ? res : []
    } catch (_) {
      // silent
    }
  }

  const dismiss = async banner => {
    try {
      await bannerApi.dismiss(banner.id)
      banners.value = banners.value.filter(b => b.id !== banner.id)
    } catch (_) {
      // silent
    }
  }

  onMounted(loadBanners)
</script>
