<template>
  <div class="w-full">
    <div v-if="isDateInput" ref="rootRef" class="relative">
      <button
        type="button"
        :disabled="disabled"
        :aria-invalid="error ? 'true' : 'false'"
        class="flex min-h-[42px] w-full items-center justify-between rounded-lg border border-gray-300 bg-white px-4 py-2 text-left transition focus:border-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/30 disabled:cursor-not-allowed disabled:bg-gray-100 dark:border-gray-700 dark:bg-gray-800 dark:text-white dark:disabled:bg-gray-900"
        :class="[
          error
            ? 'border-red-500 focus:border-red-500 focus-visible:ring-red-200 dark:focus-visible:ring-red-900/60'
            : '',
          inputClass,
        ]"
        @click="toggleCalendar"
      >
        <span
          :class="
            hasDateValue ? 'text-gray-900 dark:text-white' : 'text-gray-500 dark:text-gray-400'
          "
        >
          {{ displayDateText }}
        </span>
        <span class="icon-calendar text-base text-gray-400 dark:text-gray-500"></span>
      </button>

      <div
        v-if="calendarOpen"
        class="absolute left-0 top-[calc(100%+8px)] z-50 w-[296px] max-w-[calc(100vw-32px)] rounded-2xl border border-slate-200 bg-white p-3 shadow-2xl dark:border-slate-700 dark:bg-slate-900"
      >
        <div class="mb-3 flex items-center justify-between">
          <button
            type="button"
            class="icon-button h-8 w-8 rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
            aria-label="上一个月"
            @click="goPrevMonth"
          >
            <span class="icon-left-arrow text-xs"></span>
          </button>

          <div class="text-sm font-semibold text-slate-900 dark:text-white">
            {{ currentMonthLabel }}
          </div>

          <button
            type="button"
            class="icon-button h-8 w-8 rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
            aria-label="下一个月"
            @click="goNextMonth"
          >
            <span class="icon-right-arrow text-xs"></span>
          </button>
        </div>

        <div
          class="mb-2 grid grid-cols-7 gap-1 text-center text-xs font-medium text-slate-400 dark:text-slate-500"
        >
          <span v-for="weekday in weekdays" :key="weekday">{{ weekday }}</span>
        </div>

        <div class="grid grid-cols-7 gap-1">
          <div
            v-for="(dayCell, index) in calendarCells"
            :key="`${dayCell?.key || 'empty'}-${index}`"
            class="flex h-9 items-center justify-center"
          >
            <button
              v-if="dayCell"
              type="button"
              class="flex h-9 w-9 items-center justify-center rounded-xl text-sm transition"
              :class="getDayCellClass(dayCell)"
              @click="selectDate(dayCell.value)"
            >
              {{ dayCell.label }}
            </button>
          </div>
        </div>

        <div
          class="mt-3 flex items-center justify-between border-t border-slate-100 pt-3 dark:border-slate-800"
        >
          <button
            type="button"
            class="text-xs font-medium text-slate-500 transition hover:text-brandColor dark:text-slate-400"
            @click="clearDate"
          >
            清空
          </button>
          <button
            type="button"
            class="rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-medium text-slate-700 transition hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-200 dark:hover:bg-slate-700"
            @click="selectToday"
          >
            今天
          </button>
        </div>
      </div>
    </div>

    <input
      v-else
      :id="id"
      :name="name"
      :type="type"
      :value="modelValue"
      :placeholder="placeholder"
      :disabled="disabled"
      :readonly="readonly"
      :required="required"
      :autocomplete="autocomplete"
      :aria-invalid="error ? 'true' : 'false'"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/30 disabled:bg-gray-100 disabled:cursor-not-allowed dark:border-gray-700 dark:bg-gray-800 dark:text-white dark:disabled:bg-gray-900"
      :class="[
        error
          ? 'border-red-500 focus:border-red-500 focus-visible:ring-red-200 dark:focus-visible:ring-red-900/60'
          : '',
        inputClass,
      ]"
      @input="handleInput"
      @blur="handleBlur"
    />

    <p v-if="error" class="mt-1 text-sm text-red-500">{{ error }}</p>
    <p v-if="hint && !error" class="mt-1 text-sm text-gray-500">{{ hint }}</p>
  </div>
</template>

