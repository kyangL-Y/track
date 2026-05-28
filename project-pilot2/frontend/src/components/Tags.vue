<template>
  <div class="flex flex-wrap gap-2">
    <!-- 已添加的标签 -->
    <span
      v-for="tag in tags"
      :key="tag.id"
      class="inline-flex items-center gap-1 rounded-full px-3 py-1 text-sm"
      :style="{ backgroundColor: tag.color || '#E5E7EB', color: getTextColor(tag.color) }"
    >
      {{ tag.name }}
      <button v-if="allowRemove" class="hover:opacity-70" @click="removeTag(tag)">
        <span class="icon-cross text-sm"></span>
      </button>
    </span>

    <!-- 添加标签按钮 -->
    <button
      v-if="allowAdd"
      class="inline-flex items-center gap-1 rounded-full border border-dashed border-gray-300 px-3 py-1 text-sm text-gray-600 hover:border-gray-400 hover:text-gray-800 dark:border-gray-700 dark:text-gray-400 dark:hover:border-gray-600 dark:hover:text-gray-300"
      @click="showAddTag = true"
    >
      <span class="icon-add text-sm"></span>
      添加标签
    </button>

    <!-- 添加标签输入框 -->
    <div v-if="showAddTag" class="flex items-center gap-2">
      <input
        ref="tagInput"
        v-model="newTagName"
        type="text"
        placeholder="输入标签名称"
        class="rounded border border-gray-300 px-2 py-1 text-sm focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
        @keyup.enter="addTag"
        @keyup.esc="cancelAddTag"
      />
      <button
        class="rounded bg-brandColor px-2 py-1 text-sm text-white hover:opacity-90"
        @click="addTag"
      >
        确定
      </button>
      <button
        class="rounded border border-gray-300 px-2 py-1 text-sm hover:bg-gray-100 dark:border-gray-700 dark:hover:bg-gray-800"
        @click="cancelAddTag"
      >
        取消
      </button>
    </div>
  </div>
</template>

<script setup>
  import { ref, watch, nextTick } from 'vue'

  const props = defineProps({
    modelValue: {
      type: Array,
      default: () => [],
    },
    allowAdd: {
      type: Boolean,
      default: true,
    },
    allowRemove: {
      type: Boolean,
      default: true,
    },
  })

  const emit = defineEmits(['update:modelValue', 'add', 'remove'])

  const tags = ref([...props.modelValue])
  const showAddTag = ref(false)
  const newTagName = ref('')
  const tagInput = ref(null)

  watch(
    () => props.modelValue,
    newVal => {
      tags.value = [...newVal]
    },
    { deep: true }
  )

  watch(showAddTag, async show => {
    if (show) {
      await nextTick()
      tagInput.value?.focus()
    }
  })

  // 获取文本颜色（根据背景色自动选择黑色或白色）
  function getTextColor(bgColor) {
    if (!bgColor) return '#000000'

    // 移除 # 号
    const color = bgColor.replace('#', '')

    // 转换为 RGB
    const r = parseInt(color.substr(0, 2), 16)
    const g = parseInt(color.substr(2, 2), 16)
    const b = parseInt(color.substr(4, 2), 16)

    // 计算亮度
    const brightness = (r * 299 + g * 587 + b * 114) / 1000

    // 亮度大于 128 使用黑色，否则使用白色
    return brightness > 128 ? '#000000' : '#FFFFFF'
  }

  // 添加标签
  function addTag() {
    if (!newTagName.value.trim()) return

    const newTag = {
      id: Date.now(),
      name: newTagName.value.trim(),
      color: getRandomColor(),
    }

    tags.value.push(newTag)
    emit('update:modelValue', tags.value)
    emit('add', newTag)

    newTagName.value = ''
    showAddTag.value = false
  }

  // 移除标签
  function removeTag(tag) {
    const index = tags.value.findIndex(t => t.id === tag.id)
    if (index > -1) {
      tags.value.splice(index, 1)
      emit('update:modelValue', tags.value)
      emit('remove', tag)
    }
  }

  // 取消添加
  function cancelAddTag() {
    newTagName.value = ''
    showAddTag.value = false
  }

  // 获取随机颜色
  function getRandomColor() {
    const colors = [
      '#3B82F6', // blue
      '#10B981', // green
      '#F59E0B', // yellow
      '#EF4444', // red
      '#8B5CF6', // purple
      '#EC4899', // pink
      '#06B6D4', // cyan
      '#F97316', // orange
    ]
    return colors[Math.floor(Math.random() * colors.length)]
  }
</script>
