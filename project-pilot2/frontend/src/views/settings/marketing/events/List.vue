<template>
  <div class="flex flex-col gap-5">
    <header class="hero-panel" aria-labelledby="marketing-events-title">
      <div class="space-y-3">
        <nav aria-label="面包屑导航">
          <ol class="flex items-center gap-2 text-sm text-gray-500 dark:text-gray-400">
            <li>
              <router-link to="/dashboard" class="breadcrumb-link">总览</router-link>
            </li>
            <li aria-hidden="true">/</li>
            <li>
              <router-link to="/settings" class="breadcrumb-link">设置</router-link>
            </li>
            <li aria-hidden="true">/</li>
            <li aria-current="page" class="font-medium text-gray-800 dark:text-white">营销事件</li>
          </ol>
        </nav>
        <div class="space-y-1.5">
          <h1 id="marketing-events-title" class="text-2xl font-bold text-gray-900 dark:text-white">
            营销事件
          </h1>
          <p class="text-sm leading-6 text-gray-600 dark:text-gray-300">
            管理营销事件配置，支持创建、编辑和删除，便于后续活动关联与追踪。
          </p>
        </div>
      </div>
      <div class="flex items-center">
        <button type="button" class="primary-button w-full sm:w-auto" @click="openCreateModal">
          创建营销事件
        </button>
      </div>
    </header>

    <section class="panel-card" aria-labelledby="events-grid-title">
      <div
        class="flex flex-col gap-3 border-b border-gray-200 px-4 py-4 dark:border-gray-800 sm:flex-row sm:items-start sm:justify-between sm:px-5"
      >
        <div class="space-y-1">
          <h2 id="events-grid-title" class="text-base font-semibold text-gray-900 dark:text-white">
            事件列表
          </h2>
          <p class="text-sm text-gray-600 dark:text-gray-300">可创建 / 编辑 / 删除营销事件。</p>
        </div>
        <p class="info-badge" role="note" aria-label="操作提示：可创建、编辑、删除营销事件">
          操作提示：在列表行中可直接编辑或删除
        </p>
      </div>
      <div class="px-2 pb-2 pt-3 sm:px-3 sm:pb-3">
        <DataGrid :src="apiUrl" :columns="columns" @edit="handleEdit" @delete="handleDelete" />
      </div>
    </section>

    <!-- 创建/编辑模态框 -->
    <Modal v-if="showModal" @close="closeModal">
      <template #header>
        <p class="text-lg font-bold text-gray-800 dark:text-white">
          {{ isEditing ? '编辑营销事件' : '创建营销事件' }}
        </p>
      </template>
      <template #content>
        <form class="space-y-6" @submit.prevent="saveEvent">
          <section aria-labelledby="event-basic-info" class="space-y-3">
            <h3 id="event-basic-info" class="section-heading">基础信息</h3>
            <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div class="space-y-2">
                <label for="event-name" class="field-label">
                  名称
                  <span class="text-red-500">*</span>
                </label>
                <input
                  id="event-name"
                  v-model="formData.name"
                  type="text"
                  placeholder="输入事件名称"
                  maxlength="60"
                  required
                  class="field-input"
                />
              </div>

              <div class="space-y-2">
                <label for="event-date" class="field-label">
                  日期
                  <span class="text-red-500">*</span>
                </label>
                <input
                  id="event-date"
                  v-model="formData.date"
                  type="date"
                  required
                  class="field-input"
                />
              </div>

              <div class="space-y-2 sm:col-span-2">
                <label for="event-description" class="field-label">
                  描述
                  <span class="text-red-500">*</span>
                </label>
                <textarea
                  id="event-description"
                  v-model="formData.description"
                  placeholder="输入事件描述"
                  rows="4"
                  required
                  class="field-input resize-y"
                ></textarea>
              </div>
            </div>
          </section>

          <div class="flex flex-col-reverse justify-end gap-2 sm:flex-row">
            <button type="button" class="secondary-button" @click="closeModal">取消</button>
            <button type="submit" class="primary-button" :disabled="saving">
              {{ saving ? '保存中...' : '保存' }}
            </button>
          </div>
        </form>
      </template>
    </Modal>
  </div>
