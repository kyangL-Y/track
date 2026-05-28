<template>
  <div class="flex flex-col gap-3">
    <!-- 页面头部（含筛选） -->
    <div class="flex flex-col gap-3">
      <!-- 第一行：标题 + 操作按钮 -->
      <div class="flex items-center justify-between gap-3">
        <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">任务管理</h1>

        <div class="flex items-center gap-3">
          <div
            class="flex items-center gap-1 rounded-md border border-gray-200 p-0.5 dark:border-gray-700"
            role="group"
            aria-label="任务视图切换"
          >
            <button
              type="button"
              class="h-8 rounded px-2 text-xs transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70"
              :class="
                viewType === 'kanban'
                  ? 'bg-brandColor text-white'
                  : 'hover:bg-gray-100 dark:hover:bg-gray-800'
              "
              :aria-pressed="viewType === 'kanban' ? 'true' : 'false'"
              @click="viewType = 'kanban'"
            >
              <span class="icon-kanban"></span>
              看板
            </button>
            <button
              type="button"
              class="h-8 rounded px-2 text-xs transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70"
              :class="
                viewType === 'table'
                  ? 'bg-brandColor text-white'
                  : 'hover:bg-gray-100 dark:hover:bg-gray-800'
              "
              :aria-pressed="viewType === 'table' ? 'true' : 'false'"
              @click="viewType = 'table'"
            >
              <span class="icon-table"></span>
              列表
            </button>
          </div>
          <button
            type="button"
            class="primary-button h-8 rounded-md px-2.5 text-xs"
            aria-label="创建任务"
            data-tour="tasks-create"
            @click="router.push(defaultCreateRoute)"
          >
            <span class="icon-add"></span>
            创建任务
          </button>
        </div>
      </div>

      <div
        v-if="isSourceEntry || selectedProject"
        class="rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200"
        data-testid="task-list-context-banner"
      >
        <div class="flex flex-wrap items-center justify-between gap-3">
          <p>
            {{
              selectedProject
                ? isSourceEntry
                  ? `当前任务页承接${sourceLabel}中的项目“${selectedProject.name}”推进路径，可继续排查风险、补里程碑或发起续约动作。`
                  : `当前任务页聚焦项目“${selectedProject.name}”的推进路径，可继续排查风险、补里程碑或发起续约动作。`
                : `当前任务页承接${sourceLabel}，可继续推进任务并保留回链。`
            }}
          </p>
          <div class="flex flex-wrap items-center gap-3">
            <button
              v-if="projectDetailRoute"
              type="button"
              class="text-brandColor hover:underline"
              @click="router.push(projectDetailRoute)"
            >
              查看项目
            </button>
            <button
              v-if="returnTo"
              type="button"
              class="text-brandColor hover:underline"
              @click="router.push(returnTo)"
            >
              {{ sourceBackLabel }}
            </button>
          </div>
        </div>
      </div>

      <div
        v-if="taskListPanel"
        class="rounded-2xl border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-800 dark:bg-gray-900"
        data-testid="task-list-closure-panel"
      >
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p class="text-xs font-medium uppercase tracking-[0.2em] text-blue-500">执行闭环</p>
            <h2 class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
              任务列表推进总览
            </h2>
            <p class="mt-2 text-sm leading-6 text-gray-600 dark:text-gray-300">
              {{ taskListPanel.currentStage.reason }}
            </p>
          </div>
          <span
            class="rounded-full px-2.5 py-1 text-xs font-medium"
            :class="getPanelToneClass(taskListPanel.currentStage.tone)"
          >
            {{ taskListPanel.currentStage.label }}
          </span>
        </div>

        <div class="mt-4 grid gap-3 sm:grid-cols-4">
          <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
            <p class="text-xs text-gray-500">任务总数</p>
            <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
              {{ taskListPanel.metrics.total }}
            </p>
          </div>
          <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
            <p class="text-xs text-gray-500">执行 / 审核</p>
            <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
              {{ taskListPanel.metrics.inProgressCount + taskListPanel.metrics.inReviewCount }}
            </p>
          </div>
          <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
            <p class="text-xs text-gray-500">风险任务</p>
            <p class="mt-1 text-lg font-semibold text-red-600">
              {{ taskListPanel.metrics.overdueCount + taskListPanel.metrics.highPriorityOpenCount }}
            </p>
          </div>
          <div class="rounded-xl bg-slate-50 p-3 dark:bg-gray-800/80">
            <p class="text-xs text-gray-500">完成率</p>
            <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
              {{ taskListPanel.metrics.completionRate }}%
            </p>
          </div>
        </div>

        <p
          v-if="taskListPanel.emptyState"
          class="mt-4 rounded-xl border border-dashed border-gray-300 px-3 py-2 text-xs text-gray-600 dark:border-gray-700 dark:text-gray-300"
        >
          {{ taskListPanel.emptyState }}
        </p>

        <div class="mt-4 grid gap-2 md:grid-cols-2">
          <button
            v-for="action in taskListPanel.actions"
            :key="action.key"
            type="button"
            class="rounded-xl border border-gray-200 p-3 text-left transition hover:border-brandColor hover:bg-blue-50/70 dark:border-gray-700 dark:hover:border-brandColor dark:hover:bg-blue-900/10"
            data-testid="task-list-action"
            @click="openPanelAction(action)"
          >
            <div class="flex items-center justify-between gap-3">
              <span class="text-sm font-semibold text-gray-900 dark:text-white">
                {{ action.label }}
              </span>
              <span
                class="rounded-full px-2 py-0.5 text-[11px] font-medium"
                :class="getPanelToneClass(action.tone)"
              >
                {{ action.ctaLabel || '去执行' }}
              </span>
            </div>
            <p class="mt-2 text-xs leading-5 text-gray-600 dark:text-gray-300">
              {{ action.description }}
            </p>
          </button>
        </div>
      </div>

      <!-- 第二行：筛选条件（紧凑内嵌） -->
      <div
        class="mt-4 flex flex-wrap items-center gap-3 border-t border-gray-100 pt-4 dark:border-gray-800"
        role="search"
        aria-label="任务筛选"
        data-tour="tasks-filters"
      >
        <div class="relative flex-1 min-w-[180px] max-w-[280px]">
          <span class="icon-search absolute left-3 top-1/2 -translate-y-1/2 text-gray-400"></span>
          <input
            v-model="filters.search"
            type="text"
            placeholder="搜索任务..."
            class="h-9 w-full rounded-lg border border-gray-200 pl-9 pr-3 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/50"
            @input="handleFilterChange"
          />
        </div>

        <select
          v-model="filters.projectId"
          class="h-9 rounded-lg border border-gray-200 px-2.5 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus-visible:outline-none"
          @change="handleFilterChange"
        >
          <option value="">全部项目</option>
          <option v-for="p in projects" :key="p.id" :value="p.id">{{ p.name }}</option>
        </select>

        <select
          v-model="filters.status"
          class="h-9 rounded-lg border border-gray-200 px-2.5 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus-visible:outline-none"
          @change="handleFilterChange"
        >
          <option value="">全部状态</option>
          <option value="todo">待办</option>
          <option value="in_progress">进行中</option>
          <option value="in_review">审核中</option>
          <option value="done">已完成</option>
        </select>

        <select
          v-model="filters.priority"
          class="h-9 rounded-lg border border-gray-200 px-2.5 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus-visible:outline-none"
          @change="handleFilterChange"
        >
          <option value="">全部优先级</option>
          <option value="P0">P0 紧急</option>
          <option value="P1">P1 高</option>
          <option value="P2">P2 中</option>
          <option value="P3">P3 低</option>
        </select>

        <select
          v-model="filters.type"
          class="h-9 rounded-lg border border-gray-200 px-2.5 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus-visible:outline-none"
          @change="handleFilterChange"
        >
          <option value="">全部类型</option>
          <option value="task">任务</option>
          <option value="bug">缺陷</option>
          <option value="feature">功能</option>
          <option value="improvement">优化</option>
          <option value="milestone">里程碑</option>
        </select>

        <select
          v-model="filters.assigneeId"
          class="h-9 rounded-lg border border-gray-200 px-2.5 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white focus:border-brandColor focus-visible:outline-none"
          @change="handleFilterChange"
        >
          <option value="">全部负责人</option>
          <option v-for="u in users" :key="u.id" :value="u.id">{{ u.name }}</option>
        </select>
      </div>
    </div>

    <!-- 看板视图 -->
    <div v-if="viewType === 'kanban'" class="flex gap-4 overflow-x-auto pb-4">
      <div
        v-for="column in kanbanColumns"
        :key="column.key"
        class="kanban-column flex min-w-[320px] flex-col rounded-2xl bg-gray-50 shadow-sm dark:bg-gray-900"
        @dragover.prevent
        @dragenter.prevent="handleDragEnter($event, column)"
        @dragleave="handleDragLeave($event)"
        @drop="handleDrop($event, column)"
      >
        <!-- 列标题 -->
        <div
          class="flex items-center justify-between border-b border-gray-100 bg-white px-4 py-3 rounded-t-2xl dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="flex items-center gap-2">
            <span class="h-2.5 w-2.5 rounded-full" :class="column.color"></span>
            <h3 class="font-semibold dark:text-white">{{ column.label }}</h3>
            <span
              class="rounded-full bg-gray-200 px-2 py-0.5 text-xs dark:bg-gray-700 dark:text-gray-300"
            >
              {{ column.tasks.length }}
            </span>
          </div>
        </div>

        <!-- 任务卡片列表 -->
        <div class="flex flex-col gap-2 p-3 min-h-[100px]">
          <!-- 骨架屏 -->
          <template v-if="kanbanLoading">
            <div
              v-for="n in 2"
              :key="'sk-' + column.key + n"
              class="rounded-lg border border-gray-200 bg-white p-3 dark:border-gray-700 dark:bg-gray-800 animate-pulse"
            >
              <div class="flex gap-2 mb-2">
                <div class="h-4 w-12 rounded bg-gray-200 dark:bg-gray-700"></div>
                <div class="h-4 w-8 rounded bg-gray-200 dark:bg-gray-700"></div>
              </div>
              <div class="h-4 w-3/4 rounded bg-gray-200 dark:bg-gray-700 mb-2"></div>
              <div class="h-3 w-1/2 rounded bg-gray-100 dark:bg-gray-700"></div>
            </div>
          </template>
          <!-- 真实卡片 -->
          <template v-else>
            <div
              v-for="task in column.tasks"
              :key="task.id"
              class="task-card cursor-pointer rounded-lg border border-gray-200 bg-white p-3 transition-all hover:shadow-md dark:border-gray-700 dark:bg-gray-800"
              draggable="true"
              @dragstart="handleDragStart($event, task, column)"
              @dragend="handleDragEnd"
              @click="openTaskDetail(task.id)"
            >
              <!-- 类型 + 优先级 -->
              <div class="mb-2 flex items-center gap-2">
                <span
                  class="rounded px-1.5 py-0.5 text-xs font-medium"
                  :class="getTypeClass(task.type)"
                >
                  {{ getTypeLabel(task.type) }}
                </span>
                <span
                  class="rounded px-1.5 py-0.5 text-xs font-medium"
                  :class="getPriorityClass(task.priority)"
                >
                  {{ task.priority }}
                </span>
              </div>

              <!-- 标题 -->
              <h4 class="mb-2 font-semibold text-gray-800 dark:text-white text-sm">
                {{ task.title }}
              </h4>

              <!-- 项目 -->
              <div v-if="task.projectName" class="mb-2 text-xs text-gray-500 dark:text-gray-400">
                <span class="icon-folder mr-1"></span>
                {{ task.projectName }}
              </div>

              <!-- 标签 -->
              <div v-if="task.labels && task.labels.length" class="mb-2 flex flex-wrap gap-1">
                <span
                  v-for="label in task.labels"
                  :key="label.id"
                  class="rounded-full px-2 py-0.5 text-xs text-white"
                  :style="{ backgroundColor: label.color }"
                >
                  {{ label.name }}
                </span>
              </div>

              <!-- 底部信息 -->
              <div
                class="flex items-center justify-between text-xs text-gray-500 dark:text-gray-400"
              >
                <div class="flex items-center gap-2">
                  <span
                    v-if="task.dueDate"
                    class="flex items-center gap-1"
                    :class="isOverdue(task.dueDate) ? 'text-red-500' : ''"
                  >
                    <span class="icon-calendar"></span>
                    {{ formatDate(task.dueDate) }}
                  </span>
                  <span v-if="task.subtaskCount" class="flex items-center gap-1">
                    <span class="icon-tree"></span>
                    {{ task.subtaskCount }}
                  </span>
                  <span v-if="task.commentCount" class="flex items-center gap-1">
                    <span class="icon-comment"></span>
                    {{ task.commentCount }}
                  </span>
                </div>
                <div v-if="task.assigneeName" class="flex items-center gap-1">
                  <div
                    class="flex h-5 w-5 items-center justify-center rounded-full bg-brandColor text-xs font-semibold text-white"
                  >
                    {{ task.assigneeName.charAt(0) }}
                  </div>
                </div>
              </div>
            </div>

            <!-- 空状态 -->
            <div
              v-if="column.tasks.length === 0"
              class="flex flex-col items-center justify-center py-8 text-gray-400"
            >
              <span class="icon-empty text-4xl"></span>
              <p class="mt-2 text-sm">暂无任务</p>
            </div>
          </template>
        </div>
      </div>
    </div>

    <!-- 列表视图 -->
    <div v-else class="rounded-2xl bg-white shadow-sm overflow-hidden dark:bg-gray-900">
      <LoadingSpinner v-if="tableLoading" />
      <div v-else>
        <div class="overflow-x-auto">
          <div class="min-w-[920px]">
            <!-- 表头 -->
            <div
              class="grid grid-cols-[.5fr_2fr_1fr_1fr_1fr_1fr_1fr] items-center border-b border-gray-100 px-4 py-2.5 text-sm font-medium text-gray-600 dark:border-gray-800 dark:text-gray-300"
            >
              <span>ID</span>
              <span>标题</span>
              <span>状态</span>
              <span>优先级</span>
              <span>类型</span>
              <span>负责人</span>
              <span>截止日期</span>
            </div>
            <!-- 数据行（虚拟滚动） -->
            <div
              ref="tableParentRef"
              class="relative max-h-[60vh] overflow-y-auto"
              :class="tableData.length === 0 ? 'max-h-none overflow-visible' : ''"
            >
              <div
                v-if="tableData.length > 0"
                class="relative w-full"
                :style="{ height: `${rowVirtualizer.getTotalSize()}px` }"
              >
                <div
                  v-for="virtualRow in rowVirtualizer.getVirtualItems()"
                  :key="virtualRow.key"
                  class="absolute left-0 top-0 w-full"
                  :style="{ transform: `translateY(${virtualRow.start}px)` }"
                >
                  <div
                    v-if="tableData[virtualRow.index]"
                    class="grid grid-cols-[.5fr_2fr_1fr_1fr_1fr_1fr_1fr] items-center border-b px-4 py-2.5 text-sm transition-all hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950"
                  >
                    <span class="text-gray-500 dark:text-gray-400">
                      {{ tableData[virtualRow.index].id }}
                    </span>
                    <router-link
                      :to="buildTaskDetailRoute(tableData[virtualRow.index].id)"
                      class="truncate pr-2 font-semibold text-brandColor hover:underline"
                    >
                      {{ tableData[virtualRow.index].title }}
                    </router-link>
                    <span>
                      <span
                        class="rounded-full px-2 py-1 text-xs font-medium"
                        :class="getStatusClass(tableData[virtualRow.index].status)"
                      >
                        {{ getStatusLabel(tableData[virtualRow.index].status) }}
                      </span>
                    </span>
                    <span>
                      <span
                        class="rounded px-1.5 py-0.5 text-xs font-medium"
                        :class="getPriorityClass(tableData[virtualRow.index].priority)"
                      >
                        {{ tableData[virtualRow.index].priority }}
                      </span>
                    </span>
                    <span>
                      <span
                        class="rounded px-1.5 py-0.5 text-xs font-medium"
                        :class="getTypeClass(tableData[virtualRow.index].type)"
                      >
                        {{ getTypeLabel(tableData[virtualRow.index].type) }}
                      </span>
                    </span>
                    <span class="text-gray-700 dark:text-gray-300">
                      {{ tableData[virtualRow.index].assigneeName || '-' }}
                    </span>
                    <div class="flex items-center justify-between">
                      <span
                        class="text-gray-500 dark:text-gray-400"
                        :class="
                          isOverdue(tableData[virtualRow.index].dueDate) ? 'text-red-500' : ''
                        "
                      >
                        {{
                          tableData[virtualRow.index].dueDate
                            ? formatDate(tableData[virtualRow.index].dueDate)
                            : '-'
                        }}
                      </span>
                      <div class="flex items-center gap-1">
                        <button
                          type="button"
                          class="inline-flex min-h-[36px] min-w-[36px] items-center justify-center rounded-md p-1.5 text-xl transition-all hover:bg-gray-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70 dark:hover:bg-gray-800"
                          :aria-label="`编辑任务 ${tableData[virtualRow.index].title}`"
                          @click.prevent="openTaskEdit(tableData[virtualRow.index].id)"
                        >
                          <span class="icon-edit"></span>
                        </button>
                        <button
                          type="button"
                          class="inline-flex min-h-[36px] min-w-[36px] items-center justify-center rounded-md p-1.5 text-xl text-red-500 transition-all hover:bg-gray-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-red-300 dark:hover:bg-gray-800"
                          :aria-label="`删除任务 ${tableData[virtualRow.index].title}`"
                          @click.prevent="handleDelete(tableData[virtualRow.index].id)"
                        >
                          <span class="icon-delete"></span>
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            <!-- 空数据 -->
            <div v-if="tableData.length === 0" class="py-12 text-center text-gray-500">
              {{ taskListPanel?.emptyState || '暂无任务数据' }}
            </div>
          </div>
        </div>
        <!-- 分页 -->
        <div
          v-if="totalRecords > 0"
          class="flex items-center justify-between border-t px-4 py-3 dark:border-gray-800"
        >
          <span class="text-sm text-gray-500">共 {{ totalRecords }} 条</span>
          <div class="flex items-center gap-2">
            <button
              class="rounded-md border px-3 py-1 text-sm dark:border-gray-700 dark:text-gray-300 disabled:opacity-50"
              :disabled="currentPage <= 1"
              @click="prevPage"
            >
              上一页
            </button>
            <span class="text-sm text-gray-600 dark:text-gray-300">
              {{ currentPage }} / {{ totalPages }}
            </span>
            <button
              class="rounded-md border px-3 py-1 text-sm dark:border-gray-700 dark:text-gray-300 disabled:opacity-50"
              :disabled="currentPage >= totalPages"
              @click="nextPage"
            >
              下一页
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, reactive, onMounted, onUnmounted, watch, computed } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import { useVirtualizer } from '@tanstack/vue-virtual'
  import { formatDate, extractList } from '@/utils/formatters'
  import { getProjects } from '@/api/project'
  import { getTasks, getTaskKanban, deleteTask, moveTask } from '@/api/task'
  import { loadAssignableUsers } from './composables/useTaskForm.js'
  import {
    buildTaskDetailRoute as buildTaskDetailRouteEntry,
    buildTaskEditRoute,
    buildTaskCreateRoute,
    buildTaskListTrackingPanel,
  } from './composables/listTracking.js'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
  } from '../shared/composables/sourceContext.js'

  const router = useRouter()
  const route = useRoute()

  // 视图类型
  const viewType = ref('kanban')

  // 筛选条件
  const filters = reactive({
    search: '',
    projectId: '',
    status: '',
    priority: '',
    type: '',
    assigneeId: '',
  })

  // 选项数据
  const projects = ref([])
  const users = ref([])

  // 看板数据
  const kanbanColumns = ref([
    { key: 'todo', label: '待办', color: 'bg-gray-400', tasks: [] },
    { key: 'in_progress', label: '进行中', color: 'bg-blue-500', tasks: [] },
    { key: 'in_review', label: '审核中', color: 'bg-yellow-500', tasks: [] },
    { key: 'done', label: '已完成', color: 'bg-green-500', tasks: [] },
  ])

  // 看板加载状态
  const kanbanLoading = ref(true)

  // 拖拽状态
  const draggedTask = ref(null)
  const draggedFromColumn = ref(null)
  const isDragging = ref(false)

  // 表格数据
  const tableData = ref([])
  const tableLoading = ref(false)
  const currentPage = ref(1)
  const totalRecords = ref(0)
  const totalPages = computed(() => Math.ceil(totalRecords.value / 15))
  const sourceContext = computed(() => buildSourceContext(route.query))
  const returnTo = computed(() => sourceContext.value.returnTo)
  const routeQueryBase = computed(() => buildRouteQueryBase(sourceContext.value))
  const isSourceEntry = computed(() => !!sourceContext.value.from || !!sourceContext.value.returnTo)
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))
  const hasClientScope = computed(
    () =>
      Boolean(sourceContext.value.clientId || sourceContext.value.clientName) &&
      Boolean(sourceContext.value.from || sourceContext.value.returnTo)
  )

  const normalizeText = value => (typeof value === 'string' ? value.trim() : '')
  const normalizeId = value => {
    const textValue = normalizeText(value)
    if (textValue) return textValue
    const numberValue = Number(value)
    return Number.isFinite(numberValue) ? String(numberValue) : ''
  }
  const matchesClientContext = record => {
    if (!hasClientScope.value) return true

    const routeClientId = normalizeId(sourceContext.value.clientId)
    const routeClientName = normalizeText(sourceContext.value.clientName)
    if (!routeClientId && !routeClientName) return true

    const recordClientId = normalizeId(record?.clientId ?? record?.client_id)
    const recordClientName = normalizeText(record?.clientName ?? record?.client_name)
    const recordProjectClientId = normalizeId(record?.projectClientId ?? record?.project_client_id)
    const recordProjectClientName = normalizeText(
      record?.projectClientName ?? record?.project_client_name
    )

    if (routeClientId && [recordClientId, recordProjectClientId].includes(routeClientId))
      return true
    if (routeClientName) {
      // 某些接口不返回 clientName，避免误筛空。
      if (!recordClientName && !recordProjectClientName) return true
      if ([recordClientName, recordProjectClientName].includes(routeClientName)) return true
    }
    return false
  }
  const selectedProject = computed(
    () => projects.value.find(project => String(project.id) === String(filters.projectId)) || null
  )
  const projectDetailRoute = computed(() => {
    if (!selectedProject.value?.id) return null
    return {
      path: `/projects/${selectedProject.value.id}`,
      query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
    }
  })
  const defaultCreateRoute = computed(() =>
    buildTaskCreateRoute({
      projectId: filters.projectId || undefined,
      projectName: selectedProject.value?.name,
      routeQueryBase: routeQueryBase.value,
      clientId: sourceContext.value.clientId,
      clientName: sourceContext.value.clientName,
      focus: sourceContext.value.focus,
    })
  )
  const currentTaskRecords = computed(() =>
    viewType.value === 'kanban'
      ? kanbanColumns.value.flatMap(column => (Array.isArray(column.tasks) ? column.tasks : []))
      : tableData.value
  )
  const taskListPanel = computed(() =>
    buildTaskListTrackingPanel(currentTaskRecords.value, {
      project: selectedProject.value,
      projectId: filters.projectId || undefined,
      routeQueryBase: routeQueryBase.value,
      totalRecords: totalRecords.value || currentTaskRecords.value.length,
      clientId: sourceContext.value.clientId,
      clientName: sourceContext.value.clientName,
      focus: sourceContext.value.focus,
    })
  )

  const tableParentRef = ref(null)
  const rowVirtualizer = useVirtualizer({
    count: computed(() => tableData.value.length),
    getScrollElement: () => tableParentRef.value,
    estimateSize: () => 48,
    overscan: 5,
  })

  const prevPage = () => {
    if (currentPage.value <= 1) return
    currentPage.value--
    loadTableData()
  }

  const nextPage = () => {
    if (currentPage.value >= totalPages.value) return
    currentPage.value++
    loadTableData()
  }

  // 从 URL 中提取 projectId 参数
  if (sourceContext.value && typeof route.query.projectId === 'string' && route.query.projectId) {
    filters.projectId = route.query.projectId
  }

  const getPanelToneClass = tone => {
    const map = {
      primary: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-200',
      success: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      warning: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-300',
      info: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200',
    }
    return map[tone] || map.info
  }

  const buildTaskDetailRoute = taskId => buildTaskDetailRouteEntry(taskId, routeQueryBase.value)

  const openTaskDetail = taskId => {
    router.push(buildTaskDetailRoute(taskId))
  }

  const openTaskEdit = taskId => {
    router.push(buildTaskEditRoute(taskId, routeQueryBase.value))
  }

  const openPanelAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  // 加载选项数据
  const loadOptions = async () => {
    const projectParams = { size: 100 }
    if (hasClientScope.value && sourceContext.value.clientId) {
      projectParams.clientId = sourceContext.value.clientId
    }
    if (hasClientScope.value && sourceContext.value.clientName) {
      projectParams.clientName = sourceContext.value.clientName
    }
    const [projectResult, userResult] = await Promise.allSettled([
      getProjects(projectParams),
      loadAssignableUsers(),
    ])

    if (projectResult.status === 'fulfilled') {
      const projectRes = projectResult.value
      projects.value = extractList(projectRes).filter(matchesClientContext)
    } else {
      console.error('加载项目选项失败:', projectResult.reason)
      projects.value = []
    }

    if (userResult.status === 'fulfilled') {
      users.value = userResult.value
      return
    }

    console.error('加载用户选项失败:', userResult.reason)
    users.value = []
  }

  // 加载看板数据
  const loadKanbanData = async () => {
    kanbanLoading.value = true
    try {
      const params = {}
      if (filters.projectId) params.projectId = filters.projectId

      if (hasClientScope.value && sourceContext.value.clientId) {
        params.clientId = sourceContext.value.clientId
      }
      if (hasClientScope.value && sourceContext.value.clientName) {
        params.clientName = sourceContext.value.clientName
      }
      const response = await getTaskKanban(params)
      const data = response || {}

      kanbanColumns.value = [
        {
          key: 'todo',
          label: '待办',
          color: 'bg-gray-400',
          tasks: (data.todo || []).filter(matchesClientContext),
        },
        {
          key: 'in_progress',
          label: '进行中',
          color: 'bg-blue-500',
          tasks: (data.in_progress || []).filter(matchesClientContext),
        },
        {
          key: 'in_review',
          label: '审核中',
          color: 'bg-yellow-500',
          tasks: (data.in_review || []).filter(matchesClientContext),
        },
        {
          key: 'done',
          label: '已完成',
          color: 'bg-green-500',
          tasks: (data.done || []).filter(matchesClientContext),
        },
      ]

      // 应用前端筛选
      if (filters.priority || filters.type || filters.assigneeId || filters.search) {
        kanbanColumns.value.forEach(col => {
          col.tasks = col.tasks.filter(task => {
            if (filters.priority && task.priority !== filters.priority) return false
            if (filters.type && task.type !== filters.type) return false
            if (filters.assigneeId && task.assigneeId !== Number(filters.assigneeId)) return false
            if (filters.search && !task.title.toLowerCase().includes(filters.search.toLowerCase()))
              return false
            return true
          })
        })
      }
    } catch (error) {
      console.error('加载看板数据失败:', error)
      window.$toast.error('加载看板数据失败')
    } finally {
      kanbanLoading.value = false
    }
  }

  // 加载表格数据
  const loadTableData = async () => {
    tableLoading.value = true
    try {
      const params = {
        page: currentPage.value,
        perPage: 15,
      }
      if (filters.projectId) params.projectId = filters.projectId
      if (filters.status) params.status = filters.status
      if (filters.priority) params.priority = filters.priority
      if (filters.type) params.type = filters.type
      if (filters.assigneeId) params.assigneeId = filters.assigneeId
      if (filters.search) params.search = filters.search
      if (hasClientScope.value && sourceContext.value.clientId) {
        params.clientId = sourceContext.value.clientId
      }
      if (hasClientScope.value && sourceContext.value.clientName) {
        params.clientName = sourceContext.value.clientName
      }

      const response = await getTasks(params)
      const data = response
      const records = (data?.records || data?.data?.records || []).filter(matchesClientContext)
      tableData.value = records
      totalRecords.value = hasClientScope.value
        ? records.length
        : data?.total || data?.data?.total || 0
    } catch (error) {
      console.error('加载任务列表失败:', error)
      window.$toast.error('加载任务列表失败')
    } finally {
      tableLoading.value = false
    }
  }

  // 筛选变化
  let filterTimer = null
  const handleFilterChange = () => {
    clearTimeout(filterTimer)
    filterTimer = setTimeout(() => {
      currentPage.value = 1
      if (viewType.value === 'kanban') {
        loadKanbanData()
      } else {
        loadTableData()
      }
    }, 300)
  }

  // 删除任务
  const handleDelete = async id => {
    if (!confirm('确定要删除这个任务吗？')) return
    try {
      await deleteTask(id)
      window.$toast.success('任务已删除')
      if (viewType.value === 'kanban') {
        loadKanbanData()
      } else {
        loadTableData()
      }
    } catch (error) {
      console.error('删除失败:', error)
      window.$toast.error('删除失败')
    }
  }

  // 拖拽
  const handleDragStart = (event, task, fromColumn) => {
    isDragging.value = true
    draggedTask.value = task
    draggedFromColumn.value = fromColumn
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.setData('text/plain', JSON.stringify({ taskId: task.id }))
    event.target.classList.add('opacity-50')
  }

  const handleDragEnd = event => {
    isDragging.value = false
    draggedTask.value = null
    draggedFromColumn.value = null
    event.target.classList.remove('opacity-50')
    document.querySelectorAll('.kanban-column').forEach(col => {
      col.classList.remove('bg-blue-50', 'dark:bg-blue-900/20')
    })
  }

  const handleDragEnter = (event, _column) => {
    if (!isDragging.value) return
    event.currentTarget.classList.add('bg-blue-50', 'dark:bg-blue-900/20')
  }

  const handleDragLeave = event => {
    event.currentTarget.classList.remove('bg-blue-50', 'dark:bg-blue-900/20')
  }

  const handleDrop = async (event, toColumn) => {
    event.preventDefault()
    event.currentTarget.classList.remove('bg-blue-50', 'dark:bg-blue-900/20')

    if (!draggedTask.value || !draggedFromColumn.value) return
    if (draggedFromColumn.value.key === toColumn.key) return

    const task = draggedTask.value
    const fromColumn = draggedFromColumn.value

    // 乐观更新 UI
    const fromIdx = kanbanColumns.value.findIndex(c => c.key === fromColumn.key)
    const toIdx = kanbanColumns.value.findIndex(c => c.key === toColumn.key)

    if (fromIdx !== -1 && toIdx !== -1) {
      const taskIdx = kanbanColumns.value[fromIdx].tasks.findIndex(t => t.id === task.id)
      if (taskIdx !== -1) {
        kanbanColumns.value[fromIdx].tasks.splice(taskIdx, 1)
      }
      task.status = toColumn.key
      kanbanColumns.value[toIdx].tasks.push(task)
    }

    try {
      await moveTask(task.id, { status: toColumn.key })
      window.$toast.success('任务状态已更新')
    } catch (error) {
      console.error('更新任务状态失败:', error)
      window.$toast.error('更新失败，正在恢复')
      loadKanbanData()
    }
  }

  // 工具函数
  const getStatusLabel = status => {
    const map = { todo: '待办', in_progress: '进行中', in_review: '审核中', done: '已完成' }
    return map[status] || status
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
    return map[type] || type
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

  const isOverdue = dueDate => {
    if (!dueDate) return false
    return new Date(dueDate) < new Date(new Date().toDateString())
  }

  // 监听视图切换
  watch(viewType, newVal => {
    if (newVal === 'kanban') {
      loadKanbanData()
    } else {
      loadTableData()
    }
  })

  watch(
    () => route.query.projectId,
    value => {
      const nextProjectId = Array.isArray(value)
        ? value[0] || ''
        : typeof value === 'string'
          ? value
          : ''
      if (nextProjectId === String(filters.projectId || '')) return
      filters.projectId = nextProjectId
      handleFilterChange()
    }
  )

  const onAiRefresh = target => {
    if (typeof target !== 'string') return
    if (target.startsWith('task:')) {
      if (viewType.value === 'kanban') {
        loadKanbanData()
      } else {
        loadTableData()
      }
    }
  }

  onMounted(() => {
    loadOptions()
    if (viewType.value === 'kanban') {
      loadKanbanData()
    } else {
      loadTableData()
    }
    window.emitter?.on('ai-data-refresh', onAiRefresh)
  })

  onUnmounted(() => {
    window.emitter?.off('ai-data-refresh', onAiRefresh)
  })
</script>

<style scoped>
  .task-card {
    transition:
      transform 0.2s ease,
      box-shadow 0.2s ease,
      opacity 0.2s ease;
  }

  .task-card:active {
    cursor: grabbing;
  }

  .task-card.opacity-50 {
    opacity: 0.5;
  }

  .kanban-column {
    transition: background-color 0.2s ease;
  }
</style>
