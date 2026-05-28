<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <nav aria-label="面包屑导航">
          <ol class="flex items-center gap-1 text-gray-500">
            <li>
              <router-link to="/dashboard" class="breadcrumb-link">总览</router-link>
            </li>
            <li aria-hidden="true" class="text-gray-400">/</li>
            <li>
              <router-link to="/settings" class="breadcrumb-link">设置</router-link>
            </li>
            <li aria-hidden="true" class="text-gray-400">/</li>
            <li aria-current="page" class="text-gray-800 dark:text-white">标签管理</li>
          </ol>
        </nav>

        <div class="text-xl font-bold dark:text-white">标签管理</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button
          class="primary-button"
          data-tour="admin-tags-add"
          @click="router.push('/settings/tags/create')"
        >
          添加标签
        </button>
      </div>
    </div>

    <DataGrid ref="datagridRef" :src="apiUrl" />
  </div>
</template>

<script setup>
  import { ref } from 'vue'
  import { useRouter } from 'vue-router'
  import DataGrid from '@/components/DataGrid/index.vue'

  const router = useRouter()
  const datagridRef = ref(null)
  const apiUrl = '/tags'
</script>

<style scoped>
  .breadcrumb-link {
    @apply inline-flex min-h-[44px] items-center rounded px-2 transition-colors duration-200 hover:text-brandColor focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .primary-button {
    @apply inline-flex min-h-[44px] items-center justify-center gap-x-1.5 whitespace-nowrap rounded-md bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm transition-all duration-200 hover:bg-indigo-700 hover:shadow-md focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }
</style>
