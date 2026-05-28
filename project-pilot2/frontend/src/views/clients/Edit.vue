<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <div class="text-lg font-semibold text-slate-900 dark:text-slate-100">编辑客户</div>
      <div class="flex items-center gap-x-2.5">
        <button class="primary-button rounded-md" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存客户' }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="fetching" />

    <div
      v-else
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
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import Select from '@/components/Form/Select.vue'
  import { getPerson, updatePerson } from '@/api/person'
  import { useClientForm } from './composables/useClientForm'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const fetching = ref(true)
  const clientId = route.params.id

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

  const loadClient = async () => {
    fetching.value = true
    try {
      const data = await getPerson(clientId)
      const clientData = data?.data || data

      // 解析邮箱数据
      let emails = [{ value: '', label: 'work' }]
      if (clientData.emails && clientData.emails.length > 0) {
        emails = clientData.emails.map(email => {
          if (typeof email === 'string') {
            return { value: email, label: 'work' }
          }
          return { value: email.value || email, label: email.label || 'work' }
        })
      }

      // 解析联系电话数据
      let contactNumbers = [{ value: '', label: 'work' }]
      if (clientData.contactNumbers && clientData.contactNumbers.length > 0) {
        contactNumbers = clientData.contactNumbers.map(phone => {
          if (typeof phone === 'string') {
            return { value: phone, label: 'work' }
          }
          return { value: phone.value || phone, label: phone.label || 'work' }
        })
      } else if (clientData.contact_numbers && clientData.contact_numbers.length > 0) {
        contactNumbers = clientData.contact_numbers.map(phone => {
          if (typeof phone === 'string') {
            return { value: phone, label: 'work' }
          }
          return { value: phone.value || phone, label: phone.label || 'work' }
        })
      }

      Object.assign(form, {
        name: clientData.name || '',
        jobTitle: clientData.jobTitle || clientData.job_title || '',
        organizationId: clientData.organizationId || clientData.organization_id || '',
        address: clientData.address || '',
        emails: emails,
        contactNumbers: contactNumbers,
      })
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error('加载客户数据失败')
    } finally {
      fetching.value = false
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await updatePerson(clientId, buildPayload())
      window.$toast.success('客户更新成功')
      router.push('/clients')
    } catch (error) {
      console.error('更新失败:', error)
      const errorMsg = error.response?.data?.message || '更新失败，请稍后重试'
      window.$toast.error(errorMsg)
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadOrganizations()
    loadClient()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
