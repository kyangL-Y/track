<template>
  <div class="flex flex-col gap-4">
    <!-- Header -->
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/settings" class="hover:text-brandColor">设置</router-link>
          <span>/</span>
          <router-link to="/settings/data-transfer/imports" class="hover:text-brandColor">
            数据导入
          </router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">导入进度</span>
        </div>

        <div class="text-xl font-bold dark:text-white">导入进度</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <router-link to="/settings/data-transfer/imports" class="secondary-button">
          返回列表
        </router-link>
        <button
          v-if="importData.state === 'pending' || importData.state === 'validated'"
          class="primary-button"
          @click="startImport"
        >
          开始导入
        </button>
      </div>
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center py-12">
      <div class="text-gray-500">加载中...</div>
    </div>

    <!-- Import Progress -->
    <div v-else class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left Column -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <!-- Progress Card -->
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">导入状态</p>

          <!-- State Badge -->
          <div class="mb-4">
            <span
              :class="getStateBadgeClass(importData.state)"
              class="inline-flex items-center rounded-full px-3 py-1 text-sm font-medium"
            >
              {{ getStateLabel(importData.state) }}
            </span>
          </div>

          <!-- Progress Bar -->
          <div v-if="isProcessing" class="mb-4">
            <div class="mb-2 flex items-center justify-between text-sm">
              <span class="text-gray-600 dark:text-gray-400">进度</span>
              <span class="font-medium text-gray-800 dark:text-white">
                {{ progressPercentage }}%
              </span>
            </div>
            <div class="h-2 w-full overflow-hidden rounded-full bg-gray-200 dark:bg-gray-700">
              <div
                class="h-full bg-brandColor transition-all duration-300"
                :style="{ width: progressPercentage + '%' }"
              ></div>
            </div>
          </div>

          <!-- Statistics -->
          <div class="grid grid-cols-2 gap-4 md:grid-cols-4">
            <div class="rounded-lg border border-gray-200 p-3 dark:border-gray-700">
              <div class="text-2xl font-bold text-gray-800 dark:text-white">
                {{ importData.processedRows || 0 }}
              </div>
              <div class="text-xs text-gray-500">已处理行数</div>
            </div>
            <div class="rounded-lg border border-gray-200 p-3 dark:border-gray-700">
              <div class="text-2xl font-bold text-green-600">
                {{ importData.stats?.created || 0 }}
              </div>
              <div class="text-xs text-gray-500">已创建</div>
            </div>
            <div class="rounded-lg border border-gray-200 p-3 dark:border-gray-700">
              <div class="text-2xl font-bold text-indigo-600">
                {{ importData.stats?.updated || 0 }}
              </div>
              <div class="text-xs text-gray-500">已更新</div>
            </div>
            <div class="rounded-lg border border-gray-200 p-3 dark:border-gray-700">
              <div class="text-2xl font-bold text-red-600">
                {{ importData.stats?.errors || 0 }}
              </div>
              <div class="text-xs text-gray-500">错误</div>
            </div>
          </div>
        </div>

        <!-- Errors Card -->
        <div
          v-if="importData.errors && importData.errors.length > 0"
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">错误信息</p>
          <div class="space-y-2">
            <div
              v-for="(error, index) in importData.errors"
              :key="index"
              class="rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-800 dark:border-red-800 dark:bg-red-900/20 dark:text-red-400"
            >
              <div class="font-medium">行 {{ error.row }}</div>
              <div>{{ error.message }}</div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Column -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <!-- Import Info -->
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">导入信息</p>
          <div class="space-y-3 text-sm">
            <div>
              <div class="text-gray-500">导入类型</div>
              <div class="font-medium text-gray-800 dark:text-white">
                {{ getTypeLabel(importData.type) }}
              </div>
            </div>
            <div>
              <div class="text-gray-500">文件名</div>
              <div class="font-medium text-gray-800 dark:text-white">{{ importData.fileName }}</div>
            </div>
            <div>
              <div class="text-gray-500">操作</div>
              <div class="font-medium text-gray-800 dark:text-white">
                {{ getActionLabel(importData.action) }}
              </div>
            </div>
            <div>
              <div class="text-gray-500">验证策略</div>
              <div class="font-medium text-gray-800 dark:text-white">
                {{ getValidationStrategyLabel(importData.validationStrategy) }}
              </div>
            </div>
            <div>
              <div class="text-gray-500">创建时间</div>
              <div class="font-medium text-gray-800 dark:text-white">
                {{ importData.createdAt }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, onUnmounted } from 'vue'
  import { useRoute } from 'vue-router'
  import { getImportStatus, startImport as startImportApi } from '@/api/settings'

  const route = useRoute()
  const loading = ref(true)
  const importId = route.params.id
  let pollingInterval = null

  const importData = ref({
    id: null,
    type: '',
    state: 'pending',
    fileName: '',
    action: 'append',
    validationStrategy: 'stop-on-errors',
    processedRows: 0,
    totalRows: 0,
    stats: {
      created: 0,
      updated: 0,
      deleted: 0,
      errors: 0,
    },
    errors: [],
    createdAt: '',
  })

  const isProcessing = computed(() => {
    return ['validating', 'processing', 'linking', 'indexing'].includes(importData.value.state)
  })

  const progressPercentage = computed(() => {
    if (!importData.value.totalRows) return 0
    return Math.round((importData.value.processedRows / importData.value.totalRows) * 100)
  })

  const getStateBadgeClass = state => {
    const classes = {
      pending: 'bg-gray-100 text-gray-800 dark:bg-gray-800 dark:text-gray-300',
      validating: 'bg-indigo-100 text-indigo-800 dark:bg-indigo-900/20 dark:text-indigo-400',
      validated: 'bg-green-100 text-green-800 dark:bg-green-900/20 dark:text-green-400',
      processing: 'bg-yellow-100 text-yellow-800 dark:bg-yellow-900/20 dark:text-yellow-400',
      linking: 'bg-amber-100 text-amber-800 dark:bg-amber-900/20 dark:text-amber-400',
      indexing: 'bg-indigo-100 text-indigo-800 dark:bg-indigo-900/20 dark:text-indigo-400',
      completed: 'bg-green-100 text-green-800 dark:bg-green-900/20 dark:text-green-400',
      failed: 'bg-red-100 text-red-800 dark:bg-red-900/20 dark:text-red-400',
    }
    return classes[state] || classes.pending
  }

  const getStateLabel = state => {
    const labels = {
      pending: '等待中',
      validating: '验证中',
      validated: '验证完成',
      processing: '处理中',
      linking: '关联中',
      indexing: '索引中',
      completed: '已完成',
      failed: '失败',
    }
    return labels[state] || state
  }

  const getTypeLabel = type => {
    const labels = {
      persons: '联系人',
      leads: '线索',
      products: '产品',
      organizations: '组织',
    }
    return labels[type] || type
  }

  const getActionLabel = action => {
    return action === 'append' ? '创建/更新' : '删除'
  }

  const getValidationStrategyLabel = strategy => {
    return strategy === 'stop-on-errors' ? '遇到错误时停止' : '跳过错误继续'
  }

  const loadImportData = async () => {
    try {
      const data = await getImportStatus(importId)
      importData.value = {
        id: data.id,
        type: data.type,
        state: data.state,
        fileName: data.file_name,
        action: data.action,
        validationStrategy: data.validation_strategy,
        processedRows: data.processed_rows || 0,
        totalRows: data.total_rows || 0,
        stats: data.stats || { created: 0, updated: 0, deleted: 0, errors: 0 },
        errors: data.errors || [],
        createdAt: data.created_at,
      }
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error(error.response?.data?.message || '加载导入状态失败')
    }
  }

  const startImport = async () => {
    try {
      await startImportApi(importId)
      window.$toast.success('导入任务已启动')
      await loadImportData()
      startPolling()
    } catch (error) {
      console.error('启动导入失败:', error)
      window.$toast.error(error.response?.data?.message || '启动导入失败')
    }
  }

  const startPolling = () => {
    if (pollingInterval) return

    pollingInterval = setInterval(async () => {
      await loadImportData()

      // 如果导入完成或失败，停止轮询
      if (['completed', 'failed'].includes(importData.value.state)) {
        stopPolling()
      }
    }, 2000) // 每2秒轮询一次
  }

  const stopPolling = () => {
    if (pollingInterval) {
      clearInterval(pollingInterval)
      pollingInterval = null
    }
  }

  onMounted(async () => {
    loading.value = true
    await loadImportData()
    loading.value = false

    // 如果正在处理中，开始轮询
    if (isProcessing.value) {
      startPolling()
    }
  })

  onUnmounted(() => {
    stopPolling()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700;
  }

  .box-shadow {
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
  }
</style>
