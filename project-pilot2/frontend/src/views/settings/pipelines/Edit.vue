<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/settings/pipelines" class="hover:text-brandColor">销售管道</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑管道</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑管道</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中..' : '保存更改' }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="loadingData" />

    <div
      v-else
      class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
    >
      <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>

      <div class="grid gap-4">
        <!-- Name -->
        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            管道名称
          </label>
          <Input v-model="form.name" placeholder="请输入管道名称" :error="errors.name" />
        </div>

        <!-- Rotten Days -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            腐烂天数 (天)
          </label>
          <Input v-model="form.rotten_days" type="number" placeholder="请输入腐烂天数" />
          <p class="text-xs text-gray-500">在此天数后未更新的交易将被标记为腐烂</p>
        </div>

        <!-- Is Default -->
        <div class="flex items-center gap-2">
          <Checkbox id="is_default" v-model="form.is_default" />
          <label
            for="is_default"
            class="text-sm text-gray-800 dark:text-white cursor-pointer select-none"
          >
            设为默认管道
          </label>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, reactive, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Checkbox from '@/components/Form/Checkbox.vue'
  import { getPipeline, updatePipeline } from '@/api/settings'
  import { showApiError } from '@/utils/formatters'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const loadingData = ref(true)

  const form = reactive({
    name: '',
    rotten_days: 30,
    is_default: false,
  })

  const errors = reactive({
    name: '',
  })

  const validate = () => {
    let isValid = true
    errors.name = ''

    if (!form.name) {
      errors.name = '请输入管道名称'
      isValid = false
    }

    return isValid
  }

  const fetchPipeline = async () => {
    loadingData.value = true
    try {
      const data = await getPipeline(route.params.id)
      form.name = data.name
      form.rotten_days = data.rotten_days || data.rottenDays || 30
      form.is_default = !!data.is_default || !!data.isDefault
    } catch (error) {
      showApiError(error, '获取管道失败')
      router.push('/settings/pipelines')
    } finally {
      loadingData.value = false
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await updatePipeline(route.params.id, form)
      window.$toast.success('管道更新成功')
      router.push('/settings/pipelines')
    } catch (error) {
      showApiError(error, '更新失败')
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    fetchPipeline()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
