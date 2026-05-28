<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/settings/tags" class="hover:text-brandColor">标签管理</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">创建标签</span>
        </div>

        <div class="text-xl font-bold dark:text-white">创建标签</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存标签' }}
        </button>
      </div>
    </div>

    <div
      class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
    >
      <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>

      <div class="grid gap-4">
        <!-- Name -->
        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            标签名称
          </label>
          <Input v-model="form.name" placeholder="请输入标签名称" :error="errors.name" />
        </div>

        <!-- Color -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            标签颜色
          </label>
          <div class="flex gap-2">
            <input
              v-model="form.color"
              type="color"
              class="h-9 w-16 cursor-pointer rounded border border-gray-300 bg-white p-1"
            />
            <Input v-model="form.color" placeholder="#000000" class="flex-1" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, reactive } from 'vue'
  import { useRouter } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import { createTag } from '@/api/settings'
  import { showApiError } from '@/utils/formatters'

  const router = useRouter()
  const loading = ref(false)

  const form = reactive({
    name: '',
    color: '#3b82f6',
  })

  const errors = reactive({
    name: '',
  })

  const validate = () => {
    let isValid = true
    errors.name = ''

    if (!form.name) {
      errors.name = '请输入标签名称'
      isValid = false
    }

    return isValid
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await createTag(form)
      window.$toast.success('标签创建成功')
      router.push('/settings/tags')
    } catch (error) {
      showApiError(error, '创建失败')
    } finally {
      loading.value = false
    }
  }
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
