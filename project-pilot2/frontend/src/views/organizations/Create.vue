<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/organizations" class="hover:text-brandColor">组织管理</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">创建组织</span>
        </div>

        <div class="text-xl font-bold dark:text-white">创建组织</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存组织' }}
        </button>
      </div>
    </div>

    <div
      class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
    >
      <div class="grid gap-4 lg:grid-cols-2">
        <!-- Name -->
        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            组织名称
          </label>
          <Input v-model="form.name" placeholder="请输入组织名称" :error="errors.name" />
        </div>

        <!-- Address - Country -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">国家</label>
          <Input v-model="form.address.country" placeholder="请输入国家" />
        </div>

        <!-- Address - State -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">省/州</label>
          <Input v-model="form.address.state" placeholder="请输入省/州" />
        </div>

        <!-- Address - City -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">城市</label>
          <Input v-model="form.address.city" placeholder="请输入城市" />
        </div>

        <!-- Address - Street -->
        <div class="col-span-2 flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            详细地址
          </label>
          <Textarea v-model="form.address.street" placeholder="请输入详细地址" />
        </div>

        <!-- Address - Postcode -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">邮编</label>
          <Input v-model="form.address.postcode" placeholder="请输入邮编" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref } from 'vue'
  import { useRouter } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import { createOrganization } from '@/api/organization'
  import { useOrganizationForm } from './composables/useOrganizationForm'

  const router = useRouter()
  const loading = ref(false)
  const { form, errors, validate, buildPayload } = useOrganizationForm()

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await createOrganization(buildPayload())
      window.$toast?.success('组织创建成功')
      router.push('/organizations')
    } catch (error) {
      console.error('创建失败:', error)
      const message = error.response?.data?.message || '创建组织失败'
      window.$toast?.error(message)
    } finally {
      loading.value = false
    }
  }
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
