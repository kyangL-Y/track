<template>
  <div class="flex flex-col gap-5">
    <header class="hero-panel" aria-labelledby="marketing-campaigns-title">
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
            <li aria-current="page" class="font-medium text-gray-800 dark:text-white">营销活动</li>
          </ol>
        </nav>
        <div class="space-y-1.5">
          <h1
            id="marketing-campaigns-title"
            class="text-2xl font-bold text-gray-900 dark:text-white"
          >
            营销活动
          </h1>
          <p class="text-sm leading-6 text-gray-600 dark:text-gray-300">
            配置邮件营销活动与关联事件，支持创建、编辑和删除，提升活动运营效率。
          </p>
        </div>
      </div>
      <div class="flex items-center">
        <button type="button" class="primary-button w-full sm:w-auto" @click="openCreateModal">
          创建营销活动
        </button>
      </div>
    </header>

    <section class="panel-card" aria-labelledby="campaigns-grid-title">
      <div
        class="flex flex-col gap-3 border-b border-gray-200 px-4 py-4 dark:border-gray-800 sm:flex-row sm:items-start sm:justify-between sm:px-5"
      >
        <div class="space-y-1">
          <h2
            id="campaigns-grid-title"
            class="text-base font-semibold text-gray-900 dark:text-white"
          >
            活动列表
          </h2>
          <p class="text-sm text-gray-600 dark:text-gray-300">可创建 / 编辑 / 删除营销活动。</p>
        </div>
        <p class="info-badge" role="note" aria-label="操作提示：可创建、编辑、删除营销活动">
          操作提示：请先确保已创建可关联的营销事件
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
          {{ isEditing ? '编辑营销活动' : '创建营销活动' }}
        </p>
      </template>
      <template #content>
        <form class="space-y-6" @submit.prevent="saveCampaign">
          <section aria-labelledby="campaign-basic-info" class="space-y-3">
            <h3 id="campaign-basic-info" class="section-heading">基础信息</h3>
            <div class="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div class="space-y-2">
                <label for="campaign-name" class="field-label">
                  名称
                  <span class="text-red-500">*</span>
                </label>
                <input
                  id="campaign-name"
                  v-model="formData.name"
                  type="text"
                  placeholder="输入活动名称"
                  required
                  class="field-input"
                />
              </div>

              <div class="space-y-2">
                <label for="campaign-subject" class="field-label">
                  主题
                  <span class="text-red-500">*</span>
                </label>
                <input
                  id="campaign-subject"
                  v-model="formData.subject"
                  type="text"
                  placeholder="输入邮件主题"
                  required
                  class="field-input"
                />
              </div>

              <div class="space-y-2">
                <label for="campaign-event" class="field-label">
                  营销事件
                  <span class="text-red-500">*</span>
                </label>
                <select
                  id="campaign-event"
                  v-model="formData.marketing_event_id"
                  required
                  class="field-input"
                >
                  <option value="">选择营销事件</option>
                  <option v-for="event in events" :key="event.id" :value="event.id">
                    {{ event.name }}
                  </option>
                </select>
              </div>

              <div class="space-y-2">
                <p id="campaign-status-label" class="field-label">状态</p>
                <label
                  for="campaign-status"
                  class="flex min-h-[44px] cursor-pointer items-center gap-2 rounded-md border border-gray-200 px-3 py-2 dark:border-gray-700"
                >
                  <input
                    id="campaign-status"
                    v-model="formData.status"
                    type="checkbox"
                    aria-labelledby="campaign-status-label campaign-status-text"
                    class="peer sr-only"
                  />
                  <span
                    class="icon-checkbox-outline peer-checked:icon-checkbox-select rounded-md text-2xl text-gray-600 peer-checked:text-brandColor peer-focus-visible:outline-none peer-focus-visible:ring-2 peer-focus-visible:ring-brandColor peer-focus-visible:ring-offset-2 dark:text-gray-300 dark:peer-focus-visible:ring-offset-gray-900"
                  ></span>
                  <span id="campaign-status-text" class="text-sm text-gray-600 dark:text-gray-300">
                    启用
                  </span>
                </label>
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
  import { ref, onMounted } from 'vue'
  import DataGrid from '@/components/DataGrid/index.vue'
  import Modal from '@/components/Modal.vue'
  import {
    getMarketingEvents,
    getCampaign,
    deleteCampaign,
    updateCampaign,
    createCampaign,
  } from '@/api/settings'

  const apiUrl = '/marketing/campaigns'
  const showModal = ref(false)
  const isEditing = ref(false)
  const saving = ref(false)

  // 表单数据
  const formData = ref({
    id: null,
    name: '',
    subject: '',
    marketing_event_id: '',
    status: true,
  })

  // 营销事件列表
  const events = ref([])

  // 表格列配置
  const columns = [
    { key: 'id', label: 'ID', sortable: true },
    { key: 'name', label: '名称', sortable: true },
    { key: 'subject', label: '主题' },
    { key: 'status', label: '状态', sortable: true },
  ]

  // 加载营销事件
  const loadEvents = async () => {
    try {
      const response = await getMarketingEvents()
      const data = response
      events.value = data?.list || data?.records || (Array.isArray(data) ? data : [])
    } catch (error) {
      console.error('加载营销事件失败:', error)
      window.$toast.error(error.response?.data?.message || '加载营销事件失败')
    }
  }

  // 打开创建模态框
  const openCreateModal = () => {
    isEditing.value = false
    formData.value = {
      id: null,
      name: '',
      subject: '',
      marketing_event_id: '',
      status: true,
    }
    showModal.value = true
  }

  // 编辑活动
  const handleEdit = async record => {
    try {
      const response = await getCampaign(record.id)
      isEditing.value = true
      formData.value = response
      showModal.value = true
    } catch (error) {
      console.error('加载活动失败:', error)
      window.$toast.error(error.response?.data?.message || '加载活动失败')
    }
  }

  // 删除活动
  const handleDelete = async record => {
    if (!confirm('确定要删除这个营销活动吗？')) {
      return
    }

    try {
      await deleteCampaign(record.id)
      window.$toast.success('删除成功')
      window.location.reload()
    } catch (error) {
      console.error('删除失败:', error)
      window.$toast.error(error.response?.data?.message || '删除失败')
    }
  }

  // 保存活动
  const saveCampaign = async () => {
    saving.value = true
    try {
      const payload = {
        ...formData.value,
        status: formData.value.status ? 1 : 0,
      }

      if (isEditing.value) {
        await updateCampaign(formData.value.id, payload)
      } else {
        await createCampaign(payload)
      }
      window.$toast.success('保存成功')
      closeModal()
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
      subject: '',
      marketing_event_id: '',
      status: true,
    }
  }

  onMounted(() => {
    loadEvents()
  })
</script>

<style scoped>
  .hero-panel {
    @apply flex flex-col gap-4 rounded-xl border border-gray-200 bg-gradient-to-r from-white to-cyan-50/60 px-4 py-4 dark:border-gray-800 dark:from-gray-900 dark:to-gray-900 sm:flex-row sm:items-start sm:justify-between sm:px-5;
  }

  .panel-card {
    @apply overflow-hidden rounded-xl border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900;
  }

  .info-badge {
    @apply inline-flex min-h-[44px] items-center rounded-md bg-cyan-50 px-3 py-2 text-xs font-medium text-cyan-700 dark:bg-cyan-900/30 dark:text-cyan-200;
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
