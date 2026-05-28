<template>
  <div class="flex flex-col gap-6">
    <!-- Header -->
    <div
      class="flex items-center justify-between rounded-2xl bg-white px-6 py-4 shadow-sm dark:bg-gray-900"
    >
      <div class="flex flex-col gap-1">
        <!-- Breadcrumbs -->
        <nav class="flex items-center gap-2 text-sm text-gray-500 dark:text-gray-400">
          <router-link to="/" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">活动管理</span>
        </nav>

        <div class="text-2xl font-bold dark:text-white">活动管理</div>
      </div>

      <div class="flex items-center gap-3">
        <!-- Type Filter -->
        <select
          v-model="typeFilter"
          class="h-10 rounded-xl border border-gray-200 bg-white px-3 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300"
          @change="handleTypeFilterChange"
        >
          <option value="">所有类型</option>
          <option value="meeting">会议</option>
          <option value="call">电话</option>
          <option value="email">邮件</option>
          <option value="task">任务</option>
          <option value="lunch">午餐</option>
          <option value="deadline">截止日期</option>
        </select>

        <!-- View Toggle -->
        <div class="flex rounded-xl border border-gray-200 p-1 dark:border-gray-700">
          <button
            class="rounded-lg p-2 transition-colors"
            :class="{
              'bg-gray-100 dark:bg-gray-800 text-gray-800 dark:text-white': viewType === 'table',
            }"
            @click="toggleView('table')"
          >
            <i class="icon-list text-xl"></i>
          </button>
          <button
            class="rounded-lg p-2 transition-colors"
            :class="{
              'bg-gray-100 dark:bg-gray-800 text-gray-800 dark:text-white': viewType === 'calendar',
            }"
            @click="toggleView('calendar')"
          >
            <i class="icon-calendar text-xl"></i>
          </button>
        </div>

        <!-- Create Button -->
        <button class="primary-button rounded-xl" @click="openCreateDrawer">
          <span class="icon-add text-xl"></span>
          创建活动
        </button>
      </div>
    </div>

    <!-- Table View -->
    <div v-if="viewType === 'table'">
      <div class="rounded-2xl bg-white shadow-sm overflow-hidden dark:bg-gray-900">
        <!-- Table Header -->
        <div
          class="grid grid-cols-[.1fr_.25fr_.1fr_.3fr_.25fr] items-center border-b border-gray-100 bg-gray-50 px-4 py-3 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="font-medium text-gray-600 dark:text-gray-300">ID / 标题 / 创建人</div>
          <div class="font-medium text-gray-600 dark:text-gray-300">类型</div>
          <div class="font-medium text-gray-600 dark:text-gray-300">完成状态</div>
          <div class="font-medium text-gray-600 dark:text-gray-300">备注</div>
          <div class="font-medium text-gray-600 dark:text-gray-300">时间安排</div>
        </div>

        <!-- Loading State -->
        <LoadingSpinner v-if="loading" />

        <!-- Empty State -->
        <div
          v-else-if="activities.length === 0"
          class="flex flex-col items-center justify-center py-12 text-gray-500"
        >
          <i class="icon-calendar text-4xl mb-2"></i>
          <p>暂无活动数据</p>
          <button class="primary-button mt-4" @click="openCreateDrawer">创建第一个活动</button>
        </div>

        <!-- Table Body -->
        <div v-else>
          <div
            v-for="record in activities"
            :key="record.id"
            class="grid grid-cols-[.1fr_.25fr_.1fr_.3fr_.25fr] items-center border-b border-gray-100 px-4 py-3 transition-all hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950"
          >
            <!-- ID / Title / Creator -->
            <div class="flex flex-col gap-1.5">
              <p class="text-gray-600 dark:text-gray-300">{{ record.id }}</p>
              <p class="text-gray-800 dark:text-white font-medium">{{ record.title }}</p>
              <p class="text-gray-600 dark:text-gray-300 text-sm">{{ record.createdBy || '-' }}</p>
            </div>

            <!-- Type -->
            <div>
              <span
                class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium"
                :class="getTypeClass(record.type)"
              >
                {{ getTypeLabel(record.type) }}
              </span>
            </div>

            <!-- Is Done -->
            <div>
              <label class="flex items-center">
                <input
                  type="checkbox"
                  :checked="record.isDone"
                  class="w-4 h-4 text-brandColor bg-gray-100 border-gray-300 rounded focus:ring-brandColor dark:focus:ring-brandColor dark:ring-offset-gray-800 focus:ring-2 dark:bg-gray-700 dark:border-gray-600"
                  @change="updateStatus(record, $event)"
                />
              </label>
            </div>

            <!-- Comment -->
            <div class="flex flex-col gap-1.5">
              <p class="text-gray-600 dark:text-gray-300">
                {{
                  record.comment && record.comment.length > 180
                    ? record.comment.slice(0, 180) + '...'
                    : record.comment || '-'
                }}
              </p>
            </div>

            <!-- Schedule -->
            <div class="flex items-center justify-between">
              <div class="flex flex-col gap-1.5">
                <p class="text-gray-600 dark:text-gray-300 text-sm">
                  <span class="font-medium">开始:</span>
                  {{ record.scheduleFrom || '-' }}
                </p>
                <p class="text-gray-600 dark:text-gray-300 text-sm">
                  <span class="font-medium">结束:</span>
                  {{ record.scheduleTo || '-' }}
                </p>
              </div>

              <!-- Actions -->
              <div class="flex items-center gap-1">
                <button
                  class="cursor-pointer rounded-md p-1.5 text-xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800"
                  title="编辑"
                  @click="editActivity(record)"
                >
                  <i class="icon-edit"></i>
                </button>
                <button
                  class="cursor-pointer rounded-md p-1.5 text-xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800 text-red-500"
                  title="删除"
                  @click="handleDelete(record)"
                >
                  <i class="icon-delete"></i>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- Pagination -->
        <div
          v-if="total > pageSize"
          class="flex items-center justify-between border-t border-gray-200 px-4 py-3 dark:border-gray-800"
        >
          <div class="text-sm text-gray-600 dark:text-gray-400">共 {{ total }} 条记录</div>
          <div class="flex items-center gap-2">
            <button
              :disabled="currentPage === 1"
              class="rounded-md border border-gray-300 px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700"
              @click="handlePageChange(currentPage - 1)"
            >
              上一页
            </button>
            <span class="text-sm text-gray-600 dark:text-gray-400">
              {{ currentPage }} / {{ Math.ceil(total / pageSize) }}
            </span>
            <button
              :disabled="currentPage >= Math.ceil(total / pageSize)"
              class="rounded-md border border-gray-300 px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700"
              @click="handlePageChange(currentPage + 1)"
            >
              下一页
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Calendar View -->
    <div
      v-else
      class="rounded-2xl bg-white shadow-sm overflow-hidden dark:bg-gray-900"
      style="height: calc(100vh - 240px)"
    >
      <CalendarView
        :events="calendarEvents"
        @event-click="handleEventClick"
        @date-click="handleDateClick"
        @date-change="handleDateChange"
      />
    </div>

    <!-- Create/Edit Activity Drawer -->
    <Drawer
      :is-active="showEditDrawer"
      :title="selectedActivity?.id ? '编辑活动' : '创建活动'"
      @close="showEditDrawer = false"
    >
      <ActivityForm
        :activity="selectedActivity"
        @save="handleSave"
        @cancel="showEditDrawer = false"
      />
    </Drawer>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, onMounted, watch } from 'vue'
  import Drawer from '@/components/Drawer.vue'
  import CalendarView from './CalendarView.vue'
  import ActivityForm from './ActivityForm.vue'
  import {
    getActivities,
    getCalendarActivities,
    updateActivityStatus,
    updateActivity,
    createActivity,
    deleteActivity,
  } from '@/api/activity'

  // State
  const viewType = ref('table')
  const loading = ref(false)
  const activities = ref([])
  const total = ref(0)
  const currentPage = ref(1)
  const pageSize = ref(20)
  const sortColumn = ref('created_at')
  const sortOrder = ref('desc')
  const typeFilter = ref('')
  const showEditDrawer = ref(false)
  const selectedActivity = ref(null)

  // Calendar state
  const calendarEvents = ref([])
  const calendarStartDate = ref(null)
  const calendarEndDate = ref(null)

  // Type labels and classes
  const typeLabels = {
    call: '电话',
    meeting: '会议',
    lunch: '午餐',
    task: '任务',
    email: '邮件',
    deadline: '截止日期',
  }

  const typeClasses = {
    call: 'bg-green-100 text-green-800 dark:bg-green-900 dark:text-green-300',
    meeting: 'bg-purple-100 text-purple-800 dark:bg-purple-900 dark:text-purple-300',
    lunch: 'bg-orange-100 text-orange-800 dark:bg-orange-900 dark:text-orange-300',
    task: 'bg-cyan-100 text-cyan-800 dark:bg-cyan-900 dark:text-cyan-300',
    email: 'bg-pink-100 text-pink-800 dark:bg-pink-900 dark:text-pink-300',
    deadline: 'bg-red-100 text-red-800 dark:bg-red-900 dark:text-red-300',
  }

  const getTypeLabel = type => typeLabels[type] || type || '-'
  const getTypeClass = type =>
    typeClasses[type] || 'bg-gray-100 text-gray-800 dark:bg-gray-900 dark:text-gray-300'

  // Load activities for table view
  const loadActivities = async () => {
    loading.value = true
    try {
      const response = await getActivities({
        page: currentPage.value,
        size: pageSize.value,
        sort: sortColumn.value,
        order: sortOrder.value,
        type: typeFilter.value || undefined,
      })

      const data = response || {}
      const records = data.records || (Array.isArray(data) ? data : [])

      activities.value = records.map(item => ({
        id: item.id,
        title: item.title,
        createdBy: item.createdBy || item.created_by?.name,
        isDone: item.isDone || item.is_done,
        comment: item.comment,
        type: item.type,
        scheduleFrom: item.scheduleFrom
          ? formatDateTime(item.scheduleFrom)
          : item.schedule_from
            ? formatDateTime(item.schedule_from)
            : null,
        scheduleTo: item.scheduleTo
          ? formatDateTime(item.scheduleTo)
          : item.schedule_to
            ? formatDateTime(item.schedule_to)
            : null,
        createdAt: formatDateTime(item.createdAt || item.created_at),
        location: item.location,
        // Keep raw data for editing
        _raw: item,
      }))

      total.value = data.total || records.length
    } catch (error) {
      console.error('加载活动失败:', error)
      window.$toast?.error('加载活动失败')
      activities.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  // Load activities for calendar view
  const loadCalendarActivities = async () => {
    if (!calendarStartDate.value || !calendarEndDate.value) return

    loading.value = true
    try {
      const response = await getCalendarActivities({
        startDate: calendarStartDate.value,
        endDate: calendarEndDate.value,
      })

      const data = response || []
      calendarEvents.value = processCalendarEvents(data)
    } catch (error) {
      console.error('加载日历活动失败:', error)
      window.$toast?.error('加载日历活动失败')
      calendarEvents.value = []
    } finally {
      loading.value = false
    }
  }

  // Process calendar events with colors
  const processCalendarEvents = events => {
    const typeColors = {
      call: '#10B981',
      meeting: '#4F46E5',
      lunch: '#F59E0B',
      task: '#0891B2',
      email: '#EC4899',
      deadline: '#EF4444',
    }

    return events.map(event => {
      if (!event.background || event.background === '#fff' || event.background === '#ffffff') {
        event.background = typeColors[event.type] || '#6B7280'
        event.textColor = '#ffffff'
      }
      return event
    })
  }

  // Format datetime
  const formatDateTime = dateStr => {
    if (!dateStr) return null
    const date = new Date(dateStr)
    if (isNaN(date.getTime())) return dateStr
    return date.toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    })
  }

  // Toggle view
  const toggleView = type => {
    viewType.value = type
    if (type === 'calendar' && calendarEvents.value.length === 0) {
      // Set default date range for calendar
      const now = new Date()
      const start = new Date(now.getFullYear(), now.getMonth(), 1)
      const end = new Date(now.getFullYear(), now.getMonth() + 1, 0)
      calendarStartDate.value = start.toLocaleDateString('en-US')
      calendarEndDate.value = end.toLocaleDateString('en-US')
      loadCalendarActivities()
    }
  }

  // Handle type filter change
  const handleTypeFilterChange = () => {
    currentPage.value = 1
    loadActivities()
  }

  // Handle page change
  const handlePageChange = page => {
    currentPage.value = page
    loadActivities()
  }

  // Open create drawer
  const openCreateDrawer = () => {
    selectedActivity.value = null
    showEditDrawer.value = true
  }

  // Edit activity
  const editActivity = record => {
    selectedActivity.value = record._raw || record
    showEditDrawer.value = true
  }

  // Update activity status
  const updateStatus = async (record, event) => {
    try {
      await updateActivityStatus(record.id, {
        is_done: event.target.checked,
      })

      window.$toast?.success('状态更新成功')
      loadActivities()
    } catch (error) {
      console.error('更新状态失败:', error)
      window.$toast?.error('更新状态失败')
      event.target.checked = !event.target.checked
    }
  }

  // Handle delete
  const handleDelete = async record => {
    if (!confirm('确定要删除这个活动吗？')) return

    try {
      await deleteActivity(record.id)
      window.$toast?.success('删除成功')
      loadActivities()
    } catch (error) {
      console.error('删除失败:', error)
      window.$toast?.error('删除失败')
    }
  }

  // Handle event click in calendar
  const handleEventClick = event => {
    if (event.id) {
      // Find the activity and open edit drawer
      selectedActivity.value = event
      showEditDrawer.value = true
    }
  }

  // Handle date click in calendar (create new activity)
  const handleDateClick = date => {
    selectedActivity.value = {
      scheduleFrom: date,
      scheduleTo: date,
    }
    showEditDrawer.value = true
  }

  // Handle calendar date change
  const handleDateChange = ({ startDate, endDate }) => {
    calendarStartDate.value = startDate
    calendarEndDate.value = endDate
    loadCalendarActivities()
  }

  // Handle save
  const handleSave = async data => {
    try {
      // Transform form data to backend format
      const payload = {
        title: data.title,
        type: data.type,
        scheduleFrom: data.scheduleFrom,
        scheduleTo: data.scheduleTo,
        location: data.location,
        comment: data.comment,
        isDone: data.isDone,
      }

      if (selectedActivity.value?.id) {
        await updateActivity(selectedActivity.value.id, payload)
        window.$toast?.success('活动更新成功')
      } else {
        await createActivity(payload)
        window.$toast?.success('活动创建成功')
        currentPage.value = 1
      }

      showEditDrawer.value = false

      if (viewType.value === 'table') {
        loadActivities()
      } else {
        loadCalendarActivities()
      }
    } catch (error) {
      console.error('保存失败:', error)
      window.$toast?.error('保存失败')
    }
  }

  // Watch view type changes
  watch(viewType, newType => {
    if (newType === 'table') {
      loadActivities()
    } else {
      if (!calendarStartDate.value) {
        const now = new Date()
        const start = new Date(now.getFullYear(), now.getMonth(), 1)
        const end = new Date(now.getFullYear(), now.getMonth() + 1, 0)
        calendarStartDate.value = start.toLocaleDateString('en-US')
        calendarEndDate.value = end.toLocaleDateString('en-US')
      }
      loadCalendarActivities()
    }
  })

  // Load data on mount
  onMounted(() => {
    loadActivities()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-2 rounded-xl bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }
</style>
