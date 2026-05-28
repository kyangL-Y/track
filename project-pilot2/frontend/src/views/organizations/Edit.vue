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
          <span class="text-gray-800 dark:text-white">编辑组织</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑组织</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存组织' }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="fetching" />

    <div v-else class="grid gap-4 lg:grid-cols-3">
      <!-- Main Form -->
      <div
        class="lg:col-span-2 rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
      >
        <h3 class="text-lg font-semibold mb-4 dark:text-white">基本信息</h3>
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
            <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
              省/州
            </label>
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

      <!-- Sidebar - Associated Contacts -->
      <div class="lg:col-span-1">
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="flex items-center justify-between mb-4">
            <h3 class="text-lg font-semibold dark:text-white">关联联系人</h3>
            <span class="text-sm text-gray-500">{{ contacts.length }} 人</span>
          </div>

          <!-- Loading -->
          <div v-if="loadingContacts" class="flex justify-center py-4">
            <div
              class="h-6 w-6 animate-spin rounded-full border-2 border-gray-200 border-t-brandColor"
            ></div>
          </div>

          <!-- Empty State -->
          <div v-else-if="contacts.length === 0" class="text-center py-4 text-gray-500">
            <i class="icon-users text-3xl mb-2"></i>
            <p class="text-sm">暂无关联联系人</p>
          </div>

          <!-- Contact List -->
          <div v-else class="space-y-3 max-h-96 overflow-y-auto">
            <div
              v-for="contact in contacts"
              :key="contact.id"
              class="flex items-center gap-3 p-2 rounded-lg hover:bg-gray-50 dark:hover:bg-gray-800 transition-colors"
            >
              <div
                class="flex h-10 w-10 items-center justify-center rounded-full bg-blue-500 text-sm font-semibold text-white"
              >
                {{ contact.name ? contact.name.charAt(0).toUpperCase() : '?' }}
              </div>
              <div class="flex-1 min-w-0">
                <router-link
                  :to="`/clients/${contact.id}`"
                  class="font-medium text-brandColor hover:underline truncate block"
                >
                  {{ contact.name }}
                </router-link>
                <p class="text-xs text-gray-500 truncate">
                  {{ contact.jobTitle || contact.job_title || '-' }}
                </p>
                <p
                  v-if="contact.emails && contact.emails.length"
                  class="text-xs text-gray-400 truncate"
                >
                  {{ Array.isArray(contact.emails) ? contact.emails[0] : contact.emails }}
                </p>
              </div>
            </div>
          </div>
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
  import { getOrganization, updateOrganization } from '@/api/organization'
  import { getPersons } from '@/api/person'
  import { extractList } from '@/utils/formatters'
  import { useOrganizationForm } from './composables/useOrganizationForm'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const fetching = ref(true)
  const loadingContacts = ref(false)
  const organizationId = route.params.id
  const { form, errors, validate, buildPayload } = useOrganizationForm()

  const contacts = ref([])

  const loadOrganization = async () => {
    fetching.value = true
    try {
      const data = await getOrganization(organizationId)
      const organization = data.data || data

      form.name = organization.name || ''

      // Handle address - could be string or object
      if (organization.address) {
        if (typeof organization.address === 'string') {
          form.address.street = organization.address
        } else {
          form.address.country = organization.address.country || ''
          form.address.state = organization.address.state || ''
          form.address.city = organization.address.city || ''
          form.address.street = organization.address.street || ''
          form.address.postcode = organization.address.postcode || ''
        }
      }
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast?.error('加载组织失败')
      router.push('/organizations')
    } finally {
      fetching.value = false
    }
  }

  const loadContacts = async () => {
    loadingContacts.value = true
    try {
      const response = await getPersons({
        organizationId: organizationId,
        perPage: 100,
      })

      const data = response
      contacts.value = extractList(data)
    } catch (error) {
      console.error('加载联系人失败:', error)
      contacts.value = []
    } finally {
      loadingContacts.value = false
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await updateOrganization(organizationId, buildPayload())
      window.$toast?.success('组织更新成功')
      router.push('/organizations')
    } catch (error) {
      console.error('更新失败:', error)
      const message = error.response?.data?.message || '更新组织失败'
      window.$toast?.error(message)
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadOrganization()
    loadContacts()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
