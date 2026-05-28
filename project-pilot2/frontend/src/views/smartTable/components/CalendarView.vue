<template>
  <div class="st-cal-shell">
    <section class="st-cal-toolbar">
      <div class="st-cal-toolbar-copy">
        <span class="st-cal-kicker">Schedule Builder</span>
        <div class="st-cal-title-row">
          <h3 class="st-cal-title">{{ monthLabel }}</h3>
          <span class="st-cal-badge">{{ viewMode === 'month' ? '月视图' : '周视图' }}</span>
        </div>
        <p class="st-cal-desc">
          选择一个日期字段作为事件时间轴，然后在月视图或周视图中围绕记录计划继续浏览。
        </p>
        <div class="st-cal-pills">
          <span
            v-for="pill in contextPills"
            :key="pill.label"
            class="st-cal-pill"
            :class="`st-cal-pill--${pill.tone}`"
          >
            {{ pill.label }}
          </span>
        </div>
      </div>

      <div class="st-cal-toolbar-actions">
        <label class="st-cal-field">
          <span class="st-cal-label">事件日期</span>
          <select v-model="dateFieldKey" class="st-cal-input" :disabled="!dateFields.length">
            <option v-if="!dateFields.length" value="">暂无日期字段</option>
            <option v-for="f in dateFields" :key="f.fieldKey" :value="f.fieldKey">
              {{ f.name }}
            </option>
          </select>
        </label>

        <div class="st-cal-nav-group">
          <button class="st-cal-nav" @click="navigate(-1)">
            <svg class="w-4 h-4" viewBox="0 0 16 16" fill="none">
              <path
                d="M10 4l-4 4 4 4"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
          </button>
          <button class="st-cal-today-btn" @click="goToToday">回到今天</button>
          <button class="st-cal-nav" @click="navigate(1)">
            <svg class="w-4 h-4" viewBox="0 0 16 16" fill="none">
              <path
                d="M6 4l4 4-4 4"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
          </button>
        </div>

        <div class="st-cal-mode-switch">
          <button
            v-for="mode in ['month', 'week']"
            :key="mode"
            type="button"
            class="st-cal-mode-btn"
            :class="{ 'st-cal-mode-btn--active': viewMode === mode }"
            @click="viewMode = mode"
          >
            {{ mode === 'month' ? '月' : '周' }}
          </button>
        </div>
      </div>
    </section>

    <div class="st-cal-summary-grid">
      <article v-for="card in summaryCards" :key="card.label" class="st-cal-summary-card">
        <span class="st-cal-summary-label">{{ card.label }}</span>
        <strong class="st-cal-summary-value">{{ card.value }}</strong>
        <span class="st-cal-summary-hint">{{ card.hint }}</span>
      </article>
    </div>

    <div v-if="!dateFields.length" class="st-cal-empty">
      <div class="st-cal-empty-icon icon-calendar"></div>
      <div class="st-cal-empty-copy">
        <strong class="st-cal-empty-title">当前表还没有可用的日期字段</strong>
        <p class="st-cal-empty-desc">先增加日期或时间字段，日历视图才能把记录映射到时间轴上。</p>
      </div>
      <div class="st-cal-empty-pills">
        <span class="st-cal-empty-pill">日期</span>
        <span class="st-cal-empty-pill">截止时间</span>
        <span class="st-cal-empty-pill">创建时间</span>
      </div>
    </div>

    <div v-else class="st-cal-board">
      <div class="st-cal-weekdays">
        <div v-for="day in weekDays" :key="day" class="st-cal-weekday">{{ day }}</div>
      </div>

      <div v-if="viewMode === 'month'" class="st-cal-grid">
        <div
          v-for="(cell, idx) in calendarCells"
          :key="idx"
          class="st-cal-cell"
          :class="{
            'st-cal-cell--today': cell.isToday,
            'st-cal-cell--other': !cell.isCurrentMonth,
          }"
          @click="handleCellClick(cell)"
        >
          <span class="st-cal-date" :class="{ 'st-cal-date--today': cell.isToday }">
            {{ cell.day }}
          </span>
          <div class="st-cal-events">
            <div
              v-for="evt in cell.events.slice(0, 3)"
              :key="evt.id"
              class="st-cal-event"
              :style="{ borderLeftColor: getEventColor(evt) }"
              :title="getEventTitle(evt)"
              @click.stop="$emit('expand-record', evt)"
            >
              {{ getEventTitle(evt) }}
            </div>
            <div v-if="cell.events.length > 3" class="st-cal-more">
              +{{ cell.events.length - 3 }} 更多
            </div>
          </div>
        </div>
      </div>

      <div v-else class="st-cal-grid st-cal-grid--week">
        <div
          v-for="(cell, idx) in weekCells"
          :key="idx"
          class="st-cal-cell st-cal-cell--week"
          :class="{ 'st-cal-cell--today': cell.isToday }"
          @click="handleCellClick(cell)"
        >
          <span class="st-cal-date" :class="{ 'st-cal-date--today': cell.isToday }">
            {{ cell.day }}
          </span>
          <div class="st-cal-events">
            <div
              v-for="evt in cell.events"
              :key="evt.id"
              class="st-cal-event"
              :style="{ borderLeftColor: getEventColor(evt) }"
              :title="getEventTitle(evt)"
              @click.stop="$emit('expand-record', evt)"
            >
              {{ getEventTitle(evt) }}
            </div>
            <div v-if="!cell.events.length" class="st-cal-inline-empty">当天暂无事件</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { computed, ref, watch } from 'vue'

  const props = defineProps({
    fields: { type: Array, default: () => [] },
    records: { type: Array, default: () => [] },
  })

  defineEmits(['expand-record', 'create-record'])

  const viewMode = ref('month')
  const currentDate = ref(new Date())
  const dateFieldKey = ref('')
  const weekDays = ['一', '二', '三', '四', '五', '六', '日']

  const dateFields = computed(() =>
    props.fields.filter(f =>
      ['date', 'datetime', 'created_time', 'modified_time'].includes(f.fieldType)
    )
  )

  watch(
    dateFields,
    fields => {
      if (!fields.length) {
        dateFieldKey.value = ''
        return
      }

      if (!fields.some(field => field.fieldKey === dateFieldKey.value)) {
        dateFieldKey.value = fields[0].fieldKey
      }
    },
    { immediate: true }
  )

  const titleField = computed(
    () => props.fields.find(f => f.fieldKey === 'field_title') || props.fields[0]
  )

  const monthLabel = computed(() => {
    const date = currentDate.value
    return `${date.getFullYear()} 年 ${date.getMonth() + 1} 月`
  })

  const visibleEvents = computed(() => {
    if (!dateFieldKey.value) return []
    return props.records.filter(record => record.data?.[dateFieldKey.value])
  })

  const currentRangeLabel = computed(() => (viewMode.value === 'month' ? '本月范围' : '本周范围'))

  const contextPills = computed(() => [
    { label: `${props.records.length} 条记录`, tone: 'neutral' },
    {
      label: dateFieldKey.value
        ? `日期字段 · ${getFieldName(dateFieldKey.value)}`
        : '等待选择日期字段',
      tone: dateFieldKey.value ? 'primary' : 'muted',
    },
    { label: viewMode.value === 'month' ? '月视图' : '周视图', tone: 'info' },
  ])

  const summaryCards = computed(() => [
    {
      label: '日期字段',
      value: `${dateFields.value.length}`,
      hint: dateFields.value.length ? '可作为时间轴来源的字段数量' : '当前还没有时间字段',
    },
    {
      label: '当前视图',
      value: currentRangeLabel.value,
      hint: viewMode.value === 'month' ? '适合整体排期与冲突检查' : '适合查看近期事件密度',
    },
    {
      label: '可映射事件',
      value: `${visibleEvents.value.length}`,
      hint: dateFieldKey.value ? '在所选字段上已有日期值的记录数' : '选择日期字段后开始映射',
    },
  ])

  function getFieldName(key) {
    return props.fields.find(field => field.fieldKey === key)?.name || key
  }

  function navigate(direction) {
    const date = new Date(currentDate.value)
    if (viewMode.value === 'month') {
      date.setMonth(date.getMonth() + direction)
    } else {
      date.setDate(date.getDate() + direction * 7)
    }
    currentDate.value = date
  }

  function goToToday() {
    currentDate.value = new Date()
  }

  function isSameDay(left, right) {
    return (
      left.getFullYear() === right.getFullYear() &&
      left.getMonth() === right.getMonth() &&
      left.getDate() === right.getDate()
    )
  }

  const calendarCells = computed(() => {
    const year = currentDate.value.getFullYear()
    const month = currentDate.value.getMonth()
    const firstDay = new Date(year, month, 1)
    let startWeekday = firstDay.getDay() - 1
    if (startWeekday < 0) startWeekday = 6

    const cells = []
    const today = new Date()
    const start = new Date(year, month, 1 - startWeekday)

    for (let index = 0; index < 42; index += 1) {
      const date = new Date(start)
      date.setDate(date.getDate() + index)
      cells.push({
        date,
        day: date.getDate(),
        isCurrentMonth: date.getMonth() === month,
        isToday: isSameDay(date, today),
        events: getEventsForDate(date),
      })
    }

    return cells
  })

  const weekCells = computed(() => {
    const date = new Date(currentDate.value)
    let weekday = date.getDay() - 1
    if (weekday < 0) weekday = 6

    const start = new Date(date)
    start.setDate(start.getDate() - weekday)

    const today = new Date()

    return Array.from({ length: 7 }, (_, index) => {
      const current = new Date(start)
      current.setDate(current.getDate() + index)
      return {
        date: current,
        day: current.getDate(),
        isToday: isSameDay(current, today),
        events: getEventsForDate(current),
      }
    })
  })

  function getEventsForDate(date) {
    if (!dateFieldKey.value) return []

    return props.records.filter(record => {
      const value = record.data?.[dateFieldKey.value]
      if (!value) return false
      try {
        return isSameDay(new Date(value), date)
      } catch {
        return false
      }
    })
  }

  function getEventTitle(record) {
    return record.data?.[titleField.value?.fieldKey] || `记录 #${record.id}`
  }

  function getEventColor(record) {
    const statusField = props.fields.find(field => field.fieldKey === 'field_status')
    if (!statusField?.options?.options) return '#6366f1'
    const option = statusField.options.options.find(item => item.id === record.data?.field_status)
    return option?.color || '#6366f1'
  }

  function handleCellClick(_cell) {}