<script setup>
  import dayjs from 'dayjs'
  import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

  const props = defineProps({
    modelValue: {
      type: [String, Number],
      default: '',
    },
    type: {
      type: String,
      default: 'text',
    },
    id: {
      type: String,
      default: '',
    },
    name: {
      type: String,
      default: '',
    },
    placeholder: {
      type: String,
      default: '',
    },
    disabled: {
      type: Boolean,
      default: false,
    },
    readonly: {
      type: Boolean,
      default: false,
    },
    required: {
      type: Boolean,
      default: false,
    },
    autocomplete: {
      type: String,
      default: '',
    },
    error: {
      type: String,
      default: '',
    },
    hint: {
      type: String,
      default: '',
    },
    inputClass: {
      type: String,
      default: '',
    },
  })

  const emit = defineEmits(['update:modelValue', 'blur'])

  const weekdays = ['一', '二', '三', '四', '五', '六', '日']
  const rootRef = ref(null)
  const calendarOpen = ref(false)
  const viewMonth = ref(dayjs().startOf('month'))

  const isDateInput = computed(() => props.type === 'date')
  const parsedDate = computed(() => {
    if (!props.modelValue) return null
    const nextValue = dayjs(String(props.modelValue))
    return nextValue.isValid() ? nextValue : null
  })
  const hasDateValue = computed(() => Boolean(parsedDate.value))
  const displayDateText = computed(() =>
    parsedDate.value ? parsedDate.value.format('YYYY年M月D日') : props.placeholder || '请选择日期'
  )
  const currentMonthLabel = computed(
    () => `${viewMonth.value.year()}年 ${viewMonth.value.month() + 1}月`
  )
  const selectedDateKey = computed(() => parsedDate.value?.format('YYYY-MM-DD') || '')

  const calendarCells = computed(() => {
    const monthStart = viewMonth.value.startOf('month')
    const offset = (monthStart.day() + 6) % 7
    const daysInMonth = viewMonth.value.daysInMonth()
    const cells = []

    for (let index = 0; index < offset; index += 1) {
      cells.push(null)
    }

    for (let day = 1; day <= daysInMonth; day += 1) {
      const dateValue = monthStart.date(day)
      cells.push({
        key: dateValue.format('YYYY-MM-DD'),
        label: day,
        value: dateValue,
        isToday: dateValue.isSame(dayjs(), 'day'),
      })
    }

    while (cells.length % 7 !== 0) {
      cells.push(null)
    }

    return cells
  })

  watch(
    () => props.modelValue,
    value => {
      if (!isDateInput.value) return
      const nextDate = value ? dayjs(String(value)) : dayjs()
      if (nextDate.isValid()) {
        viewMonth.value = nextDate.startOf('month')
      }
    },
    { immediate: true }
  )

  function handleInput(event) {
    emit('update:modelValue', event.target.value)
  }

  function handleBlur(event) {
    emit('blur', event.target.value)
  }

  function toggleCalendar() {
    if (props.disabled || props.readonly) return
    calendarOpen.value = !calendarOpen.value
  }

  function closeCalendar() {
    if (!calendarOpen.value) return
    calendarOpen.value = false
    emit('blur', props.modelValue || '')
  }

  function goPrevMonth() {
    viewMonth.value = viewMonth.value.subtract(1, 'month')
  }

  function goNextMonth() {
    viewMonth.value = viewMonth.value.add(1, 'month')
  }

  function selectDate(dateValue) {
    emit('update:modelValue', dateValue.format('YYYY-MM-DD'))
    closeCalendar()
  }

  function clearDate() {
    emit('update:modelValue', '')
    closeCalendar()
  }

  function selectToday() {
    selectDate(dayjs())
  }

  function getDayCellClass(dayCell) {
    if (dayCell.key === selectedDateKey.value) {
      return 'bg-brandColor text-white shadow-sm hover:bg-blue-700'
    }

    if (dayCell.isToday) {
      return 'border border-brandColor/30 bg-blue-50 text-brandColor hover:bg-blue-100 dark:bg-blue-900/20'
    }

    return 'text-slate-700 hover:bg-slate-100 dark:text-slate-200 dark:hover:bg-slate-800'
  }

  function handleDocumentClick(event) {
    if (!calendarOpen.value || !rootRef.value) return
    if (rootRef.value.contains(event.target)) return
    closeCalendar()
  }

  onMounted(() => {
    document.addEventListener('click', handleDocumentClick)
  })

  onBeforeUnmount(() => {
    document.removeEventListener('click', handleDocumentClick)
  })
</script>
