<template>
  <div class="flex flex-col gap-4">
    <!-- Header -->
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/settings" class="hover:text-brandColor">设置</router-link>
          <span>/</span>
          <router-link to="/settings/attributes" class="hover:text-brandColor">
            属性管理
          </router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑属性</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑属性</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" @click="handleSubmit">保存</button>
      </div>
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center py-12">
      <div class="text-gray-500">加载中...</div>
    </div>

    <!-- Form Content -->
    <div v-else class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left Column -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">标签</p>

          <!-- Name -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              名称
              <span class="text-red-600">*</span>
            </label>
            <input
              v-model="formData.name"
              type="text"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              placeholder="输入属性名称"
            />
          </div>

          <!-- Options Section (for select/multiselect/checkbox/lookup) -->
          <div v-if="showOptionsSection" class="mt-6">
            <div class="mb-3 flex items-center justify-between">
              <p class="text-base font-semibold text-gray-800 dark:text-white">选项</p>

              <button
                v-if="formData.optionType === 'options' && formData.type !== 'lookup'"
                class="secondary-button text-sm"
                @click="openAddOptionModal"
              >
                添加选项
              </button>
            </div>

            <!-- Option Type Selection -->
            <div class="flex gap-4 max-sm:flex-wrap mb-4">
              <div v-if="formData.type !== 'lookup'" class="w-1/2">
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  选项类型
                </label>
                <select
                  v-model="formData.optionType"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                >
                  <option value="lookup">关联查询</option>
                  <option value="options">自定义选项</option>
                </select>
              </div>

              <div
                v-if="formData.type === 'lookup' || formData.optionType === 'lookup'"
                class="w-1/2"
              >
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  关联类型
                </label>
                <select
                  v-model="formData.lookupType"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                >
                  <option value="leads">线索</option>
                  <option value="persons">联系人</option>
                  <option value="organizations">组织</option>
                  <option value="products">产品</option>
                </select>
              </div>
            </div>

            <!-- Options Table -->
            <div
              v-if="formData.options.length > 0 && formData.optionType === 'options'"
              class="mt-4 overflow-x-auto"
            >
              <table class="w-full">
                <thead
                  class="border-b border-gray-200 bg-gray-50 dark:border-gray-800 dark:bg-gray-800"
                >
                  <tr>
                    <th
                      class="px-4 py-2 text-left text-xs font-semibold text-gray-600 dark:text-gray-300"
                    ></th>
                    <th
                      class="px-4 py-2 text-left text-xs font-semibold text-gray-600 dark:text-gray-300"
                    >
                      选项名称
                    </th>
                    <th
                      class="px-4 py-2 text-left text-xs font-semibold text-gray-600 dark:text-gray-300"
                    >
                      操作
                    </th>
                  </tr>
                </thead>
                <tbody>
                  <tr
                    v-for="(option, index) in visibleOptions"
                    :key="option.id"
                    class="border-b border-gray-200 hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950"
                  >
                    <td class="px-4 py-2 text-center">
                      <i class="icon-move cursor-grab text-xl"></i>
                    </td>
                    <td class="px-4 py-2 text-sm dark:text-white">
                      {{ option.name }}
                    </td>
                    <td class="px-4 py-2">
                      <span
                        class="icon-edit cursor-pointer rounded-md p-1.5 text-2xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800"
                        @click="editOption(option, index)"
                      ></span>
                      <span
                        class="icon-delete cursor-pointer rounded-md p-1.5 text-2xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800"
                        @click="removeOption(index)"
                      ></span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Column -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <!-- General Accordion -->
        <Accordion :is-open="true">
          <template #header>
            <p class="p-2.5 text-base font-semibold text-gray-800 dark:text-white">常规</p>
          </template>
          <template #content>
            <!-- Code (Read-only) -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                代码
                <span class="text-red-600">*</span>
              </label>
              <input
                v-model="formData.code"
                type="text"
                readonly
                class="w-full cursor-not-allowed rounded-md border border-gray-300 bg-gray-100 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-800 dark:text-white"
              />
            </div>

            <!-- Type (Read-only) -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                类型
                <span class="text-red-600">*</span>
              </label>
              <select
                v-model="formData.type"
                disabled
                class="w-full cursor-not-allowed rounded-md border border-gray-300 bg-gray-100 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-800 dark:text-white"
              >
                <option value="text">文本</option>
                <option value="textarea">文本域</option>
                <option value="price">价格</option>
                <option value="boolean">布尔值</option>
                <option value="select">下拉选择</option>
                <option value="multiselect">多选下拉</option>
                <option value="checkbox">复选框</option>
                <option value="email">邮箱</option>
                <option value="address">地址</option>
                <option value="phone">电话</option>
                <option value="lookup">关联查询</option>
                <option value="datetime">日期时间</option>
                <option value="date">日期</option>
                <option value="image">图片</option>
                <option value="file">文件</option>
              </select>
            </div>

            <!-- Entity Type -->
            <div class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                实体类型
                <span class="text-red-600">*</span>
              </label>
              <select
                v-model="formData.entityType"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              >
                <option value="leads">线索</option>
                <option value="persons">联系人</option>
                <option value="organizations">组织</option>
                <option value="products">产品</option>
                <option value="quotes">报价</option>
              </select>
            </div>
          </template>
        </Accordion>

        <!-- Validations Accordion -->
        <Accordion>
          <template #header>
            <p class="p-2.5 text-base font-semibold text-gray-800 dark:text-white">验证规则</p>
          </template>
          <template #content>
            <!-- Input Validation (for text type) -->
            <div v-if="formData.type === 'text'" class="mb-4">
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                输入验证
              </label>
              <select
                v-model="formData.validation"
                disabled
                class="w-full cursor-not-allowed rounded-md border border-gray-300 bg-gray-100 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-800 dark:text-white"
              >
                <option value="">无</option>
                <option value="numeric">数字</option>
                <option value="email">邮箱</option>
                <option value="decimal">小数</option>
                <option value="url">URL</option>
              </select>
            </div>

            <!-- Is Required -->
            <div class="mb-2 flex items-center gap-2.5">
              <input
                id="is_required"
                v-model="formData.isRequired"
                type="checkbox"
                class="h-4 w-4 rounded border-gray-300"
              />
              <label
                for="is_required"
                class="cursor-pointer text-xs font-medium text-gray-600 dark:text-gray-300"
              >
                必填
              </label>
            </div>

            <!-- Is Unique -->
            <div class="flex items-center gap-2.5">
              <input
                id="is_unique"
                v-model="formData.isUnique"
                type="checkbox"
                :disabled="originalIsUnique"
                class="h-4 w-4 rounded border-gray-300"
                :class="{ 'cursor-not-allowed': originalIsUnique }"
              />
              <label
                for="is_unique"
                class="cursor-pointer text-xs font-medium text-gray-600 dark:text-gray-300"
              >
                唯一
              </label>
            </div>
          </template>
        </Accordion>
      </div>
    </div>

    <!-- Add/Edit Option Modal -->
    <Modal v-if="showOptionModal" @close="closeOptionModal">
      <template #header>
        <p class="text-lg font-bold text-gray-800 dark:text-white">
          {{ editingOptionIndex !== null ? '编辑选项' : '添加选项' }}
        </p>
      </template>
      <template #content>
        <div class="mb-4">
          <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
            选项名称
            <span class="text-red-600">*</span>
          </label>
          <input
            v-model="currentOption.name"
            type="text"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            placeholder="输入选项名称"
          />
        </div>
      </template>
      <template #footer>
        <button class="primary-button" @click="saveOption">保存</button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import Accordion from '@/components/Accordion.vue'
  import Modal from '@/components/Modal.vue'
  import { getAttribute, getAttributeOptions, updateAttribute } from '@/api/settings'

  const router = useRouter()
  const route = useRoute()

  const loading = ref(true)
  const attributeId = route.params.id

  const formData = ref({
    name: '',
    code: '',
    type: 'text',
    entityType: 'leads',
    validation: '',
    isRequired: false,
    isUnique: false,
    optionType: 'options',
    lookupType: 'leads',
    options: [],
  })

  const originalIsUnique = ref(false)
  const showOptionModal = ref(false)
  const currentOption = ref({ name: '' })
  const editingOptionIndex = ref(null)
  let optionIdCounter = 1

  const showOptionsSection = computed(() => {
    return ['select', 'multiselect', 'checkbox', 'lookup'].includes(formData.value.type)
  })

  const visibleOptions = computed(() => {
    return formData.value.options.filter(opt => !opt.isDelete)
  })

  const loadAttribute = async () => {
    loading.value = true
    try {
      const data = await getAttribute(attributeId)

      formData.value = {
        name: data.name,
        code: data.code,
        type: data.type,
        entityType: data.entity_type,
        validation: data.validation || '',
        isRequired: data.is_required,
        isUnique: data.is_unique,
        optionType: data.lookup_type ? 'lookup' : 'options',
        lookupType: data.lookup_type || 'leads',
        options: data.options || [],
      }

      originalIsUnique.value = data.is_unique

      // Load options if applicable
      if (showOptionsSection.value && formData.value.optionType === 'options') {
        const optionsResponse = await getAttributeOptions(attributeId)
        const options = Array.isArray(optionsResponse)
          ? optionsResponse
          : optionsResponse?.records || optionsResponse?.list || optionsResponse?.data || []
        formData.value.options = options.map(opt => ({
          ...opt,
          isNew: false,
          isDelete: false,
        }))
        optionIdCounter = Math.max(...formData.value.options.map(o => parseInt(o.id) || 0), 0) + 1
      }
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error(error.response?.data?.message || '加载属性失败')
    } finally {
      loading.value = false
    }
  }

  const openAddOptionModal = () => {
    currentOption.value = { name: '' }
    editingOptionIndex.value = null
    showOptionModal.value = true
  }

  const editOption = (option, index) => {
    currentOption.value = { ...option }
    editingOptionIndex.value = index
    showOptionModal.value = true
  }

  const saveOption = () => {
    if (!currentOption.value.name) {
      return
    }

    if (editingOptionIndex.value !== null) {
      const actualIndex = formData.value.options.findIndex(
        (opt, _idx) => !opt.isDelete && visibleOptions.value[editingOptionIndex.value].id === opt.id
      )
      if (actualIndex !== -1) {
        formData.value.options[actualIndex] = {
          ...formData.value.options[actualIndex],
          name: currentOption.value.name,
        }
      }
    } else {
      formData.value.options.push({
        id: `option_${optionIdCounter++}`,
        name: currentOption.value.name,
        isNew: true,
        isDelete: false,
      })
    }

    closeOptionModal()
  }

  const removeOption = visibleIndex => {
    if (confirm('确定要删除这个选项吗？')) {
      const option = visibleOptions.value[visibleIndex]
      const actualIndex = formData.value.options.findIndex(opt => opt.id === option.id)

      if (actualIndex !== -1) {
        if (formData.value.options[actualIndex].isNew) {
          formData.value.options.splice(actualIndex, 1)
        } else {
          formData.value.options[actualIndex].isDelete = true
        }
      }
    }
  }

  const closeOptionModal = () => {
    showOptionModal.value = false
    currentOption.value = { name: '' }
    editingOptionIndex.value = null
  }

  const handleSubmit = async () => {
    if (!formData.value.name) {
      window.$toast.error('请填写属性名称')
      return
    }

    try {
      const payload = {
        ...formData.value,
        options: formData.value.options,
      }

      await updateAttribute(attributeId, payload)
      window.$toast.success('属性更新成功')
      router.push('/settings/attributes')
    } catch (error) {
      console.error('更新失败:', error)
      window.$toast.error(error.response?.data?.message || '更新失败')
    }
  }

  onMounted(() => {
    loadAttribute()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700;
  }

  .box-shadow {
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
  }
</style>
