<template>
  <div
    class="border-2 border-dashed rounded-lg p-4 text-center transition-colors"
    :class="
      isDragging
        ? 'border-brandColor bg-blue-50 dark:bg-blue-900/20'
        : 'border-gray-300 dark:border-gray-600'
    "
    @dragover.prevent="isDragging = true"
    @dragleave="isDragging = false"
    @drop.prevent="handleDrop"
  >
    <input
      ref="fileInput"
      type="file"
      :multiple="multiple"
      :accept="accept"
      class="hidden"
      @change="handleSelect"
    />
    <div v-if="fileList.length === 0" class="cursor-pointer py-4" @click="$refs.fileInput.click()">
      <span class="icon-upload text-3xl text-gray-400 dark:text-gray-500 block mb-2"></span>
      <p class="text-sm text-gray-500 dark:text-gray-400">
        拖拽文件到此处，或
        <span class="text-brandColor">点击上传</span>
      </p>
      <p v-if="hint" class="text-xs text-gray-400 mt-1">{{ hint }}</p>
    </div>
    <ul v-if="fileList.length > 0" class="text-left space-y-2 mt-2">
      <li
        v-for="(file, idx) in fileList"
        :key="file.id || idx"
        class="flex items-center justify-between p-2 bg-gray-50 dark:bg-gray-700 rounded text-sm"
      >
        <div class="flex items-center gap-2 min-w-0">
          <span class="icon-attachment text-gray-400"></span>
          <span class="truncate">{{ file.fileName || file.name }}</span>
          <span class="text-xs text-gray-400">{{ formatSize(file.fileSize || file.size) }}</span>
        </div>
        <div class="flex gap-1 flex-shrink-0">
          <button v-if="file.id" class="text-brandColor text-xs" @click="download(file)">
            下载
          </button>
          <button class="text-red-500 text-xs" @click="remove(idx, file)">删除</button>
        </div>
      </li>
    </ul>
    <button
      v-if="fileList.length > 0"
      class="mt-2 text-sm text-brandColor"
      @click="$refs.fileInput.click()"
    >
      继续添加
    </button>
    <div v-if="uploading" class="mt-2 text-sm text-gray-500">上传中...</div>
  </div>
</template>

<script setup>
  import { ref, watch } from 'vue'
  import { fileApi } from '@/api'

  const props = defineProps({
    entityType: { type: String, default: 'general' },
    entityId: { type: [Number, String], default: 0 },
    multiple: { type: Boolean, default: true },
    accept: { type: String, default: '' },
    hint: { type: String, default: '' },
    modelValue: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['update:modelValue', 'uploaded', 'removed'])

  const fileInput = ref(null)
  const isDragging = ref(false)
  const uploading = ref(false)
  const fileList = ref([...props.modelValue])

  watch(
    () => props.modelValue,
    val => {
      fileList.value = [...val]
    }
  )

  const formatSize = bytes => {
    if (!bytes) return ''
    if (bytes < 1024) return bytes + ' B'
    if (bytes < 1048576) return (bytes / 1024).toFixed(1) + ' KB'
    return (bytes / 1048576).toFixed(1) + ' MB'
  }

  const uploadFiles = async rawFiles => {
    uploading.value = true
    try {
      const res = await fileApi.upload(rawFiles, props.entityType, props.entityId)
      const uploaded = Array.isArray(res) ? res : res?.data || []
      fileList.value.push(...uploaded)
      emit('update:modelValue', fileList.value)
      emit('uploaded', uploaded)
    } catch (e) {
      console.error('Upload failed:', e)
    } finally {
      uploading.value = false
    }
  }

  const handleSelect = e => {
    const files = Array.from(e.target.files)
    if (files.length) uploadFiles(files)
    e.target.value = ''
  }

  const handleDrop = e => {
    isDragging.value = false
    const files = Array.from(e.dataTransfer.files)
    if (files.length) uploadFiles(files)
  }

  const download = async file => {
    try {
      const url = await fileApi.getDownloadUrl(file.id)
      window.open(typeof url === 'string' ? url : url?.data, '_blank')
    } catch (e) {
      console.error('Download failed:', e)
    }
  }

  const remove = async (idx, file) => {
    try {
      if (file.id) await fileApi.delete(file.id)
      fileList.value.splice(idx, 1)
      emit('update:modelValue', fileList.value)
      emit('removed', file)
    } catch (e) {
      console.error('Delete failed:', e)
    }
  }
</script>