</script>

<style scoped>
  .st-cal-shell {
    display: flex;
    flex-direction: column;
    gap: 16px;
    height: 100%;
    overflow: hidden;
    padding: 18px;
  }

  .st-cal-toolbar,
  .st-cal-summary-card,
  .st-cal-board {
    border: 1px solid rgba(226, 232, 240, 0.82);
    background:
      linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(248, 250, 252, 0.92)),
      radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 36%);
    box-shadow:
      0 16px 30px rgba(15, 23, 42, 0.05),
      inset 0 1px 0 rgba(255, 255, 255, 0.72);
  }

  .st-cal-toolbar,
  .st-cal-board {
    border-radius: 24px;
    padding: 18px;
  }

  .st-cal-toolbar {
    display: grid;
    grid-template-columns: minmax(0, 1.1fr) minmax(320px, 1fr);
    gap: 18px;
  }

  .st-cal-toolbar-copy,
  .st-cal-toolbar-actions {
    display: flex;
    min-width: 0;
    flex-direction: column;
  }

  .st-cal-toolbar-copy {
    gap: 10px;
  }

  .st-cal-toolbar-actions {
    gap: 12px;
  }

  .st-cal-kicker {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 24px;
    padding: 0 10px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
  }

  .st-cal-title-row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
  }

  .st-cal-title {
    margin: 0;
    color: var(--st-text-primary);
    font-size: 22px;
    font-weight: 800;
    letter-spacing: -0.04em;
  }

  .st-cal-badge {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 11px;
    font-weight: 700;
  }

  .st-cal-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.7;
  }

  .st-cal-pills,
  .st-cal-empty-pills {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .st-cal-pill,
  .st-cal-empty-pill {
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
  }

  .st-cal-pill--primary {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .st-cal-pill--info {
    border-color: var(--st-info-light);
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .st-cal-pill--muted {
    border-color: var(--st-warning-light);
    background: var(--st-warning-light);
    color: var(--st-warning);
  }

  .st-cal-pill--neutral {
    border-color: var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .st-cal-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .st-cal-label,
  .st-cal-summary-label {
    color: var(--st-text-secondary);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-cal-input,
  .st-cal-today-btn {
    min-height: 42px;
    border-radius: 14px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    padding: 0 12px;
    color: var(--st-text-primary);
    font-size: 13px;
    font-weight: 600;
  }

  .st-cal-nav-group {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .st-cal-nav {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 42px;
    height: 42px;
    border-radius: 14px;
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-secondary);
  }

  .st-cal-mode-switch {
    display: inline-grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 6px;
    padding: 6px;
    border-radius: 16px;
    background: var(--st-bg-sunken);
  }

  .st-cal-mode-btn {
    min-height: 34px;
    border: 0;
    border-radius: 12px;
    padding: 0 14px;
    background: transparent;
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 700;
  }

  .st-cal-mode-btn--active {
    background: var(--st-bg-surface);
    color: var(--st-text-primary);
    box-shadow: 0 8px 18px rgba(15, 23, 42, 0.08);
  }

  .st-cal-summary-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;
  }

  .st-cal-summary-card {
    display: flex;
    min-width: 0;
    flex-direction: column;
    gap: 8px;
    border-radius: 20px;
    padding: 16px;
  }

  .st-cal-summary-value {
    color: var(--st-text-primary);
    font-size: 26px;
    font-weight: 800;
    line-height: 1.1;
  }

  .st-cal-summary-hint {
    color: var(--st-text-secondary);
    font-size: 12px;
    line-height: 1.6;
  }

  .st-cal-empty {
    display: flex;
    min-height: 260px;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 14px;
    border-radius: 24px;
    border: 1px dashed var(--st-border-brand);
    background: var(--st-bg-surface);
    padding: 28px 20px;
    text-align: center;
  }

  .st-cal-empty-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 64px;
    height: 64px;
    border-radius: 22px;
    background: var(--st-brand-light);
    color: var(--st-brand);
    font-size: 24px;
  }

  .st-cal-empty-copy {
    display: flex;
    max-width: 460px;
    flex-direction: column;
    gap: 6px;
  }

  .st-cal-empty-title {
    color: var(--st-text-primary);
    font-size: 18px;
    font-weight: 800;
  }

  .st-cal-empty-desc {
    margin: 0;
    color: var(--st-text-secondary);
    font-size: 13px;
    line-height: 1.7;
  }

  .st-cal-board {
    display: flex;
    min-height: 0;
    flex: 1;
    flex-direction: column;
    overflow: hidden;
  }

  .st-cal-weekdays,
  .st-cal-grid {
    display: grid;
    grid-template-columns: repeat(7, minmax(0, 1fr));
  }

  .st-cal-weekdays {
    border-bottom: 1px solid var(--st-border-light);
  }

  .st-cal-weekday {
    padding: 10px 8px;
    text-align: center;
    color: var(--st-text-muted);
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  .st-cal-grid {
    flex: 1;
    overflow: auto;
  }

  .st-cal-cell {
    min-height: 118px;
    padding: 8px;
    border-right: 1px solid var(--st-border-light);
    border-bottom: 1px solid var(--st-border-light);
    transition: background 0.15s ease;
  }

  .st-cal-cell:hover {
    background: var(--st-bg-hover);
  }

  .st-cal-cell--other {
    opacity: 0.42;
  }

  .st-cal-cell--today {
    background: var(--st-bg-active);
  }

  .st-cal-cell--week {
    min-height: 240px;
  }

  .st-cal-date {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 28px;
    height: 28px;
    border-radius: 999px;
    color: var(--st-text-secondary);
    font-size: 12px;
    font-weight: 700;
  }

  .st-cal-date--today {
    background: var(--st-brand);
    color: var(--st-brand-text);
  }

  .st-cal-events {
    display: flex;
    flex-direction: column;
    gap: 4px;
    margin-top: 6px;
  }

  .st-cal-event,
  .st-cal-inline-empty {
    min-height: 24px;
    border-radius: 8px;
    padding: 4px 8px;
    font-size: 11px;
    line-height: 1.4;
  }

  .st-cal-event {
    border-left: 3px solid var(--st-brand);
    background: var(--st-bg-sunken);
    color: var(--st-text-primary);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .st-cal-inline-empty {
    border: 1px dashed var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-muted);
  }

  .st-cal-more {
    color: var(--st-text-muted);
    font-size: 11px;
    padding-left: 4px;
  }

  .dark .st-cal-toolbar,
  .dark .st-cal-summary-card,
  .dark .st-cal-board {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
  }

  .dark .st-cal-title,
  .dark .st-cal-summary-value,
  .dark .st-cal-empty-title {
    color: var(--st-text-primary);
  }

  .dark .st-cal-desc,
  .dark .st-cal-summary-hint,
  .dark .st-cal-empty-desc,
  .dark .st-cal-inline-empty,
  .dark .st-cal-more {
    color: var(--st-text-muted);
  }

  .dark .st-cal-kicker {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-cal-badge {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-cal-pill,
  .dark .st-cal-empty-pill,
  .dark .st-cal-input,
  .dark .st-cal-today-btn,
  .dark .st-cal-nav {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
  }

  .dark .st-cal-pill--primary {
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .dark .st-cal-pill--info {
    background: var(--st-info-light);
    color: var(--st-info);
  }

  .dark .st-cal-pill--muted {
    background: var(--st-warning-light);
    color: var(--st-warning);
  }

  .dark .st-cal-mode-switch {
    background: var(--st-bg-sunken);
  }

  .dark .st-cal-mode-btn {
    color: var(--st-text-muted);
  }

  .dark .st-cal-mode-btn--active {
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
  }

  .dark .st-cal-empty {
    border-color: var(--st-border);
    background: var(--st-bg-elevated);
  }

  .dark .st-cal-empty-icon {
    background: var(--st-bg-sunken);
    color: var(--st-brand);
  }

  .dark .st-cal-weekdays,
  .dark .st-cal-cell,
  .dark .st-cal-event,
  .dark .st-cal-inline-empty {
    border-color: var(--st-border);
  }

  .dark .st-cal-weekday,
  .dark .st-cal-label,
  .dark .st-cal-summary-label {
    color: var(--st-text-muted);
  }

  .dark .st-cal-date {
    color: var(--st-text-primary);
  }

  .dark .st-cal-cell:hover {
    background: var(--st-bg-hover);
  }

  .dark .st-cal-cell--today {
    background: var(--st-bg-active);
  }

  .dark .st-cal-event {
    background: var(--st-bg-elevated);
    color: var(--st-text-primary);
  }

  .dark .st-cal-inline-empty {
    background: var(--st-bg-sunken);
  }

  @media (max-width: 1024px) {
    .st-cal-toolbar,
    .st-cal-summary-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
