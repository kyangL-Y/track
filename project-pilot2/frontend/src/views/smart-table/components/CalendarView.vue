<template>
  <div class="calendar-view">
    <!-- 头部导航 -->
    <div class="calendar-header">
      <div class="calendar-nav">
        <button class="nav-btn" @click="prevPeriod">
          <i class="fas fa-chevron-left"></i>
        </button>
        <h2 class="calendar-title">{{ currentTitle }}</h2>
        <button class="nav-btn" @click="nextPeriod">
          <i class="fas fa-chevron-right"></i>
        </button>
        <button class="today-btn" @click="goToday">今天</button>
      </div>
      <div class="view-switcher">
        <button
          v-for="mode in viewModes"
          :key="mode.value"
          :class="['switch-btn', { active: currentMode === mode.value }]"
          @click="currentMode = mode.value"
        >
          {{ mode.label }}
        </button>
      </div>
    </div>

    <!-- 月视图 -->
    <div v-if="currentMode === 'month'" class="calendar-grid">
      <div class="weekday-row">
        <div
          v-for="day in weekDays"
          :key="day"
          :class="['weekday-cell', { weekend: day === '六' || day === '日' }]"
        >
          {{ day }}
        </div>
      </div>
      <div class="days-grid">
        <div
          v-for="(day, idx) in calendarDays"
          :key="idx"
          :class="[
            'day-cell',
            {
              'other-month': !day.currentMonth,
              'is-today': day.isToday,
              'is-weekend': day.isWeekend,
            },
          ]"
          @click="handleDayClick(day)"
        >
          <div :class="['day-number', { 'today-mark': day.isToday }]">
            {{ day.date.getDate() }}
          </div>
          <div class="day-events">
            <div
              v-for="event in day.events.slice(0, 3)"
              :key="event.id"
              :class="['event-bar', `event-${event.color || 'blue'}`]"
              :title="event.title"
              @click.stop="$emit('event-click', event)"
            >
              {{ event.title }}
            </div>
            <div v-if="day.events.length > 3" class="more-events">
              +{{ day.events.length - 3 }} 更多
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 周视图 -->
    <div v-else-if="currentMode === 'week'" class="week-grid">
      <div class="weekday-row">
        <div class="time-gutter"></div>
        <div
          v-for="day in weekViewDays"
          :key="day.dateStr"
          :class="['weekday-cell', { weekend: day.isWeekend, 'is-today': day.isToday }]"
        >
          <span class="week-day-name">{{ day.dayName }}</span>
          <span :class="['week-day-num', { 'today-mark': day.isToday }]">{{ day.dayNum }}</span>
        </div>
      </div>
      <div class="week-body">
        <div class="time-gutter">
          <div v-for="hour in 24" :key="hour" class="time-slot-label">
            {{ String(hour - 1).padStart(2, '0') }}:00
          </div>
        </div>
        <div
          v-for="day in weekViewDays"
          :key="day.dateStr"
          :class="['week-day-col', { weekend: day.isWeekend }]"
        >
          <div v-for="hour in 24" :key="hour" class="time-slot"></div>
          <div
            v-for="event in day.events"
            :key="event.id"
            :class="['week-event', `event-${event.color || 'blue'}`]"
            :style="getWeekEventStyle(event)"
            @click.stop="$emit('event-click', event)"
          >
            {{ event.title }}
          </div>
        </div>
      </div>
    </div>

    <!-- 日视图 -->
    <div v-else class="day-view">
      <div class="day-view-header">
        <span :class="['day-view-num', { 'today-mark': isDayViewToday }]">
          {{ currentDate.getDate() }}
        </span>
        <span class="day-view-name">{{ dayViewDayName }}</span>
      </div>
      <div class="day-view-body">
        <div v-for="hour in 24" :key="hour" class="day-time-row">
          <div class="time-label">{{ String(hour - 1).padStart(2, '0') }}:00</div>
          <div class="time-content">
            <div
              v-for="event in getEventsAtHour(hour - 1)"
              :key="event.id"
              :class="['day-event', `event-${event.color || 'blue'}`]"
              @click.stop="$emit('event-click', event)"
            >
              {{ event.title }}
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed } from 'vue'

  const props = defineProps({
    events: { type: Array, default: () => [] },
    fields: { type: Array, default: () => [] },
    dateFieldId: { type: String, default: '' },
    titleFieldId: { type: String, default: '' },
    colorFieldId: { type: String, default: '' },
  })

  defineEmits(['event-click', 'day-click'])

  const currentDate = ref(new Date())
  const currentMode = ref('month')

  const viewModes = [
    { value: 'month', label: '月' },
    { value: 'week', label: '周' },
    { value: 'day', label: '日' },
  ]

  const weekDays = ['一', '二', '三', '四', '五', '六', '日']

  const colorPalette = ['blue', 'green', 'yellow', 'red', 'purple', 'cyan', 'orange', 'pink']

  const currentTitle = computed(() => {
    const y = currentDate.value.getFullYear()
    const m = currentDate.value.getMonth() + 1
    if (currentMode.value === 'month') return `${y}年${m}月`
    if (currentMode.value === 'week') {
      const start = getWeekStart(currentDate.value)
      const end = new Date(start)
      end.setDate(end.getDate() + 6)
      return `${y}年${start.getMonth() + 1}月${start.getDate()}日 - ${end.getMonth() + 1}月${end.getDate()}日`
    }
    return `${y}年${m}月${currentDate.value.getDate()}日`
  })

  const isDayViewToday = computed(() => {
    const today = new Date()
    return isSameDay(currentDate.value, today)
  })

  const dayViewDayName = computed(() => {
    const names = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
    return names[currentDate.value.getDay()]
  })

  function isSameDay(a, b) {
    return (
      a.getFullYear() === b.getFullYear() &&
      a.getMonth() === b.getMonth() &&
      a.getDate() === b.getDate()
    )
  }

  function getWeekStart(date) {
    const d = new Date(date)
    const day = d.getDay()
    const diff = d.getDate() - day + (day === 0 ? -6 : 1)
    d.setDate(diff)
    d.setHours(0, 0, 0, 0)
    return d
  }

  function getEventColor(event, index) {
    if (event.color) return event.color
    return colorPalette[index % colorPalette.length]
  }

  function getEventsForDate(date) {
    return props.events
      .map((e, i) => ({ ...e, color: getEventColor(e, i) }))
      .filter(e => {
        const eventDate = new Date(e.start || e.date)
        return isSameDay(eventDate, date)
      })
  }

  const calendarDays = computed(() => {
    const year = currentDate.value.getFullYear()
    const month = currentDate.value.getMonth()
    const firstDay = new Date(year, month, 1)
    const lastDay = new Date(year, month + 1, 0)
    const today = new Date()

    let startDay = firstDay.getDay() - 1
    if (startDay < 0) startDay = 6

    const days = []

    // Previous month fill
    for (let i = startDay - 1; i >= 0; i--) {
      const d = new Date(year, month, -i)
      days.push({
        date: d,
        currentMonth: false,
        isToday: isSameDay(d, today),
        isWeekend: d.getDay() === 0 || d.getDay() === 6,
        events: getEventsForDate(d),
      })
    }

    // Current month
    for (let i = 1; i <= lastDay.getDate(); i++) {
      const d = new Date(year, month, i)
      days.push({
        date: d,
        currentMonth: true,
        isToday: isSameDay(d, today),
        isWeekend: d.getDay() === 0 || d.getDay() === 6,
        events: getEventsForDate(d),
      })
    }

    // Fill to complete 6 rows
    const remaining = 42 - days.length
    for (let i = 1; i <= remaining; i++) {
      const d = new Date(year, month + 1, i)
      days.push({
        date: d,
        currentMonth: false,
        isToday: isSameDay(d, today),
        isWeekend: d.getDay() === 0 || d.getDay() === 6,
        events: getEventsForDate(d),
      })
    }

    return days
  })

  const weekViewDays = computed(() => {
    const start = getWeekStart(currentDate.value)
    const today = new Date()
    const dayNames = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
    return Array.from({ length: 7 }, (_, i) => {
      const d = new Date(start)
      d.setDate(d.getDate() + i)
      return {
        date: d,
        dateStr: d.toISOString().split('T')[0],
        dayName: dayNames[i],
        dayNum: d.getDate(),
        isToday: isSameDay(d, today),
        isWeekend: i >= 5,
        events: getEventsForDate(d),
      }
    })
  })

  function getWeekEventStyle(event) {
    const hour = new Date(event.start || event.date).getHours()
    return { top: `${hour * 48}px`, height: '44px' }
  }

  function getEventsAtHour(hour) {
    return props.events
      .map((e, i) => ({ ...e, color: getEventColor(e, i) }))
      .filter(e => {
        const eventDate = new Date(e.start || e.date)
        return isSameDay(eventDate, currentDate.value) && eventDate.getHours() === hour
      })
  }

  function prevPeriod() {
    const d = new Date(currentDate.value)
    if (currentMode.value === 'month') d.setMonth(d.getMonth() - 1)
    else if (currentMode.value === 'week') d.setDate(d.getDate() - 7)
    else d.setDate(d.getDate() - 1)
    currentDate.value = d
  }

  function nextPeriod() {
    const d = new Date(currentDate.value)
    if (currentMode.value === 'month') d.setMonth(d.getMonth() + 1)
    else if (currentMode.value === 'week') d.setDate(d.getDate() + 7)
    else d.setDate(d.getDate() + 1)
    currentDate.value = d
  }

  function goToday() {
    currentDate.value = new Date()
  }

  function handleDayClick(day) {
    if (currentMode.value === 'month') {
      currentDate.value = day.date
      currentMode.value = 'day'
    }
  }
