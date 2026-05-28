<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <div class="text-lg font-semibold text-slate-900 dark:text-slate-100">创建客户</div>
      <div class="flex items-center gap-x-2.5">
        <button class="primary-button rounded-md" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存客户' }}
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
            客户名称
          </label>
          <Input v-model="form.name" placeholder="请输入客户姓名" :error="errors.name" />
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">职位</label>
          <Input v-model="form.jobTitle" placeholder="请输入职位" :error="errors.jobTitle" />
        </div>

        <!-- Email -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">邮箱</label>
          <div v-for="(email, index) in form.emails" :key="index" class="flex gap-2 mb-2">
            <Input v-model="email.value" type="email" placeholder="请输入邮箱" class="flex-1" />
            <div class="flex items-center">
              <select
                v-model="email.label"
                class="rounded-md border border-gray-300 bg-white px-3 py-2 text-sm focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              >
                <option value="work">工作</option>
                <option value="home">个人</option>
                <option value="other">其他</option>
              </select>
              <button
                v-if="form.emails.length > 1"
                class="ml-2 text-gray-400 hover:text-red-500"
                @click="removeEmail(index)"
              >
                <span class="icon-delete text-xl"></span>
              </button>
            </div>
          </div>
          <button
            class="flex items-center gap-1 text-sm text-brandColor hover:underline"
            @click="addEmail"
          >
            <span class="icon-add"></span>
            添加邮箱
          </button>
        </div>

        <!-- Contact Numbers -->
        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            联系电话
          </label>
          <div v-for="(phone, index) in form.contactNumbers" :key="index" class="flex gap-2 mb-2">
            <Input v-model="phone.value" placeholder="请输入电话号码" class="flex-1" />
            <div class="flex items-center">
              <select
                v-model="phone.label"
                class="rounded-md border border-gray-300 bg-white px-3 py-2 text-sm focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              >
                <option value="work">工作</option>
                <option value="home">个人</option>
                <option value="mobile">手机</option>
                <option value="other">其他</option>
              </select>
              <button
                v-if="form.contactNumbers.length > 1"
                class="ml-2 text-gray-400 hover:text-red-500"
                @click="removePhone(index)"
              >
                <span class="icon-delete text-xl"></span>
              </button>
            </div>
          </div>
          <button
            class="flex items-center gap-1 text-sm text-brandColor hover:underline"
            @click="addPhone"
          >
            <span class="icon-add"></span>
            添加电话
          </button>
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            所属组织
          </label>
          <Select
            v-model="form.organizationId"
            :options="organizationOptions"
            placeholder="请选择组织"
          />
        </div>

        <!-- Address -->
        <div class="col-span-2 flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">地址</label>
          <Textarea v-model="form.address" placeholder="请输入详细地址" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRouter } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import Select from '@/components/Form/Select.vue'
  import { createPerson } from '@/api/person'
  import { useClientForm } from './composables/useClientForm'

  const router = useRouter()
  const loading = ref(false)

  const {
    form,
    errors,
    organizationOptions,
    addEmail,
    removeEmail,
    addPhone,
    removePhone,
    loadOrganizations,
    validate,
    buildPayload,
  } = useClientForm()

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await createPerson(buildPayload())
      window.$toast.success('客户创建成功')
      router.push('/clients')
    } catch (error) {
      console.error('创建失败:', error)
      window.$toast.error(error.response?.data?.message || '创建失败，请稍后重试')
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadOrganizations()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
