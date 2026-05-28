<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <div>
        <button
          type="button"
          class="mb-1 inline-flex items-center gap-1 text-sm text-brandColor hover:underline"
          @click="router.push(`/quotes/${quoteId}`)"
        >
          <span class="icon-left-arrow text-xs"></span>
          返回详情
        </button>
        <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">编辑报价</h1>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存报价' }}
        </button>
      </div>
    </div>

    <LoadingSpinner v-if="fetching" />

    <div v-else class="grid gap-3">
      <!-- 报价信息 -->
      <div
        class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
      >
        <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">报价信息</p>

        <div class="grid grid-cols-2 gap-4">
          <!-- 主题 -->
          <div class="col-span-2 flex flex-col gap-1.5">
            <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
              主题
            </label>
            <Input v-model="form.subject" placeholder="请输入报价主题" :error="errors.subject" />
          </div>

          <!-- 描述 -->
          <div class="col-span-2 flex flex-col gap-1.5">
            <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">描述</label>
            <Textarea v-model="form.description" placeholder="请输入描述" />
          </div>

          <!-- 客户 -->
          <div class="flex flex-col gap-1.5">
            <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
              客户
            </label>
            <select
              v-model="form.personId"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            >
              <option value="">请选择客户</option>
              <option v-for="person in persons" :key="person.id" :value="person.id">
                {{ person.name }}
              </option>
            </select>
            <span v-if="errors.personId" class="text-xs text-red-600">{{ errors.personId }}</span>
          </div>

          <!-- 线索 -->
          <div class="flex flex-col gap-1.5">
            <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">线索</label>
            <select
              v-model="form.leadId"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            >
              <option value="">请选择线索（可选）</option>
              <option v-for="lead in leads" :key="lead.id" :value="lead.id">
                {{ lead.title }}
              </option>
            </select>
          </div>

          <!-- 过期时间 -->
          <div class="flex flex-col gap-1.5">
            <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
              过期时间
            </label>
            <Input v-model="form.expiredAt" type="date" :error="errors.expiredAt" />
          </div>
        </div>
      </div>

      <!-- 产品项 -->
      <div
        class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
      >
        <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">产品列表</p>

        <div class="overflow-x-auto">
          <table class="w-full text-left text-sm text-gray-500 dark:text-gray-400">
            <thead
              class="bg-gray-50 text-xs uppercase text-gray-700 dark:bg-gray-700 dark:text-gray-400"
            >
              <tr>
                <th class="px-4 py-3">产品</th>
                <th class="px-4 py-3 text-center">数量</th>
                <th class="px-4 py-3 text-center">单价</th>
                <th class="px-4 py-3 text-center">折扣</th>
                <th class="px-4 py-3 text-center">总计</th>
                <th class="px-4 py-3 text-center">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="(item, index) in form.items"
                :key="index"
                class="border-b bg-white dark:border-gray-700 dark:bg-gray-800"
              >
                <td class="px-4 py-3">
                  <select
                    v-model="item.productId"
                    class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                    @change="onProductChange(item)"
                  >
                    <option value="">请选择产品</option>
                    <option v-for="product in products" :key="product.id" :value="product.id">
                      {{ product.name }} ({{ product.sku }})
                    </option>
                  </select>
                </td>
                <td class="px-4 py-3">
                  <Input
                    v-model="item.quantity"
                    type="number"
                    class="w-20 text-center"
                    @input="calculateItem(item)"
                  />
                </td>
                <td class="px-4 py-3">
                  <Input
                    v-model="item.price"
                    type="number"
                    class="w-24 text-center"
                    @input="calculateItem(item)"
                  />
                </td>
                <td class="px-4 py-3">
                  <Input
                    v-model="item.discount"
                    type="number"
                    class="w-20 text-center"
                    @input="calculateItem(item)"
                  />
                </td>
                <td class="px-4 py-3 text-center font-medium">
                  {{ formatCurrency(item.total) }}
                </td>
                <td class="px-4 py-3 text-center">
                  <button class="text-red-600 hover:text-red-900" @click="removeItem(index)">
                    <span class="icon-delete text-xl"></span>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="mt-4 flex items-center justify-between">
          <button class="flex items-center gap-2 text-brandColor hover:underline" @click="addItem">
            <span class="icon-add text-xl"></span>
            添加产品
          </button>

          <div class="w-[300px] rounded-lg bg-gray-50 p-4 dark:bg-gray-800">
            <div class="flex justify-between py-1">
              <span>小计:</span>
              <span class="font-medium">{{ formatCurrency(totals.subTotal) }}</span>
            </div>
            <div class="flex justify-between py-1">
              <span>总折扣:</span>
              <span class="font-medium">{{ formatCurrency(totals.discount) }}</span>
            </div>
            <div class="mt-2 flex justify-between border-t pt-2 text-lg font-bold">
              <span>总金额:</span>
              <span class="text-brandColor">{{ formatCurrency(totals.grandTotal) }}</span>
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
  import { getQuote, updateQuote } from '@/api/quote'
  import { showApiError } from '@/utils/formatters'
  import { useQuoteForm } from './composables/useQuoteForm'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const fetching = ref(true)
  const quoteId = route.params.id

  const {
    form,
    errors,
    persons,
    leads,
    products,
    totals,
    calculateItem,
    onProductChange,
    addItem,
    removeItem,
    formatCurrency,
    loadPersons,
    loadLeads,
    loadProducts,
    validate,
    buildPayload,
  } = useQuoteForm()

  const loadQuote = async () => {
    fetching.value = true
    try {
      const data = await getQuote(quoteId)
      const quote = data.data || data

      Object.assign(form, {
        subject: quote.subject || '',
        description: quote.description || '',
        personId: quote.personId || '',
        leadId: quote.leadId || '',
        expiredAt: quote.expiredAt ? quote.expiredAt.split('T')[0] : '',
        items: (quote.items || []).map(item => ({
          productId: item.productId || '',
          quantity: item.quantity || 1,
          price: item.price || 0,
          discount: item.discountAmount || 0,
          total: item.total || 0,
        })),
      })

      if (form.items.length === 0) {
        form.items.push({ productId: '', quantity: 1, price: 0, discount: 0, total: 0 })
      }
    } catch (error) {
      showApiError(error, '加载报价失败')
      router.push('/quotes')
    } finally {
      fetching.value = false
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      const payload = buildPayload()
      await updateQuote(quoteId, payload)
      window.$toast.success('报价更新成功')
      router.push('/quotes')
    } catch (error) {
      showApiError(error, '更新报价失败')
    } finally {
      loading.value = false
    }
  }

  onMounted(async () => {
    await Promise.all([loadPersons(), loadLeads(), loadProducts()])
    await loadQuote()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
