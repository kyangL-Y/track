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
          <span class="text-gray-800 dark:text-white">编辑导入任务</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑导入任务</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" @click="handleSubmit">保存</button>
      </div>
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center py-12">
      <div class="text-gray-500">加载中..</div>
    </div>

    <!-- Form Content -->
    <div v-else class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left Column -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>

          <!-- Type -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              导入类型
              <span class="text-red-600">*</span>
            </label>
            <select
              v-model="formData.type"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            >
              <option value="">选择导入类型</option>
              <option value="persons">联系人</option>
              <option value="leads">线索</option>
              <option value="products">产品</option>
              <option value="organizations">组织</option>
            </select>
            <a
              v-if="formData.type"
              :href="`/data-transfer/imports/download-sample/${formData.type}`"
              target="_blank"
              class="mt-1 inline-block cursor-pointer text-sm text-brandColor transition-all hover:underline"
            >
              下载示例文件
            </a>
          </div>

          <!-- File Upload -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              上传文件
            </label>
            <input
              type="file"
              accept=".csv"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              @change="handleFileChange"
            />
            <a
              v-if="formData.existingFileName"
              :href="`/data-transfer/imports/${importId}/download`"
              target="_blank"
              class="mt-1 inline-block cursor-pointer text-sm text-brandColor transition-all hover:underline"
            >
              {{ formData.existingFileName }}
            </a>
          </div>
        </div>
      </div>

      <!-- Right Column - Settings -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <Accordion :is-open="true">
          <template #header>
            <p class="p-2.5 text-base font-semibold text-gray-800 dark:text-white">导入设置</p>
          </template>
          <template #content>
            <!-- Action -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                操作类型
                <span class="text-red-600">*</span>
              </label>
              <select
                v-model="formData.action"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              >
                <option value="append">创建/更新</option>
                <option value="delete">删除</option>
              </select>
            </div>

            <!-- Validation Strategy -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                验证策略
                <span class="text-red-600">*</span>
              </label>
              <select
                v-model="formData.validationStrategy"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              >
                <option value="stop-on-errors">遇到错误时停止</option>
                <option value="skip-errors">跳过错误继续</option>
              </select>
            </div>

            <!-- Allowed Errors -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                允许的错误数
                <span class="text-red-600">*</span>
              </label>
              <input
                v-model.number="formData.allowedErrors"
                type="number"
                min="0"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
            </div>

            <!-- Field Separator -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                字段分隔符
                <span class="text-red-600">*</span>
              </label>
              <input
                v-model="formData.fieldSeparator"
                type="text"
                maxlength="1"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
            </div>

            <!-- Process In Queue -->
            <div class="mb-0 flex items-center justify-between">
              <label class="text-xs font-medium text-gray-800 dark:text-white">队列处理</label>
              <input
                v-model="formData.processInQueue"
                type="checkbox"
                class="h-4 w-4 rounded border-gray-300 text-brandColor focus:ring-brandColor"
              />
            </div>
          </template>
        </Accordion>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import Accordion from '@/components/Accordion.vue'
  import { getImport, updateImport } from '@/api/settings'

  const router = useRouter()
  const route = useRoute()

  const loading = ref(true)
  const importId = route.params.id

  const formData = ref({
    type: '',
    file: null,
    existingFileName: '',
    action: 'append',
    validationStrategy: 'stop-on-errors',
    allowedErrors: 10,
    fieldSeparator: ',',
    processInQueue: false,
  })

  const loadImport = async () => {
    loading.value = true
    try {
      const data = await getImport(importId)

      formData.value = {
        type: data.type,
        file: null,
        existingFileName: data.file_name || '',
        action: data.action,
        validationStrategy: data.validation_strategy,
        allowedErrors: data.allowed_errors,
        fieldSeparator: data.field_separator,
        processInQueue: data.process_in_queue,
      }
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error(error.response?.data?.message || '加载导入任务失败')
    } finally {
      loading.value = false
    }
  }

  const handleFileChange = event => {
    const file = event.target.files[0]
    if (file) {
      formData.value.file = file
    }
  }

  const handleSubmit = async () => {
    if (!formData.value.type) {
      window.$toast.error('请填写所有必填字段')
      return
    }

    try {
      const formDataToSend = new FormData()
      formDataToSend.append('type', formData.value.type)
      if (formData.value.file) {
        formDataToSend.append('file', formData.value.file)
      }
      formDataToSend.append('action', formData.value.action)
      formDataToSend.append('validation_strategy', formData.value.validationStrategy)
      formDataToSend.append('allowed_errors', formData.value.allowedErrors)
      formDataToSend.append('field_separator', formData.value.fieldSeparator)
      formDataToSend.append('process_in_queue', formData.value.processInQueue ? '1' : '0')

      await updateImport(importId, formDataToSend, {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      })

      window.$toast.success('导入任务更新成功')
      router.push('/settings/data-transfer/imports')
    } catch (error) {
      console.error('更新失败:', error)
      window.$toast.error(error.response?.data?.message || '导入任务更新失败')
    }
  }

  onMounted(() => {
    loadImport()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700;
  }

  .box-shadow {
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
  }
</style>
