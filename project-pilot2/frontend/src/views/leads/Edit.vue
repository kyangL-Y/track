<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <button
          type="button"
          class="inline-flex w-fit items-center gap-1 text-xs text-brandColor hover:underline"
          @click="router.push(`/leads/${leadId}`)"
        >
          <span class="icon-left-arrow text-xs"></span>
          返回详情
        </button>
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/leads" class="hover:text-brandColor">线索管理</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑线索</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑线索</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中..' : '保存线索' }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="fetching" />

    <div v-else class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left sub-component -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>

          <div class="grid gap-4">
            <!-- Title -->
            <div class="flex flex-col gap-1.5">
              <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                线索标题
              </label>
              <Input v-model="form.title" placeholder="请输入线索标题" :error="errors.title" />
            </div>

            <!-- Description -->
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                描述
              </label>
              <Textarea v-model="form.description" placeholder="请输入线索描述" />
            </div>

            <div class="grid grid-cols-2 gap-4">
              <!-- Lead Value -->
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  预期价值
                </label>
                <Input v-model="form.leadValue" type="number" placeholder="0.00" />
              </div>

              <!-- Expected Close Date -->
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  预期关闭日期
                </label>
                <Input v-model="form.expectedCloseDate" type="date" />
              </div>
            </div>
          </div>
        </div>

        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">联系人信息</p>

          <div class="grid gap-4">
            <!-- Person Select -->
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                选择联系人
              </label>
              <Select v-model="form.personId" :options="personOptions" placeholder="请选择联系人" />
            </div>

            <div class="text-center text-gray-500 dark:text-gray-400 text-sm">或者创建新联系人</div>

            <!-- Name -->
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                姓名
              </label>
              <Input v-model="form.person.name" placeholder="请输入联系人姓名" />
            </div>

            <!-- Email -->
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                邮箱
              </label>
              <Input v-model="form.person.email" type="email" placeholder="请输入邮箱" />
            </div>

            <!-- Phone -->
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                电话
              </label>
              <Input v-model="form.person.phone" placeholder="请输入电话号码" />
            </div>

            <!-- Organization -->
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                公司/组织
              </label>
              <Input v-model="form.person.organization" placeholder="请输入公司名称" />
            </div>
          </div>
        </div>
      </div>

      <div
        class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
      >
        <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">产品列表</p>

        <div class="overflow-x-auto">
          <table class="w-full text-left text-sm text-gray-500 dark:text-gray-400">
            <thead
              class="bg-gray-50 text-xs uppercase text-gray-700 dark:bg-gray-700 dark:text-gray-400"
            >
              <tr>
                <th class="px-4 py-3">产品名称</th>
                <th class="px-4 py-3 text-center">数量</th>
                <th class="px-4 py-3 text-center">价格</th>
                <th class="px-4 py-3 text-center">金额</th>
                <th class="px-4 py-3 text-center">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(item, index) in form.products"
                :key="index"
                class="border-b bg-white dark:border-gray-700 dark:bg-gray-800"
              >
                <td class="px-4 py-3">
                  <Select
                    v-model="item.productId"
                    :options="productOptions"
                    placeholder="请选择产品"
                    :error="productError(index, 'productId')"
                    @change="value => handleProductChange(item, value)"
                  />
                </td>
                <td class="px-4 py-3">
                  <Input
                    v-model="item.quantity"
                    type="number"
                    class="w-20 text-center"
                    :error="productError(index, 'quantity')"
                    @input="calculateItem(item)"
                  />
                </td>
                <td class="px-4 py-3">
                  <Input
                    v-model="item.price"
                    type="number"
                    class="w-24 text-center"
                    :error="productError(index, 'price')"
                    @input="calculateItem(item)"
                  />
                </td>
                <td class="px-4 py-3 text-center">
                  {{ formatCurrency(item.amount) }}
                </td>
                <td class="px-4 py-3 text-center">
                  <button class="text-red-600 hover:text-red-900" @click="removeProduct(index)">
                    <span class="icon-delete text-xl"></span>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="mt-4">
          <button
            class="flex items-center gap-2 text-brandColor hover:underline"
            @click="addProduct"
          >
            <span class="icon-add text-xl"></span>
            添加产品
          </button>
        </div>
      </div>

      <!-- Right sub-component -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <Accordion>
          <template #header>
            <div class="flex items-center justify-between p-2.5">
              <p class="text-base font-semibold text-gray-800 dark:text-white">设置</p>
            </div>
          </template>

          <template #content>
            <div class="grid gap-4 p-2.5">
              <!-- Pipeline -->
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  销售管道
                </label>
                <Select
                  v-model="form.leadPipelineId"
                  :options="pipelineOptions"
                  placeholder="请选择销售管道"
                  @change="handlePipelineChange"
                />
              </div>

              <!-- Stage -->
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  阶段
                </label>
                <Select
                  v-model="form.leadStageId"
                  :options="stageOptions"
                  placeholder="请选择阶段"
                />
              </div>

              <!-- Source -->
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  来源
                </label>
                <Select
                  v-model="form.leadSourceId"
                  :options="sourceOptions"
                  placeholder="请选择来源"
                />
              </div>

              <!-- Type -->
              <div class="flex flex-col gap-1.5">
                <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                  类型
                </label>
                <Select v-model="form.leadTypeId" :options="typeOptions" placeholder="请选择类型" />
              </div>
            </div>
          </template>
        </Accordion>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, reactive, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Select from '@/components/Form/Select.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import Accordion from '@/components/Accordion.vue'
  import { getCurrentUser } from '@/api/auth'
  import { getLead, updateLead } from '@/api/lead'
  import { createPerson } from '@/api/person'
  import { formatCurrencyFull as formatCurrency } from '@/utils/formatters'
  import {
    buildLeadPersonPayload,
    useLeadFormOptions,
    useProductTable,
  } from './composables/useLeadForm'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const fetching = ref(true)
  const leadId = route.params.id

  const form = reactive({
    title: '',
    description: '',
    leadValue: '',
    expectedCloseDate: '',
    leadSourceId: null,
    leadTypeId: null,
    leadPipelineId: null,
    leadStageId: null,
    userId: null,
    personId: null,
    products: [],
    person: { name: '', email: '', phone: '', organization: '' },
  })

  const errors = reactive({ title: '', products: [] })

  const {
    productOptions,
    personOptions,
    pipelineOptions,
    stageOptions,
    sourceOptions,
    typeOptions,
    loadStages,
    loadAllOptions,
    products,
  } = useLeadFormOptions()

  const {
    calculateItem,
    normalizeProduct,
    handleProductChange,
    addProduct: _addProduct,
    removeProduct: _removeProduct,
  } = useProductTable(products)

  const addProduct = () => _addProduct(form.products)
  const removeProduct = index => _removeProduct(form.products, index)

  const productError = (index, field) => errors.products?.[index]?.[field] || ''

  const handlePipelineChange = value => {
    form.leadStageId = null
    if (value) loadStages(value)
  }

  const readStoredCurrentUserId = () => {
    try {
      const raw = JSON.parse(localStorage.getItem('userInfo') || '{}')
      const id = raw?.userId ?? raw?.id
      return id != null && id !== '' ? String(id) : null
    } catch (_error) {
      return null
    }
  }

  const assignCurrentUser = async () => {
    const storedUserId = readStoredCurrentUserId()
    if (storedUserId) {
      form.userId = storedUserId
      return
    }

    try {
      const currentUser = await getCurrentUser()
      const currentUserId = currentUser?.id ?? currentUser?.userId
      form.userId = currentUserId != null ? String(currentUserId) : null
    } catch (error) {
      console.error('加载当前用户失败:', error)
    }
  }

  const getFirstContactValue = contacts => {
    if (!Array.isArray(contacts) || contacts.length === 0) return ''
    const first = contacts[0]
    if (typeof first === 'string') return first
    return first?.value || ''
  }

  const loadLead = async () => {
    fetching.value = true
    try {
      const data = await getLead(leadId)
      const leadData = data?.data || data

      form.title = leadData.title || ''
      form.description = leadData.description || ''
      form.leadValue = leadData.leadValue || ''
      form.expectedCloseDate = leadData.expectedCloseDate || ''
      form.leadSourceId = leadData.leadSourceId ? String(leadData.leadSourceId) : null
      form.leadTypeId = leadData.leadTypeId ? String(leadData.leadTypeId) : null
      form.leadPipelineId = leadData.leadPipelineId ? String(leadData.leadPipelineId) : null
      form.leadStageId = leadData.leadStageId ? String(leadData.leadStageId) : null
      await assignCurrentUser()
      form.personId = leadData.personId ? String(leadData.personId) : null
      form.products = (leadData.products || []).map(normalizeProduct)

      if (leadData.person) {
        form.person.name = leadData.person.name || ''
        form.person.email = getFirstContactValue(leadData.person.emails)
        form.person.phone = getFirstContactValue(leadData.person.contactNumbers)
        form.person.organization =
          leadData.person.organization?.name || leadData.person.organizationName || ''
      }

      if (leadData.leadPipelineId) loadStages(leadData.leadPipelineId)
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error('加载线索失败')
      router.push('/leads')
    } finally {
      fetching.value = false
    }
  }

  const validate = () => {
    let isValid = true
    errors.title = ''
    errors.products = []

    if (!form.title) {
      errors.title = '请输入线索标题'
      isValid = false
    }

    form.products.forEach((item, index) => {
      const hasData = item.productId || item.name || item.price !== '' || item.quantity !== ''
      if (!hasData) return
      const rowErrors = {}
      if (!item.productId) {
        rowErrors.productId = '请选择产品'
        isValid = false
      }
      if (item.price === '' || item.price === null || item.price === undefined) {
        rowErrors.price = '请输入价格'
        isValid = false
      }
      if (item.quantity === '' || item.quantity === null || item.quantity === undefined) {
        rowErrors.quantity = '请输入数量'
        isValid = false
      }
      errors.products[index] = rowErrors
    })

    return isValid
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      const payload = {
        title: form.title,
        description: form.description || null,
        leadValue: form.leadValue ? Number(form.leadValue) : null,
        expectedCloseDate: form.expectedCloseDate || null,
        leadSourceId: form.leadSourceId ? Number(form.leadSourceId) : null,
        leadTypeId: form.leadTypeId ? Number(form.leadTypeId) : null,
        leadPipelineId: form.leadPipelineId ? Number(form.leadPipelineId) : null,
        leadStageId: form.leadStageId ? Number(form.leadStageId) : null,
        userId: form.userId ? Number(form.userId) : null,
        personId: form.personId ? Number(form.personId) : null,
      }

      if (payload.userId == null) {
        await assignCurrentUser()
        payload.userId = form.userId ? Number(form.userId) : null
      }

      if (!form.personId && form.person.name) {
        try {
          const personResponse = await createPerson(buildLeadPersonPayload(form.person))
          payload.personId = personResponse?.id || personResponse?.data?.id || null
        } catch (e) {
          console.error('创建联系人失败', e)
          throw e
        }
      }

      await updateLead(leadId, payload)
      window.$toast.success('线索更新成功')
      router.push('/leads')
    } catch (error) {
      console.error('更新失败:', error)
      window.$toast.error(error.response?.data?.message || '更新失败，请稍后重试')
    } finally {
      loading.value = false
    }
  }

  onMounted(async () => {
    await Promise.all([loadAllOptions({ includeUsers: false }), assignCurrentUser()])
    loadLead()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
