<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/settings" class="hover:text-brandColor">设置</router-link>
          <span>/</span>
          <router-link to="/settings/warehouses" class="hover:text-brandColor">
            仓库管理
          </router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑仓库</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑仓库</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="isProcessing" @click="handleSubmit">
          {{ isProcessing ? '保存中...' : '保存' }}
        </button>
      </div>
    </div>

    <div v-if="loading" class="flex items-center justify-center py-8">
      <div class="text-gray-500">加载中...</div>
    </div>

    <div v-else class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left Panel -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">联系信息</p>

          <div class="flex flex-col gap-4">
            <div>
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                联系人
                <span class="text-red-600">*</span>
              </label>
              <input
                v-model="formData.contact_name"
                type="text"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                placeholder="输入联系人姓名"
              />
            </div>

            <div>
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                邮箱
                <span class="text-red-600">*</span>
              </label>
              <input
                v-model="formData.contact_email"
                type="email"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                placeholder="输入邮箱地址"
              />
            </div>

            <div>
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                联系电话
              </label>
              <input
                v-model="formData.contact_phone"
                type="text"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                placeholder="输入联系电话"
              />
            </div>

            <div>
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                地址
                <span class="text-red-600">*</span>
              </label>
              <textarea
                v-model="formData.contact_address"
                rows="3"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                placeholder="输入详细地址"
              ></textarea>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  国家
                </label>
                <input
                  v-model="formData.country"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入国家"
                />
              </div>

              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  省/州
                </label>
                <input
                  v-model="formData.state"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入省/州"
                />
              </div>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  城市
                </label>
                <input
                  v-model="formData.city"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入城市"
                />
              </div>

              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  邮编
                </label>
                <input
                  v-model="formData.postcode"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入邮编"
                />
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Panel -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <Accordion>
          <template #header>
            <p class="text-base font-semibold text-gray-800 dark:text-white">基本信息</p>
          </template>
          <template #content>
            <div class="flex flex-col gap-4">
              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  仓库名称
                  <span class="text-red-600">*</span>
                </label>
                <input
                  v-model="formData.name"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入仓库名称"
                />
              </div>

              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  描述
                </label>
                <textarea
                  v-model="formData.description"
                  rows="4"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入仓库描述"
                ></textarea>
              </div>
            </div>
          </template>
        </Accordion>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import Accordion from '@/components/Accordion.vue'
  import { getWarehouse, updateWarehouse } from '@/api/settings'
  import { showApiError } from '@/utils/formatters'

  const route = useRoute()
  const router = useRouter()
  const warehouseId = route.params.id

  const loading = ref(true)
  const isProcessing = ref(false)

  const formData = ref({
    name: '',
    description: '',
    contact_name: '',
    contact_email: '',
    contact_phone: '',
    contact_address: '',
    country: '',
    state: '',
    city: '',
    postcode: '',
  })

  const loadWarehouse = async () => {
    loading.value = true
    try {
      const response = await getWarehouse(warehouseId)
      formData.value = response
    } catch (error) {
      showApiError(error, '加载仓库失败')
    } finally {
      loading.value = false
    }
  }

  const handleSubmit = async () => {
    if (
      !formData.value.name ||
      !formData.value.contact_name ||
      !formData.value.contact_email ||
      !formData.value.contact_address
    ) {
      window.$toast.error('请填写所有必填字段')
      return
    }

    isProcessing.value = true
    try {
      await updateWarehouse(warehouseId, formData.value)
      window.$toast.success('更新成功')
      router.push('/settings/warehouses')
    } catch (error) {
      showApiError(error, '更新失败')
    } finally {
      isProcessing.value = false
    }
  }

  onMounted(() => {
    loadWarehouse()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 disabled:opacity-50;
  }
</style>
