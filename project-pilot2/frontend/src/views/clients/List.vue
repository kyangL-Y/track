<template>
  <div class="flex flex-col gap-3">
    <!-- 页面头部 -->
    <div class="flex items-center justify-between gap-3">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">客户管理</h1>

      <div class="flex items-center gap-3">
        <button
          type="button"
          class="secondary-button h-8 rounded-md px-2.5 text-xs"
          @click="handleExport"
        >
          <span class="icon-download text-base"></span>
          导出
        </button>
        <button
          type="button"
          class="primary-button h-8 rounded-md px-2.5 text-xs"
          data-tour="clients-create"
          @click="router.push('/clients/create')"
        >
          <span class="icon-add text-base"></span>
          创建客户
        </button>
      </div>
    </div>

    <!-- DataGrid -->
    <DataGrid
      ref="datagridRef"
      :src="apiUrl"
      :is-multi-row="true"
      class="rounded-2xl overflow-hidden shadow-sm"
    >
      <template #header="{ isLoading, available, applied, selectAll, sort }">
        <!-- 加载状态 -->
        <div v-if="isLoading" class="shimmer h-[60px]"></div>

        <!-- 表头 -->
        <div v-else-if="available && available.columns">
          <!-- Desktop Header -->
          <div
            class="row grid grid-cols-[.1fr_.2fr_.2fr_.2fr_.2fr_.2fr] grid-rows-1 items-center border-b border-gray-100 px-4 py-2.5 dark:border-gray-800 max-lg:hidden"
          >
            <div
              v-for="(columnGroup, index) in [
                ['id'],
                ['name'],
                ['emails'],
                ['contact_numbers'],
                ['organization'],
                ['health_score'],
              ]"
              :key="index"
              class="flex select-none items-center gap-2.5"
              :class="{ 'pl-[42px]': columnGroup.includes('name') }"
            >
              <!-- 全选复选框 -->
              <label
                v-if="index === 0"
                class="flex w-max cursor-pointer select-none items-center gap-1"
                for="mass_action_select_all_records"
              >
                <input
                  id="mass_action_select_all_records"
                  type="checkbox"
                  name="mass_action_select_all_records"
                  class="peer hidden"
                  :checked="['all', 'partial'].includes(applied.massActions.meta.mode)"
                  @change="selectAll"
                />

                <span
                  class="icon-checkbox-outline cursor-pointer rounded-md text-2xl text-gray-600 dark:text-gray-300"
                  :class="[
                    applied.massActions.meta.mode === 'all'
                      ? 'peer-checked:icon-checkbox-select peer-checked:text-brandColor'
                      : applied.massActions.meta.mode === 'partial'
                        ? 'peer-checked:icon-checkbox-multiple peer-checked:text-brandColor'
                        : '',
                  ]"
                ></span>
              </label>

              <!-- 列标题 -->
              <p class="text-gray-600 dark:text-gray-300">
                <span
                  v-for="column in columnGroup"
                  :key="column"
                  class="after:content-['/'] last:after:content-['']"
                  :class="{
                    'font-medium text-gray-800 dark:text-white': applied.sort.column == column,
                    'cursor-pointer hover:text-gray-800 dark:hover:text-white':
                      available.columns.find(col => col.index === column)?.sortable,
                  }"
                  @click="
                    available.columns.find(col => col.index === column)?.sortable
                      ? sort(available.columns.find(col => col.index === column))
                      : {}
                  "
                >
                  {{ getColumnLabel(column) }}
                </span>

                <i
                  v-if="columnGroup.includes(applied.sort.column)"
                  class="align-text-bottom text-base text-gray-800 dark:text-white ltr:ml-1.5 rtl:mr-1.5"
                  :class="[applied.sort.order === 'asc' ? 'icon-stats-down' : 'icon-stats-up']"
                ></i>
              </p>
            </div>
          </div>

          <!-- 批量操作栏 -->
          <div
            v-if="applied.massActions.indices.length > 0"
            class="flex items-center justify-between border-b bg-blue-50 px-4 py-2 dark:border-gray-800 dark:bg-blue-900/30"
          >
            <span class="text-sm text-blue-700 dark:text-blue-300">
              已选择 {{ applied.massActions.indices.length }} 项
            </span>
            <button
              type="button"
              class="inline-flex items-center gap-1 rounded-md bg-red-500 px-3 py-1.5 text-sm font-medium text-white hover:bg-red-600"
              @click="handleBatchDelete(applied.massActions.indices)"
            >
              <span class="icon-delete text-lg"></span>
              批量删除
            </button>
          </div>

          <!-- Mobile Header -->
          <div
            class="hidden border-b bg-gray-50 px-4 py-3 text-black dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300 max-lg:block"
          >
            <div class="flex items-center justify-between">
              <!-- 全选 -->
              <label
                class="flex w-max cursor-pointer select-none items-center gap-1"
                for="mass_action_select_all_records_mobile"
              >
                <input
                  id="mass_action_select_all_records_mobile"
                  type="checkbox"
                  name="mass_action_select_all_records_mobile"
                  class="peer hidden"
                  :checked="['all', 'partial'].includes(applied.massActions.meta.mode)"
                  @change="selectAll"
                />

                <span
                  class="icon-checkbox-outline cursor-pointer rounded-md text-2xl text-gray-600 dark:text-gray-300"
                  :class="[
                    applied.massActions.meta.mode === 'all'
                      ? 'peer-checked:icon-checkbox-select peer-checked:text-brandColor'
                      : applied.massActions.meta.mode === 'partial'
                        ? 'peer-checked:icon-checkbox-multiple peer-checked:text-brandColor'
                        : '',
                  ]"
                ></span>
              </label>

              <!-- 排序下拉 -->
              <Dropdown position="bottom-right">
                <template #toggle>
                  <button
                    type="button"
                    class="inline-flex w-full max-w-max cursor-pointer appearance-none items-center justify-between gap-x-2 rounded-md border bg-white px-2.5 py-1.5 text-center leading-6 text-gray-600 transition-all hover:border-gray-400 focus:border-gray-400 dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                  >
                    <span>排序</span>
                    <span class="icon-down-arrow text-2xl"></span>
                  </button>
                </template>

                <template #menu>
                  <div
                    class="bg-white dark:bg-gray-900 rounded-md shadow-lg border dark:border-gray-800 py-2"
                  >
                    <div
                      v-for="column in available.columns.filter(col => col.sortable)"
                      :key="column.index"
                      class="px-4 py-2 hover:bg-gray-100 dark:hover:bg-gray-800 cursor-pointer flex items-center gap-2"
                      @click="sort(column)"
                    >
                      <span>{{ column.label }}</span>
                      <i
                        v-if="column.index == applied.sort.column"
                        class="align-text-bottom text-base text-gray-600 dark:text-gray-300"
                        :class="[
                          applied.sort.order === 'asc' ? 'icon-stats-down' : 'icon-stats-up',
                        ]"
                      ></i>
                    </div>
                  </div>
                </template>
              </Dropdown>
            </div>
          </div>
        </div>
      </template>

      <template #body="{ isLoading, available, applied, performAction }">
        <!-- 加载状态 -->
        <div v-if="isLoading" class="shimmer h-[600px]"></div>

        <!-- 数据行 -->
        <div v-else-if="available && available.records">
          <!-- Desktop Rows -->
          <div
            v-for="record in available.records"
            :key="record.id"
            class="row grid grid-cols-[.1fr_.2fr_.2fr_.2fr_.2fr_.2fr] grid-rows-1 border-b px-4 py-2.5 transition-all hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950 max-lg:hidden"
          >
            <!-- 复选框和 ID -->
            <div class="flex items-center gap-2.5">
              <input
                :id="`mass_action_select_record_${record.id}`"
                type="checkbox"
                :name="`mass_action_select_record_${record.id}`"
                :value="record.id"
                class="peer hidden"
                :checked="applied.massActions.indices.includes(record.id)"
                @change="
                  e => {
                    if (e.target.checked) {
                      applied.massActions.indices.push(record.id)
                    } else {
                      const index = applied.massActions.indices.indexOf(record.id)
                      if (index > -1) applied.massActions.indices.splice(index, 1)
                    }
                  }
                "
              />

              <label
                class="icon-checkbox-outline peer-checked:icon-checkbox-select cursor-pointer rounded-md text-2xl text-gray-600 peer-checked:text-brandColor dark:text-gray-300"
                :for="`mass_action_select_record_${record.id}`"
              ></label>

              <div class="flex flex-col gap-1.5 dark:text-gray-300">
                {{ record.id }}
              </div>
            </div>

            <!-- 客户名称（带头像） -->
            <div class="flex items-center gap-1.5 dark:text-gray-300">
              <div
                class="flex h-9 w-9 items-center justify-center rounded-full bg-brandColor text-sm font-semibold leading-6 text-white"
              >
                {{ record.name ? record.name.charAt(0).toUpperCase() : '?' }}
              </div>
              <div class="flex flex-col">
                <router-link
                  :to="`/clients/${record.id}`"
                  class="font-semibold text-brandColor hover:underline"
                >
                  {{ record.name }}
                </router-link>
                <span v-if="record.job_title" class="text-xs text-gray-600 dark:text-gray-400">
                  {{ record.job_title }}
                </span>
              </div>
            </div>

            <!-- 邮箱 -->
            <p class="flex items-center dark:text-gray-300">
              {{ record.emails || '-' }}
            </p>

            <!-- 联系电话 -->
            <p class="flex items-center dark:text-gray-300">
              {{ record.contact_numbers || '-' }}
            </p>

            <!-- 公司 -->
            <p class="flex items-center dark:text-gray-300">
              {{ record.organization || '-' }}
            </p>

            <!-- 健康分 + 追踪动作 -->
            <div class="flex items-center justify-between gap-3">
              <div class="relative flex items-center gap-2">
                <div class="w-20">
                  <div class="h-2 w-full rounded-full bg-gray-200 dark:bg-gray-700">
                    <div
                      class="h-2 rounded-full transition-all"
                      :class="{
                        'bg-emerald-500': record.health_score >= 80,
                        'bg-yellow-500': record.health_score >= 60 && record.health_score < 80,
                        'bg-red-500': record.health_score < 60,
                      }"
                      :style="{ width: `${record.health_score || 0}%` }"
                    ></div>
                  </div>
                </div>
                <span class="w-8 text-right text-sm font-semibold dark:text-gray-300">
                  {{ record.health_score || 0 }}
                </span>

                <button
                  type="button"
                  class="tracking-trigger ml-1 inline-flex h-7 w-7 items-center justify-center rounded-md text-gray-400 transition hover:bg-gray-100 hover:text-blue-600 dark:hover:bg-gray-800 dark:hover:text-blue-400"
                  title="查看追踪建议"
                  @click.stop="toggleTracking(record.id)"
                >
                  <span class="icon-info text-base"></span>
                </button>

                <Transition name="tracking-pop">
                  <div
                    v-if="expandedTrackingId === record.id"
                    class="absolute right-0 top-full z-30 mt-2 w-72 rounded-xl border border-gray-200 bg-white p-3 shadow-xl dark:border-gray-700 dark:bg-gray-900"
                    data-testid="client-list-tracking"
                    @click.stop
                  >
                    <div class="flex items-start justify-between gap-2">
                      <div>
                        <p
                          class="text-[11px] font-medium uppercase tracking-[0.18em] text-blue-500"
                        >
                          大客户追踪
                        </p>
                        <p class="mt-1 text-sm font-semibold text-gray-900 dark:text-white">
                          {{ getListTracking(record).priorityLabel }}
                        </p>
                      </div>
                      <span
                        class="rounded-full px-2 py-0.5 text-[11px] font-medium"
                        :class="getTrackingToneClass(getListTracking(record).tone)"
                      >
                        优先级
                      </span>
                    </div>

                    <p class="mt-2 text-xs leading-5 text-gray-600 dark:text-gray-300">
                      {{ getListTracking(record).description }}
                    </p>

                    <div class="mt-3 flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        class="rounded-md bg-brandColor px-2.5 py-1.5 text-xs font-medium text-white hover:bg-blue-700"
                        data-testid="client-list-track-primary"
                        @click="openTrackingAction(getListTracking(record).primaryAction)"
                      >
                        {{ getListTracking(record).primaryAction.label }}
                      </button>
                      <button
                        type="button"
                        class="rounded-md border border-gray-300 px-2.5 py-1.5 text-xs font-medium text-gray-700 hover:bg-white dark:border-gray-600 dark:text-gray-200 dark:hover:bg-gray-700"
                        data-testid="client-list-track-secondary"
                        @click="openTrackingAction(getListTracking(record).secondaryAction)"
                      >
                        {{ getListTracking(record).secondaryAction.label }}
                      </button>
                    </div>
                  </div>
                </Transition>
              </div>

              <div class="flex items-center gap-1">
                <span
                  v-for="action in record.actions"
                  :key="action.index"
                  class="cursor-pointer rounded-md p-1.5 text-2xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800"
                  :class="action.icon"
                  :title="action.title"
                  @click="performAction(action)"
                ></span>
              </div>
            </div>
          </div>

          <!-- Mobile Card View -->
          <div
            v-for="record in available.records"
            :key="`mobile_${record.id}`"
            class="hidden border-b px-4 py-4 text-black dark:border-gray-800 dark:text-gray-300 max-lg:block"
          >
            <div class="mb-2 flex items-center justify-between">
              <!-- 复选框 -->
              <label :for="`mass_action_select_record_mobile_${record.id}`">
                <input
                  :id="`mass_action_select_record_mobile_${record.id}`"
                  type="checkbox"
                  :name="`mass_action_select_record_mobile_${record.id}`"
                  :value="record.id"
                  class="peer hidden"
                  :checked="applied.massActions.indices.includes(record.id)"
                  @change="
                    e => {
                      if (e.target.checked) {
                        applied.massActions.indices.push(record.id)
                      } else {
                        const index = applied.massActions.indices.indexOf(record.id)
                        if (index > -1) applied.massActions.indices.splice(index, 1)
                      }
                    }
                  "
                />

                <span
                  class="icon-checkbox-outline peer-checked:icon-checkbox-select cursor-pointer rounded-md text-2xl text-gray-500 peer-checked:text-brandColor"
                ></span>
              </label>

              <!-- 操作按钮 -->
              <div class="flex items-center gap-2">
                <span
                  v-for="action in record.actions"
                  :key="action.index"
                  class="cursor-pointer rounded-md p-1.5 text-2xl hover:bg-gray-200 dark:hover:bg-gray-800"
                  :class="action.icon"
                  @click="performAction(action)"
                ></span>
              </div>
            </div>

            <!-- 卡片内容 -->
            <div class="grid gap-2">
              <div class="flex items-center gap-2">
                <div
                  class="flex h-9 w-9 items-center justify-center rounded-full bg-brandColor text-sm font-semibold text-white"
                >
                  {{ record.name ? record.name.charAt(0).toUpperCase() : '?' }}
                </div>
                <div>
                  <p class="font-semibold">{{ record.name }}</p>
                  <p v-if="record.job_title" class="text-xs text-gray-600">
                    {{ record.job_title }}
                  </p>
                </div>
              </div>
              <div class="flex gap-x-2">
                <span class="text-gray-600">邮箱:</span>
                <span class="font-medium">{{ record.emails || '-' }}</span>
              </div>
              <div class="flex gap-x-2">
                <span class="text-gray-600">电话:</span>
                <span class="font-medium">{{ record.contact_numbers || '-' }}</span>
              </div>
              <div class="flex gap-x-2">
                <span class="text-gray-600">公司:</span>
                <span class="font-medium">{{ record.organization || '-' }}</span>
              </div>
              <div class="flex gap-x-2">
                <span class="text-gray-600">健康分:</span>
                <span class="font-medium">{{ record.health_score || 0 }}</span>
              </div>
              <div class="flex items-center justify-between">
                <div class="flex items-center gap-2">
                  <span class="text-gray-600">追踪:</span>
                  <span
                    class="rounded-full px-2 py-0.5 text-[11px] font-medium"
                    :class="getTrackingToneClass(getListTracking(record).tone)"
                  >
                    {{ getListTracking(record).priorityLabel }}
                  </span>
                </div>
                <button
                  type="button"
                  class="tracking-trigger text-xs text-brandColor hover:underline"
                  @click.stop="toggleTracking(record.id)"
                >
                  {{ expandedTrackingId === record.id ? '收起' : '展开' }}
                </button>
              </div>
              <div
                v-if="expandedTrackingId === record.id"
                class="mt-2 rounded-lg border border-gray-200 bg-gray-50 p-3 dark:border-gray-700 dark:bg-gray-800/80"
                data-testid="client-list-tracking"
              >
                <p class="text-xs leading-5 text-gray-600 dark:text-gray-300">
                  {{ getListTracking(record).description }}
                </p>
                <div class="mt-3 flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    class="rounded-md bg-brandColor px-2.5 py-1.5 text-xs font-medium text-white hover:bg-blue-700"
                    @click="openTrackingAction(getListTracking(record).primaryAction)"
                  >
                    {{ getListTracking(record).primaryAction.label }}
                  </button>
                  <button
                    type="button"
                    class="rounded-md border border-gray-300 px-2.5 py-1.5 text-xs font-medium text-gray-700 hover:bg-white dark:border-gray-600 dark:text-gray-200 dark:hover:bg-gray-700"
                    @click="openTrackingAction(getListTracking(record).secondaryAction)"
                  >
                    {{ getListTracking(record).secondaryAction.label }}
                  </button>
                </div>
              </div>
            </div>
          </div>

          <!-- 空状态 -->
          <div
            v-if="!available.records || available.records.length === 0"
            class="flex flex-col items-center justify-center py-20"
          >
            <p class="text-gray-400">暂无客户数据</p>
            <button class="primary-button mt-4" @click="router.push('/clients/create')">
              <span class="icon-add text-2xl"></span>
              创建第一个客户
            </button>
          </div>
        </div>
      </template>
    </DataGrid>
  </div>
