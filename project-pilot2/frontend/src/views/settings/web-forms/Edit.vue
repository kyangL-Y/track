<template>
  <div class="flex flex-col gap-4">
    <!-- 页面头部 -->
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <!-- 面包屑导航 -->
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-gray-700 dark:hover:text-gray-300">
            总览
          </router-link>
          <span>/</span>
          <router-link
            to="/settings/web-forms"
            class="hover:text-gray-700 dark:hover:text-gray-300"
          >
            Web 表单
          </router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑 Web 表单</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <!-- 嵌入代码按钮 -->
        <button type="button" class="secondary-button" @click="showEmbedModal = true">
          嵌入代码
        </button>

        <!-- 预览按钮 -->
        <a
          :href="'/web-forms/preview/' + formData.form_id"
          target="_blank"
          class="secondary-button"
        >
          预览
        </a>

        <!-- 保存按钮 -->
        <button type="button" class="primary-button" :disabled="saving" @click="saveForm">
          {{ saving ? '保存中...' : '保存表单' }}
        </button>
      </div>
    </div>

    <!-- 主要内容区域 -->
    <div class="flex gap-2.5 max-xl:flex-wrap">
      <!-- 左侧：表单配置 -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <!-- 提交成功操作 -->
          <div class="mb-4">
            <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
              提交成功后操作
              <span class="text-red-500">*</span>
            </label>
            <div class="flex">
              <select
                v-model="formData.submit_success_action"
                class="w-1/4 rounded-r-none border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
              >
                <option value="message">显示自定义消息</option>
                <option value="redirect">跳转到 URL</option>
              </select>
              <input
                v-model="formData.submit_success_content"
                type="text"
                :placeholder="submitSuccessPlaceholder"
                class="flex-1 rounded-l-none border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
              />
            </div>
          </div>

          <!-- 自动创建线索 -->
          <div class="mb-4">
            <label
              class="mb-2 flex items-center gap-2 text-sm font-medium text-gray-800 dark:text-white"
            >
              自动创建线索
              <span class="text-red-500">*</span>
            </label>
            <label class="flex items-center gap-2">
              <input v-model="formData.create_lead" type="checkbox" class="peer hidden" />
              <span
                class="icon-checkbox-outline peer-checked:icon-checkbox-select cursor-pointer rounded-md text-2xl text-gray-600 peer-checked:text-brandColor dark:text-gray-300"
              ></span>
              <span class="text-sm text-gray-600 dark:text-gray-300">提交表单时自动创建线索</span>
            </label>
          </div>

          <!-- 自定义表单样式 -->
          <div class="mb-4">
            <p class="mb-2 text-base font-semibold text-gray-800 dark:text-white">自定义表单样式</p>
            <p class="mb-4 text-sm text-gray-600 dark:text-gray-300">自定义表单的颜色和外观</p>

            <!-- 颜色选择器 -->
            <div class="space-y-4">
              <!-- 背景颜色 -->
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                  背景颜色
                </label>
                <div class="flex">
                  <input
                    v-model="formData.background_color"
                    type="text"
                    class="flex-1 rounded-r-none border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                  />
                  <input
                    v-model="formData.background_color"
                    type="color"
                    class="h-10 w-12 rounded-l-none border border-gray-200 p-1 dark:border-gray-800 dark:bg-gray-900"
                  />
                </div>
              </div>

              <!-- 表单背景颜色 -->
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                  表单背景颜色
                </label>
                <div class="flex">
                  <input
                    v-model="formData.form_background_color"
                    type="text"
                    class="flex-1 rounded-r-none border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                  />
                  <input
                    v-model="formData.form_background_color"
                    type="color"
                    class="h-10 w-12 rounded-l-none border border-gray-200 p-1 dark:border-gray-800 dark:bg-gray-900"
                  />
                </div>
              </div>

              <!-- 表单标题颜色 -->
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                  表单标题颜色
                </label>
                <div class="flex">
                  <input
                    v-model="formData.form_title_color"
                    type="text"
                    class="flex-1 rounded-r-none border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                  />
                  <input
                    v-model="formData.form_title_color"
                    type="color"
                    class="h-10 w-12 rounded-l-none border border-gray-200 p-1 dark:border-gray-800 dark:bg-gray-900"
                  />
                </div>
              </div>

              <!-- 提交按钮颜色 -->
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                  提交按钮颜色
                </label>
                <div class="flex">
                  <input
                    v-model="formData.form_submit_button_color"
                    type="text"
                    class="flex-1 rounded-r-none border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                  />
                  <input
                    v-model="formData.form_submit_button_color"
                    type="color"
                    class="h-10 w-12 rounded-l-none border border-gray-200 p-1 dark:border-gray-800 dark:bg-gray-900"
                  />
                </div>
              </div>

              <!-- 属性标签颜色 -->
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                  属性标签颜色
                </label>
                <div class="flex">
                  <input
                    v-model="formData.attribute_label_color"
                    type="text"
                    class="flex-1 rounded-r-none border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                  />
                  <input
                    v-model="formData.attribute_label_color"
                    type="color"
                    class="h-10 w-12 rounded-l-none border border-gray-200 p-1 dark:border-gray-800 dark:bg-gray-900"
                  />
                </div>
              </div>
            </div>
          </div>

          <!-- 表单字段管理 -->
          <div class="mb-4">
            <p class="mb-2 text-base font-semibold text-gray-800 dark:text-white">表单字段</p>
            <p class="mb-4 text-sm text-gray-600 dark:text-gray-300">添加和管理表单字段</p>

            <!-- 添加字段按钮 -->
            <Dropdown class="mb-4">
              <template #toggle>
                <button type="button" class="primary-button">添加字段</button>
              </template>
              <template #menu>
                <div class="max-h-80 overflow-y-auto">
                  <template v-if="formData.create_lead">
                    <div class="m-2 text-lg font-bold">线索字段</div>
                    <div
                      v-for="attr in availableAttributes.leads"
                      :key="attr.id"
                      class="cursor-pointer px-4 py-2 text-sm hover:bg-gray-100 dark:hover:bg-gray-950"
                      @click="addAttribute(attr)"
                    >
                      {{ attr.name }}
                    </div>
                  </template>
                  <template v-else>
                    <div class="m-2 text-lg font-bold">客户字段</div>
                    <div
                      v-for="attr in availableAttributes.persons"
                      :key="attr.id"
                      class="cursor-pointer px-4 py-2 text-sm hover:bg-gray-100 dark:hover:bg-gray-950"
                      @click="addAttribute(attr)"
                    >
                      {{ attr.name }}
                    </div>
                  </template>
                </div>
              </template>
            </Dropdown>

            <!-- 已添加的字段列表 -->
            <div class="space-y-2">
              <div
                v-for="(attr, index) in formData.attributes"
                :key="attr.id"
                class="rounded-lg border border-gray-200 p-4 hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950"
              >
                <div class="grid grid-cols-[auto_1fr_1fr_auto_auto] items-center gap-4">
                  <!-- 拖拽图标 -->
                  <i class="icon-move cursor-grab text-2xl text-gray-600 dark:text-gray-300"></i>

                  <!-- 字段名称 -->
                  <div>
                    <label class="mb-1 block text-sm font-medium text-gray-800 dark:text-white">
                      {{ attr.name }} ({{ attr.entity_type }})
                    </label>
                    <input
                      v-model="attr.label"
                      type="text"
                      placeholder="字段标签"
                      class="w-full rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                    />
                  </div>

                  <!-- 占位符 -->
                  <div>
                    <input
                      v-model="attr.placeholder"
                      type="text"
                      :placeholder="getPlaceholder(attr)"
                      class="w-full rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
                    />
                  </div>

                  <!-- 必填 -->
                  <div>
                    <label class="flex items-center gap-2">
                      <input
                        v-model="attr.is_required"
                        type="checkbox"
                        :disabled="['name', 'emails'].includes(attr.code)"
                        class="peer hidden"
                      />
                      <span
                        class="icon-checkbox-outline peer-checked:icon-checkbox-select cursor-pointer rounded-md text-2xl text-gray-600 peer-checked:text-brandColor dark:text-gray-300"
                        :class="{ 'opacity-50': ['name', 'emails'].includes(attr.code) }"
                      ></span>
                    </label>
                  </div>

                  <!-- 删除按钮 -->
                  <div>
                    <i
                      v-if="!['name', 'emails'].includes(attr.code)"
                      class="icon-delete cursor-pointer text-2xl text-red-500 hover:text-red-700"
                      @click="removeAttribute(index)"
                    ></i>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：基本信息 -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <Accordion>
          <template #header>
            <div class="flex items-center justify-between">
              <p class="p-2.5 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>
            </div>
          </template>
          <template #content>
            <!-- 标题 -->
            <div class="mb-4">
              <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                标题
                <span class="text-red-500">*</span>
              </label>
              <input
                v-model="formData.title"
                type="text"
                placeholder="输入表单标题"
                class="w-full rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
              />
            </div>

            <!-- 描述 -->
            <div class="mb-4">
              <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                描述
              </label>
              <textarea
                v-model="formData.description"
                placeholder="输入表单描述"
                rows="3"
                class="w-full rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
              ></textarea>
            </div>

            <!-- 提交按钮文本 -->
            <div>
              <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
                提交按钮文本
                <span class="text-red-500">*</span>
              </label>
              <input
                v-model="formData.submit_button_label"
                type="text"
                placeholder="提交"
                class="w-full rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
              />
            </div>
          </template>
        </Accordion>
      </div>
    </div>

    <!-- 嵌入代码模态框 -->
    <Modal v-if="showEmbedModal" @close="showEmbedModal = false">
      <template #header>
        <p class="text-lg font-bold text-gray-800 dark:text-white">嵌入代码</p>
      </template>
      <template #content>
        <!-- 公开 URL -->
        <div class="mb-4">
          <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
            公开 URL
          </label>
          <div class="flex items-center gap-2">
            <input
              type="text"
              :value="publicUrl"
              readonly
              class="flex-1 rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
            />
            <button
              type="button"
              class="text-sm text-brandColor hover:underline"
              @click="copyToClipboard(publicUrl)"
            >
              复制
            </button>
          </div>
        </div>

        <!-- 嵌入代码 -->
        <div>
          <label class="mb-2 block text-sm font-medium text-gray-800 dark:text-white">
            嵌入代码
          </label>
          <div class="flex items-center gap-2">
            <input
              type="text"
              :value="embedCode"
              readonly
              class="flex-1 rounded border border-gray-200 px-2.5 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
            />
            <button
              type="button"
              class="text-sm text-brandColor hover:underline"
              @click="copyToClipboard(embedCode)"
            >
              复制
            </button>
          </div>
        </div>
      </template>
    </Modal>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import Accordion from '@/components/Accordion.vue'
  import Dropdown from '@/components/Dropdown.vue'
  import Modal from '@/components/Modal.vue'
  import { getWebForm, updateWebForm } from '@/api/settings'

  const route = useRoute()
  const router = useRouter()

  const formId = route.params.id
  const saving = ref(false)
  const showEmbedModal = ref(false)

  // 表单数据
  const formData = ref({
    id: null,
    form_id: '',
    title: '',
    description: '',
    submit_button_label: '提交',
    submit_success_action: 'message',
    submit_success_content: '感谢您的提交！',
    create_lead: true,
    background_color: '#f3f4f6',
    form_background_color: '#ffffff',
    form_title_color: '#1f2937',
    form_submit_button_color: '#3b82f6',
    attribute_label_color: '#374151',
    attributes: [],
  })

  // 可用属性
  const availableAttributes = ref({
    leads: [
      { id: 1, name: '标题', code: 'title', entity_type: 'leads', type: 'text' },
      { id: 2, name: '价值', code: 'lead_value', entity_type: 'leads', type: 'number' },
      { id: 3, name: '来源', code: 'lead_source_id', entity_type: 'leads', type: 'select' },
      { id: 4, name: '类型', code: 'lead_type_id', entity_type: 'leads', type: 'select' },
    ],
    persons: [
      { id: 5, name: '姓名', code: 'name', entity_type: 'persons', type: 'text' },
      { id: 6, name: '邮箱', code: 'emails', entity_type: 'persons', type: 'email' },
      { id: 7, name: '电话', code: 'contact_numbers', entity_type: 'persons', type: 'text' },
      { id: 8, name: '职位', code: 'job_title', entity_type: 'persons', type: 'text' },
    ],
  })

  // 计算属性
  const submitSuccessPlaceholder = computed(() => {
    return formData.value.submit_success_action === 'message'
      ? '输入要显示的消息'
      : '输入要跳转的 URL'
  })

  const publicUrl = computed(() => {
    return `${window.location.origin}/web-forms/preview/${formData.value.form_id}`
  })

  const embedCode = computed(() => {
    const scriptEnd = '<' + '/script>'
    return `<script src="${window.location.origin}/web-forms/js/${formData.value.form_id}">${scriptEnd}`
  })

  // 加载表单数据
  const loadForm = async () => {
    try {
      const response = await getWebForm(formId)
      Object.assign(formData.value, response)
    } catch (error) {
      console.error('加载表单失败:', error)
      window.$toast.error(error.response?.data?.message || '加载表单失败')
    }
  }

  // 保存表单
  const saveForm = async () => {
    if (!formData.value.title) {
      window.$toast.error('请输入表单标题')
      return
    }

    if (!formData.value.submit_button_label) {
      window.$toast.error('请输入提交按钮文本')
      return
    }

    saving.value = true
    try {
      await updateWebForm(formId, formData.value)
      window.$toast.success('保存成功')
      router.push('/settings/web-forms')
    } catch (error) {
      console.error('保存失败:', error)
      window.$toast.error(error.response?.data?.message || '保存失败')
    } finally {
      saving.value = false
    }
  }

  // 添加属性
  const addAttribute = attr => {
    const newAttr = {
      id: 'attr_' + Date.now(),
      name: attr.name,
      code: attr.code,
      entity_type: attr.entity_type,
      label: attr.name,
      placeholder: '',
      is_required: false,
      type: attr.type,
    }
    formData.value.attributes.push(newAttr)
  }

  // 移除属性
  const removeAttribute = index => {
    formData.value.attributes.splice(index, 1)
  }

  // 获取占位符
  const getPlaceholder = attr => {
    if (
      ['select', 'multiselect', 'checkbox', 'boolean', 'lookup', 'datetime', 'date'].includes(
        attr.type
      )
    ) {
      return '选择值'
    } else if (attr.type === 'file') {
      return '选择文件'
    } else if (attr.type === 'image') {
      return '选择图片'
    } else {
      return '输入值'
    }
  }

  // 复制到剪贴板
  const copyToClipboard = text => {
    navigator.clipboard
      .writeText(text)
      .then(() => {
        window.$toast.success('已复制到剪贴板')
      })
      .catch(() => {
        window.$toast.error('复制失败')
      })
  }

  onMounted(() => {
    loadForm()
  })
</script>

<style scoped>
  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700;
  }

  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
