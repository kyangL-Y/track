<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center justify-between">
      <div class="text-lg font-semibold text-slate-900 dark:text-slate-100">编辑产品</div>
      <div class="flex items-center gap-x-2.5">
        <button class="primary-button rounded-md" :disabled="loading" @click="handleSubmit">
          {{ loading ? '保存中...' : '保存产品' }}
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
            <!-- SKU -->
            <div class="flex flex-col gap-1.5">
              <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                SKU
              </label>
              <Input v-model="form.sku" placeholder="请输入产品编码" :error="errors.sku" />
            </div>

            <!-- Name -->
            <div class="flex flex-col gap-1.5">
              <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                产品名称
              </label>
              <Input v-model="form.name" placeholder="请输入产品名称" :error="errors.name" />
            </div>

            <!-- Description -->
            <div class="flex flex-col gap-1.5">
              <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
                描述
              </label>
              <Textarea v-model="form.description" placeholder="请输入产品描述" />
            </div>
          </div>
        </div>
      </div>

      <!-- Right sub-component -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <Accordion>
          <template #header>
            <div class="flex items-center justify-between p-2.5">
              <p class="text-base font-semibold text-gray-800 dark:text-white">价格与库存</p>
            </div>
          </template>

          <template #content>
            <div class="grid gap-4 p-2.5">
              <!-- Quantity -->
              <div class="flex flex-col gap-1.5">
                <label
                  class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
                >
                  库存
                </label>
                <Input
                  v-model="form.quantity"
                  type="number"
                  placeholder="0"
                  :error="errors.quantity"
                />
              </div>

              <!-- Price -->
              <div class="flex flex-col gap-1.5">
                <label
                  class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
                >
                  价格
                </label>
                <Input
                  v-model="form.price"
                  type="number"
                  placeholder="0.00"
                  :error="errors.price"
                />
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
  import { ref, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import Accordion from '@/components/Accordion.vue'
  import { getProduct, updateProduct } from '@/api/product'
  import { showApiError } from '@/utils/formatters'
  import { useProductForm } from './composables/useProductForm'

  const router = useRouter()
  const route = useRoute()
  const loading = ref(false)
  const fetching = ref(true)
  const productId = route.params.id
  const { form, errors, validate, buildPayload } = useProductForm()

  const loadProduct = async () => {
    fetching.value = true
    try {
      const data = await getProduct(productId)
      const product = data.data || data
      Object.assign(form, {
        sku: product.sku || '',
        name: product.name || '',
        description: product.description || '',
        quantity: product.quantity ?? '',
        price: product.price ?? '',
      })
    } catch (error) {
      showApiError(error, '加载产品失败')
      router.push('/products')
    } finally {
      fetching.value = false
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await updateProduct(productId, buildPayload())
      window.$toast.success('产品更新成功')
      router.push('/products')
    } catch (error) {
      showApiError(error, '更新产品失败')
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadProduct()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
