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
          <span class="text-gray-800 dark:text-white">{{ warehouse.name }}</span>
        </div>

        <div class="text-xl font-bold dark:text-white">仓库详情</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <router-link :to="`/settings/warehouses/${warehouseId}/edit`" class="secondary-button">
          编辑仓库
        </router-link>
      </div>
    </div>

    <div v-if="loading" class="flex items-center justify-center py-8">
      <div class="text-gray-500">加载中..</div>
    </div>

    <div v-else class="flex gap-4 max-xl:flex-wrap">
      <!-- Left Panel - Warehouse Info -->
      <div class="flex flex-1 flex-col gap-4">
        <!-- General Information -->
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <h3 class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</h3>
          <div class="flex flex-col gap-3">
            <div
              class="flex items-start justify-between border-b border-gray-200 pb-2 dark:border-gray-800"
            >
              <span class="text-sm text-gray-600 dark:text-gray-400">仓库名称</span>
              <span class="text-sm font-medium dark:text-white">{{ warehouse.name }}</span>
            </div>
            <div
              v-if="warehouse.description"
              class="flex items-start justify-between border-b border-gray-200 pb-2 dark:border-gray-800"
            >
              <span class="text-sm text-gray-600 dark:text-gray-400">描述</span>
              <span class="text-sm font-medium dark:text-white">{{ warehouse.description }}</span>
            </div>
          </div>
        </div>

        <!-- Contact Information -->
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <h3 class="mb-4 text-base font-semibold text-gray-800 dark:text-white">联系信息</h3>
          <div class="flex flex-col gap-3">
            <div
              class="flex items-start justify-between border-b border-gray-200 pb-2 dark:border-gray-800"
            >
              <span class="text-sm text-gray-600 dark:text-gray-400">联系人</span>
              <span class="text-sm font-medium dark:text-white">{{ warehouse.contact_name }}</span>
            </div>
            <div
              class="flex items-start justify-between border-b border-gray-200 pb-2 dark:border-gray-800"
            >
              <span class="text-sm text-gray-600 dark:text-gray-400">邮箱</span>
              <span class="text-sm font-medium dark:text-white">{{ warehouse.contact_email }}</span>
            </div>
            <div
              v-if="warehouse.contact_phone"
              class="flex items-start justify-between border-b border-gray-200 pb-2 dark:border-gray-800"
            >
              <span class="text-sm text-gray-600 dark:text-gray-400">电话</span>
              <span class="text-sm font-medium dark:text-white">{{ warehouse.contact_phone }}</span>
            </div>
            <div
              class="flex items-start justify-between border-b border-gray-200 pb-2 dark:border-gray-800"
            >
              <span class="text-sm text-gray-600 dark:text-gray-400">地址</span>
              <span class="text-sm font-medium dark:text-white">
                {{ warehouse.contact_address }}
              </span>
            </div>
            <div
              v-if="warehouse.city || warehouse.state"
              class="flex items-start justify-between border-b border-gray-200 pb-2 dark:border-gray-800"
            >
              <span class="text-sm text-gray-600 dark:text-gray-400">城市/省份</span>
              <span class="text-sm font-medium dark:text-white">
                {{ warehouse.city }}, {{ warehouse.state }}
              </span>
            </div>
            <div v-if="warehouse.postcode" class="flex items-start justify-between">
              <span class="text-sm text-gray-600 dark:text-gray-400">邮编</span>
              <span class="text-sm font-medium dark:text-white">{{ warehouse.postcode }}</span>
            </div>
          </div>
        </div>

        <!-- Locations -->
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="mb-4 flex items-center justify-between">
            <h3 class="text-base font-semibold text-gray-800 dark:text-white">仓库位置</h3>
            <button class="secondary-button" @click="showLocationModal = true">
              <span class="icon-add"></span>
              添加位置
            </button>
          </div>

          <div v-if="locations.length === 0" class="py-8 text-center text-gray-500">
            暂无位置信息
          </div>

          <div v-else class="overflow-x-auto">
            <table class="w-full">
              <thead class="border-b border-gray-200 dark:border-gray-800">
                <tr>
                  <th
                    class="px-4 py-3 text-left text-sm font-medium text-gray-600 dark:text-gray-400"
                  >
                    位置名称
                  </th>
                  <th
                    class="px-4 py-3 text-left text-sm font-medium text-gray-600 dark:text-gray-400"
                  >
                    操作
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="location in locations"
                  :key="location.id"
                  class="border-b border-gray-200 hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950"
                >
                  <td class="px-4 py-3 dark:text-white">{{ location.name }}</td>
                  <td class="px-4 py-3">
                    <button
                      class="text-red-500 hover:text-red-700"
                      @click="deleteLocation(location.id)"
                    >
                      删除
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <!-- Add Location Modal -->
    <Modal v-if="showLocationModal" @close="showLocationModal = false">
      <template #header>
        <h3 class="text-lg font-bold text-gray-800 dark:text-white">添加位置</h3>
      </template>
      <template #content>
        <div>
          <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
            位置名称
            <span class="text-red-600">*</span>
          </label>
          <input
            v-model="locationForm.name"
            type="text"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            placeholder="例如：A区01"
          />
        </div>
      </template>
      <template #footer>
        <button class="primary-button" :disabled="isProcessing" @click="addLocation">
          {{ isProcessing ? '保存中..' : '保存' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRoute } from 'vue-router'
  import Modal from '@/components/Modal.vue'
  import {
    getWarehouse,
    getLocations,
    createLocation,
    deleteLocation as deleteLocationApi,
  } from '@/api/settings'

  const route = useRoute()
  const warehouseId = route.params.id

  const loading = ref(true)
  const isProcessing = ref(false)
  const showLocationModal = ref(false)

  const warehouse = ref({
    id: null,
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

  const locations = ref([])

  const locationForm = ref({
    name: '',
  })

  const loadWarehouse = async () => {
    loading.value = true
    try {
      const response = await getWarehouse(warehouseId)
      warehouse.value = response
    } catch (error) {
      console.error('加载仓库失败:', error)
      window.$toast.error(error.response?.data?.message || '加载仓库失败')
    } finally {
      loading.value = false
    }
  }

  const loadLocations = async () => {
    try {
      const response = await getLocations({ warehouse_id: warehouseId })
      locations.value = response
    } catch (error) {
      console.error('加载位置失败:', error)
      window.$toast.error(error.response?.data?.message || '加载位置失败')
    }
  }

  const addLocation = async () => {
    if (!locationForm.value.name) {
      window.$toast.error('请输入位置名称')
      return
    }

    isProcessing.value = true
    try {
      await createLocation({
        warehouse_id: warehouseId,
        name: locationForm.value.name,
      })
      window.$toast.success('添加成功')
      showLocationModal.value = false
      locationForm.value.name = ''
      await loadLocations()
    } catch (error) {
      console.error('添加失败:', error)
      window.$toast.error(error.response?.data?.message || '添加失败')
    } finally {
      isProcessing.value = false
    }
  }

  const deleteLocation = async locationId => {
    if (!confirm('确定要删除这个位置吗？')) {
      return
    }

    try {
      await deleteLocationApi(locationId)
      window.$toast.success('删除成功')
      await loadLocations()
    } catch (error) {
      console.error('删除失败:', error)
      window.$toast.error(error.response?.data?.message || '删除失败')
    }
  }

  onMounted(() => {
    loadWarehouse()
    loadLocations()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 disabled:opacity-50;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 dark:border-gray-800 dark:bg-gray-900 dark:text-white dark:hover:bg-gray-800;
  }
</style>
