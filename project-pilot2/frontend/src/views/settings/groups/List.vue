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
            <li aria-current="page" class="text-gray-800 dark:text-white">用户分组</li>
          </ol>
        </nav>

        <div class="text-xl font-bold dark:text-white">用户分组管理</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" @click="openCreateModal">创建分组</button>
      </div>
    </div>

    <DataGrid ref="datagridRef" :src="apiUrl" @edit="handleEdit" />

    <!-- Create/Edit Modal -->
    <Modal v-if="showModal" @close="closeModal">
      <template #header>
        <h3 class="text-lg font-bold text-gray-800 dark:text-white">
          {{ isEditing ? '编辑分组' : '创建分组' }}
        </h3>
      </template>
      <template #content>
        <div class="mb-4">
          <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
            名称
            <span class="text-red-600">*</span>
          </label>
          <input
            v-model="formData.name"
            type="text"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            placeholder="输入分组名称"
          />
        </div>
        <div class="mb-4">
          <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
            描述
            <span class="text-red-600">*</span>
          </label>
          <textarea
            v-model="formData.description"
            rows="3"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            placeholder="输入分组描述"
          ></textarea>
        </div>
      </template>
      <template #footer>
        <button class="primary-button" :disabled="isProcessing" @click="handleSubmit">
          {{ isProcessing ? '保存中..' : '保存' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
  import { ref } from 'vue'
  import DataGrid from '@/components/DataGrid/index.vue'
  import Modal from '@/components/Modal.vue'
  import { getGroup, createGroup, updateGroup } from '@/api/settings'

  const datagridRef = ref(null)
  const apiUrl = '/groups'
  const showModal = ref(false)
  const isEditing = ref(false)
  const isProcessing = ref(false)

  const formData = ref({
    id: null,
    name: '',
    description: '',
  })

  const openCreateModal = () => {
    isEditing.value = false
    formData.value = { id: null, name: '', description: '' }
    showModal.value = true
  }

  const handleEdit = async (recordOrUrl, actionUrl) => {
    isEditing.value = true
    try {
      const url =
        typeof recordOrUrl === 'string' ? recordOrUrl : actionUrl || `${apiUrl}/${recordOrUrl?.id}`

      const response = await getGroup(url)
      formData.value = response
      showModal.value = true
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error(error.response?.data?.message || '加载失败')
    }
  }

  const closeModal = () => {
    showModal.value = false
    formData.value = { id: null, name: '', description: '' }
  }

  const handleSubmit = async () => {
    if (!formData.value.name || !formData.value.description) {
      window.$toast.error('请填写所有必填字段')
      return
    }

    isProcessing.value = true
    try {
      if (isEditing.value) {
        await updateGroup(formData.value.id, formData.value)
      } else {
        await createGroup(formData.value)
      }
      window.$toast.success('保存成功')
      closeModal()
      datagridRef.value?.refresh()
    } catch (error) {
      console.error('保存失败:', error)
      window.$toast.error(error.response?.data?.message || '保存失败')
    } finally {
      isProcessing.value = false
    }
  }
</script>

<style scoped>
  .breadcrumb-link {
    @apply inline-flex min-h-[44px] items-center rounded px-2 transition-colors duration-200 hover:text-brandColor focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .primary-button {
    @apply inline-flex min-h-[44px] items-center justify-center gap-x-1.5 whitespace-nowrap rounded-md bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm transition-all duration-200 hover:bg-indigo-700 hover:shadow-md focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }
</style>
