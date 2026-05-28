<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">
        {{ project.name || '加载中...' }}
      </h1>

      <div class="flex items-center gap-x-2.5">
        <router-link :to="projectEditRoute" class="secondary-button">编辑</router-link>
        <button v-if="project.status !== '已完成'" class="primary-button" @click="markAsCompleted">
          标记完成
        </button>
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
              ? `当前项目来自${sourceLabel}的续约链路，可继续查看任务、补充复盘或安排收口动作。`
              : `当前项目来自${sourceLabel}，可继续查看任务或返回来源页。`
          }}
        </p>
        <button
          type="button"
          class="text-brandColor hover:underline"
          data-testid="project-return-insights"
          @click="goBackToInsights"
        >
          {{ sourceBackLabel }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="loading" />

    <div v-else class="flex gap-3 max-xl:flex-wrap">
      <!-- Left Column: Basic Info -->
      <div class="flex flex-1 flex-col gap-3">
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="flex items-center justify-between mb-4">
            <h3 class="text-lg font-semibold text-gray-800 dark:text-white">项目信息</h3>
            <span
              class="px-2 py-1 rounded-full text-xs font-medium"
              :class="getStatusClass(project.status)"
            >
              {{ project.status }}
            </span>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <p class="text-xs text-gray-500">类型</p>
              <p class="font-medium text-gray-800 dark:text-white">{{ project.type }}</p>
            </div>
            <div>
              <p class="text-xs text-gray-500">健康分</p>
              <p class="font-medium" :class="getHealthClass(project.healthScore)">
                {{ project.healthScore }}
              </p>
            </div>
            <div>
              <p class="text-xs text-gray-500">开始日期</p>
              <p class="font-medium text-gray-800 dark:text-white">
                {{ project.startDate || '-' }}
              </p>
            </div>
            <div>
              <p class="text-xs text-gray-500">结束日期</p>
              <p class="font-medium text-gray-800 dark:text-white">{{ project.endDate || '-' }}</p>
            </div>
            <div>
              <p class="text-xs text-gray-500">预算</p>
              <p class="font-medium text-gray-800 dark:text-white">
                {{ formatCurrency(project.budget) }}
              </p>
            </div>
          </div>

          <div class="mt-4">
            <p class="text-xs text-gray-500 mb-1">描述</p>
            <p class="text-sm text-gray-700 dark:text-gray-300 whitespace-pre-line">
              {{ project.description || '暂无描述' }}
            </p>
          </div>
        </div>

        <!-- Attachments -->
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <h3 class="text-lg font-semibold text-gray-800 dark:text-white mb-4">附件</h3>
          <FileUpload
            v-model="attachments"
            entity-type="project"
            :entity-id="Number(route.params.id)"
          />
        </div>

        <!-- Linked Documents (Knowledge Base) -->
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="flex items-center justify-between mb-4">
            <h3 class="text-lg font-semibold text-gray-800 dark:text-white">关联知识库文档</h3>
            <button class="text-sm text-brandColor hover:underline" @click="linkDocument">
              <span class="icon-add mr-1"></span>
              关联
            </button>
          </div>

          <div v-if="project.linkedDocuments && project.linkedDocuments.length > 0">
            <div class="space-y-2">
              <div
                v-for="doc in project.linkedDocuments"
                :key="doc.id"
                class="flex items-center gap-3 p-2 bg-blue-50 dark:bg-blue-900/20 rounded cursor-pointer hover:bg-blue-100 dark:hover:bg-blue-900/30 transition-colors"
                @click="router.push(`/knowledge/spaces/${doc.spaceId}/documents`)"
              >
                <span class="icon-document text-brandColor text-lg"></span>
                <div class="flex-1 min-w-0">
                  <p class="text-sm font-medium text-gray-900 dark:text-white truncate">
                    {{ doc.title }}
                  </p>
                  <p class="text-xs text-gray-500">{{ doc.spaceName }}</p>
                </div>
                <span class="icon-right-arrow text-gray-400 text-xs"></span>
              </div>
            </div>
          </div>
          <div
            v-else
            class="text-center py-6 text-gray-500 bg-gray-50 dark:bg-gray-800 rounded-lg border border-dashed border-gray-300 dark:border-gray-700"
          >
            <span class="icon-document text-2xl text-gray-400 mb-2 block"></span>
            <p class="text-sm">暂无关联文档</p>
            <button class="text-xs text-brandColor mt-2 hover:underline" @click="linkDocument">
              关联现有文档或创建新文档
            </button>
          </div>
        </div>

        <!-- Task Overview -->
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="flex items-center justify-between mb-4">
            <h3 class="text-lg font-semibold text-gray-800 dark:text-white">任务概览</h3>
            <router-link :to="taskListRoute" class="text-sm text-brandColor hover:underline">
              查看全部
            </router-link>
          </div>

          <div v-if="taskStats" class="space-y-4">
            <!-- Stats Cards -->
            <div class="grid grid-cols-4 gap-3">
              <div class="rounded-lg bg-gray-50 p-3 text-center dark:bg-gray-800">
                <p class="text-2xl font-bold text-gray-800 dark:text-white">
                  {{ taskStats.todoCount || 0 }}
                </p>
                <p class="text-xs text-gray-500">待办</p>
              </div>
              <div class="rounded-lg bg-blue-50 p-3 text-center dark:bg-blue-900/20">
                <p class="text-2xl font-bold text-blue-600">{{ taskStats.inProgressCount || 0 }}</p>
                <p class="text-xs text-gray-500">进行中</p>
              </div>
              <div class="rounded-lg bg-yellow-50 p-3 text-center dark:bg-yellow-900/20">
                <p class="text-2xl font-bold text-yellow-600">{{ taskStats.inReviewCount || 0 }}</p>
                <p class="text-xs text-gray-500">审核中</p>
              </div>
              <div class="rounded-lg bg-green-50 p-3 text-center dark:bg-green-900/20">
                <p class="text-2xl font-bold text-green-600">{{ taskStats.doneCount || 0 }}</p>
                <p class="text-xs text-gray-500">已完成</p>
              </div>
            </div>

            <!-- Progress Bar -->
            <div v-if="taskStats.total > 0">
              <div class="flex items-center justify-between mb-1">
                <span class="text-xs text-gray-500">完成进度</span>
                <span class="text-xs font-medium text-gray-800 dark:text-white">
                  {{ Math.round(taskStats.completionRate || 0) }}%
                </span>
              </div>
              <div class="h-2 w-full rounded-full bg-gray-200 dark:bg-gray-700">
                <div
                  class="h-2 rounded-full bg-green-500 transition-all"
                  :style="{ width: (taskStats.completionRate || 0) + '%' }"
                ></div>
              </div>
            </div>

            <div v-if="trackingOverview" class="grid grid-cols-3 gap-2">
              <div
                class="rounded-md border border-red-200 bg-red-50 p-2 text-center dark:border-red-900/40 dark:bg-red-900/20"
              >
                <p class="text-lg font-bold text-red-600">
                  {{ trackingOverview.overdueTasks || 0 }}
                </p>
                <p class="text-[11px] text-red-700 dark:text-red-300">逾期任务</p>
              </div>
              <div
                class="rounded-md border border-amber-200 bg-amber-50 p-2 text-center dark:border-amber-900/40 dark:bg-amber-900/20"
              >
                <p class="text-lg font-bold text-amber-600">
                  {{ trackingOverview.dueIn7DaysTasks || 0 }}
                </p>
                <p class="text-[11px] text-amber-700 dark:text-amber-300">7天内到期</p>
              </div>
              <div
                class="rounded-md border border-blue-200 bg-blue-50 p-2 text-center dark:border-blue-900/40 dark:bg-blue-900/20"
              >
                <p class="text-lg font-bold text-blue-600">
                  {{ trackingOverview.highPriorityOpenTasks || 0 }}
                </p>
                <p class="text-[11px] text-blue-700 dark:text-blue-300">高优先级未完</p>
              </div>
            </div>

            <div
              v-if="trackingOverview?.expectedRate != null"
              class="rounded-md bg-gray-50 px-3 py-2 text-xs dark:bg-gray-800"
            >
              <span class="text-gray-500">时间线目标：</span>
              <span class="font-medium text-gray-800 dark:text-gray-200">
                {{ Math.round(trackingOverview.expectedRate) }}%
              </span>
              <span class="ml-3 text-gray-500">进度偏差：</span>
              <span
                :class="(trackingOverview.progressGap || 0) < 0 ? 'text-red-600' : 'text-green-600'"
              >
                {{ Math.round(trackingOverview.progressGap || 0) }}%
              </span>
            </div>

            <!-- Recent Tasks -->
            <div v-if="recentTasks.length > 0" class="space-y-2">
              <p class="text-xs text-gray-500">最近任务</p>
              <div
                v-for="t in recentTasks"
                :key="t.id"
                class="flex items-center justify-between rounded-md border p-2 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800 cursor-pointer"
                @click="openTaskDetail(t.id)"
              >
                <div class="flex items-center gap-2 min-w-0">
                  <span
                    class="rounded-full px-1.5 py-0.5 text-xs font-medium"
                    :class="{
                      'bg-gray-100 text-gray-800 dark:bg-gray-700 dark:text-gray-300':
                        t.status === 'todo',
                      'bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200':
                        t.status === 'in_progress',
                      'bg-yellow-100 text-yellow-800 dark:bg-yellow-900 dark:text-yellow-200':
                        t.status === 'in_review',
                      'bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200':
                        t.status === 'done',
                    }"
                  >
                    {{
                      { todo: '待办', in_progress: '进行中', in_review: '审核中', done: '已完成' }[
                        t.status
                      ] || t.status
                    }}
                  </span>
                  <span class="text-sm text-gray-800 dark:text-white truncate">{{ t.title }}</span>
                </div>
                <span v-if="t.assigneeName" class="text-xs text-gray-500 flex-shrink-0 ml-2">
                  {{ t.assigneeName }}
                </span>
              </div>
            </div>

            <div v-if="taskStats.total === 0" class="text-center py-4 text-gray-500">
              <p class="text-sm">暂无任务</p>
              <router-link
                :to="defaultTaskCreateRoute"
                class="text-xs text-brandColor mt-1 hover:underline inline-block"
              >
                创建第一个任务
              </router-link>
            </div>
          </div>

          <div v-else class="text-center py-4 text-gray-500 text-sm">加载中...</div>
        </div>
      </div>

      <!-- Right Column: AI Suggestions -->
      <div class="w-[360px] max-w-full flex flex-col gap-3">
        <div
          v-if="projectExecutionPanel"
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          data-testid="project-action-panel"
          data-tour="project-detail-actions"
        >
          <div class="mb-4 flex items-start justify-between gap-3">
            <div>
              <p class="text-xs font-medium uppercase tracking-[0.2em] text-blue-500">项目跟进</p>
              <h3 class="mt-1 text-lg font-semibold text-gray-800 dark:text-white">
                下一步行动面板
              </h3>
            </div>
            <span
              class="rounded-full px-2.5 py-1 text-xs font-medium"
              :class="getPanelToneClass(projectExecutionPanel.currentStage.tone)"
            >
              {{ projectExecutionPanel.currentStage.label }}
            </span>
          </div>

          <p class="text-sm leading-6 text-gray-600 dark:text-gray-300">
            {{ projectExecutionPanel.currentStage.reason }}
          </p>

          <div class="mt-4 grid grid-cols-2 gap-2">
            <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
              <p class="text-xs text-gray-500">当前完成率</p>
              <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                {{ Math.round(projectExecutionPanel.summary.completionRate) }}%
              </p>
            </div>
            <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
              <p class="text-xs text-gray-500">目标进度</p>
              <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                {{ Math.round(projectExecutionPanel.summary.expectedRate) }}%
              </p>
            </div>
            <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
              <p class="text-xs text-gray-500">进度偏差</p>
              <p
                class="mt-1 text-lg font-semibold"
                :class="
                  projectExecutionPanel.summary.progressGap < 0 ? 'text-red-600' : 'text-green-600'
                "
              >
                {{ Math.round(projectExecutionPanel.summary.progressGap) }}%
              </p>
            </div>
            <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
              <p class="text-xs text-gray-500">风险 / 逾期</p>
              <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                {{ projectExecutionPanel.summary.riskCount }} /
                {{ projectExecutionPanel.summary.overdueTasks }}
              </p>
            </div>
          </div>

          <div class="mt-4 grid gap-2 sm:grid-cols-4">
            <div
              v-for="stage in projectExecutionPanel.stages"
              :key="stage.key"
              class="rounded-lg border p-3"
              :class="getPanelStageClass(stage.status)"
              data-testid="project-action-stage"
            >
              <div class="mb-2 flex items-center justify-between gap-2">
                <span class="text-sm font-semibold">{{ stage.label }}</span>
                <span class="text-[11px] font-medium">
                  {{
                    getMilestoneStatusText(
                      stage.status === 'done'
                        ? 'done'
                        : stage.status === 'current'
                          ? 'in_progress'
                          : 'todo'
                    )
                  }}
                </span>
              </div>
              <p class="text-xs leading-5 opacity-80">{{ stage.summary }}</p>
            </div>
          </div>

          <div class="mt-4 grid gap-2">
            <button
              v-for="action in projectExecutionPanel.actions"
              :key="action.key"
              type="button"
              class="rounded-lg border border-gray-200 p-3 text-left transition hover:border-brandColor hover:bg-blue-50/70 dark:border-gray-700 dark:hover:border-brandColor dark:hover:bg-blue-900/10"
              data-testid="project-action-button"
              @click="openProjectAction(action)"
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

        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          data-tour="project-detail-overview"
        >
          <div class="flex items-center gap-2 mb-4">
            <span class="icon-magic text-brandColor text-xl"></span>
            <h3 class="text-lg font-semibold text-gray-800 dark:text-white">AI 智能建议</h3>
          </div>

          <div v-if="aiSuggestion" class="space-y-4">
            <div class="p-3 bg-blue-50 dark:bg-blue-900/20 rounded-lg">
              <h4 class="text-sm font-semibold text-blue-800 dark:text-blue-200 mb-2">
                💡 关键洞察
              </h4>
              <div
                v-safe-html="formatAiText(aiSuggestion.insights)"
                class="text-sm text-blue-700 dark:text-blue-300 leading-relaxed whitespace-pre-wrap"
              ></div>
            </div>

            <div class="p-3 bg-yellow-50 dark:bg-yellow-900/20 rounded-lg">
              <h4 class="text-sm font-semibold text-yellow-800 dark:text-yellow-200 mb-2">
                ⚠️ 风险预警
              </h4>
              <div
                v-safe-html="formatAiText(aiSuggestion.risks)"
                class="text-sm text-yellow-700 dark:text-yellow-300 leading-relaxed whitespace-pre-wrap"
              ></div>
            </div>

            <div class="p-3 bg-green-50 dark:bg-green-900/20 rounded-lg">
              <h4 class="text-sm font-semibold text-green-800 dark:text-green-200 mb-2">
                ✅ 执行建议
              </h4>
              <div
                v-safe-html="formatAiText(aiSuggestion.recommendations)"
                class="text-sm text-green-700 dark:text-green-300 leading-relaxed whitespace-pre-wrap"
              ></div>
            </div>

            <p class="text-xs text-gray-400 dark:text-gray-600 text-center mt-2">
              💡 项目描述写得越详细，AI 建议的质量越高
            </p>
          </div>

          <div v-else class="text-center py-8 text-gray-500">
            <p>正在分析项目数据...</p>
            <p class="text-xs mt-1 text-gray-400">💡 项目描述写得越详细，AI 建议的质量越高</p>
          </div>
        </div>

        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          data-tour="project-detail-documents"
        >
          <div class="mb-4 flex items-center justify-between">
            <h3 class="text-lg font-semibold text-gray-800 dark:text-white">里程碑节奏</h3>
            <router-link
              :to="milestoneTaskCreateRoute"
              class="text-xs text-brandColor hover:underline"
            >
              新建里程碑
            </router-link>
          </div>

          <div v-if="trackingOverview?.milestones?.length" class="space-y-3">
            <div
              v-for="(milestone, idx) in trackingOverview.milestones"
              :key="`${milestone.name}-${idx}`"
              class="rounded-md border border-gray-200 p-3 dark:border-gray-700"
            >
              <div class="mb-1 flex items-center justify-between gap-2">
                <p class="text-sm font-semibold text-gray-800 dark:text-white truncate">
                  {{ milestone.name }}
                </p>
                <span
                  class="rounded px-1.5 py-0.5 text-xs font-medium"
                  :class="getMilestoneStatusClass(milestone.status)"
                >
                  {{ getMilestoneStatusText(milestone.status) }}
                </span>
              </div>
              <div class="text-xs text-gray-500 space-y-1">
                <p>计划日期：{{ milestone.plannedDate || '-' }}</p>
                <p>目标进度：{{ milestone.targetRate ?? '-' }}%</p>
              </div>
            </div>
          </div>
          <div
            v-else
            class="rounded-md border border-dashed border-gray-300 py-6 text-center text-sm text-gray-500 dark:border-gray-700"
          >
            暂无里程碑任务（可创建 type=里程碑 的任务）
          </div>
        </div>

        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          data-tour="project-detail-tasks"
        >
          <div class="mb-4 flex items-center justify-between">
            <h3 class="text-lg font-semibold text-gray-800 dark:text-white">风险与问题台账</h3>
            <span class="text-xs text-gray-500">自动洞察</span>
          </div>

          <div v-if="trackingOverview?.riskItems?.length" class="space-y-3">
            <div
              v-for="(item, idx) in trackingOverview.riskItems"
              :key="`${item.title}-${idx}`"
              class="rounded-md border border-gray-200 p-3 dark:border-gray-700"
            >
              <div class="mb-1 flex items-center justify-between gap-2">
                <p class="text-sm font-semibold text-gray-800 dark:text-white truncate">
                  {{ item.title }}
                </p>
                <span
                  class="rounded px-1.5 py-0.5 text-xs font-medium"
                  :class="getSeverityClass(item.severity)"
                >
                  {{ getSeverityText(item.severity) }}
                </span>
              </div>
              <p class="mb-2 text-xs text-gray-600 dark:text-gray-300">{{ item.description }}</p>
              <p class="text-xs text-brandColor">{{ item.action }}</p>
            </div>
          </div>
          <div v-else class="text-center py-6 text-sm text-gray-500">正在生成风险洞察...</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, computed, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { escapeHtml } from '@/utils/html'
  import { fileApi } from '@/api'
  import FileUpload from '@/components/common/FileUpload.vue'
  import {
    getProject,
    getProjectAISuggestion,
    getProjectTaskStats,
    getProjectTrackingOverview,
    updateProjectStatus,
  } from '@/api/project'
  import { getTasks } from '@/api/task'
  import { buildProjectExecutionPanel } from './composables/detailTracking.js'
  import { extractList } from '@/utils/formatters'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
  } from '../shared/composables/sourceContext.js'

  const route = useRoute()
  const router = useRouter()
  const loading = ref(false)
  const project = ref({})
  const aiSuggestion = ref(null)
  const attachments = ref([])

  // 格式化 AI 文本：将编号列表分行显示
  const formatAiText = text => {
    if (!text) return ''
    // 在编号前换行（匹配 "；1." 或 "; 1." 或直接 "1." 开头的模式）
    let formatted = text.replace(/[；;]\s*(\d+)\.\s*/g, '\n\n$1. ')
    // 处理开头的编号
    formatted = formatted.replace(/^\s*(\d+)\.\s*/, '$1. ')
    return escapeHtml(formatted.trim()).replace(/\n/g, '<br>')
  }

  const taskStats = ref(null)
  const recentTasks = ref([])
  const trackingOverview = ref(null)
  const sourceContext = computed(() => buildSourceContext(route.query))
  const returnTo = computed(() => sourceContext.value.returnTo)
  const isSourceEntry = computed(() => !!sourceContext.value.from || !!sourceContext.value.returnTo)
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))
  const routeQueryBase = computed(() => buildRouteQueryBase(sourceContext.value))
  const projectEditRoute = computed(() => ({
    path: `/projects/${route.params.id}/edit`,
    query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
  }))
  const taskListRoute = computed(() => ({
    path: '/tasks',
    query: { projectId: route.params.id, ...routeQueryBase.value },
  }))
  const defaultTaskCreateRoute = computed(() => ({
    path: '/tasks/create',
    query: { projectId: route.params.id, ...routeQueryBase.value },
  }))
  const milestoneTaskCreateRoute = computed(() => ({
    path: '/tasks/create',
    query: { projectId: route.params.id, type: 'milestone', ...routeQueryBase.value },
  }))
  const projectExecutionPanel = computed(() =>
    buildProjectExecutionPanel(project.value, taskStats.value, trackingOverview.value, {
      projectId: route.params.id,
      routeQueryBase: routeQueryBase.value,
    })
  )

  const goBackToInsights = () => {
    if (returnTo.value) {
      router.push(returnTo.value)
      return
    }
    router.push('/projects')
  }

  const openTaskDetail = taskId => {
    if (!taskId) return
    router.push({
      path: `/tasks/${taskId}`,
      query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
    })
  }

  const openProjectAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  const loadProject = async () => {
    loading.value = true
    try {
      const response = await getProject(route.params.id)
      project.value = response
      // 并行加载详情附属数据，避免串行等待
      await Promise.allSettled([
        loadAiSuggestion(),
        loadTaskStats(),
        loadTrackingOverview(),
        loadAttachments(),
      ])
    } catch (error) {
      console.error('加载项目失败:', error)
      window.$toast.error('加载项目信息失败')
    } finally {
      loading.value = false
    }
  }

  const loadAiSuggestion = async () => {
    try {
      const response = await getProjectAISuggestion(route.params.id)
      aiSuggestion.value = response
    } catch (error) {
      console.error('加载AI建议失败:', error)
      aiSuggestion.value = null
    }
  }

  const loadTaskStats = async () => {
    try {
      const [statsRes, tasksRes] = await Promise.all([
        getProjectTaskStats(route.params.id),
        getTasks({ projectId: route.params.id, page: 1, perPage: 5 }),
      ])
      taskStats.value = statsRes || {}
      recentTasks.value = extractList(tasksRes)
    } catch (error) {
      console.error('加载任务统计失败:', error)
      taskStats.value = {
        total: 0,
        todoCount: 0,
        inProgressCount: 0,
        inReviewCount: 0,
        doneCount: 0,
        completionRate: 0,
      }
    }
  }

  const loadTrackingOverview = async () => {
    try {
      const response = await getProjectTrackingOverview(route.params.id)
      trackingOverview.value = response || null
    } catch (error) {
      console.error('加载追踪洞察失败:', error)
      trackingOverview.value = null
    }
  }

  const loadAttachments = async () => {
    try {
      const res = await fileApi.list('project', route.params.id)
      attachments.value = Array.isArray(res) ? res : res?.data || []
    } catch (e) {
      console.error('加载附件失败:', e)
    }
  }

  const markAsCompleted = async () => {
    if (!confirm('确定要标记为完成吗？')) return
    try {
      await updateProjectStatus(project.value.id, '已完成')
      window.$toast.success('已标记为完成')
      project.value.status = '已完成'
    } catch (error) {
      console.error('操作失败:', error)
      window.$toast.error('操作失败')
    }
  }

  const formatCurrency = value => {
    if (!value) return '-'
    return new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY' }).format(value)
  }

  const getStatusClass = status => {
    const map = {
      进行中: 'bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200',
      已完成: 'bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-200',
      延期: 'bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-200',
    }
    return map[status] || 'bg-gray-100 text-gray-800'
  }

  const getHealthClass = score => {
    if (score >= 80) return 'text-green-600'
    if (score >= 60) return 'text-yellow-600'
    return 'text-red-600'
  }

  const getMilestoneStatusText = status => {
    const map = {
      done: '已完成',
      in_progress: '进行中',
      delayed: '已延期',
      todo: '待开始',
    }
    return map[status] || status || '-'
  }

  const getMilestoneStatusClass = status => {
    const map = {
      done: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      in_progress: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-300',
      delayed: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-300',
      todo: 'bg-gray-100 text-gray-700 dark:bg-gray-700 dark:text-gray-300',
    }
    return map[status] || map.todo
  }

  const getPanelStageClass = status => {
    const map = {
      done: 'border-green-200 bg-green-50 text-green-700 dark:border-green-900/40 dark:bg-green-900/20 dark:text-green-300',
      current:
        'border-blue-200 bg-blue-50 text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200',
      pending:
        'border-gray-200 bg-gray-50 text-gray-600 dark:border-gray-700 dark:bg-gray-800/70 dark:text-gray-300',
    }
    return map[status] || map.pending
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

  const getSeverityText = severity => {
    const map = {
      high: '高风险',
      medium: '中风险',
      low: '低风险',
    }
    return map[severity] || '风险'
  }

  const getSeverityClass = severity => {
    const map = {
      high: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-300',
      medium: 'bg-yellow-100 text-yellow-700 dark:bg-yellow-900/30 dark:text-yellow-300',
      low: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
    }
    return map[severity] || map.medium
  }

  const linkDocument = () => {
    window.$toast.info('文档关联功能演示：请在知识库中管理文档')
    router.push('/knowledge')
  }

  onMounted(() => {
    loadProject()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-white px-3 py-1.5 text-sm font-semibold text-gray-900 shadow-sm ring-1 ring-inset ring-gray-300 hover:bg-gray-50 dark:bg-gray-800 dark:text-gray-200 dark:ring-gray-700 dark:hover:bg-gray-700;
  }
</style>
