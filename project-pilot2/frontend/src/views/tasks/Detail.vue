<template>
  <div class="flex flex-col gap-3">
    <!-- Header -->
    <div class="flex items-center justify-between">
      <div class="flex items-center gap-3">
        <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">
          {{ task.title || '加载中...' }}
        </h1>
        <span
          v-if="task.type"
          class="rounded px-1.5 py-0.5 text-xs font-medium"
          :class="getTypeClass(task.type)"
        >
          {{ getTypeLabel(task.type) }}
        </span>
        <span
          v-if="task.priority"
          class="rounded px-1.5 py-0.5 text-xs font-medium"
          :class="getPriorityClass(task.priority)"
        >
          {{ task.priority }}
        </span>
      </div>
      <div class="flex items-center gap-x-2.5">
        <router-link :to="taskEditRoute" class="secondary-button">编辑</router-link>
        <button class="danger-button" @click="handleDelete">删除</button>
      </div>
    </div>

    <div
      v-if="isSourceEntry"
      class="rounded-lg border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200"
    >
      <div class="flex items-center justify-between gap-3">
        <p>
          {{
            sourceContext.focus === 'renewal'
              ? `当前任务来自${sourceLabel}的续约链路，可继续处理任务、查看客户或发起续约沟通。`
              : `当前任务来自${sourceLabel}，可处理后返回来源页继续追踪。`
          }}
        </p>
        <button type="button" class="text-brandColor hover:underline" @click="goBackToSource">
          {{ sourceBackLabel }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="loading" />

    <div v-else class="flex gap-3 max-xl:flex-wrap">
      <!-- Left: Attributes -->
      <div class="w-[320px] max-w-full max-xl:w-full">
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <h3 class="mb-4 text-base font-semibold text-gray-800 dark:text-white">属性</h3>
          <div class="space-y-3">
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">状态</span>
              <span
                class="rounded-full px-2 py-1 text-xs font-medium"
                :class="getStatusClass(task.status)"
              >
                {{ getStatusLabel(task.status) }}
              </span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">优先级</span>
              <span
                class="rounded px-1.5 py-0.5 text-xs font-medium"
                :class="getPriorityClass(task.priority)"
              >
                {{ task.priority }}
              </span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">类型</span>
              <span
                class="rounded px-1.5 py-0.5 text-xs font-medium"
                :class="getTypeClass(task.type)"
              >
                {{ getTypeLabel(task.type) }}
              </span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">项目</span>
              <span class="text-sm text-gray-800 dark:text-white">
                {{ task.projectName || '-' }}
              </span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">负责人</span>
              <div class="flex items-center gap-1">
                <div
                  v-if="task.assigneeName"
                  class="flex h-5 w-5 items-center justify-center rounded-full bg-brandColor text-xs font-semibold text-white"
                >
                  {{ task.assigneeName.charAt(0) }}
                </div>
                <span class="text-sm text-gray-800 dark:text-white">
                  {{ task.assigneeName || '-' }}
                </span>
              </div>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">报告人</span>
              <span class="text-sm text-gray-800 dark:text-white">
                {{ task.reporterName || '-' }}
              </span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">截止日期</span>
              <span
                class="text-sm"
                :class="isOverdue(task.dueDate) ? 'text-red-500' : 'text-gray-800 dark:text-white'"
              >
                {{ task.dueDate ? formatDate(task.dueDate) : '-' }}
              </span>
            </div>
            <div class="flex items-center justify-between">
              <span class="text-xs text-gray-500">预估工时</span>
              <span class="text-sm text-gray-800 dark:text-white">
                {{ task.estimatedHours ? task.estimatedHours + 'h' : '-' }}
              </span>
            </div>
            <div
              v-if="task.labels && task.labels.length"
              class="pt-2 border-t dark:border-gray-700"
            >
              <span class="text-xs text-gray-500 block mb-2">标签</span>
              <div class="flex flex-wrap gap-1">
                <span
                  v-for="label in task.labels"
                  :key="label.id"
                  class="rounded-full px-2 py-0.5 text-xs text-white"
                  :style="{ backgroundColor: label.color }"
                >
                  {{ label.name }}
                </span>
              </div>
            </div>
            <div class="pt-2 border-t dark:border-gray-700">
              <div class="flex items-center justify-between">
                <span class="text-xs text-gray-500">创建时间</span>
                <span class="text-xs text-gray-500">{{ formatDateTime(task.createdAt) }}</span>
              </div>
              <div class="flex items-center justify-between mt-1">
                <span class="text-xs text-gray-500">更新时间</span>
                <span class="text-xs text-gray-500">{{ formatDateTime(task.updatedAt) }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right: Tabs -->
      <div class="flex-1 min-w-0">
        <div
          class="mb-4 rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          data-testid="task-execution-panel"
        >
          <div class="mb-4 flex items-start justify-between gap-3">
            <div>
              <p class="text-xs font-medium uppercase tracking-[0.2em] text-blue-500">执行闭环</p>
              <h3 class="mt-1 text-lg font-semibold text-gray-800 dark:text-white">任务执行面板</h3>
            </div>
            <span
              class="rounded-full px-2.5 py-1 text-xs font-medium"
              :class="getExecutionToneClass(executionPanel.currentStage.tone)"
              data-testid="task-execution-stage"
            >
              {{ executionPanel.currentStage.label }} · {{ executionPanel.currentStage.badge }}
            </span>
          </div>

          <p class="text-sm leading-6 text-gray-600 dark:text-gray-300">
            {{ executionPanel.riskSummary }}
          </p>
          <p class="mt-2 text-xs text-gray-500 dark:text-gray-400">
            {{ executionPanel.summary }}
          </p>

          <div class="mt-4 grid gap-2 sm:grid-cols-4">
            <div
              v-for="stage in executionPanel.stages"
              :key="stage.key"
              class="rounded-lg border p-3"
              :class="getExecutionStageClass(stage.status)"
            >
              <div class="mb-2 flex items-center justify-between gap-2">
                <span class="text-sm font-semibold">{{ stage.label }}</span>
                <span class="text-[11px] font-medium">
                  {{ getExecutionStageStatusLabel(stage.status) }}
                </span>
              </div>
              <p class="text-xs leading-5 opacity-80">{{ stage.summary }}</p>
            </div>
          </div>

          <div
            v-if="executionPanel.highlights.length"
            class="mt-4 rounded-lg bg-gray-50 px-4 py-3 dark:bg-gray-800/70"
          >
            <p class="mb-2 text-xs font-medium text-gray-500">当前提示</p>
            <ul class="space-y-2 text-sm text-gray-700 dark:text-gray-200">
              <li
                v-for="(highlight, index) in executionPanel.highlights"
                :key="`${highlight}-${index}`"
                class="flex items-start gap-2"
              >
                <span class="mt-1 h-1.5 w-1.5 rounded-full bg-brandColor"></span>
                <span>{{ highlight }}</span>
              </li>
            </ul>
          </div>

          <div class="mt-4 grid gap-2 lg:grid-cols-2">
            <button
              v-for="action in executionPanel.actions"
              :key="action.key"
              type="button"
              class="rounded-lg border border-gray-200 p-3 text-left transition hover:border-brandColor hover:bg-blue-50/70 dark:border-gray-700 dark:hover:border-brandColor dark:hover:bg-blue-900/10"
              data-testid="task-execution-action"
              @click="handleExecutionAction(action)"
            >
              <div class="flex items-center justify-between gap-3">
                <span class="text-sm font-semibold text-gray-900 dark:text-white">
                  {{ action.label }}
                </span>
                <span
                  class="rounded-full px-2 py-0.5 text-[11px] font-medium"
                  :class="getExecutionToneClass(action.tone)"
                >
                  去执行
                </span>
              </div>
            </button>
          </div>
        </div>

        <div class="flex border-b border-gray-200 dark:border-gray-700 mb-4">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            class="px-4 py-2.5 text-sm font-medium transition-colors border-b-2 -mb-px"
            :class="
              activeTab === tab.key
                ? 'border-brandColor text-brandColor'
                : 'border-transparent text-gray-500 hover:text-gray-700 dark:hover:text-gray-300'
            "
            @click="activeTab = tab.key"
          >
            {{ tab.label }}
            <span
              v-if="tab.count !== undefined"
              class="ml-1 rounded-full bg-gray-200 px-1.5 py-0.5 text-xs dark:bg-gray-700"
            >
              {{ tab.count }}
            </span>
          </button>
        </div>

        <!-- Tab: Description -->
        <div
          v-if="activeTab === 'description'"
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div
            v-if="task.description"
            class="whitespace-pre-line text-sm text-gray-700 dark:text-gray-300"
          >
            {{ task.description }}
          </div>
          <div v-else class="py-8 text-center text-gray-500">暂无描述</div>
        </div>

        <!-- Tab: Subtasks -->
        <div
          v-if="activeTab === 'subtasks'"
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="space-y-2">
            <div
              v-for="sub in subtasks"
              :key="sub.id"
              class="flex items-center justify-between rounded-md border p-3 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800 cursor-pointer"
              @click="openTaskDetail(sub.id)"
            >
              <div class="flex items-center gap-2">
                <span
                  class="rounded-full px-2 py-0.5 text-xs font-medium"
                  :class="getStatusClass(sub.status)"
                >
                  {{ getStatusLabel(sub.status) }}
                </span>
                <span class="text-sm text-gray-800 dark:text-white">{{ sub.title }}</span>
              </div>
              <div class="flex items-center gap-2 text-xs text-gray-500">
                <span v-if="sub.assigneeName">{{ sub.assigneeName }}</span>
                <span
                  class="rounded px-1.5 py-0.5 font-medium"
                  :class="getPriorityClass(sub.priority)"
                >
                  {{ sub.priority }}
                </span>
              </div>
            </div>
          </div>
          <div v-if="subtasks.length === 0" class="py-8 text-center text-gray-500">暂无子任务</div>
        </div>

        <!-- Tab: Comments -->
        <div v-if="activeTab === 'comments'" class="space-y-4">
          <div
            class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          >
            <textarea
              v-model="newComment"
              placeholder="输入评论..."
              rows="3"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus:outline-none"
            ></textarea>
            <div class="mt-2 flex justify-end">
              <button
                class="primary-button"
                :disabled="!newComment.trim()"
                @click="handleAddComment"
              >
                发送评论
              </button>
            </div>
          </div>
          <div
            v-for="comment in comments"
            :key="comment.id"
            class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          >
            <div class="flex items-center gap-2 mb-2">
              <div
                class="flex h-6 w-6 items-center justify-center rounded-full bg-brandColor text-xs font-semibold text-white"
              >
                {{ (comment.userName || '?').charAt(0) }}
              </div>
              <span class="text-sm font-medium text-gray-800 dark:text-white">
                {{ comment.userName || '未知用户' }}
              </span>
              <span class="text-xs text-gray-500">{{ formatDateTime(comment.createdAt) }}</span>
            </div>
            <p class="text-sm text-gray-700 dark:text-gray-300 whitespace-pre-line">
              {{ comment.content }}
            </p>
          </div>
          <div
            v-if="comments.length === 0"
            class="rounded-xl border border-gray-200 bg-white p-8 text-center text-gray-500 dark:border-gray-800 dark:bg-gray-900"
          >
            暂无评论
          </div>
        </div>

        <!-- Tab: Logs -->
        <div
          v-if="activeTab === 'logs'"
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="space-y-3">
            <div
              v-for="log in logs"
              :key="log.id"
              class="flex items-start gap-3 pb-3 border-b dark:border-gray-700 last:border-0"
            >
              <div
                class="flex h-6 w-6 items-center justify-center rounded-full bg-gray-200 text-xs dark:bg-gray-700"
              >
                {{ (log.userName || '?').charAt(0) }}
              </div>
              <div class="flex-1">
                <div class="text-sm text-gray-800 dark:text-white">
                  <span class="font-medium">{{ log.userName || '系统' }}</span>
                  <span v-if="log.action === 'created'">创建了任务</span>
                  <span v-else-if="log.action === 'updated'">
                    更新了
                    <span class="font-medium">{{ getFieldLabel(log.field) }}</span>
                  </span>
                  <span v-else-if="log.action === 'commented'">添加了评论</span>
                  <span v-else-if="log.action === 'deleted'">删除了任务</span>
                </div>
                <div
                  v-if="log.action === 'updated' && log.field"
                  class="mt-1 text-xs text-gray-500"
                >
                  <span v-if="log.oldValue">{{ log.oldValue }}</span>
                  <span v-if="log.oldValue && log.newValue">→</span>
                  <span v-if="log.newValue" class="text-gray-800 dark:text-white">
                    {{ log.newValue }}
                  </span>
                </div>
                <div class="mt-1 text-xs text-gray-400">{{ formatDateTime(log.createdAt) }}</div>
              </div>
            </div>
          </div>
          <div v-if="logs.length === 0" class="py-8 text-center text-gray-500">暂无活动日志</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, computed, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { formatDate, formatDateTime } from '@/utils/formatters'
  import {
    getTask,
    getTaskSubtasks,
    getTaskComments,
    getTaskLogs,
    addTaskComment,
    deleteTask,
  } from '@/api/task'
  import { buildTaskExecutionPanel } from './composables/detailExecution'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
  } from '../shared/composables/sourceContext.js'

  const route = useRoute()
  const router = useRouter()
  const loading = ref(false)
  const task = ref({})
  const subtasks = ref([])
  const comments = ref([])
  const logs = ref([])
  const newComment = ref('')
  const activeTab = ref('description')
  const sourceContext = computed(() => buildSourceContext(route.query))
  const returnTo = computed(() => sourceContext.value.returnTo)
  const isSourceEntry = computed(() => !!sourceContext.value.from || !!sourceContext.value.returnTo)
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))
  const routeQueryBase = computed(() => buildRouteQueryBase(sourceContext.value))
  const currentTaskReturnTo = computed(() => {
    if (typeof route.fullPath === 'string' && route.fullPath) {
      return route.fullPath
    }
    const queryString = new URLSearchParams(routeQueryBase.value).toString().replace(/\+/g, '%20')
    return queryString ? `${route.path}?${queryString}` : route.path
  })
  const taskEditRoute = computed(() => ({
    path: `/tasks/${route.params.id}/edit`,
    query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
  }))

  const goBackToSource = () => {
    if (returnTo.value) {
      router.push(returnTo.value)
      return
    }
    router.push('/tasks')
  }

  const openTaskDetail = taskId => {
    if (!taskId) return
    router.push({
      path: `/tasks/${taskId}`,
      query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
    })
  }

  const handleExecutionAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  const tabs = computed(() => [
    { key: 'description', label: '描述' },
    { key: 'subtasks', label: '子任务', count: subtasks.value.length },
    { key: 'comments', label: '评论', count: comments.value.length },
    { key: 'logs', label: '活动日志', count: logs.value.length },
  ])
  const executionPanel = computed(() =>
    buildTaskExecutionPanel(task.value, subtasks.value, comments.value, logs.value, {
      routeQueryBase: routeQueryBase.value,
      insightReturnTo: returnTo.value,
      clientId: sourceContext.value.clientId,
      clientName: sourceContext.value.clientName,
      focus: sourceContext.value.focus,
      currentTaskReturnTo: currentTaskReturnTo.value,
    })
  )

  const loadTask = async () => {
    loading.value = true
    try {
      const response = await getTask(route.params.id)
      task.value = response
      loadSubtasks()
      loadComments()
      loadLogs()
    } catch (error) {
      console.error('加载任务失败:', error)
      window.$toast.error('加载任务信息失败')
    } finally {
      loading.value = false
    }
  }

  const loadSubtasks = async () => {
    try {
      const response = await getTaskSubtasks(route.params.id)
      subtasks.value = response || []
    } catch (error) {
      console.error('加载子任务失败:', error)
    }
  }

  const loadComments = async () => {
    try {
      const response = await getTaskComments(route.params.id)
      comments.value = response || []
    } catch (error) {
      console.error('加载评论失败:', error)
    }
  }

  const loadLogs = async () => {
    try {
      const response = await getTaskLogs(route.params.id)
      logs.value = response || []
    } catch (error) {
      console.error('加载日志失败:', error)
    }
  }

  const handleAddComment = async () => {
    if (!newComment.value.trim()) return
    try {
      await addTaskComment(route.params.id, newComment.value)
      newComment.value = ''
      window.$toast.success('评论已添加')
      loadComments()
      loadLogs()
    } catch (error) {
      console.error('添加评论失败:', error)
      window.$toast.error('添加评论失败')
    }
  }

  const handleDelete = async () => {
    if (!confirm('确定要删除这个任务吗？')) return
    try {
      await deleteTask(route.params.id)
      window.$toast.success('任务已删除')
      if (returnTo.value) {
        router.push(returnTo.value)
        return
      }
      router.push('/tasks')
    } catch (error) {
      console.error('删除失败:', error)
      window.$toast.error('删除失败')
    }
  }

  const getStatusLabel = status => {
    const map = { todo: '待办', in_progress: '进行中', in_review: '审核中', done: '已完成' }
    return map[status] || status || '-'
  }

  const getStatusClass = status => {
    const map = {
      todo: 'bg-gray-100 text-gray-800 dark:bg-gray-700 dark:text-gray-300',
      in_progress: 'bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200',
      in_review: 'bg-yellow-100 text-yellow-800 dark:bg-yellow-900 dark:text-yellow-200',
      done: 'bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200',
    }
    return map[status] || 'bg-gray-100 text-gray-800'
  }

  const getPriorityClass = priority => {
    const map = {
      P0: 'bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200',
      P1: 'bg-orange-100 text-orange-800 dark:bg-orange-900 dark:text-orange-200',
      P2: 'bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200',
      P3: 'bg-gray-100 text-gray-600 dark:bg-gray-700 dark:text-gray-300',
    }
    return map[priority] || 'bg-gray-100 text-gray-600'
  }

  const getTypeLabel = type => {
    const map = {
      task: '任务',
      bug: '缺陷',
      feature: '功能',
      improvement: '优化',
      milestone: '里程碑',
    }
    return map[type] || type || '-'
  }

  const getTypeClass = type => {
    const map = {
      task: 'bg-blue-50 text-blue-700 dark:bg-blue-900/30 dark:text-blue-300',
      bug: 'bg-red-50 text-red-700 dark:bg-red-900/30 dark:text-red-300',
      feature: 'bg-green-50 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      improvement: 'bg-purple-50 text-purple-700 dark:bg-purple-900/30 dark:text-purple-300',
      milestone: 'bg-amber-50 text-amber-700 dark:bg-amber-900/30 dark:text-amber-300',
    }
    return map[type] || 'bg-gray-50 text-gray-700'
  }

  const getExecutionStageClass = status => {
    const map = {
      done: 'border-green-200 bg-green-50 text-green-700 dark:border-green-900/40 dark:bg-green-900/20 dark:text-green-300',
      current:
        'border-blue-200 bg-blue-50 text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200',
      pending:
        'border-gray-200 bg-gray-50 text-gray-600 dark:border-gray-700 dark:bg-gray-800/70 dark:text-gray-300',
    }
    return map[status] || map.pending
  }

  const getExecutionStageStatusLabel = status => {
    const map = {
      done: '已完成',
      current: '当前',
      pending: '待推进',
    }
    return map[status] || '待推进'
  }

  const getExecutionToneClass = tone => {
    const map = {
      primary: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-200',
      success: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      warning: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-300',
      danger: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-300',
      info: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200',
      secondary: 'bg-gray-100 text-gray-600 dark:bg-gray-800 dark:text-gray-300',
    }
    return map[tone] || map.info
  }

  const getFieldLabel = field => {
    const map = {
      title: '标题',
      description: '描述',
      status: '状态',
      priority: '优先级',
      type: '类型',
      projectId: '项目',
      assigneeId: '负责人',
      dueDate: '截止日期',
      estimatedHours: '预估工时',
    }
    return map[field] || field || ''
  }

  const isOverdue = dueDate => {
    if (!dueDate) return false
    return new Date(dueDate) < new Date(new Date().toDateString())
  }

  onMounted(() => {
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

  .danger-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-red-600 px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-red-700;
  }
</style>
