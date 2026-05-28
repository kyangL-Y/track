<template>
  <div class="flex flex-col gap-3">
    <!-- 页面头部 -->
    <div class="flex items-center justify-between gap-3">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">产品管理</h1>

      <div class="flex items-center gap-3">
        <button
          class="secondary-button h-8 rounded-md px-2.5 text-xs"
          :disabled="exporting"
          @click="handleExport"
        >
          <span class="icon-download text-base"></span>
          {{ exporting ? '导出中...' : '导出' }}
        </button>
        <router-link
          to="/products/create"
          class="primary-button h-8 rounded-md px-2.5 text-xs"
          data-tour="products-create"
        >
          <span class="icon-add text-base"></span>
          创建产品
        </router-link>
      </div>
    </div>

    <!-- DataGrid -->
    <DataGrid
      ref="datagridRef"
      :src="apiUrl"
      :workspace-style="false"
      class="rounded-2xl overflow-hidden shadow-sm"
    />
  </div>
</template>

<script setup>
  import { ref } from 'vue'
  import DataGrid from '@/components/DataGrid/index.vue'
  import { exportProducts } from '@/api/product'

  const datagridRef = ref(null)
  const apiUrl = '/products'
  const exporting = ref(false)

  const handleExport = async () => {
    exporting.value = true
    try {
      const response = await exportProducts()

      const blob = new Blob([response], {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
      })
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.setAttribute('download', `products_${new Date().toISOString().slice(0, 10)}.xlsx`)
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)

      window.$toast.success('导出成功')
    } catch (error) {
      console.error('导出失败:', error)
      window.$toast.error('导出失败')
    } finally {
      exporting.value = false
    }
  }
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-2 rounded-xl bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-2 rounded-xl border border-gray-200 bg-white px-4 py-2 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 disabled:opacity-50 disabled:cursor-not-allowed dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700;
  }
</style>
