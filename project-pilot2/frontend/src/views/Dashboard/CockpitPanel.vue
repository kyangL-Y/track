<template>
  <div
    class="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900"
    data-testid="dashboard-cockpit"
  >
    <div class="flex flex-wrap items-start justify-between gap-3">
      <div>
        <p class="text-xs font-medium uppercase tracking-[0.2em] text-blue-500">经营驾驶舱</p>
        <h2 class="mt-1 text-lg font-semibold text-slate-900 dark:text-slate-100">
          客户经营闭环总览
        </h2>
        <p class="mt-2 text-sm text-slate-500 dark:text-slate-400">
          覆盖续约提醒、任务联动和客户经营优先级，所有 CTA 都保留驾驶舱回链。
        </p>
      </div>
      <div
        class="rounded-xl bg-slate-50 px-3 py-2 text-xs text-slate-600 dark:bg-slate-800 dark:text-slate-300"
      >
        <p>
          客户 {{ model?.meta?.clientCount || 0 }} · 项目 {{ model?.meta?.projectCount || 0 }} ·
          任务 {{ model?.meta?.taskCount || 0 }}
        </p>
        <p class="mt-1">更新时间：{{ model?.meta?.updatedAt || '-' }}</p>
      </div>
    </div>

    <div
      v-if="loading"
      class="mt-4 rounded-xl bg-slate-50 px-4 py-6 text-sm text-slate-500 dark:bg-slate-800 dark:text-slate-300"
    >
      正在汇总客户经营驾驶舱数据...
    </div>
    <div v-else>
      <div
        v-if="error"
        class="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-700 dark:border-amber-900/40 dark:bg-amber-900/20 dark:text-amber-200"
      >
        <span>{{ error }}</span>
        <button
          type="button"
          class="inline-flex items-center justify-center rounded-md border border-amber-300 px-3 py-1.5 text-xs font-medium text-amber-700 hover:bg-amber-100 dark:border-amber-700 dark:text-amber-200 dark:hover:bg-amber-900/30"
          data-testid="dashboard-cockpit-retry"
          @click="retry"
        >
          重新加载
        </button>
      </div>
      <div class="mt-4 grid gap-4 lg:grid-cols-2 2xl:grid-cols-3">
        <section
          v-for="section in sections"
          :key="section.key"
          class="rounded-xl border border-slate-200 bg-slate-50/80 p-4 dark:border-slate-800 dark:bg-slate-800/60"
          :data-testid="`dashboard-cockpit-${section.key}`"
        >
          <div class="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <h3 class="text-base font-semibold text-slate-900 dark:text-slate-100">
                {{ section.title }}
              </h3>
              <p class="mt-2 text-sm leading-6 text-slate-500 dark:text-slate-400">
                {{ section.summary }}
              </p>
            </div>
            <span
              class="inline-flex w-fit shrink-0 self-start whitespace-nowrap rounded-full bg-white px-2.5 py-1 text-xs font-medium text-slate-600 shadow-sm dark:bg-slate-900 dark:text-slate-300"
            >
              {{ section.items.length }}
            </span>
          </div>

          <div v-if="section.items.length" class="mt-4 space-y-3">
            <article
              v-for="item in section.items"
              :key="item.key"
              class="rounded-xl border border-slate-200 bg-white p-3 dark:border-slate-700 dark:bg-slate-900"
            >
              <div class="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
                <div class="min-w-0">
                  <p class="text-sm font-semibold text-slate-900 dark:text-slate-100">
                    {{ item.title }}
                  </p>
                  <p class="mt-2 text-xs leading-5 text-slate-500 dark:text-slate-400">
                    {{ item.summary }}
                  </p>
                </div>
                <span
                  class="inline-flex w-fit shrink-0 self-start whitespace-nowrap rounded-full px-2 py-0.5 text-[11px] font-medium"
                  :class="getToneClass(item.tone)"
                >
                  {{ item.badge }}
                </span>
              </div>

              <div class="mt-3 flex flex-wrap gap-2">
                <button
                  v-if="item.primaryAction"
                  type="button"
                  class="inline-flex min-h-9 w-full items-center justify-center rounded-md bg-brandColor px-3 py-1.5 text-xs font-medium text-white hover:bg-blue-700 sm:w-auto"
                  data-testid="dashboard-cockpit-action"
                  @click="openAction(item.primaryAction)"
                >
                  {{ item.primaryAction.label }}
                </button>
                <button
                  v-if="item.secondaryAction"
                  type="button"
                  class="inline-flex min-h-9 w-full items-center justify-center rounded-md border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 sm:w-auto dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
                  data-testid="dashboard-cockpit-action"
                  @click="openAction(item.secondaryAction)"
                >
                  {{ item.secondaryAction.label }}
                </button>
              </div>
            </article>
          </div>
          <div
            v-else
            class="mt-4 rounded-xl border border-dashed border-slate-300 px-4 py-6 text-center text-sm text-slate-500 dark:border-slate-700 dark:text-slate-400"
          >
            当前暂无待处理项
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { computed } from 'vue'
  import { useRouter } from 'vue-router'

  const emit = defineEmits(['retry'])

  const props = defineProps({
    model: {
      type: Object,
      default: () => ({}),
    },
    loading: {
      type: Boolean,
      default: false,
    },
    error: {
      type: String,
      default: '',
    },
  })

  const router = useRouter()
  const sections = computed(() => [
    { key: 'renewal', ...(props.model?.renewal || {}) },
    { key: 'task-flow', ...(props.model?.taskFlow || {}) },
    { key: 'priorities', ...(props.model?.priorities || {}) },
  ])

  const getToneClass = tone => {
    const map = {
      primary: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-200',
      success: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      warning: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-300',
      danger: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-300',
      info: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200',
    }
    return map[tone] || map.info
  }

  const openAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  const retry = () => {
    emit('retry')
  }
</script>
