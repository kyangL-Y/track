<template>
  <Modal ref="modalRef" title="选择工作流模板" size="large" @close="onClose">
    <template #content>
      <div class="p-4">
        <!-- 分类标签 -->
        <div class="mb-4 flex gap-2">
          <button
            v-for="cat in templateCategories"
            :key="cat.value"
            class="rounded-full px-3 py-1.5 text-sm font-medium transition-colors"
            :class="
              activeCategory === cat.value
                ? 'bg-brandColor text-white'
                : 'bg-gray-100 text-gray-600 hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700'
            "
            @click="activeCategory = cat.value"
          >
            {{ cat.label }}
          </button>
        </div>

        <!-- 模板卡片网格 -->
        <div v-if="!selectedTemplate" class="grid grid-cols-2 gap-3 max-md:grid-cols-1">
          <div
            v-for="tpl in filteredTemplates"
            :key="tpl.id"
            class="cursor-pointer rounded-lg border border-gray-200 p-4 transition-all hover:border-brandColor hover:shadow-md dark:border-gray-700 dark:hover:border-brandColor"
            @click="selectTemplate(tpl)"
          >
            <div class="mb-2 flex items-center gap-2">
              <span :class="tpl.icon" class="text-lg text-brandColor"></span>
              <span class="font-medium text-gray-800 dark:text-white">{{ tpl.name }}</span>
            </div>
            <p class="text-sm text-gray-500 dark:text-gray-400">{{ tpl.description }}</p>
          </div>
        </div>

        <!-- 参数填写 -->
        <div v-else class="space-y-4">
          <div class="flex items-center gap-2 mb-4">
            <button
              class="text-sm text-brandColor hover:underline"
              @click="selectedTemplate = null"
            >
              &larr; 返回模板列表
            </button>
            <span class="text-sm text-gray-400">|</span>
            <span class="text-sm font-medium text-gray-800 dark:text-white">
              {{ selectedTemplate.name }}
            </span>
          </div>

          <div v-if="selectedTemplate.params.length === 0" class="text-sm text-gray-500">
            此模板无需额外配置，直接确认即可创建。
          </div>

          <div
            v-for="param in selectedTemplate.params"
            :key="param.key"
            class="flex flex-col gap-1.5"
          >
            <label class="text-xs font-medium text-gray-800 dark:text-white">
              {{ param.label }}
            </label>
            <UserPicker
              v-if="param.type === 'user_picker'"
              :model-value="paramValues[param.key] || ''"
              @update:model-value="val => (paramValues[param.key] = val)"
            />
            <input
              v-else
              type="text"
              :value="paramValues[param.key] || ''"
              :placeholder="'请输入' + param.label"
              class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              @input="e => (paramValues[param.key] = e.target.value)"
            />
          </div>
        </div>
      </div>
    </template>

    <template #footer>
      <div class="flex justify-end gap-2 px-4 py-2.5">
        <button class="transparent-button" @click="close">取消</button>
        <button v-if="selectedTemplate" class="primary-button" @click="confirmTemplate">
          使用此模板
        </button>
      </div>
    </template>
  </Modal>
</template>

<script setup>
  import { ref, computed } from 'vue'
  import Modal from '@/components/Modal.vue'
  import UserPicker from './UserPicker.vue'
  import { templateCategories, workflowTemplates, applyTemplateParams } from './templates'

  const emit = defineEmits(['select'])

  const modalRef = ref(null)
  const activeCategory = ref('all')
  const selectedTemplate = ref(null)
  const paramValues = ref({})

  const filteredTemplates = computed(() => {
    if (activeCategory.value === 'all') return workflowTemplates
    return workflowTemplates.filter(t => t.category === activeCategory.value)
  })

  function selectTemplate(tpl) {
    selectedTemplate.value = tpl
    paramValues.value = {}
  }

  function confirmTemplate() {
    if (!selectedTemplate.value) return
    const data = applyTemplateParams(selectedTemplate.value, paramValues.value)
    emit('select', data)
    close()
  }

  function open() {
    selectedTemplate.value = null
    paramValues.value = {}
    activeCategory.value = 'all'
    modalRef.value?.open()
  }

  function close() {
    modalRef.value?.close()
  }

  function onClose() {
    selectedTemplate.value = null
  }

  defineExpose({ open, close })
</script>
