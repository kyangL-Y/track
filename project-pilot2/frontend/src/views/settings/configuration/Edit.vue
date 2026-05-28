<template>
  <div class="flex flex-col gap-4">
    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center py-12">
      <div class="text-gray-500">加载中...</div>
    </div>

    <!-- Configuration Form -->
    <div v-else>
      <!-- Header -->
      <div class="mt-3.5 flex items-center justify-between gap-4 max-sm:flex-wrap">
        <p class="text-xl font-bold text-gray-800 dark:text-white">
          {{ configTitle }}
        </p>

        <div class="flex items-center gap-x-2.5">
          <router-link
            to="/settings/configuration"
            class="transparent-button hover:bg-gray-200 dark:text-white dark:hover:bg-gray-800"
          >
            返回
          </router-link>
          <button class="primary-button" @click="handleSubmit">保存配置</button>
        </div>
      </div>

      <section class="mt-4 grid gap-3 md:grid-cols-2">
        <article
          class="rounded-xl border border-emerald-200 bg-emerald-50/80 px-4 py-3 text-sm text-emerald-800 dark:border-emerald-500/30 dark:bg-emerald-500/10 dark:text-emerald-200"
        >
          <p class="font-semibold">当前模块状态：已实现</p>
          <p class="mt-1 text-xs leading-5">
            该配置项已支持读取与保存，可用于验证业务流程和参数效果。
          </p>
        </article>

        <article
          class="rounded-xl border border-amber-200 bg-amber-50/80 px-4 py-3 text-sm text-amber-800 dark:border-amber-500/30 dark:bg-amber-500/10 dark:text-amber-200"
        >
          <p class="font-semibold">数据持久化说明</p>
          <p class="mt-1 text-xs leading-5">
            当前版本配置保存在服务内存中，服务重启后会恢复默认值。生产环境建议接入数据库持久化。
          </p>
        </article>
      </section>

      <!-- Configuration Sections -->
      <div class="mt-6 grid grid-cols-[1fr_2fr] gap-10 max-lg:grid-cols-1 max-lg:gap-4">
        <template v-for="section in configSections" :key="section.key">
          <!-- Section Info -->
          <div class="grid content-start gap-2.5 max-lg:mt-6">
            <p class="text-base font-semibold text-gray-600 dark:text-gray-300">
              {{ section.name }}
            </p>
            <p class="leading-[140%] text-gray-600 dark:text-gray-300">
              {{ section.info }}
            </p>
          </div>

          <!-- Section Fields -->
          <div class="box-shadow rounded bg-white p-4 dark:bg-gray-900">
            <div v-for="field in section.fields" :key="field.key" class="mb-4 last:mb-0">
              <!-- Text Input -->
              <div v-if="field.type === 'text'" class="mb-4">
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  {{ field.label }}
                  <span v-if="field.required" class="text-red-600">*</span>
                </label>
                <input
                  v-model="formData[field.key]"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  :placeholder="field.placeholder"
                />
                <p v-if="field.info" class="mt-1 text-xs italic text-gray-600 dark:text-gray-300">
                  {{ field.info }}
                </p>
              </div>

              <!-- Number Input -->
              <div v-if="field.type === 'number'" class="mb-4">
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  {{ field.label }}
                  <span v-if="field.required" class="text-red-600">*</span>
                </label>
                <input
                  v-model.number="formData[field.key]"
                  type="number"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                />
              </div>

              <!-- Textarea -->
              <div v-if="field.type === 'textarea'" class="mb-4">
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  {{ field.label }}
                  <span v-if="field.required" class="text-red-600">*</span>
                </label>
                <textarea
                  v-model="formData[field.key]"
                  rows="4"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                ></textarea>
              </div>

              <!-- Select -->
              <div v-if="field.type === 'select'" class="mb-4">
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  {{ field.label }}
                  <span v-if="field.required" class="text-red-600">*</span>
                </label>
                <select
                  v-model="formData[field.key]"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                >
                  <option v-for="option in field.options" :key="option.value" :value="option.value">
                    {{ option.label }}
                  </option>
                </select>
              </div>

              <!-- Boolean/Switch -->
              <div v-if="field.type === 'boolean'" class="mb-4 flex items-center justify-between">
                <label class="text-xs font-medium text-gray-800 dark:text-white">
                  {{ field.label }}
                </label>
                <input
                  v-model="formData[field.key]"
                  type="checkbox"
                  class="h-4 w-4 rounded border-gray-300 text-brandColor focus:ring-brandColor"
                />
              </div>

              <!-- Image Upload -->
              <div v-if="field.type === 'image'" class="mb-4">
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  {{ field.label }}
                </label>
                <div class="flex items-center gap-4">
                  <img
                    v-if="formData[field.key]"
                    :src="formData[field.key]"
                    class="h-16 w-16 rounded border object-cover"
                  />
                  <input
                    type="file"
                    accept="image/*"
                    class="text-sm"
                    @change="handleImageUpload($event, field.key)"
                  />
                </div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { getConfiguration, saveConfiguration } from '@/api/settings'

  const route = useRoute()
  const router = useRouter()
  const loading = ref(true)

  const configCategory = route.params.category
  const configKey = route.params.key

  const configTitle = ref('')
  const configSections = ref([])
  const formData = ref({})

  const loadConfiguration = async () => {
    loading.value = true
    try {
      const data = await getConfiguration(configCategory, configKey)

      configTitle.value = data.title
      configSections.value = data.sections
      formData.value = data.values || {}
    } catch (error) {
      console.error('加载配置失败:', error)
      window.$toast.error(error.response?.data?.message || '加载配置失败')
    } finally {
      loading.value = false
    }
  }

  const handleImageUpload = (event, fieldKey) => {
    const file = event.target.files[0]
    if (file) {
      const reader = new FileReader()
      reader.onload = e => {
        formData.value[fieldKey] = e.target.result
      }
      reader.readAsDataURL(file)
    }
  }

  const handleSubmit = async () => {
    try {
      await saveConfiguration(configCategory, configKey, formData.value)
      window.$toast.success('配置保存成功')
      router.push('/settings/configuration')
    } catch (error) {
      console.error('保存失败:', error)
      window.$toast.error(error.response?.data?.message || '配置保存失败')
    }
  }

  onMounted(() => {
    loadConfiguration()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700;
  }

  .transparent-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-transparent px-3 py-1.5 text-sm font-semibold transition-all;
  }

  .box-shadow {
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
  }
</style>
