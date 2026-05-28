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
              用户管理
            </li>
          </ol>
        </nav>

        <div class="text-lg font-semibold leading-6 text-gray-900 dark:text-white">用户管理</div>
      </div>

      <div class="flex shrink-0 items-center gap-2 self-start sm:self-auto">
        <router-link to="/settings/users/create" class="primary-button" data-tour="admin-users-add">
          添加用户
        </router-link>
      </div>
    </div>

    <DataGrid
      ref="datagridRef"
      :src="apiUrl"
      :request-params="requestParams"
      @batch-action="handleBatchAction"
    />
  </div>
</template>

<script setup>
  import { ref } from 'vue'
  import DataGrid from '@/components/DataGrid/index.vue'
  import { batchDeleteUsers } from '@/api/user'

  const datagridRef = ref(null)
  const apiUrl = '/users'
  const requestParams = {
    size: 1000,
  }

  async function handleBatchAction({ action, ids }) {
    if (action !== 'delete') return

    if (!Array.isArray(ids) || ids.length === 0) {
      window.$toast?.warning?.('请先选择要删除的用户')
      return
    }

    if (!window.confirm(`确定要删除选中的 ${ids.length} 个用户吗？此操作不可撤销。`)) {
      return
    }

    try {
      await batchDeleteUsers(ids)
      datagridRef.value?.clearSelection?.()
      await datagridRef.value?.refresh?.()
      window.$toast?.success?.(`成功删除 ${ids.length} 个用户`)
    } catch (error) {
      console.error('批量删除用户失败:', error)
      window.$toast?.error?.(error?.message || '批量删除失败')
    }
  }
</script>

<style scoped>
  .breadcrumb-link {
    @apply inline-flex min-h-[44px] items-center rounded px-1.5 transition-colors duration-200 hover:text-brandColor focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .primary-button {
    @apply inline-flex h-11 items-center justify-center whitespace-nowrap rounded-md bg-brandColor px-3.5 text-sm font-medium text-white shadow-sm transition-colors hover:bg-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }
</style>
