<template>
  <div class="mx-auto flex w-full max-w-6xl flex-col gap-3">
    <div class="flex items-center">
      <button
        type="button"
        class="inline-flex items-center gap-1 text-sm text-brandColor hover:underline"
        @click="router.push('/products')"
      >
        <span class="icon-left-arrow text-xs"></span>
        返回产品列表
      </button>
    </div>

    <LoadingSpinner v-if="loading" />

    <template v-else>
      <div class="grid items-start gap-3 lg:grid-cols-[394px,minmax(0,1fr)]">
        <!-- Left Panel -->
        <div
          class="max-lg:min-w-full max-lg:max-w-full lg:sticky lg:top-[73px] flex min-w-[394px] max-w-[394px] flex-col self-start rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900"
        >
          <!-- Product Information -->
          <div class="flex w-full flex-col gap-2 border-b border-gray-200 p-4 dark:border-gray-800">
            <div class="mb-2 flex flex-col gap-0.5">
              <h3 class="break-words text-lg font-semibold text-slate-900 dark:text-slate-100">
                {{ product.name }}
              </h3>
              <p class="break-words text-sm font-normal dark:text-white">SKU: {{ product.sku }}</p>
            </div>

            <div class="flex flex-wrap gap-2">
              <router-link :to="`/products/${productId}/edit`" class="action-button">
                <span class="icon-edit text-xl"></span>
                编辑
              </router-link>
            </div>
          </div>

          <div
            class="flex w-full flex-col gap-4 border-b border-gray-200 p-4 dark:border-gray-800 dark:text-white"
          >
            <Accordion>
              <template #header>
                <h4 class="font-semibold dark:text-white">产品信息</h4>
              </template>
              <template #content>
                <div class="mt-4 flex flex-col gap-3">
                  <div
                    v-for="attr in defaultAttributes"
                    :key="attr.code"
                    class="flex items-start justify-between"
                  >
                    <span class="text-sm text-gray-600 dark:text-gray-400">{{ attr.label }}</span>
                    <span class="text-sm font-medium dark:text-white">{{ attr.value }}</span>
                  </div>
                </div>
              </template>
            </Accordion>
          </div>
        </div>

        <!-- Right Panel -->
        <div class="flex w-full max-w-3xl self-start flex-col gap-3 rounded-lg">
          <div
            class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          >
            <h4 class="mb-4 font-semibold dark:text-white">产品描述</h4>
            <p class="whitespace-pre-wrap text-sm leading-6 text-gray-600 dark:text-gray-400">
              {{ product.description || '暂无描述' }}
            </p>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, computed, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import Accordion from '@/components/Accordion.vue'
  import { getProduct } from '@/api/product'

  const route = useRoute()
  const router = useRouter()
  const productId = route.params.id
  const loading = ref(true)

  const product = ref({
    id: null,
    sku: '',
    name: '',
    description: '',
    quantity: 0,
    price: 0,
  })

  const defaultAttributes = computed(() => [
    { code: 'sku', label: 'SKU', value: product.value.sku },
    { code: 'name', label: '名称', value: product.value.name },
    { code: 'price', label: '价格', value: `¥${Number(product.value.price || 0).toFixed(2)}` },
    { code: 'quantity', label: '库存', value: product.value.quantity },
  ])

  const loadProduct = async () => {
    loading.value = true
    try {
      const response = await getProduct(productId)
      const data = response
      product.value = {
        id: data.id,
        sku: data.sku || '',
        name: data.name || '',
        description: data.description || '',
        quantity: data.quantity ?? 0,
        price: data.price ?? 0,
      }
    } catch (error) {
      console.error('加载产品失败:', error)
      window.$toast.error('加载产品失败')
      router.push('/products')
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadProduct()
  })
</script>

<style scoped>
  .action-button {
    @apply flex items-center gap-2 rounded-md border border-gray-300 px-3 py-1.5 text-sm hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-800;
  }

  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700;
  }
</style>
