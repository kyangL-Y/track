<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <router-link to="/settings" class="hover:text-brandColor">设置</router-link>
          <span>/</span>
          <router-link to="/settings/web-forms" class="hover:text-brandColor">Web表单</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">创建表单</span>
        </div>

        <div class="text-xl font-bold dark:text-white">创建Web表单</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="isProcessing" @click="handleSubmit">
          {{ isProcessing ? '保存中...' : '保存' }}
        </button>
      </div>
    </div>

    <div class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left Panel -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">表单设置</p>

          <div class="flex flex-col gap-4">
            <!-- Submit Success Action -->
            <div>
              <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                提交成功后操作
                <span class="text-red-600">*</span>
              </label>
              <div class="flex gap-2">
                <select
                  v-model="formData.submit_success_action"
                  class="w-1/3 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                >
                  <option value="message">显示消息</option>
                  <option value="redirect">跳转URL</option>
                </select>
                <input
                  v-model="formData.submit_success_content"
                  type="text"
                  class="flex-1 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  :placeholder="
                    formData.submit_success_action === 'message'
                      ? '输入要显示的消息'
                      : '输入要跳转的URL'
                  "
                />
              </div>
            </div>

            <!-- Create Lead -->
            <div class="flex items-center gap-2">
              <input
                id="create_lead"
                v-model="formData.create_lead"
                type="checkbox"
                class="h-4 w-4 rounded border-gray-300 text-brandColor focus:ring-brandColor"
              />
              <label for="create_lead" class="text-sm text-gray-800 dark:text-white">
                自动创建线索
              </label>
            </div>

            <!-- Customize Webform -->
            <div class="mt-4">
              <p class="mb-2 text-base font-semibold text-gray-800 dark:text-white">
                自定义表单样式
              </p>
              <p class="mb-4 text-sm text-gray-600 dark:text-gray-400">自定义表单的颜色和外观</p>

              <div class="grid grid-cols-2 gap-4">
                <div>
                  <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                    背景颜色
                  </label>
                  <div class="flex gap-2">
                    <input
                      v-model="formData.background_color"
                      type="text"
                      class="flex-1 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                      placeholder="#F7F8F9"
                    />
                    <input
                      v-model="formData.background_color"
                      type="color"
                      class="h-10 w-12 rounded-md border border-gray-300 p-1"
                    />
                  </div>
                </div>

                <div>
                  <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                    表单背景颜色
                  </label>
                  <div class="flex gap-2">
                    <input
                      v-model="formData.form_background_color"
                      type="text"
                      class="flex-1 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                      placeholder="#FFFFFF"
                    />
                    <input
                      v-model="formData.form_background_color"
                      type="color"
                      class="h-10 w-12 rounded-md border border-gray-300 p-1"
                    />
                  </div>
                </div>

                <div>
                  <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                    标题颜色
                  </label>
                  <div class="flex gap-2">
                    <input
                      v-model="formData.form_title_color"
                      type="text"
                      class="flex-1 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                      placeholder="#263238"
                    />
                    <input
                      v-model="formData.form_title_color"
                      type="color"
                      class="h-10 w-12 rounded-md border border-gray-300 p-1"
                    />
                  </div>
                </div>

                <div>
                  <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                    提交按钮颜色
                  </label>
                  <div class="flex gap-2">
                    <input
                      v-model="formData.form_submit_button_color"
                      type="text"
                      class="flex-1 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                      placeholder="#0E90D9"
                    />
                    <input
                      v-model="formData.form_submit_button_color"
                      type="color"
                      class="h-10 w-12 rounded-md border border-gray-300 p-1"
                    />
                  </div>
                </div>
              </div>
            </div>

            <!-- Attributes Section -->
            <div class="mt-4">
              <p class="mb-2 text-base font-semibold text-gray-800 dark:text-white">表单字段</p>
              <p class="mb-4 text-sm text-gray-600 dark:text-gray-400">选择要在表单中显示的字段</p>

              <button class="secondary-button mb-4" @click="showAttributeSelector = true">
                <span class="icon-add"></span>
                添加字段
              </button>

              <!-- Selected Attributes -->
              <div v-if="formData.attributes.length" class="flex flex-col gap-2">
                <div
                  v-for="(attr, index) in formData.attributes"
                  :key="index"
                  class="flex items-center gap-3 rounded-lg border border-gray-200 p-3 dark:border-gray-800"
                >
                  <span class="icon-move cursor-move text-gray-400"></span>
                  <div class="flex-1">
                    <p class="text-sm font-medium dark:text-white">{{ attr.name }}</p>
                    <p class="text-xs text-gray-500">{{ attr.type }}</p>
                  </div>
                  <input
                    v-model="attr.is_required"
                    type="checkbox"
                    class="h-4 w-4 rounded border-gray-300"
                    :disabled="attr.code === 'name' || attr.code === 'email'"
                  />
                  <button
                    v-if="attr.code !== 'name' && attr.code !== 'email'"
                    class="text-red-500 hover:text-red-700"
                    @click="removeAttribute(index)"
                  >
                    <span class="icon-delete"></span>
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Panel -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <Accordion>
          <template #header>
            <p class="text-base font-semibold text-gray-800 dark:text-white">基本信息</p>
          </template>
          <template #content>
            <div class="flex flex-col gap-4">
              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  表单标题
                  <span class="text-red-600">*</span>
                </label>
                <input
                  v-model="formData.title"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入表单标题"
                />
              </div>

              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  描述
                </label>
                <textarea
                  v-model="formData.description"
                  rows="3"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="输入表单描述"
                ></textarea>
              </div>

              <div>
                <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
                  提交按钮文本
                  <span class="text-red-600">*</span>
                </label>
                <input
                  v-model="formData.submit_button_label"
                  type="text"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                  placeholder="提交"
                />
              </div>
            </div>
          </template>
        </Accordion>
      </div>
    </div>

    <!-- Attribute Selector Modal -->
    <Modal v-if="showAttributeSelector" @close="showAttributeSelector = false">
      <template #header>
        <h3 class="text-lg font-bold text-gray-800 dark:text-white">选择字段</h3>
      </template>
      <template #content>
        <div class="flex flex-col gap-2">
          <div
            v-for="attr in availableAttributes"
            :key="attr.code"
            class="cursor-pointer rounded-lg border border-gray-200 p-3 hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-800"
            @click="addAttribute(attr)"
          >
            <p class="text-sm font-medium dark:text-white">{{ attr.name }}</p>
            <p class="text-xs text-gray-500">{{ attr.type }}</p>
          </div>
        </div>
      </template>
    </Modal>
  </div>
