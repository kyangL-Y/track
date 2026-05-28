<template>
  <div class="flex flex-col gap-3">
    <!-- Header -->
    <div class="flex items-center justify-between">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">工作流</h1>
      <div class="flex items-center gap-2">
        <button class="secondary-button" @click="openTemplatePicker">从模板创建</button>
        <router-link to="/workflows/create" class="primary-button">自定义创建</router-link>
      </div>
    </div>

    <!-- 工作流列表 -->
    <div v-if="loading" class="py-12 text-center text-gray-400">加载中...</div>
    <div
      v-else-if="workflows.length === 0"
      class="rounded-lg border border-gray-200 bg-white p-12 text-center dark:border-gray-800 dark:bg-gray-900"
    >
      <div class="mb-2 text-lg text-gray-400">暂无工作流</div>
      <p class="mb-4 text-sm text-gray-400">创建自动化规则，让系统帮你完成重复性工作</p>
      <button class="primary-button mx-auto" @click="openTemplatePicker">从模板开始</button>
    </div>
    <div v-else class="grid gap-3">
      <div
        v-for="wf in workflows"
        :key="wf.id"
        class="flex items-center justify-between rounded-lg border border-gray-200 bg-white p-4 transition-all hover:shadow-md dark:border-gray-800 dark:bg-gray-900"
      >
        <div class="flex-1">
          <div class="mb-1 flex items-center gap-2">
            <span class="font-medium text-gray-800 dark:text-white">{{ wf.name }}</span>
            <span
              class="rounded-full px-2 py-0.5 text-xs"
              :class="
                wf.status === 1
                  ? 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400'
                  : 'bg-gray-100 text-gray-500 dark:bg-gray-800 dark:text-gray-400'
              "
            >
              {{ wf.status === 1 ? '已启用' : '已禁用' }}
            </span>
          </div>
          <div class="flex items-center gap-3 text-sm text-gray-500 dark:text-gray-400">
            <span v-if="wf.event">{{ getTriggerLabel(wf.event) }}</span>
            <span v-if="wf.description">{{ wf.description }}</span>
          </div>
        </div>
        <!-- PLACEHOLDER_ACTIONS -->
        <div class="flex items-center gap-2">
          <button
            class="rounded-md px-2.5 py-1.5 text-xs transition-colors"
            :class="
              wf.status === 1
                ? 'text-amber-600 hover:bg-amber-50 dark:hover:bg-amber-900/20'
                : 'text-green-600 hover:bg-green-50 dark:hover:bg-green-900/20'
            "
            @click="toggleStatus(wf)"
          >
            {{ wf.status === 1 ? '禁用' : '启用' }}
          </button>
          <router-link
            :to="`/workflows/${wf.id}/edit`"
            class="rounded-md px-2.5 py-1.5 text-xs text-brandColor hover:bg-blue-50 dark:hover:bg-blue-900/20"
          >
            编辑
          </router-link>
          <button
            class="rounded-md px-2.5 py-1.5 text-xs text-red-500 hover:bg-red-50 dark:hover:bg-red-900/20"
            @click="deleteWorkflow(wf)"
          >
            删除
          </button>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div v-if="total > pageSize" class="flex justify-center gap-2 py-2">
      <button
        class="rounded-md border px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700 dark:text-gray-300"
        :disabled="page <= 1"
        @click="(page--, loadWorkflows())"
      >
        上一页
      </button>
      <span class="px-2 py-1 text-sm text-gray-500">
        {{ page }} / {{ Math.ceil(total / pageSize) }}
      </span>
      <button
        class="rounded-md border px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700 dark:text-gray-300"
        :disabled="page >= Math.ceil(total / pageSize)"
        @click="(page++, loadWorkflows())"
      >
        下一页
      </button>
    </div>

    <TemplatePicker ref="templatePickerRef" @select="onTemplateSelect" />
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRouter } from 'vue-router'
  import { getTriggerLabel } from '@/components/workflow/i18n'
  import TemplatePicker from '@/components/workflow/TemplatePicker.vue'
  import { getWorkflows, updateWorkflow, deleteWorkflow as apiDeleteWorkflow } from '@/api/workflow'
  import { extractList } from '@/utils/formatters'

  const router = useRouter()
  const templatePickerRef = ref(null)

  const workflows = ref([])
  const loading = ref(false)
  const page = ref(1)
  const pageSize = 10
  const total = ref(0)

  const loadWorkflows = async () => {
    loading.value = true
    try {
      const response = await getWorkflows({
        page: page.value,
        size: pageSize,
      })
      if (response?.records) {
        workflows.value = response.records
        total.value = response.total || 0
      } else {
        workflows.value = extractList(response)
        total.value = workflows.value.length
      }
    } catch (e) {
      console.error('加载工作流失败:', e)
      window.$toast?.error('加载工作流失败')
    } finally {
      loading.value = false
    }
  }

  const toggleStatus = async wf => {
    try {
      const newStatus = wf.status === 1 ? 0 : 1
      await updateWorkflow(wf.id, { ...wf, status: newStatus })
      wf.status = newStatus
      window.$toast?.success(newStatus === 1 ? '已启用' : '已禁用')
    } catch (e) {
      window.$toast?.error('操作失败')
    }
  }

  const deleteWorkflow = async wf => {
    if (!confirm(`确定删除工作流「${wf.name}」？`)) return
    try {
      await apiDeleteWorkflow(wf.id)
      window.$toast?.success('删除成功')
      loadWorkflows()
    } catch (e) {
      window.$toast?.error('删除失败')
    }
  }

  function openTemplatePicker() {
    templatePickerRef.value?.open()
  }

  function onTemplateSelect(data) {
    router.push({ path: '/workflows/create', query: { template: JSON.stringify(data) } })
  }

  onMounted(loadWorkflows)
</script>
