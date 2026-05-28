<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <div class="text-lg font-semibold text-slate-900 dark:text-slate-100">编辑项目</div>
      <div class="flex items-center gap-x-2.5">
        <button class="secondary-button rounded-md" type="button" @click="goBack">返回</button>
        <button class="primary-button rounded-md" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存项目' }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="fetching" />

    <div
      v-else
      class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
    >
      <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>

      <div class="grid gap-4">
        <!-- Name -->
        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            项目名称
          </label>
          <Input v-model="form.name" placeholder="请输入项目名称" :error="errors.name" />
        </div>

        <!-- Type -->
        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            项目类型
          </label>
          <Select v-model="form.type" :options="typeOptions" placeholder="请选择项目类型" />
        </div>

        <!-- Client (Conditional) -->
        <div v-if="form.type === '大客户合作'" class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            客户
          </label>
          <Select v-model="form.clientId" :options="clientOptions" placeholder="请选择客户" />
        </div>

        <!-- Date Range -->
        <div class="grid grid-cols-2 gap-4">
          <div class="flex flex-col gap-1.5">
            <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
              开始日期
            </label>
            <Input v-model="form.startDate" type="date" />
          </div>
          <div class="flex flex-col gap-1.5">
            <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
              结束日期
            </label>
            <Input v-model="form.endDate" type="date" />
          </div>
        </div>

        <!-- Budget -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">预算</label>
          <Input v-model="form.budget" type="number" placeholder="0.00" />
        </div>

        <!-- Description -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">描述</label>
          <Textarea v-model="form.description" placeholder="请输入项目描述" :rows="4" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Select from '@/components/Form/Select.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import { getProject, updateProject } from '@/api/project'
  import { showApiError } from '@/utils/formatters'
  import { useProjectForm } from './composables/useProjectForm'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const fetching = ref(true)
  const projectId = route.params.id

  const { form, errors, typeOptions, clientOptions, loadClients, validate, buildPayload } =
    useProjectForm()

  const loadProject = async () => {
    fetching.value = true
    try {
      const data = await getProject(projectId)
      const project = data?.data || data
      Object.assign(form, {
        ...project,
        clientId: project?.clientId ?? '',
      })
    } catch (error) {
      showApiError(error, '加载项目信息失败')
    } finally {
      fetching.value = false
    }
  }

  const goBack = () => {
    if (window.history.length > 1) {
      router.back()
      return
    }
    router.push('/projects')
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await updateProject(projectId, buildPayload())
      window.$toast.success('项目更新成功')
      router.push('/projects')
    } catch (error) {
      showApiError(error, '项目更新失败')
    } finally {
      loading.value = false
    }
  }

  onMounted(async () => {
    await loadClients()
    loadProject()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-white px-3 py-1.5 text-sm font-semibold text-gray-900 shadow-sm ring-1 ring-inset ring-gray-300 hover:bg-gray-50 dark:bg-gray-800 dark:text-gray-200 dark:ring-gray-700 dark:hover:bg-gray-700;
  }
</style>
