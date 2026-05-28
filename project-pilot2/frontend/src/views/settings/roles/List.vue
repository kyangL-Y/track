<template>
  <div class="flex flex-col gap-3 md:gap-4">
    <div
      class="flex flex-col gap-3 rounded-lg border border-gray-200 bg-white px-4 py-3 sm:flex-row sm:items-center sm:justify-between md:px-5 dark:border-gray-800 dark:bg-gray-900"
    >
      <div class="min-w-0 flex flex-col gap-1.5">
        <nav aria-label="面包屑导航">
          <ol class="flex flex-wrap items-center gap-1.5 text-xs text-gray-500 dark:text-gray-400">
            <li>
              <router-link to="/dashboard" class="breadcrumb-link">总览</router-link>
            </li>
            <li aria-hidden="true">/</li>
            <li>
              <router-link to="/settings" class="breadcrumb-link">设置</router-link>
            </li>
            <li aria-hidden="true">/</li>
            <li aria-current="page" class="font-medium text-gray-700 dark:text-gray-200">
              角色管理
            </li>
          </ol>
        </nav>

        <div class="text-lg font-semibold leading-6 text-gray-900 dark:text-white">角色管理</div>
      </div>

      <div class="flex shrink-0 items-center gap-2 self-start sm:self-auto">
        <button
          class="primary-button"
          data-tour="admin-roles-add"
          @click="router.push('/settings/roles/create')"
        >
          添加角色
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
  const apiUrl = '/roles'
</script>

<style scoped>
  .breadcrumb-link {
    @apply inline-flex min-h-[44px] items-center rounded px-1.5 transition-colors duration-200 hover:text-brandColor focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .primary-button {
    @apply inline-flex h-11 items-center justify-center whitespace-nowrap rounded-md bg-brandColor px-3.5 text-sm font-medium text-white shadow-sm transition-colors hover:bg-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }
</style>
