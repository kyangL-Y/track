<template>
  <div class="calendar-container">
    <!-- Calendar Header -->
    <div
      class="calendar-header flex items-center justify-between border-b border-gray-200 dark:border-gray-800 px-4 py-2"
    >
      <div class="flex items-center gap-3">
        <button
          class="p-2 rounded hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
          @click="previousMonth"
        >
          <i class="icon-arrow-left text-xl"></i>
        </button>

        <h2 class="text-lg font-semibold text-slate-900 dark:text-slate-100">
          {{ currentMonthYear }}
        </h2>

        <button
          class="p-2 rounded hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
          @click="nextMonth"
        >
          <i class="icon-arrow-right text-xl"></i>
        </button>
      </div>

      <button
        class="px-4 py-2 text-sm rounded border border-gray-300 dark:border-gray-700 hover:bg-gray-100 dark:hover:bg-gray-800 transition-colors"
        @click="goToToday"
      >
        今天
      </button>
    </div>

    <!-- Calendar Grid -->
    <div class="calendar-grid">
      <!-- Weekday Headers -->
      <div class="weekday-header grid grid-cols-7 border-b border-gray-200 dark:border-gray-800">
        <div
          v-for="day in weekdays"
          :key="day"
          class="text-center py-2 text-sm font-medium text-gray-600 dark:text-gray-400"
        >
          {{ day }}
        </div>
      </div>

      <!-- Calendar Days -->
      <div class="calendar-days grid grid-cols-7" style="height: calc(100vh - 340px)">
        <div
          v-for="(day, index) in calendarDays"
          :key="index"
          class="calendar-day border-r border-b border-gray-200 dark:border-gray-800 p-2 overflow-y-auto cursor-pointer hover:bg-gray-50 dark:hover:bg-gray-800"
          :class="{
            'bg-gray-50 dark:bg-gray-950': !day.isCurrentMonth,
            'bg-blue-50 dark:bg-blue-950': day.isToday,
          }"
          @click="handleDayClick(day)"
        >
          <div
            class="text-sm font-medium mb-2"
            :class="{
              'text-gray-400 dark:text-gray-600': !day.isCurrentMonth,
              'text-blue-600 dark:text-blue-400': day.isToday,
              'text-gray-800 dark:text-gray-200': day.isCurrentMonth && !day.isToday,
            }"
          >
            {{ day.date.getDate() }}
          </div>

          <!-- Events for this day -->
          <div class="space-y-1">
            <div
              v-for="event in day.events"
              :key="event.id"
              v-tooltip="{
                content: getEventTooltip(event),
                html: true,
              }"
              class="calendar-event text-xs p-1 rounded cursor-pointer transition-all hover:shadow-md"
              :style="{
                backgroundColor: event.background,
                color: event.textColor,
              }"
              @click.stop="handleEventClick(event)"
            >
              <div class="font-medium truncate">{{ event.title }}</div>
              <div class="text-xs opacity-90">{{ formatEventTime(event) }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, watch, onMounted } from 'vue'

  const props = defineProps({
    events: {
      type: Array,
      default: () => [],
    },
  })

  const emit = defineEmits(['event-click', 'date-click', 'date-change'])

  // State
  const currentDate = ref(new Date())
  const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

  // Computed
  const currentMonthYear = computed(() => {
    const year = currentDate.value.getFullYear()
    const month = currentDate.value.getMonth() + 1
    return `${year}年${month}月`
  })

  const calendarDays = computed(() => {
    const year = currentDate.value.getFullYear()
    const month = currentDate.value.getMonth()

    // First day of the month
    const firstDay = new Date(year, month, 1)
    const firstDayWeekday = firstDay.getDay()

    // Last day of the month
    const lastDay = new Date(year, month + 1, 0)
    const lastDayDate = lastDay.getDate()

    // Previous month's last day
    const prevMonthLastDay = new Date(year, month, 0)
    const prevMonthLastDate = prevMonthLastDay.getDate()

    const days = []
    const today = new Date()
    today.setHours(0, 0, 0, 0)

    // Previous month days
    for (let i = firstDayWeekday - 1; i >= 0; i--) {
      const date = new Date(year, month - 1, prevMonthLastDate - i)
      days.push({
        date,
        isCurrentMonth: false,
        isToday: false,
        events: getEventsForDate(date),
      })
    }

    // Current month days
    for (let i = 1; i <= lastDayDate; i++) {
      const date = new Date(year, month, i)
      const isToday = date.getTime() === today.getTime()
      days.push({
        date,
        isCurrentMonth: true,
        isToday,
        events: getEventsForDate(date),
      })
    }

    // Next month days
    const remainingDays = 42 - days.length // 6 rows * 7 days
    for (let i = 1; i <= remainingDays; i++) {
      const date = new Date(year, month + 1, i)
      days.push({
        date,
        isCurrentMonth: false,
        isToday: false,
        events: getEventsForDate(date),
      })
    }

    return days
  })

  // Methods
  const getEventsForDate = date => {
    const dateStr = date.toISOString().split('T')[0]
    return props.events.filter(event => {
      const eventStart = event.start || event.scheduleFrom
      if (!eventStart) return false
      const eventDate = new Date(eventStart).toISOString().split('T')[0]
      return eventDate === dateStr
    })
  }

  const formatEventTime = event => {
    const startStr = event.start || event.scheduleFrom
    const endStr = event.end || event.scheduleTo

    if (!startStr) return ''

    const start = new Date(startStr)
    const end = endStr ? new Date(endStr) : null

    const formatTime = date => {
      let hours = date.getHours()
      const minutes = date.getMinutes().toString().padStart(2, '0')
      const ampm = hours >= 12 ? 'PM' : 'AM'
      hours = hours % 12
      hours = hours ? hours : 12
      return `${hours}:${minutes} ${ampm}`
    }

    if (end) {
      return `${formatTime(start)} - ${formatTime(end)}`
    }
    return formatTime(start)
  }

  const escapeHtml = value => {
    return String(value ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;')
  }

  const getEventTooltip = event => {
    const safeTitle = escapeHtml(event.title)
    const safeDescription = escapeHtml(event.description || event.comment || '')
    return `
    <div class="text-left">
      <div class="font-semibold text-white mb-1">${safeTitle}</div>
      <div class="text-xs text-gray-300 mb-1">${formatEventTime(event)}</div>
      ${safeDescription ? `<div class="text-xs text-gray-200">${safeDescription}</div>` : ''}
    </div>
  `
  }

  const previousMonth = () => {
    currentDate.value = new Date(
      currentDate.value.getFullYear(),
      currentDate.value.getMonth() - 1,
      1
    )
    emitDateChange()
  }

  const nextMonth = () => {
    currentDate.value = new Date(
      currentDate.value.getFullYear(),
      currentDate.value.getMonth() + 1,
      1
    )
    emitDateChange()
  }

  const goToToday = () => {
    currentDate.value = new Date()
    emitDateChange()
  }

  const handleEventClick = event => {
    emit('event-click', event)
  }

  const handleDayClick = day => {
    // Format date for creating new activity
    const date = day.date
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const dayNum = String(date.getDate()).padStart(2, '0')
    const formattedDate = `${year}-${month}-${dayNum}T09:00`

    emit('date-click', formattedDate)
  }

  const emitDateChange = () => {
    const year = currentDate.value.getFullYear()
    const month = currentDate.value.getMonth()

    const startDate = new Date(year, month, 1)
    const endDate = new Date(year, month + 1, 0)

    emit('date-change', {
      startDate: startDate.toLocaleDateString('en-US'),
      endDate: endDate.toLocaleDateString('en-US'),
    })
  }

  // Watch for date changes
  watch(currentDate, () => {
    emitDateChange()
  })

  // Emit initial date range on mount
  onMounted(() => {
    emitDateChange()
  })
</script>

<style scoped>
  .calendar-container {
    height: 100%;
    display: flex;
    flex-direction: column;
  }

  .calendar-grid {
    flex: 1;
    overflow: hidden;
  }

  .calendar-days {
    display: grid;
    grid-template-rows: repeat(6, 1fr);
  }

  .calendar-day {
    min-height: 100px;
  }

  .calendar-event {
    transition: all 0.2s ease;
  }

  .calendar-event:hover {
    transform: translateY(-1px);
  }

  /* Scrollbar styling */
  .calendar-day::-webkit-scrollbar {
    width: 4px;
  }

  .calendar-day::-webkit-scrollbar-track {
    background: transparent;
  }

  .calendar-day::-webkit-scrollbar-thumb {
    background: #cbd5e0;
    border-radius: 2px;
  }

  .dark .calendar-day::-webkit-scrollbar-thumb {
    background: #4a5568;
  }
</style>