</template>

<script setup>
  import { ref } from 'vue'
  import DataGrid from '@/components/DataGrid/index.vue'
  import Modal from '@/components/Modal.vue'
  import { deleteMarketingEvent, updateMarketingEvent, createMarketingEvent } from '@/api/settings'

  const apiUrl = '/marketing/events'
  const showModal = ref(false)
  const isEditing = ref(false)
  const saving = ref(false)

  // 表单数据
  const formData = ref({
    id: null,
    name: '',
    description: '',
    date: '',
  })

  // 表格列配置
  const columns = [
    { key: 'id', label: 'ID', sortable: true },
    { key: 'name', label: '名称', sortable: true },
    { key: 'description', label: '描述' },
    { key: 'date', label: '日期', sortable: true },
  ]

  // 打开创建模态框
  const openCreateModal = () => {
    isEditing.value = false
    formData.value = {
      id: null,
      name: '',
      description: '',
      date: '',
    }
    showModal.value = true
  }

  // 编辑事件
  const handleEdit = record => {
    isEditing.value = true
    formData.value = {
      id: record.id,
      name: record.name,
      description: record.description,
      date: record.date,
    }
    showModal.value = true
  }

  // 删除事件
  const handleDelete = async record => {
    if (!confirm('确定要删除这个营销事件吗？')) {
      return
    }

    try {
      await deleteMarketingEvent(record.id)
      window.$toast.success('删除成功')
      // 刷新列表
      window.location.reload()
    } catch (error) {
      console.error('删除失败:', error)
      window.$toast.error(error.response?.data?.message || '删除失败')
    }
  }

  // 保存事件
  const saveEvent = async () => {
    saving.value = true
    try {
      if (isEditing.value) {
        await updateMarketingEvent(formData.value.id, formData.value)
      } else {
        await createMarketingEvent(formData.value)
      }
      window.$toast.success('保存成功')
      closeModal()
      // 刷新列表
      window.location.reload()
    } catch (error) {
      console.error('保存失败:', error)
      window.$toast.error(error.response?.data?.message || '保存失败')
    } finally {
      saving.value = false
    }
  }

  // 关闭模态框
  const closeModal = () => {
    showModal.value = false
    formData.value = {
      id: null,
      name: '',
      description: '',
      date: '',
    }
  }
</script>

<style scoped>
  .hero-panel {
    @apply flex flex-col gap-4 rounded-xl border border-gray-200 bg-gradient-to-r from-white to-indigo-50/60 px-4 py-4 dark:border-gray-800 dark:from-gray-900 dark:to-gray-900 sm:flex-row sm:items-start sm:justify-between sm:px-5;
  }

  .panel-card {
    @apply overflow-hidden rounded-xl border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900;
  }

  .info-badge {
    @apply inline-flex min-h-[44px] items-center rounded-md bg-indigo-50 px-3 py-2 text-xs font-medium text-indigo-700 dark:bg-indigo-900/30 dark:text-indigo-200;
  }

  .section-heading {
    @apply text-sm font-semibold uppercase tracking-wide text-gray-500 dark:text-gray-400;
  }

  .field-label {
    @apply block text-sm font-medium text-gray-800 dark:text-white;
  }

  .field-input {
    @apply w-full rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300;
  }

  .breadcrumb-link {
    @apply inline-flex min-h-[44px] items-center rounded-sm px-2 hover:text-gray-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor focus-visible:ring-offset-2 dark:hover:text-gray-300 dark:focus-visible:ring-offset-gray-900;
  }

  .primary-button {
    @apply inline-flex min-h-[44px] items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor focus-visible:ring-offset-2 dark:focus-visible:ring-offset-gray-900 disabled:cursor-not-allowed disabled:opacity-50;
  }

  .secondary-button {
    @apply inline-flex min-h-[44px] items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-4 py-2 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor focus-visible:ring-offset-2 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700 dark:focus-visible:ring-offset-gray-900;
  }
</style>
