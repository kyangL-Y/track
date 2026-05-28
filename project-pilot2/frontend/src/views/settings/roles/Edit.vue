<template>
  <div class="flex flex-col gap-3 md:gap-4">
    <div
      class="flex flex-col gap-3 rounded-lg border border-gray-200 bg-white px-4 py-3 sm:flex-row sm:items-center sm:justify-between md:px-5 dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="min-w-0 flex flex-col gap-1.5">
        <nav aria-label="面包屑导航">
          <ol class="flex flex-wrap items-center gap-1.5 text-xs text-gray-500 dark:text-gray-400">
            <li>
              <router-link
                to="/dashboard"
                class="inline-flex min-h-[44px] items-center rounded px-1.5 hover:text-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70"
              >
                总览
              </router-link>
            </li>
            <li aria-hidden="true">/</li>
            <li>
              <router-link
                to="/settings/roles"
                class="inline-flex min-h-[44px] items-center rounded px-1.5 hover:text-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/70"
              >
                角色管理
              </router-link>
            </li>
            <li aria-hidden="true">/</li>
            <li class="font-medium text-gray-700 dark:text-gray-200">
              <span aria-current="page">编辑角色</span>
            </li>
          </ol>
        </nav>

        <div class="text-lg font-semibold leading-6 text-gray-900 dark:text-white">编辑角色</div>
      </div>

      <div class="flex shrink-0 items-center gap-2 self-start sm:self-auto">
        <button
          type="button"
          class="primary-button"
          :disabled="loading || loadingData"
          :aria-busy="loading ? 'true' : 'false'"
          @click="handleSubmit"
        >
          {{ loading ? '保存中...' : '保存更改' }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="loadingData" />

    <div
      v-else
      class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
    >
      <p
        id="edit-role-basic-info-title"
        class="mb-4 text-base font-semibold text-gray-800 dark:text-white"
      >
        基本信息
      </p>

      <div class="grid gap-4" role="group" aria-labelledby="edit-role-basic-info-title">
        <!-- Name -->
        <div class="flex flex-col gap-1.5">
          <label
            for="edit-role-name"
            class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
          >
            角色名称
          </label>
          <Input
            id="edit-role-name"
            v-model="form.name"
            name="name"
            placeholder="请输入角色名称"
            :required="true"
            :disabled="loading || loadingData"
            :error="errors.name"
          />
          <p v-if="errors.name" class="sr-only" role="alert" aria-live="assertive">
            {{ errors.name }}
          </p>
        </div>

        <!-- Description -->
        <div class="flex flex-col gap-1.5">
          <label
            for="edit-role-description"
            class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
          >
            描述
          </label>
          <Textarea
            id="edit-role-description"
            v-model="form.description"
            name="description"
            placeholder="请输入角色描述"
            :disabled="loading || loadingData"
          />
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
  import Textarea from '@/components/Form/Textarea.vue'
  import { getRole, updateRole } from '@/api/settings'
  import { showApiError } from '@/utils/formatters'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const loadingData = ref(true)

  const form = reactive({
    name: '',
    description: '',
  })

  const errors = reactive({
    name: '',
  })

  const validate = () => {
    let isValid = true
    errors.name = ''

    if (!form.name) {
      errors.name = '请输入角色名称'
      isValid = false
    }

    return isValid
  }

  const fetchRole = async () => {
    loadingData.value = true
    try {
      const data = await getRole(route.params.id)
      form.name = data.name
      form.description = data.description || ''
    } catch (error) {
      showApiError(error, '获取角色失败')
      router.push('/settings/roles')
    } finally {
      loadingData.value = false
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await updateRole(route.params.id, form)
      window.$toast.success('角色更新成功')
      router.push('/settings/roles')
    } catch (error) {
      showApiError(error, '更新失败')
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    fetchRole()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex min-h-[44px] items-center justify-center gap-x-1.5 whitespace-nowrap rounded-md bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }
</style>
