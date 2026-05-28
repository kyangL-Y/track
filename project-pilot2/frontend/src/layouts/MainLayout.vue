<template>
  <div
    id="app"
    class="relative min-h-screen bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100"
  >
    <a
      href="#main-content"
      class="sr-only fixed left-4 top-2 z-[400] rounded-md bg-brandColor px-4 py-2 text-sm font-medium text-white focus:not-sr-only focus:outline-none focus-visible:ring-2 focus-visible:ring-white focus-visible:ring-offset-2 focus-visible:ring-offset-brandColor"
    >
      跳到主要内容
    </a>

    <TopBannerBar />
    <TopAnnouncementBar />
    <Header />
    <AiInsightsBar />
    <MobileNav />

    <div
      ref="appLayout"
      class="group/container relative flex min-h-screen transition-all duration-200"
      :class="isSidebarCollapsed ? 'sidebar-collapsed' : 'sidebar-not-collapsed'"
    >
      <Sidebar />

      <main
        id="main-content"
        tabindex="-1"
        role="main"
        class="flex min-h-[calc(100vh-48px)] w-full flex-1 flex-col pt-12 transition-all duration-200"
        :class="isSidebarCollapsed ? 'lg:pl-[72px]' : 'lg:pl-[220px]'"
      >
        <div class="relative flex flex-1 flex-col px-3 py-2 sm:px-4 sm:py-3">
          <router-view class="flex-1" />
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted, onUnmounted } from 'vue'
  import TopBannerBar from '@/components/global/TopBannerBar.vue'
  import TopAnnouncementBar from '@/components/global/TopAnnouncementBar.vue'
  import Header from '@/components/Header.vue'
  import AiInsightsBar from '@/components/global/AiInsightsBar.vue'
  import Sidebar from '@/components/Sidebar.vue'
  import MobileNav from '@/components/MobileNav.vue'

  const appLayout = ref(null)
  const isSidebarCollapsed = ref(localStorage.getItem('sidebar_collapsed') === 'true')

  function toggleSidebar() {
    isSidebarCollapsed.value = !isSidebarCollapsed.value
    localStorage.setItem('sidebar_collapsed', isSidebarCollapsed.value)
  }

  onMounted(() => {
    window.emitter.on('toggle-sidebar', toggleSidebar)
  })

  onUnmounted(() => {
    window.emitter.off('toggle-sidebar', toggleSidebar)
  })
</script>