</template>

<script setup>
  import { ref, computed } from 'vue'
  import { useRouter } from 'vue-router'
  import Accordion from '@/components/Accordion.vue'
  import Modal from '@/components/Modal.vue'
  import { createWebForm } from '@/api/settings'

  const router = useRouter()
  const isProcessing = ref(false)
  const showAttributeSelector = ref(false)

  const formData = ref({
    title: '',
    description: '',
    submit_button_label: '提交',
    submit_success_action: 'message',
    submit_success_content: '',
    create_lead: true,
    background_color: '#F7F8F9',
    form_background_color: '#FFFFFF',
    form_title_color: '#263238',
    form_submit_button_color: '#0E90D9',
    attribute_label_color: '#546E7A',
    attributes: [
      { code: 'name', name: '姓名', type: 'text', is_required: true },
      { code: 'email', name: '邮箱', type: 'email', is_required: true },
    ],
  })

  const allAttributes = [
    { code: 'name', name: '姓名', type: 'text', is_required: true },
    { code: 'email', name: '邮箱', type: 'email', is_required: true },
    { code: 'phone', name: '电话', type: 'text', is_required: false },
    { code: 'company', name: '公司', type: 'text', is_required: false },
    { code: 'job_title', name: '职位', type: 'text', is_required: false },
    { code: 'message', name: '留言', type: 'textarea', is_required: false },
  ]

  const availableAttributes = computed(() => {
    return allAttributes.filter(attr => !formData.value.attributes.find(a => a.code === attr.code))
  })

  const addAttribute = attr => {
    formData.value.attributes.push({ ...attr })
    showAttributeSelector.value = false
  }

  const removeAttribute = index => {
    formData.value.attributes.splice(index, 1)
  }

  const handleSubmit = async () => {
    if (
      !formData.value.title ||
      !formData.value.submit_button_label ||
      !formData.value.submit_success_content
    ) {
      window.$toast.error('请填写所有必填字段')
      return
    }

    isProcessing.value = true
    try {
      await createWebForm(formData.value)
      window.$toast.success('创建成功')
      router.push('/settings/web-forms')
    } catch (error) {
      console.error('创建失败:', error)
      window.$toast.error(error.response?.data?.message || '创建失败')
    } finally {
      isProcessing.value = false
    }
  }
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 disabled:opacity-50;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 dark:border-gray-800 dark:bg-gray-900 dark:text-white dark:hover:bg-gray-800;
  }
</style>
