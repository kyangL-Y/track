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
          <router-link to="/workflows" class="hover:text-brandColor">工作流</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑工作流</span>
        </div>
        <div class="text-xl font-bold dark:text-white">编辑工作流</div>
      </div>
      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="saving" @click="handleSubmit">
          {{ saving ? '保存中...' : '保存' }}
        </button>
      </div>
    </div>

    <div v-if="loading" class="py-12 text-center text-gray-400">加载中...</div>

    <template v-else>
      <div class="flex gap-2.5 max-xl:flex-wrap">
        <div class="flex flex-1 flex-col gap-4 max-xl:flex-auto">
          <!-- 基本信息 -->
          <div
            class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          >
            <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>
            <div class="grid gap-4">
              <div class="flex flex-col gap-1.5">
                <label class="text-xs font-medium text-gray-800 dark:text-white">
                  名称
                  <span class="text-red-600">*</span>
                </label>
                <input
                  v-model="formData.name"
                  type="text"
                  placeholder="工作流名称"
                  class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                />
              </div>
              <div class="flex flex-col gap-1.5">
                <label class="text-xs font-medium text-gray-800 dark:text-white">描述</label>
                <input
                  v-model="formData.description"
                  type="text"
                  placeholder="工作流描述"
                  class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                />
              </div>
            </div>
          </div>

          <!-- 自动化规则 -->
          <div
            class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          >
            <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">自动化规则</p>
            <NaturalLanguageRuleBuilder v-model="ruleData" />
          </div>

          <!-- 高级模式 -->
          <div
            class="rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900"
          >
            <button
              class="flex w-full items-center justify-between p-4 text-sm text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200"
              @click="showAdvanced = !showAdvanced"
            >
              <span>高级模式（可视化编辑器）</span>
              <span :class="showAdvanced ? 'rotate-180' : ''" class="transition-transform">▼</span>
            </button>
            <div v-if="showAdvanced" class="border-t border-gray-200 dark:border-gray-800">
              <WorkflowBuilder :workflow-id="workflowId" embedded />
            </div>
          </div>

          <!-- 执行历史 -->
          <div
            class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          >
            <p class="mb-3 text-base font-semibold text-gray-800 dark:text-white">执行历史</p>
            <div v-if="executions.length === 0" class="text-sm text-gray-400">暂无执行记录</div>
            <div v-else class="space-y-2">
              <div
                v-for="exec in executions"
                :key="exec.id"
                class="flex items-center justify-between rounded-md border border-gray-100 p-3 text-sm dark:border-gray-800"
              >
                <div class="flex items-center gap-2">
                  <span
                    class="inline-block h-2 w-2 rounded-full"
                    :class="{
                      'bg-green-500': exec.executionStatus === 'completed',
                      'bg-red-500': exec.executionStatus === 'failed',
                      'bg-yellow-500': exec.executionStatus === 'running',
                      'bg-gray-400': exec.executionStatus === 'cancelled',
                    }"
                  ></span>
                  <span class="text-gray-600 dark:text-gray-300">
                    {{ statusLabels[exec.executionStatus] || exec.executionStatus }}
                  </span>
                </div>
                <span class="text-xs text-gray-400">{{ exec.startedAt }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧说明 -->
        <div class="w-[360px] max-xl:w-full">
          <div
            class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          >
            <p class="mb-3 text-base font-semibold text-gray-800 dark:text-white">使用说明</p>
            <div class="space-y-3 text-sm text-gray-600 dark:text-gray-400">
              <p>修改触发事件、条件或动作后，点击"保存"即可生效。</p>
              <p>下方"执行历史"显示最近 10 次执行记录。</p>
            </div>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>
<!-- EDIT_SCRIPT_PLACEHOLDER -->
<script setup>
  import { ref, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import NaturalLanguageRuleBuilder from '@/components/workflow/NaturalLanguageRuleBuilder.vue'
  import WorkflowBuilder from '@/components/workflow/WorkflowBuilder.vue'
  import { getWorkflow, updateWorkflow, getWorkflowExecutionHistory } from '@/api/workflow'
  import { extractList } from '@/utils/formatters'

  const router = useRouter()
  const route = useRoute()
  const workflowId = route.params.id

  const loading = ref(true)
  const saving = ref(false)
  const showAdvanced = ref(false)

  const formData = ref({ name: '', description: '' })
  const ruleData = ref({
    entityType: '',
    event: '',
    conditionType: 'and',
    conditions: [],
    actions: [],
  })
  const executions = ref([])

  const statusLabels = {
    running: '执行中',
    completed: '已完成',
    failed: '失败',
    cancelled: '已取消',
  }

  onMounted(async () => {
    try {
      const wf = await getWorkflow(workflowId)
      formData.value.name = wf.name || ''
      formData.value.description = wf.description || ''
      ruleData.value = {
        entityType: wf.entityType || wf.entity_type || '',
        event: wf.event || '',
        conditionType: wf.conditionType || wf.condition_type || 'and',
        conditions: wf.conditions || [],
        actions: wf.actions || [],
      }
    } catch (e) {
      window.$toast?.error('加载工作流失败')
    } finally {
      loading.value = false
    }

    try {
      const res = await getWorkflowExecutionHistory(workflowId)
      executions.value = extractList(res).slice(0, 10)
    } catch (e) {
      // 执行历史加载失败不阻塞
    }
  })

  async function handleSubmit() {
    if (!formData.value.name) {
      window.$toast?.error('请输入工作流名称')
      return
    }
    saving.value = true
    try {
      await updateWorkflow(workflowId, {
        ...formData.value,
        ...ruleData.value,
      })
      window.$toast?.success('保存成功')
      router.push('/workflows')
    } catch (e) {
      window.$toast?.error('保存失败')
    } finally {
      saving.value = false
    }
  }
</script>
