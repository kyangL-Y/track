<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/projects" class="hover:text-brandColor">项目管理</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">创建项目</span>
        </div>

        <div class="text-xl font-bold dark:text-white">创建项目</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button v-if="returnTo" class="secondary-button" type="button" @click="goBackToSource">
          返回洞察
        </button>
        <button
          class="primary-button"
          data-tour="project-create-save"
          :disabled="loading"
          @click="handleSubmit"
        >
          {{ loading ? '保存中...' : '保存项目' }}
        </button>
      </div>
    </div>

    <div
      v-if="isInsightEntry"
      class="rounded-lg border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200"
    >
      <div class="flex items-center justify-between gap-3">
        <p>已根据客户洞察自动带入客户、项目类型和建议说明，保存后会优先进入新建项目详情。</p>
        <button type="button" class="text-brandColor hover:underline" @click="goBackToSource">
          返回洞察
        </button>
      </div>
    </div>

    <div
      class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
      data-tour="project-create-basic"
    >
      <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>

      <div class="grid gap-4">
        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            项目名称
          </label>
          <Input v-model="form.name" placeholder="请输入项目名称" :error="errors.name" />
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            项目类型
          </label>
          <Select v-model="form.type" :options="typeOptions" placeholder="请选择项目类型" />
        </div>

        <div v-if="form.type === '大客户合作'" class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            客户
          </label>
          <Select v-model="form.clientId" :options="clientOptions" placeholder="请选择客户" />
        </div>

        <div class="grid grid-cols-2 gap-4" data-tour="project-create-delivery">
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

        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">预算</label>
          <Input v-model="form.budget" type="number" placeholder="0.00" />
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">描述</label>
          <Textarea v-model="form.description" placeholder="请输入项目描述" :rows="4" />
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">附件</label>
          <FileUpload
            v-model="pendingFiles"
            entity-type="project"
            :entity-id="0"
            hint="项目创建后附件将自动关联"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted, computed } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Select from '@/components/Form/Select.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import FileUpload from '@/components/common/FileUpload.vue'
  import { writeOnboardingFlowContext } from '@/composables/onboardingState'
  import { isMainOnboardingActive } from '@/composables/useAppOnboarding'
  import { createProject } from '@/api/project'
  import { showApiError } from '@/utils/formatters'
  import { useProjectForm, hydrateProjectFormFromQuery } from './composables/useProjectForm'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const pendingFiles = ref([])
  const returnTo = computed(() =>
    typeof route.query.returnTo === 'string' ? route.query.returnTo : ''
  )
  const isInsightEntry = computed(() => route.query.from === 'client-insights' || !!returnTo.value)

  const { form, errors, typeOptions, clientOptions, loadClients, validate, buildPayload } =
    useProjectForm()

  const goBackToSource = () => {
    if (returnTo.value) {
      router.push(returnTo.value)
      return
    }
    router.push('/projects')
  }

  const resolveCreatedProjectId = result => {
    if (typeof result === 'number') return result
    if (!result || typeof result !== 'object') return null
    return result.id ?? result.projectId ?? result.data?.id ?? null
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      const createdProject = await createProject(buildPayload())
      const createdProjectId = resolveCreatedProjectId(createdProject)
      writeOnboardingFlowContext({
        projectSaved: true,
        projectId: createdProjectId,
      })
      window.$toast.success('项目创建成功')
      if (isMainOnboardingActive()) {
        return
      }

      if (createdProjectId) {
        router.push({
          path: `/projects/${createdProjectId}`,
          query: isInsightEntry.value
            ? { from: 'client-insights', returnTo: returnTo.value }
            : undefined,
        })
        return
      }

      if (returnTo.value) {
        router.push(returnTo.value)
        return
      }

      router.push('/projects')
    } catch (error) {
      showApiError(error, '项目创建失败')
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    hydrateProjectFormFromQuery(form, route.query)
    loadClients()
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
