<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/tasks" class="hover:text-brandColor">任务管理</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">创建任务</span>
        </div>
        <div class="text-xl font-bold dark:text-white">创建任务</div>
      </div>
      <div class="flex items-center gap-x-2.5">
        <button
          v-if="returnTo || parentTaskId"
          class="secondary-button"
          type="button"
          @click="goBackToSource"
        >
          {{ returnTo ? sourceBackLabel : '返回父任务' }}
        </button>
        <button class="primary-button" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存任务' }}
        </button>
      </div>
    </div>

    <div
      v-if="isInsightEntry"
      class="rounded-lg border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200"
    >
      <div class="flex items-center justify-between gap-3">
        <p>
          {{
            isRenewalFocus && clientName
              ? `已根据${sourceLabel}为 ${clientName} 自动带入续约任务草稿，保存后会优先进入新建任务详情。`
              : `已根据${sourceLabel}自动带入任务草稿，保存后会优先进入新建任务详情。`
          }}
        </p>
        <button type="button" class="text-brandColor hover:underline" @click="goBackToSource">
          {{ sourceBackLabel }}
        </button>
      </div>
    </div>

    <div
      v-if="clientId || clientName || isRenewalFocus"
      class="rounded-lg border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700 dark:border-green-900/40 dark:bg-green-900/20 dark:text-green-200"
      data-testid="task-client-context"
    >
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div class="space-y-1">
          <p class="font-medium">
            {{ isRenewalFocus ? '当前任务用于承接续约闭环' : '当前任务承接客户经营链路' }}
          </p>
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

    <div
      v-if="parentTaskId || parentTaskTitle"
      class="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-700 dark:border-amber-900/40 dark:bg-amber-900/20 dark:text-amber-200"
      data-testid="task-parent-context"
    >
      <div class="flex items-center justify-between gap-3">
        <div class="space-y-1">
          <p class="font-medium">当前任务将作为子任务创建</p>
          <p>
            父任务：
            <span class="font-semibold">{{ parentTaskTitle || `#${parentTaskId}` }}</span>
          </p>
        </div>
        <button
          v-if="!returnTo && parentTaskId"
          type="button"
          class="text-brandColor hover:underline"
          @click="goBackToSource"
        >
          返回父任务
        </button>
      </div>
    </div>

    <div class="flex gap-4 max-xl:flex-wrap">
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
  import { ref, onMounted, computed } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import { createTask } from '@/api/task'
  import { useTaskForm, hydrateTaskFormFromQuery } from './composables/useTaskForm'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
  } from '../shared/composables/sourceContext.js'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const sourceContext = computed(() => buildSourceContext(route.query))
  const returnTo = computed(() => sourceContext.value.returnTo)
  const isInsightEntry = computed(
    () => !!sourceContext.value.from || !!sourceContext.value.returnTo
  )
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))
  const clientId = computed(() => sourceContext.value.clientId)
  const clientName = computed(() => sourceContext.value.clientName)
  const isRenewalFocus = computed(() => sourceContext.value.focus === 'renewal')
  const { form, errors, projects, users, loadOptions, validate, buildPayload } = useTaskForm()
  const parentTaskId = computed(() => {
    if (typeof route.query.parentTaskId === 'string' && route.query.parentTaskId) {
      return route.query.parentTaskId
    }
    return form.parentTaskId
  })
  const parentTaskTitle = computed(() => {
    if (typeof route.query.parentTaskTitle === 'string' && route.query.parentTaskTitle) {
      return route.query.parentTaskTitle
    }
    return form.parentTaskTitle
  })

  const goBackToSource = () => {
    if (returnTo.value) {
      router.push(returnTo.value)
      return
    }
    if (parentTaskId.value) {
      router.push(`/tasks/${parentTaskId.value}`)
      return
    }
    if (clientId.value) {
      goToClientDetail()
      return
    }
    router.push('/tasks')
  }

  const goToClientDetail = () => {
    if (!clientId.value) {
      router.push('/tasks')
      return
    }
    router.push({
      path: `/clients/${clientId.value}`,
      query: buildRouteQueryBase(sourceContext.value, {
        tab: isRenewalFocus.value ? 'communications' : undefined,
      }),
    })
  }

  const resolveCreatedTaskId = result => {
    if (typeof result === 'number') return result
    if (!result || typeof result !== 'object') return null
    return result.id ?? result.taskId ?? result.data?.id ?? null
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      const createdTask = await createTask(buildPayload())
      const createdTaskId = resolveCreatedTaskId(createdTask)
      window.$toast.success('任务创建成功')

      if (createdTaskId) {
        router.push({
          path: `/tasks/${createdTaskId}`,
          query: Object.keys(buildRouteQueryBase(sourceContext.value)).length
            ? buildRouteQueryBase(sourceContext.value)
            : undefined,
        })
        return
      }

      if (returnTo.value) {
        router.push(returnTo.value)
        return
      }

      router.push('/tasks')
    } catch (error) {
      console.error('创建失败:', error)
      const message = error.response?.data?.message || '创建失败，请稍后重试'
      window.$toast.error(message)
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    hydrateTaskFormFromQuery(form, route.query)
    loadOptions()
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
