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
          <router-link to="/settings/webhooks" class="hover:text-brandColor">Webhook</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑 Webhook</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑 Webhook</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" @click="handleSubmit">保存</button>
      </div>
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center py-12">
      <div class="text-gray-500">加载中...</div>
    </div>

    <!-- Form Content -->
    <div v-else class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left Column -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">Webhook 配置</p>

          <!-- Name -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              名称
              <span class="text-red-600">*</span>
            </label>
            <input
              v-model="formData.name"
              type="text"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              placeholder="输入 Webhook 名称"
            />
          </div>

          <!-- Description -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              描述
            </label>
            <textarea
              v-model="formData.description"
              rows="3"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              placeholder="输入 Webhook 描述"
            ></textarea>
          </div>

          <!-- Entity Type -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              实体类型
              <span class="text-red-600">*</span>
            </label>
            <select
              v-model="formData.entityType"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            >
              <option value="">选择实体类型</option>
              <option value="leads">线索</option>
              <option value="persons">联系人</option>
              <option value="organizations">组织</option>
              <option value="products">产品</option>
              <option value="quotes">报价</option>
              <option value="activities">活动</option>
            </select>
          </div>

          <!-- Method -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              HTTP 方法
              <span class="text-red-600">*</span>
            </label>
            <select
              v-model="formData.method"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            >
              <option value="GET">GET</option>
              <option value="POST">POST</option>
              <option value="PUT">PUT</option>
              <option value="PATCH">PATCH</option>
              <option value="DELETE">DELETE</option>
            </select>
          </div>

          <!-- Endpoint URL -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              端点 URL
              <span class="text-red-600">*</span>
            </label>
            <input
              v-model="formData.endPoint"
              type="url"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              placeholder="https://api.example.com/webhook"
            />
          </div>

          <!-- Headers -->
          <div class="mb-4">
            <div class="mb-2 flex items-center justify-between">
              <label class="text-xs font-medium text-gray-800 dark:text-white">请求头</label>
              <button class="secondary-button text-xs" @click="addHeader">添加请求头</button>
            </div>
            <div v-for="(header, index) in formData.headers" :key="index" class="mb-2 flex gap-2">
              <input
                v-model="header.key"
                type="text"
                placeholder="Key"
                class="w-1/2 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
              <input
                v-model="header.value"
                type="text"
                placeholder="Value"
                class="w-1/2 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
              <button class="text-red-600 hover:text-red-800" @click="removeHeader(index)">
                <span class="icon-delete text-xl"></span>
              </button>
            </div>
          </div>

          <!-- Query Parameters -->
          <div class="mb-4">
            <div class="mb-2 flex items-center justify-between">
              <label class="text-xs font-medium text-gray-800 dark:text-white">查询参数</label>
              <button class="secondary-button text-xs" @click="addQueryParam">添加参数</button>
            </div>
            <div
              v-for="(param, index) in formData.queryParams"
              :key="index"
              class="mb-2 flex gap-2"
            >
              <input
                v-model="param.key"
                type="text"
                placeholder="Key"
                class="w-1/2 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
              <input
                v-model="param.value"
                type="text"
                placeholder="Value"
                class="w-1/2 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
              <button class="text-red-600 hover:text-red-800" @click="removeQueryParam(index)">
                <span class="icon-delete text-xl"></span>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Column -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <!-- Payload Configuration -->
        <Accordion :is-open="true">
          <template #header>
            <p class="p-2.5 text-base font-semibold text-gray-800 dark:text-white">负载配置</p>
          </template>
          <template #content>
            <!-- Payload Type -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                负载类型
                <span class="text-red-600">*</span>
              </label>
              <select
                v-model="formData.payloadType"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              >
                <option value="default">默认</option>
                <option value="custom">自定义</option>
              </select>
            </div>

            <!-- Raw Payload Type -->
            <div v-if="formData.payloadType === 'custom'" class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                原始负载类型
              </label>
              <select
                v-model="formData.rawPayloadType"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              >
                <option value="json">JSON</option>
                <option value="xml">XML</option>
                <option value="form">Form Data</option>
              </select>
            </div>

            <!-- Custom Payload -->
            <div v-if="formData.payloadType === 'custom'" class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                自定义负载
              </label>
              <textarea
                v-model="formData.payload"
                rows="8"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm font-mono dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                placeholder='{"key": "value"}'
              ></textarea>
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
  import { getWebhook, updateWebhook } from '@/api/settings'

  const router = useRouter()
  const route = useRoute()

  const loading = ref(true)
  const webhookId = route.params.id

  const formData = ref({
    name: '',
    description: '',
    entityType: '',
    method: 'POST',
    endPoint: '',
    headers: [],
    queryParams: [],
    payloadType: 'default',
    rawPayloadType: 'json',
    payload: '',
  })

  const loadWebhook = async () => {
    loading.value = true
    try {
      const data = await getWebhook(webhookId)

      formData.value = {
        name: data.name,
        description: data.description || '',
        entityType: data.entity_type,
        method: data.method,
        endPoint: data.end_point,
        headers: data.headers || [],
        queryParams: data.query_params || [],
        payloadType: data.payload_type,
        rawPayloadType: data.raw_payload_type,
        payload: data.payload || '',
      }
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error(error.response?.data?.message || '加载 Webhook 失败')
    } finally {
      loading.value = false
    }
  }

  const addHeader = () => {
    formData.value.headers.push({ key: '', value: '' })
  }

  const removeHeader = index => {
    formData.value.headers.splice(index, 1)
  }

  const addQueryParam = () => {
    formData.value.queryParams.push({ key: '', value: '' })
  }

  const removeQueryParam = index => {
    formData.value.queryParams.splice(index, 1)
  }

  const handleSubmit = async () => {
    // 验证必填字段
    if (
      !formData.value.name ||
      !formData.value.entityType ||
      !formData.value.method ||
      !formData.value.endPoint
    ) {
      window.$toast.error('请填写所有必填字段')
      return
    }

    try {
      await updateWebhook(webhookId, formData.value)
      window.$toast.success('Webhook 更新成功')
      router.push('/settings/webhooks')
    } catch (error) {
      console.error('更新失败:', error)
      window.$toast.error(error.response?.data?.message || '更新失败')
    }
  }

  onMounted(() => {
    loadWebhook()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-2 py-1 text-xs font-semibold text-gray-700 shadow-sm hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700;
  }

  .box-shadow {
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
  }
</style>
