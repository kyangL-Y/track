<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 20 20"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    :class="['st-icon', `st-icon--${name}`]"
    :style="{ color: color }"
  >
    <path
      v-for="(d, i) in paths"
      :key="i"
      :d="d"
      stroke="currentColor"
      :stroke-width="strokeWidth"
      stroke-linecap="round"
      stroke-linejoin="round"
      :fill="fillPaths.includes(i) ? 'currentColor' : 'none'"
    />
  </svg>
</template>

<script setup>
  import { computed } from 'vue'

  const props = defineProps({
    name: { type: String, required: true },
    size: { type: [Number, String], default: 16 },
    color: { type: String, default: 'currentColor' },
    strokeWidth: { type: [Number, String], default: 1.5 },
  })

  /* ── 字段类型图标 (线条风格，对齐飞书) ── */
  const ICON_MAP = {
    // 字段类型
    text: ['M4 4h12M4 8h8M4 12h10M4 16h6'],
    number: ['M7 3v14M13 3v14M3 7h14M3 13h14'],
    select: ['M10 3a7 7 0 100 14 7 7 0 000-14z', 'M10 7v0.01'],
    'multi-select': [
      'M3 5a2 2 0 114 0 2 2 0 01-4 0z',
      'M3 10a2 2 0 114 0 2 2 0 01-4 0z',
      'M3 15a2 2 0 114 0 2 2 0 01-4 0z',
      'M9 5h8M9 10h8M9 15h8',
    ],
    date: [
      'M3 5a1 1 0 011-1h12a1 1 0 011 1v12a1 1 0 01-1 1H4a1 1 0 01-1-1V5z',
      'M3 8h14',
      'M7 3v3M13 3v3',
      'M7 11h2v2H7z',
    ],
    datetime: [
      'M3 5a1 1 0 011-1h12a1 1 0 011 1v12a1 1 0 01-1 1H4a1 1 0 01-1-1V5z',
      'M3 8h14',
      'M7 3v3M13 3v3',
      'M10 11v2l1.5 1',
    ],
    person: ['M10 10a3 3 0 100-6 3 3 0 000 6z', 'M4 17c0-3.3 2.7-5 6-5s6 1.7 6 5'],
    checkbox: ['M3 3h14v14H3z', 'M6 10l3 3 5-6'],
    url: ['M8 12l4-4', 'M11 5h3a2 2 0 012 2v3', 'M9 15H6a2 2 0 01-2-2v-3'],
    email: ['M3 5h14v10H3V5z', 'M3 5l7 5 7-5'],
    phone: ['M5 3h3l2 4-2.5 2a11 11 0 005 5L15 12l4 2v3a1 1 0 01-1 1C10 18 2 10 2 4a1 1 0 011-1z'],
    currency: [
      'M10 2v16',
      'M6 6c0-1.7 1.8-3 4-3s4 1.3 4 3-1.8 3-4 3-4 1.3-4 3 1.8 3 4 3 4-1.3 4-3',
    ],
    percent: ['M5 5a2 2 0 110 .01', 'M15 15a2 2 0 110 .01', 'M16 4L4 16'],
    rating: ['M10 2l2.5 5.5L18 8.5l-4 4 1 5.5-5-3-5 3 1-5.5-4-4 5.5-1z'],
    progress: ['M3 10h14', 'M3 10h8'],
    attachment: ['M15 7l-6.5 6.5a2.8 2.8 0 01-4-4L11 3a1.8 1.8 0 012.6 2.6L7.5 11.5', 'M4 15l2 2'],
    formula: ['M6 4v12M14 4v12', 'M4 8h12M4 12h12'],
    lookup: ['M8 3a5 5 0 100 10 5 5 0 000-10z', 'M14 14l3 3'],
    'auto-number': ['M4 4h4v12H4z', 'M10 16l3-12h2l3 12', 'M11 12h5'],
    relation: ['M6 6a3 3 0 100 .01', 'M14 14a3 3 0 100 .01', 'M8.5 8.5l3 3'],
    richtext: ['M4 4h12M4 8h12M4 12h8', 'M14 12v5', 'M12 15h4'],
    location: [
      'M10 2a6 6 0 00-6 6c0 4.5 6 10 6 10s6-5.5 6-10a6 6 0 00-6-6z',
      'M10 10a2 2 0 100-4 2 2 0 000 4z',
    ],
    barcode: ['M3 3v4M3 13v4M17 3v4M17 13v4', 'M6 3v14M9 3v14M12 3v10M15 3v14'],
    group: ['M3 3h6v6H3zM11 3h6v6h-6zM3 11h6v6H3zM11 11h6v6h-6z'],

    // 视图类型
    'view-grid': ['M3 3h14v14H3z', 'M3 8h14', 'M3 13h14', 'M8 3v14M13 3v14'],
    'view-kanban': ['M3 3h4v10H3zM8 3h4v7H8zM13 3h4v12h-4z'],
    'view-gallery': ['M3 3h6v5H3zM11 3h6v5h-6zM3 10h6v7H3zM11 10h6v7h-6z'],
    'view-calendar': [
      'M3 5a1 1 0 011-1h12a1 1 0 011 1v12a1 1 0 01-1 1H4a1 1 0 01-1-1V5z',
      'M3 8h14',
      'M7 3v3M13 3v3',
    ],
    'view-form': [
      'M4 3h12a1 1 0 011 1v12a1 1 0 01-1 1H4a1 1 0 01-1-1V4a1 1 0 011-1z',
      'M7 7h6M7 10h6M7 13h4',
    ],
    'view-gantt': ['M3 5h14M3 10h14M3 15h14', 'M5 5v2h5V5zM8 10v2h6v-2zM4 15v2h4v-2z'],
    'view-stats': ['M3 17h14', 'M5 13v4M8 9v8M11 11v6M14 7v10M17 5v12'],
    'view-dashboard': ['M3 3h6v8H3zM11 3h6v4h-6zM11 9h6v8h-6zM3 13h6v4H3z'],

    // 操作图标
    filter: ['M3 4h14', 'M5 8h10', 'M7 12h6', 'M9 16h2'],
    sort: ['M4 6h12M4 10h8M4 14h4'],
    'sort-asc': ['M7 4v12M4 13l3 3 3-3', 'M12 6h5M12 10h3M12 14h1'],
    'sort-desc': ['M7 4v12M4 13l3 3 3-3', 'M12 6h1M12 10h3M12 14h5'],
    'group-by': ['M3 4h14M5 8h10M5 12h10M3 16h14'],
    search: ['M8 3a5 5 0 100 10 5 5 0 000-10z', 'M14 14l3 3'],
    settings: [
      'M10 12a2 2 0 100-4 2 2 0 000 4z',
      'M16.2 12.2a1 1 0 00.2 1.1l.02.02a1.2 1.2 0 11-1.7 1.7l-.02-.02a1 1 0 00-1.1-.2 1 1 0 00-.6.9v.06a1.2 1.2 0 11-2.4 0v-.03a1 1 0 00-.66-.93 1 1 0 00-1.1.2l-.02.02a1.2 1.2 0 11-1.7-1.7l.02-.02a1 1 0 00.2-1.1 1 1 0 00-.9-.6h-.06a1.2 1.2 0 110-2.4h.03a1 1 0 00.93-.66 1 1 0 00-.2-1.1l-.02-.02a1.2 1.2 0 111.7-1.7l.02.02a1 1 0 001.1.2h.05a1 1 0 00.6-.9v-.06a1.2 1.2 0 112.4 0v.03a1 1 0 00.66.93 1 1 0 001.1-.2l.02-.02a1.2 1.2 0 111.7 1.7l-.02.02a1 1 0 00-.2 1.1v.05a1 1 0 00.9.6h.06a1.2 1.2 0 010 2.4h-.03a1 1 0 00-.93.66z',
    ],
    plus: ['M10 4v12M4 10h12'],
    close: ['M5 5l10 10M15 5L5 15'],
    more: ['M5 10h.01M10 10h.01M15 10h.01'],
    expand: ['M4 8l6 6 6-6'],
    collapse: ['M4 12l6-6 6 6'],
    drag: ['M7 4v.01M7 8v.01M7 12v.01M7 16v.01M13 4v.01M13 8v.01M13 12v.01M13 16v.01'],
    eye: ['M2 10s3-6 8-6 8 6 8 6-3 6-8 6-8-6-8-6z', 'M10 12a2 2 0 100-4 2 2 0 000 4z'],
    'eye-off': [
      'M2 2l16 16',
      'M6.7 6.7A7.5 7.5 0 002 10s3 6 8 6a7.5 7.5 0 003.3-.7',
      'M13.3 13.3A7.5 7.5 0 0018 10s-3-6-8-6a7.5 7.5 0 00-3.3.7',
    ],
    trash: ['M4 5h12M8 5V3h4v2', 'M5 5v11a1 1 0 001 1h8a1 1 0 001-1V5', 'M8 8v6M12 8v6'],
    edit: ['M12 3l5 5-9 9H3v-5l9-9z'],
    copy: [
      'M6 6H4a1 1 0 00-1 1v10a1 1 0 001 1h10a1 1 0 001-1v-2',
      'M7 3h10a1 1 0 011 1v10a1 1 0 01-1 1H7a1 1 0 01-1-1V4a1 1 0 011-1z',
    ],
    share: [
      'M15 7a3 3 0 100-6 3 3 0 000 6z',
      'M5 13a3 3 0 100-6 3 3 0 000 6z',
      'M15 19a3 3 0 100-6 3 3 0 000 6z',
      'M7.6 11.3l4.8 2.4M12.4 6.3L7.6 8.7',
    ],
    automation: ['M10 2l-3 8h6l-3 8'],
    ai: ['M10 2l1 4 4 1-4 1-1 4-1-4-4-1 4-1z', 'M5 12l.5 2 2 .5-2 .5-.5 2-.5-2-2-.5 2-.5z'],
    download: ['M10 3v10M6 10l4 4 4-4', 'M3 15v2h14v-2'],
    upload: ['M10 13V3M6 6l4-4 4 4', 'M3 15v2h14v-2'],
    lock: ['M6 9V6a4 4 0 018 0v3', 'M4 9h12v8H4z'],
    unlock: ['M6 9V6a4 4 0 018 0', 'M4 9h12v8H4z'],
    color: ['M10 18a8 8 0 100-16 8 8 0 000 16z', 'M10 2v4M10 14v4M2 10h4M14 10h4'],
    'row-height': ['M3 4h14M3 10h14M3 16h14', 'M17 7v6'],
  }

  /* 需要 fill 的 path 索引 (大部分图标纯线条，少数需要填充) */
  const FILL_MAP = {
    select: [1],
    'multi-select': [0, 1, 2],
    more: [0, 1, 2],
    drag: [0, 1, 2, 3, 4, 5, 6, 7],
  }

  const paths = computed(() => {
    const raw = ICON_MAP[props.name]
    if (!raw) {
      console.warn(`[StIcon] Unknown icon: ${props.name}`)
      return ['M4 4h12v12H4z'] // fallback 方框
    }
    // 展开多段 path（M...M... 在同一字符串中用 M 分割）
    return raw.flatMap(d => {
      // 如果一个字符串包含多个 M 命令，拆分为独立 path
      const parts = d.split(/(?=M)/).filter(Boolean)
      return parts.length > 1 ? [d] : [d]
    })
  })

  const fillPaths = computed(() => FILL_MAP[props.name] || [])
</script>

<style scoped>
  .st-icon {
    display: inline-flex;
    flex-shrink: 0;
    vertical-align: middle;
  }
</style>
