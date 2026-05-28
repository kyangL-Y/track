<template>
  <div class="min-h-screen bg-gray-50 dark:bg-gray-900 flex items-center justify-center p-4">
    <div class="w-full max-w-lg">
      <!-- Loading -->
      <div v-if="loading" class="text-center py-20 text-gray-400">
        <span class="icon-loading animate-spin text-3xl"></span>
      </div>

      <!-- Error -->
      <div v-else-if="error" class="bg-white dark:bg-gray-800 rounded-xl p-8 text-center shadow-sm">
        <span class="icon-close text-4xl text-red-400 block mb-3"></span>
        <h2 class="text-lg font-semibold mb-2">无法加载表单</h2>
        <p class="text-gray-500 text-sm">{{ error }}</p>
      </div>

      <!-- Success -->
      <div
        v-else-if="submitted"
        class="bg-white dark:bg-gray-800 rounded-xl p-8 text-center shadow-sm"
      >
        <span class="icon-tick text-4xl text-green-500 block mb-3"></span>
        <h2 class="text-lg font-semibold mb-2">提交成功</h2>
        <p class="text-gray-500 text-sm">{{ form.settings?.successMessage || '感谢您的提交！' }}</p>
        <button class="mt-4 px-4 py-2 text-sm text-brandColor hover:underline" @click="resetForm">
          再次提交
        </button>
      </div>

      <!-- Form -->
      <div v-else-if="form" class="bg-white dark:bg-gray-800 rounded-xl shadow-sm overflow-hidden">
        <div class="px-6 py-5 border-b border-gray-200 dark:border-gray-700 bg-brandColor/5">
          <h1 class="text-xl font-semibold">{{ form.name }}</h1>
        </div>
        <div class="p-6 space-y-5">
          <div v-for="field in formFields" :key="field.fieldKey">
            <label class="block text-sm font-medium mb-1.5 text-gray-700 dark:text-gray-300">
              {{ field.name }}
              <span v-if="field.required" class="text-red-500">*</span>
            </label>
            <input
              v-if="
                field.fieldType === 'text' ||
                field.fieldType === 'url' ||
                field.fieldType === 'email' ||
                field.fieldType === 'phone'
              "
              v-model="formData[field.fieldKey]"
              :type="
                field.fieldType === 'email' ? 'email' : field.fieldType === 'url' ? 'url' : 'text'
              "
              :placeholder="'请输入' + field.name"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg focus:outline-none focus:ring-2 focus:ring-brandColor dark:bg-gray-700"
            />
            <textarea
              v-else-if="field.fieldType === 'textarea'"
              v-model="formData[field.fieldKey]"
              rows="3"
              :placeholder="'请输入' + field.name"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg focus:outline-none focus:ring-2 focus:ring-brandColor dark:bg-gray-700"
            ></textarea>
            <input
              v-else-if="['number', 'currency', 'percent'].includes(field.fieldType)"
              v-model.number="formData[field.fieldKey]"
              type="number"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg focus:outline-none focus:ring-2 focus:ring-brandColor dark:bg-gray-700"
            />
            <select
              v-else-if="field.fieldType === 'select'"
              v-model="formData[field.fieldKey]"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg focus:outline-none focus:ring-2 focus:ring-brandColor dark:bg-gray-700"
            >
              <option value="">请选择</option>
              <option v-for="opt in field.options?.options || []" :key="opt.id" :value="opt.id">
                {{ opt.name }}
              </option>
            </select>
            <input
              v-else-if="field.fieldType === 'date'"
              v-model="formData[field.fieldKey]"
              type="date"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg focus:outline-none focus:ring-2 focus:ring-brandColor dark:bg-gray-700"
            />
            <input
              v-else-if="field.fieldType === 'datetime'"
              v-model="formData[field.fieldKey]"
              type="datetime-local"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg focus:outline-none focus:ring-2 focus:ring-brandColor dark:bg-gray-700"
            />
            <label
              v-else-if="field.fieldType === 'checkbox'"
              class="flex items-center gap-2 cursor-pointer"
            >
              <input v-model="formData[field.fieldKey]" type="checkbox" class="w-4 h-4 rounded" />
              <span class="text-sm text-gray-600 dark:text-gray-400">{{ field.name }}</span>
            </label>
            <div v-else-if="field.fieldType === 'rating'" class="flex gap-1">
              <button
                v-for="s in 5"
                :key="s"
                type="button"
                class="text-2xl"
                :class="s <= (formData[field.fieldKey] || 0) ? 'text-yellow-400' : 'text-gray-300'"
                @click="formData[field.fieldKey] = s"
              >
                ★
              </button>
            </div>
            <input
              v-else
              v-model="formData[field.fieldKey]"
              type="text"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg focus:outline-none focus:ring-2 focus:ring-brandColor dark:bg-gray-700"
            />
          </div>
        </div>
        <div class="px-6 py-4 border-t border-gray-200 dark:border-gray-700">
          <button
            :disabled="submitting"
            class="w-full py-2.5 bg-brandColor text-white rounded-lg hover:opacity-90 disabled:opacity-50 font-medium"
            @click="handleSubmit"
          >
            {{ submitting ? '提交中...' : '提交' }}
          </button>
        </div>
      </div>
      <p class="text-center text-xs text-gray-400 mt-4">Powered by ProjectPilot</p>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { useRoute } from 'vue-router'
  import { getPublicForm, submitPublicForm } from '@/api/publicForm'

  const route = useRoute()
  const token = route.params.token

  const loading = ref(true)
  const error = ref('')
  const form = ref(null)
  const formData = ref({})
  const submitted = ref(false)
  const submitting = ref(false)

  const formFields = computed(() => form.value?.fields || [])

  onMounted(async () => {
    try {
      form.value = await getPublicForm(token)
      if (!form.value) error.value = '表单不存在或已删除'
    } catch (e) {
      console.error('加载公开表单失败:', e)
      error.value = e.response?.data?.message || '加载失败'
      window.$toast?.error('加载表单失败，请稍后重试')
    } finally {
      loading.value = false
    }
  })

  function resetForm() {
    formData.value = {}
    submitted.value = false
  }

  async function handleSubmit() {
    // Validate required fields
    for (const field of formFields.value) {
      if (field.required) {
        const val = formData.value[field.fieldKey]
        if (val === undefined || val === null || val === '') {
          window.$toast?.error(`请填写「${field.name}」`)
          return
        }
      }

      // Type validation
      const val = formData.value[field.fieldKey]
      if (val && val !== '') {
        // Email validation
        if (field.fieldType === 'email') {
          const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
          if (!emailRegex.test(val)) {
            window.$toast?.error(`「${field.name}」格式不正确，请输入有效的邮箱地址`)
            return
          }
        }

        // URL validation
        if (field.fieldType === 'url') {
          try {
            new URL(val)
          } catch {
            window.$toast?.error(`「${field.name}」格式不正确，请输入有效的URL`)
            return
          }
        }

        // Phone validation (basic)
        if (field.fieldType === 'phone') {
          const phoneRegex = /^[\d\s+()-]+$/
          if (!phoneRegex.test(val) || val.replace(/\D/g, '').length < 7) {
            window.$toast?.error(`「${field.name}」格式不正确，请输入有效的电话号码`)
            return
          }
        }

        // Length limits
        if (field.fieldType === 'text' && val.length > 500) {
          window.$toast?.error(`「${field.name}」长度不能超过500字符`)
          return
        }
        if (field.fieldType === 'textarea' && val.length > 5000) {
          window.$toast?.error(`「${field.name}」长度不能超过5000字符`)
          return
        }
      }
    }

    submitting.value = true
    try {
      await submitPublicForm(token, formData.value)
      submitted.value = true
    } catch (e) {
      console.error('提交表单失败:', e)
      window.$toast?.error(e.response?.data?.message || '提交失败，请重试')
    } finally {
      submitting.value = false
    }
  }
</script>
