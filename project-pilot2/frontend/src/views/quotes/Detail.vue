<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between gap-3">
      <button
        type="button"
        class="inline-flex items-center gap-1 text-sm text-brandColor hover:underline"
        @click="router.push('/quotes')"
      >
        <span class="icon-left-arrow text-xs"></span>
        返回报价列表
      </button>

      <div class="flex items-center gap-2">
        <button
          class="primary-button"
          :disabled="isConvertingToProject"
          @click="handleConvertToProject"
        >
          {{ isConvertingToProject ? '转换中...' : '转为项目' }}
        </button>
        <router-link :to="`/quotes/${quoteId}/edit`" class="secondary-button">编辑报价</router-link>
        <router-link :to="`/quotes/${quoteId}/pdf`" class="primary-button">查看报价单</router-link>
      </div>
    </div>

    <LoadingSpinner v-if="loading" />

    <template v-else>
      <div
        class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
      >
        <div class="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h1 class="text-xl font-semibold text-slate-900 dark:text-slate-100">
              {{ quote.subject || '未命名报价' }}
            </h1>
            <p class="mt-1 text-sm text-gray-500 dark:text-gray-400">
              客户ID：{{ quote.personId || '-' }} · 线索ID：{{ quote.leadId || '-' }}
            </p>
          </div>

          <div class="rounded-lg bg-gray-50 px-4 py-3 text-right dark:bg-gray-800">
            <p class="text-xs text-gray-500 dark:text-gray-400">总金额</p>
            <p class="mt-1 text-xl font-semibold text-brandColor">
              {{ formatCurrency(quote.grandTotal, { decimals: true }) }}
            </p>
          </div>
        </div>
      </div>

      <div class="grid gap-3 lg:grid-cols-[minmax(0,2fr),minmax(280px,1fr)]">
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <h2 class="mb-3 text-base font-semibold text-gray-800 dark:text-white">报价说明</h2>
          <p class="whitespace-pre-wrap text-sm leading-6 text-gray-600 dark:text-gray-300">
            {{ quote.description || '暂无描述' }}
          </p>
        </div>

        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <h2 class="mb-3 text-base font-semibold text-gray-800 dark:text-white">关键数据</h2>
          <div class="space-y-3 text-sm">
            <div class="flex items-center justify-between gap-3">
              <span class="text-gray-500 dark:text-gray-400">小计</span>
              <span class="font-medium dark:text-white">
                {{ formatCurrency(quote.subTotal, { decimals: true }) }}
              </span>
            </div>
            <div class="flex items-center justify-between gap-3">
              <span class="text-gray-500 dark:text-gray-400">折扣金额</span>
              <span class="font-medium dark:text-white">
                {{ formatCurrency(quote.discountAmount, { decimals: true }) }}
              </span>
            </div>
            <div class="flex items-center justify-between gap-3">
              <span class="text-gray-500 dark:text-gray-400">税额</span>
              <span class="font-medium dark:text-white">
                {{ formatCurrency(quote.taxAmount, { decimals: true }) }}
              </span>
            </div>
            <div class="flex items-center justify-between gap-3">
              <span class="text-gray-500 dark:text-gray-400">到期时间</span>
              <span class="font-medium dark:text-white">
                {{ formatDateTime(quote.expiredAt) }}
              </span>
            </div>
            <div class="flex items-center justify-between gap-3">
              <span class="text-gray-500 dark:text-gray-400">创建时间</span>
              <span class="font-medium dark:text-white">
                {{ formatDateTime(quote.createdAt) }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { convertQuoteToProject, getQuote } from '@/api/quote'
  import { formatCurrency, formatDateTime, showApiError } from '@/utils/formatters'

  const route = useRoute()
  const router = useRouter()
  const quoteId = route.params.id
  const loading = ref(true)
  const isConvertingToProject = ref(false)

  const quote = ref({
    id: null,
    subject: '',
    description: '',
    personId: null,
    leadId: null,
    subTotal: 0,
    discountAmount: 0,
    taxAmount: 0,
    grandTotal: 0,
    expiredAt: '',
    createdAt: '',
  })

  const loadQuote = async () => {
    loading.value = true
    try {
      quote.value = await getQuote(quoteId)
    } catch (error) {
      showApiError(error, '加载报价详情失败')
      router.push('/quotes')
    } finally {
      loading.value = false
    }
  }

  const handleConvertToProject = async () => {
    isConvertingToProject.value = true
    try {
      const result = await convertQuoteToProject(quoteId)
      const projectId = result?.projectId
      window.$toast.success('已转换为项目')
      if (projectId) {
        router.push(`/projects/${projectId}`)
      } else {
        router.push('/projects')
      }
    } catch (error) {
      showApiError(error, '转换项目失败')
    } finally {
      isConvertingToProject.value = false
    }
  }

  onMounted(() => {
    loadQuote()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 px-3 py-1.5 text-sm font-semibold text-gray-700 hover:bg-gray-50 dark:border-gray-700 dark:text-gray-200 dark:hover:bg-gray-800;
  }
</style>