</script>

<style scoped>
  .calendar-view {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    overflow: hidden;
  }

  /* ── 头部导航 ── */
  .calendar-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-3) var(--st-space-4);
    border-bottom: 1px solid var(--st-border-light);
  }

  .calendar-nav {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
  }

  .nav-btn {
    width: 28px;
    height: 28px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: none;
    background: transparent;
    color: var(--st-text-secondary);
    border-radius: var(--st-radius-sm);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .nav-btn:hover {
    background: var(--st-bg-hover);
  }

  .calendar-title {
    margin: 0;
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
    min-width: 160px;
    text-align: center;
  }

  .today-btn {
    padding: var(--st-space-1) var(--st-space-3);
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-primary);
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .today-btn:hover {
    background: var(--st-bg-hover);
  }

  /* ── 视图切换 ── */
  .view-switcher {
    display: flex;
    background: var(--st-bg-sunken);
    border-radius: var(--st-radius-sm);
    padding: 2px;
  }

  .switch-btn {
    padding: var(--st-space-1) var(--st-space-3);
    border: none;
    background: transparent;
    color: var(--st-text-secondary);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    border-radius: var(--st-radius-xs);
    cursor: pointer;
    transition: all var(--st-transition-fast);
  }

  .switch-btn.active {
    background: var(--st-bg-surface);
    color: var(--st-text-primary);
    box-shadow: var(--st-shadow-sm);
  }

  .switch-btn:not(.active):hover {
    color: var(--st-text-primary);
  }

  /* ── 月视图 ── */
  .calendar-grid {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .weekday-row {
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    border-bottom: 1px solid var(--st-border-light);
  }

  .weekday-cell {
    padding: var(--st-space-2) 0;
    text-align: center;
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-secondary);
  }

  .weekday-cell.weekend {
    color: var(--st-text-muted);
  }

  .days-grid {
    flex: 1;
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    grid-template-rows: repeat(6, 1fr);
  }

  .day-cell {
    border-right: 1px solid var(--st-border-light);
    border-bottom: 1px solid var(--st-border-light);
    padding: var(--st-space-1);
    min-height: 80px;
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .day-cell:hover {
    background: var(--st-bg-hover);
  }

  .day-cell.other-month {
    opacity: 0.4;
  }

  .day-cell.is-weekend {
    background: var(--st-bg-sunken);
  }

  .day-cell.is-today {
    background: var(--st-brand-light);
  }

  .day-number {
    font-size: var(--st-text-md);
    color: var(--st-text-primary);
    padding: 2px var(--st-space-1);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 24px;
    height: 24px;
    border-radius: var(--st-radius-full);
  }

  .day-number.today-mark {
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    font-weight: var(--st-font-weight-semibold);
  }

  /* ── 事件条 ── */
  .day-events {
    display: flex;
    flex-direction: column;
    gap: 2px;
    margin-top: 2px;
  }

  .event-bar {
    padding: 1px var(--st-space-1);
    border-radius: var(--st-radius-xs);
    font-size: var(--st-text-xs);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    cursor: pointer;
    line-height: 1.4;
  }

  .event-blue {
    background: var(--st-tag-blue-bg);
    color: var(--st-tag-blue-text);
  }
  .event-green {
    background: var(--st-tag-green-bg);
    color: var(--st-tag-green-text);
  }
  .event-yellow {
    background: var(--st-tag-yellow-bg);
    color: var(--st-tag-yellow-text);
  }
  .event-red {
    background: var(--st-tag-red-bg);
    color: var(--st-tag-red-text);
  }
  .event-purple {
    background: var(--st-tag-purple-bg);
    color: var(--st-tag-purple-text);
  }
  .event-cyan {
    background: var(--st-tag-cyan-bg);
    color: var(--st-tag-cyan-text);
  }
  .event-orange {
    background: var(--st-tag-orange-bg);
    color: var(--st-tag-orange-text);
  }
  .event-pink {
    background: var(--st-tag-pink-bg);
    color: var(--st-tag-pink-text);
  }

  .more-events {
    font-size: var(--st-text-xs);
    color: var(--st-text-muted);
    padding: 1px var(--st-space-1);
    cursor: pointer;
  }

  .more-events:hover {
    color: var(--st-brand);
  }

  /* ── 周视图 ── */
  .week-grid {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .week-grid .weekday-row {
    display: grid;
    grid-template-columns: 60px repeat(7, 1fr);
  }

  .week-grid .weekday-cell {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
    padding: var(--st-space-2) 0;
  }

  .week-grid .weekday-cell.is-today {
    background: var(--st-brand-light);
  }

  .week-day-name {
    font-size: var(--st-text-xs);
  }

  .week-day-num {
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-semibold);
    width: 28px;
    height: 28px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-full);
  }

  .week-day-num.today-mark {
    background: var(--st-brand);
    color: var(--st-text-on-brand);
  }

  .time-gutter {
    width: 60px;
    flex-shrink: 0;
  }

  .week-body {
    flex: 1;
    display: grid;
    grid-template-columns: 60px repeat(7, 1fr);
    overflow-y: auto;
  }

  .time-slot-label {
    height: 48px;
    padding: 0 var(--st-space-2);
    font-size: var(--st-text-xs);
    color: var(--st-text-muted);
    text-align: right;
    line-height: 48px;
    border-bottom: 1px solid var(--st-border-light);
  }

  .week-day-col {
    position: relative;
    border-right: 1px solid var(--st-border-light);
  }

  .week-day-col.weekend {
    background: var(--st-bg-sunken);
  }

  .time-slot {
    height: 48px;
    border-bottom: 1px solid var(--st-border-light);
  }

  .week-event {
    position: absolute;
    left: 2px;
    right: 2px;
    padding: 2px var(--st-space-1);
    border-radius: var(--st-radius-xs);
    font-size: var(--st-text-xs);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    cursor: pointer;
    z-index: 1;
  }

  /* ── 日视图 ── */
  .day-view {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
  }

  .day-view-header {
    display: flex;
    align-items: center;
    gap: var(--st-space-3);
    padding: var(--st-space-4);
    border-bottom: 1px solid var(--st-border-light);
  }

  .day-view-num {
    font-size: var(--st-text-2xl);
    font-weight: var(--st-font-weight-bold);
    width: 40px;
    height: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-full);
    color: var(--st-text-primary);
  }

  .day-view-num.today-mark {
    background: var(--st-brand);
    color: var(--st-text-on-brand);
  }

  .day-view-name {
    font-size: var(--st-text-md);
    color: var(--st-text-secondary);
  }

  .day-view-body {
    flex: 1;
    overflow-y: auto;
  }

  .day-time-row {
    display: flex;
    min-height: 48px;
    border-bottom: 1px solid var(--st-border-light);
  }

  .time-label {
    width: 60px;
    flex-shrink: 0;
    padding: 0 var(--st-space-2);
    font-size: var(--st-text-xs);
    color: var(--st-text-muted);
    text-align: right;
    line-height: 48px;
  }

  .time-content {
    flex: 1;
    padding: var(--st-space-1);
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .day-event {
    padding: var(--st-space-1) var(--st-space-2);
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-sm);
    cursor: pointer;
  }
</style>