</template>

<script setup>
  import { ref, onMounted, onUnmounted } from 'vue'
  import { useRouter } from 'vue-router'
  import DataGrid from '@/components/DataGrid/index.vue'
  import Dropdown from '@/components/Dropdown.vue'
  import { exportPersons, batchDeletePersons } from '@/api/person'
  import { buildClientListTracking } from './composables/helpers.js'

  const router = useRouter()
  const datagridRef = ref(null)
  const expandedTrackingId = ref(null)

  const toggleTracking = id => {
    expandedTrackingId.value = expandedTrackingId.value === id ? null : id
  }

  const closeTracking = () => {
    expandedTrackingId.value = null
  }

  // API URL - 对应后端 /api/persons 接口
  const apiUrl = '/persons'

  // 列标签映射
  const columnLabels = {
    id: 'ID',
    name: '客户名称',
    emails: '邮箱',
    contact_numbers: '联系电话',
    organization: '公司',
    health_score: '健康分',
  }

  // 获取列标签
  const getColumnLabel = columnIndex => {
    return columnLabels[columnIndex] || columnIndex
  }

  const getListTracking = record => buildClientListTracking(record)

  const getTrackingToneClass = tone => {
    const map = {
      success: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      warning: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-300',
      danger: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-300',
      info: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200',
    }
    return map[tone] || map.info
  }

  const openTrackingAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  // 导出功能
  const handleExport = async () => {
    try {
      // 获取当前 DataGrid 的筛选参数
      const params = datagridRef.value?.getAppliedParams?.() || {}

      // 请求导出数据
      const response = await exportPersons({
        ...params,
        export: true,
        perPage: 10000,
      })

      // 检查返回类型，如果是 blob 则直接下载
      if (response instanceof Blob && response.type.includes('spreadsheet')) {
        const url = window.URL.createObjectURL(response)
        const link = document.createElement('a')
        link.href = url
        link.setAttribute('download', `clients_${new Date().toISOString().slice(0, 10)}.xlsx`)
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        window.URL.revokeObjectURL(url)
        window.$toast.success('导出成功')
      } else {
        // 后端返回 JSON 数据，前端生成 CSV
        const data = response?.records || response?.list || response || []
        if (!Array.isArray(data) || data.length === 0) {
          window.$toast.warning('暂无数据可导出')
          return
        }

        // 生成 CSV 内容
        const headers = ['ID', '客户名称', '职位', '邮箱', '联系电话', '公司']
        const csvRows = [headers.join(',')]

        data.forEach(record => {
          const row = [
            record.id || '',
            `"${(record.name || '').replace(/"/g, '""')}"`,
            `"${(record.jobTitle || record.job_title || '').replace(/"/g, '""')}"`,
            `"${(Array.isArray(record.emails) ? record.emails.join('; ') : record.emails || '').replace(/"/g, '""')}"`,
            `"${(Array.isArray(record.contactNumbers) ? record.contactNumbers.join('; ') : record.contact_numbers || '').replace(/"/g, '""')}"`,
            `"${(record.organization || '').replace(/"/g, '""')}"`,
          ]
          csvRows.push(row.join(','))
        })

        const csvContent = '\uFEFF' + csvRows.join('\n') // BOM for Excel UTF-8
        const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
        const url = window.URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.setAttribute('download', `clients_${new Date().toISOString().slice(0, 10)}.csv`)
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        window.URL.revokeObjectURL(url)
        window.$toast.success('导出成功')
      }
    } catch (error) {
      console.error('导出失败:', error)
      window.$toast.error('导出失败，请稍后重试')
    }
  }

  // 批量删除功能
  const handleBatchDelete = async indices => {
    if (!indices || indices.length === 0) {
      window.$toast.warning('请先选择要删除的客户')
      return
    }

    // 确认对话框
    if (!window.confirm(`确定要删除选中的 ${indices.length} 个客户吗？此操作不可撤销。`)) {
      return
    }

    try {
      await batchDeletePersons(indices)
      window.$toast.success(`成功删除 ${indices.length} 个客户`)
      // 刷新列表
      datagridRef.value?.refresh?.()
    } catch (error) {
      console.error('批量删除失败:', error)
      window.$toast.error('批量删除失败，请稍后重试')
    }
  }

  const onAiRefresh = target => {
    if (typeof target !== 'string') return
    if (target.startsWith('client:')) datagridRef.value?.refresh?.()
  }

  const onDocClick = e => {
    if (
      !e.target.closest('.tracking-trigger') &&
      !e.target.closest('[data-testid="client-list-tracking"]')
    ) {
      closeTracking()
    }
  }

  onMounted(() => {
    window.emitter?.on('ai-data-refresh', onAiRefresh)
    document.addEventListener('click', onDocClick)
  })

  onUnmounted(() => {
    window.emitter?.off('ai-data-refresh', onAiRefresh)
    document.removeEventListener('click', onDocClick)
  })
</script>

<style scoped>
  /* Shimmer 加载动画 */
  .shimmer {
    background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
    background-size: 200% 100%;
    animation: shimmer 1.5s infinite;
  }

  @keyframes shimmer {
    0% {
      background-position: 200% 0;
    }
    100% {
      background-position: -200% 0;
    }
  }

  .dark .shimmer {
    background: linear-gradient(90deg, #1f2937 25%, #374151 50%, #1f2937 75%);
    background-size: 200% 100%;
  }

  .tracking-pop-enter-active,
  .tracking-pop-leave-active {
    transition:
      opacity 0.15s ease,
      transform 0.15s ease;
  }

  .tracking-pop-enter-from,
  .tracking-pop-leave-to {
    opacity: 0;
    transform: translateY(-4px);
  }
</style>
