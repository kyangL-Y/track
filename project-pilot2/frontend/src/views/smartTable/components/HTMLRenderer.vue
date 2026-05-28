<template>
  <div v-safe-html="displayValue" class="rich-content h-full flex items-center px-4"></div>
</template>

<script setup>
  import { computed } from 'vue'
  import DOMPurify from 'dompurify'

  // RevoGrid 传递给 Template 的 Props 并不总是统一
  // model: 通常是整行数据对象
  // prop: 当前列的字段名
  // data: 有时用于传递单元格值
  // value: 某些版本或配置下传递单元格值
  const props = defineProps({
    model: { type: Object, default: null },
    prop: { type: String, default: '' },
    data: { type: [String, Number, Boolean, Object, Array], default: null },
    value: { type: [String, Number, Boolean, Object, Array], default: null },
    rowIndex: { type: Number, default: null },
  })

  const displayValue = computed(() => {
    // 1. 尝试直接获取 value (最明确)
    if (props.value !== undefined && props.value !== null) {
      return DOMPurify.sanitize(String(props.value))
    }

    // 2. 尝试从 model + prop 获取 (最常见)
    if (props.model && props.prop) {
      const val = props.model[props.prop]
      return val !== undefined && val !== null ? DOMPurify.sanitize(String(val)) : ''
    }

    // 3. 尝试 data
    if (props.data !== undefined && props.data !== null) {
      return DOMPurify.sanitize(String(props.data))
    }

    // Debug: 如果都获取不到，打印一下 props
    // console.log('HTMLRenderer missing value:', props)

    return '' // 默认空字符串，避免显示 undefined
  })
</script>

<style scoped>
  .rich-content {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    width: 100%; /* 确保占满单元格 */
  }
  /* 允许内部样式生效 */
  :deep(b),
  :deep(strong) {
    font-weight: bold;
  }
  :deep(i),
  :deep(em) {
    font-style: italic;
  }
  :deep(u) {
    text-decoration: underline;
  }
  :deep(s),
  :deep(strike) {
    text-decoration: line-through;
  }
</style>
