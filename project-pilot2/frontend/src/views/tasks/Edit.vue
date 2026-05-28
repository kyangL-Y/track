<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <div>
        <div class="text-lg font-semibold text-slate-900 dark:text-slate-100">编辑任务</div>
        <p v-if="isSourceEntry" class="mt-1 text-xs text-slate-500 dark:text-slate-400">
          当前编辑页承接 {{ sourceLabel }}，保存后会保留来源回链。
        </p>
      </div>
      <div class="flex items-center gap-x-2.5">
        <button
          v-if="isSourceEntry"
          class="secondary-button rounded-md"
          type="button"
          @click="goBackToSource"
        >
          {{ sourceBackLabel }}
        </button>
        <button class="primary-button rounded-md" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存任务' }}
        </button>
      </div>
    </div>

    <div
      v-if="isSourceEntry"
      class="rounded-lg border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200"
      data-testid="task-edit-source-banner"
    >
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div class="space-y-1">
          <p>当前任务来自 {{ sourceLabel }}，保存后优先返回任务详情并保留来源上下文。</p>
          <p v-if="clientName">
            客户：
            <span class="font-semibold">{{ clientName }}</span>
          </p>
        </div>
        <button
          v-if="clientId"
          type="button"
          class="text-brandColor hover:underline"
          @click="goToClientDetail"
        >
          查看客户
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="fetching" />

    <div v-else class="flex gap-4 max-xl:flex-wrap">
      <!-- 左侧表单 -->
      <div class="flex flex-1 flex-col gap-4">
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>
          <div class="grid gap-4">
            <div class="flex flex-col gap-1.5">
              <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                任务标题
              </label>
              <input
                v-model="form.title"
                type="text"
                placeholder="请输入任务标题"
                class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
                :class="errors.title ? 'border-red-500' : ''"
              />
              <span v-if="errors.title" class="text-xs text-red-500">{{ errors.title }}</span>
            </div>

            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                描述
              </label>
              <textarea
                v-model="form.description"
                placeholder="请输入任务描述"
                rows="4"
                class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
              ></textarea>
            </div>

            <div class="grid grid-cols-2 gap-4">
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  截止日期
                </label>
                <input
                  v-model="form.dueDate"
                  type="date"
                  class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
                />
              </div>
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  预估工时(小时)
                </label>
                <input
                  v-model="form.estimatedHours"
                  type="number"
                  step="0.5"
                  min="0"
                  placeholder="0"
                  class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
                />
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧设置 -->
      <div class="flex w-[360px] max-w-full flex-col gap-4 max-sm:w-full">
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">设置</p>
          <div class="grid gap-4">
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                类型
              </label>
              <select
                v-model="form.type"
                class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
              >
                <option value="task">任务</option>
                <option value="bug">缺陷</option>
                <option value="feature">功能</option>
                <option value="improvement">优化</option>
                <option value="milestone">里程碑</option>
              </select>
            </div>

            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                优先级
              </label>
              <select
                v-model="form.priority"
                class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
              >
                <option value="P0">P0 - 紧急</option>
                <option value="P1">P1 - 高</option>
                <option value="P2">P2 - 中</option>
                <option value="P3">P3 - 低</option>
              </select>
            </div>

            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                所属项目
              </label>
              <select
                v-model="form.projectId"
                class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
              >
                <option value="">请选择项目</option>
                <option v-for="p in projects" :key="p.id" :value="p.id">{{ p.name }}</option>
              </select>
            </div>

            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                负责人
              </label>
              <select
                v-model="form.assigneeId"
                class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
              >
                <option value="">请选择负责人</option>
                <option v-for="u in users" :key="u.id" :value="u.id">{{ u.name }}</option>
              </select>
            </div>

            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                状态
              </label>
              <select
                v-model="form.status"
                class="rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
              >
                <option value="todo">待办</option>
                <option value="in_progress">进行中</option>
                <option value="in_review">审核中</option>
                <option value="done">已完成</option>
              </select>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, onMounted, computed } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import { getTask, updateTask } from '@/api/task'
  import { useTaskForm } from './composables/useTaskForm'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
  } from '../shared/composables/sourceContext.js'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const fetching = ref(true)
  const taskId = route.params.id
  const sourceContext = computed(() => buildSourceContext(route.query))
  const routeQueryBase = computed(() => buildRouteQueryBase(sourceContext.value))
  const returnTo = computed(() => sourceContext.value.returnTo)
  const isSourceEntry = computed(() => !!sourceContext.value.from || !!sourceContext.value.returnTo)
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))
  const clientId = computed(() => sourceContext.value.clientId)
  const clientName = computed(() => sourceContext.value.clientName)

  const { form, errors, projects, users, loadOptions, validate, buildPayload } = useTaskForm()

  const goBackToSource = () => {
    if (returnTo.value) {
      router.push(returnTo.value)
      return
    }
    router.push({
      path: `/tasks/${taskId}`,
      query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
    })
  }

  const goToClientDetail = () => {
    if (!clientId.value) {
      goBackToSource()
      return
    }
    router.push({
      path: `/clients/${clientId.value}`,
      query: buildRouteQueryBase(sourceContext.value, {
        tab: sourceContext.value.focus === 'renewal' ? 'communications' : undefined,
      }),
    })
  }

  const loadTask = async () => {
    fetching.value = true
    try {
      const data = await getTask(taskId)
      const taskData = data?.data || data

      form.title = taskData.title || ''
      form.description = taskData.description || ''
      form.type = taskData.type || 'task'
      form.priority = taskData.priority || 'P2'
      form.status = taskData.status || 'todo'
      form.projectId = taskData.projectId || ''
      form.assigneeId = taskData.assigneeId || ''
      form.dueDate = taskData.dueDate || ''
      form.estimatedHours = taskData.estimatedHours || ''
    } catch (error) {
      console.error('加载任务失败:', error)
      window.$toast.error('加载任务失败')
      router.push(returnTo.value || '/tasks')
    } finally {
      fetching.value = false
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await updateTask(taskId, buildPayload())
      window.$toast.success('任务更新成功')
      router.push({
        path: `/tasks/${taskId}`,
        query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
      })
    } catch (error) {
      console.error('更新失败:', error)
      const message = error.response?.data?.message || '更新失败，请稍后重试'
      window.$toast.error(message)
    } finally {
      loading.value = false
    }
  }

  onMounted(async () => {
    await loadOptions()
    loadTask()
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
