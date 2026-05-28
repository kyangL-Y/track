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
          <router-link to="/settings/workflows" class="hover:text-brandColor">工作流</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">编辑工作流</span>
        </div>

        <div class="text-xl font-bold dark:text-white">编辑工作流</div>
      </div>

      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" @click="handleSubmit">保存</button>
      </div>
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="flex items-center justify-center py-12">
      <div class="text-gray-500">加载中..</div>
    </div>

    <!-- Form Content -->
    <div v-else class="flex gap-2.5 max-xl:flex-wrap">
      <!-- Left Column -->
      <div class="flex flex-1 flex-col gap-2 max-xl:flex-auto">
        <!-- Basic Info -->
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>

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
              placeholder="输入工作流名称"
            />
          </div>

          <!-- Description -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              描述
            </label>
            <textarea
              v-model="formData.description"
              rows="3"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              placeholder="输入工作流描述"
            ></textarea>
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
              @change="updateEvents"
            >
              <option value="">选择实体类型</option>
              <option value="leads">线索</option>
              <option value="persons">联系人</option>
              <option value="activities">活动</option>
              <option value="quotes">报价</option>
            </select>
          </div>

          <!-- Event -->
          <div class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              触发事件
              <span class="text-red-600">*</span>
            </label>
            <select
              v-model="formData.event"
              :disabled="!formData.entityType"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            >
              <option value="">选择触发事件</option>
              <option v-for="event in availableEvents" :key="event.value" :value="event.value">
                {{ event.label }}
              </option>
            </select>
          </div>
        </div>

        <!-- Conditions -->
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="mb-4 flex items-center justify-between">
            <p class="text-base font-semibold text-gray-800 dark:text-white">条件</p>
            <button class="secondary-button text-sm" @click="addCondition">添加条件</button>
          </div>

          <!-- Condition Type -->
          <div v-if="formData.conditions.length > 0" class="mb-4">
            <label class="mb-1.5 block text-xs font-medium text-gray-800 dark:text-white">
              条件类型
            </label>
            <select
              v-model="formData.conditionType"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
            >
              <option value="and">全部满足 (AND)</option>
              <option value="or">任一满足 (OR)</option>
            </select>
          </div>

          <!-- Conditions List -->
          <div
            v-for="(condition, index) in formData.conditions"
            :key="index"
            class="mb-4 rounded-md border border-gray-200 p-3 dark:border-gray-700"
          >
            <div class="mb-2 flex items-center justify-between">
              <span class="text-sm font-medium text-gray-700 dark:text-gray-300">
                条件 {{ index + 1 }}
              </span>
              <button class="text-red-600 hover:text-red-800" @click="removeCondition(index)">
                <span class="icon-delete text-xl"></span>
              </button>
            </div>

            <div class="grid grid-cols-3 gap-2">
              <div>
                <input
                  v-model="condition.field"
                  type="text"
                  placeholder="字段"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                />
              </div>
              <div>
                <select
                  v-model="condition.operator"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                >
                  <option value="equals">等于</option>
                  <option value="not_equals">不等于</option>
                  <option value="contains">包含</option>
                  <option value="not_contains">不包含</option>
                  <option value="greater_than">大于</option>
                  <option value="less_than">小于</option>
                </select>
              </div>
              <div>
                <input
                  v-model="condition.value"
                  type="text"
                  placeholder="值"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
                />
              </div>
            </div>
          </div>

          <p v-if="formData.conditions.length === 0" class="text-sm text-gray-500">
            暂无条件，工作流将在事件触发时立即执行
          </p>
        </div>

        <!-- Actions -->
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="mb-4 flex items-center justify-between">
            <p class="text-base font-semibold text-gray-800 dark:text-white">动作</p>
            <button class="secondary-button text-sm" @click="addAction">添加动作</button>
          </div>

          <!-- Actions List -->
          <div
            v-for="(action, index) in formData.actions"
            :key="index"
            class="mb-4 rounded-md border border-gray-200 p-3 dark:border-gray-700"
          >
            <div class="mb-2 flex items-center justify-between">
              <span class="text-sm font-medium text-gray-700 dark:text-gray-300">
                动作 {{ index + 1 }}
              </span>
              <button class="text-red-600 hover:text-red-800" @click="removeAction(index)">
                <span class="icon-delete text-xl"></span>
              </button>
            </div>

            <div class="mb-2">
              <select
                v-model="action.type"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              >
                <option value="">选择动作类型</option>
                <option value="send_email">发送邮件</option>
                <option value="update_field">更新字段</option>
                <option value="create_activity">创建活动</option>
                <option value="send_webhook">发送Webhook</option>
                <option value="assign_to_user">分配给用户</option>
              </select>
            </div>

            <div v-if="action.type === 'send_email'" class="space-y-2">
              <input
                v-model="action.config.to"
                type="email"
                placeholder="收件人邮箱"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
              <input
                v-model="action.config.subject"
                type="text"
                placeholder="邮件主题"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
            </div>

            <div v-if="action.type === 'update_field'" class="grid grid-cols-2 gap-2">
              <input
                v-model="action.config.field"
                type="text"
                placeholder="字段名"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
              <input
                v-model="action.config.value"
                type="text"
                placeholder="新值"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
            </div>

            <div v-if="action.type === 'send_webhook'" class="space-y-2">
              <input
                v-model="action.config.url"
                type="url"
                placeholder="Webhook URL"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
            </div>

            <div v-if="action.type === 'assign_to_user'" class="space-y-2">
              <input
                v-model="action.config.userId"
                type="text"
                placeholder="用户 ID"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-white"
              />
            </div>
          </div>

          <p v-if="formData.actions.length === 0" class="text-sm text-gray-500">
            暂无动作，请添加至少一个动作
          </p>
        </div>
      </div>

      <!-- Right Column -->
      <div class="flex w-[360px] max-w-full flex-col gap-2 max-sm:w-full">
        <div
          class="box-shadow rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">工作流说明</p>
          <div class="space-y-3 text-sm text-gray-600 dark:text-gray-400">
            <p>工作流允许您自动化业务流程。</p>
            <p>
              <strong>触发事件:</strong>
              选择何时触发工作流
            </p>
            <p>
              <strong>条件:</strong>
              设置触发条件（可选）
            </p>
            <p>
              <strong>动作:</strong>
              定义要执行的操作
            </p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import { getWorkflow, updateWorkflow } from '@/api/workflow'

  const router = useRouter()
  const route = useRoute()

  const loading = ref(true)
  const workflowId = route.params.id

  const formData = ref({
    name: '',
    description: '',
    entityType: '',
    event: '',
    conditionType: 'and',
    conditions: [],
    actions: [],
  })

  const entityEvents = {
    leads: [
      { value: 'lead.create.after', label: '创建后' },
      { value: 'lead.update.after', label: '更新后' },
      { value: 'lead.delete.before', label: '删除前' },
    ],
    persons: [
      { value: 'contacts.person.create.after', label: '创建后' },
      { value: 'contacts.person.update.after', label: '更新后' },
      { value: 'contacts.person.delete.before', label: '删除前' },
    ],
    activities: [
      { value: 'activity.create.after', label: '创建后' },
      { value: 'activity.update.after', label: '更新后' },
      { value: 'activity.delete.before', label: '删除前' },
    ],
    quotes: [
      { value: 'quote.create.after', label: '创建后' },
      { value: 'quote.update.after', label: '更新后' },
      { value: 'quote.delete.before', label: '删除前' },
    ],
  }

  const availableEvents = computed(() => {
    return formData.value.entityType ? entityEvents[formData.value.entityType] || [] : []
  })

  const loadWorkflow = async () => {
    loading.value = true
    try {
      const data = await getWorkflow(workflowId)

      formData.value = {
        name: data.name,
        description: data.description || '',
        entityType: data.entity_type,
        event: data.event,
        conditionType: data.condition_type,
        conditions: data.conditions || [],
        actions: data.actions || [],
      }
    } catch (error) {
      console.error('加载失败:', error)
      window.$toast.error(error.response?.data?.message || '加载工作流失败')
    } finally {
      loading.value = false
    }
  }

  const updateEvents = () => {
    formData.value.event = ''
  }

  const addCondition = () => {
    formData.value.conditions.push({
      field: '',
      operator: 'equals',
      value: '',
    })
  }

  const removeCondition = index => {
    formData.value.conditions.splice(index, 1)
  }

  const addAction = () => {
    formData.value.actions.push({
      type: '',
      config: {},
    })
  }

  const removeAction = index => {
    formData.value.actions.splice(index, 1)
  }

  const handleSubmit = async () => {
    // 验证必填字段
    if (!formData.value.name || !formData.value.entityType || !formData.value.event) {
      window.$toast.error('请填写所有必填字段')
      return
    }

    if (formData.value.actions.length === 0) {
      window.$toast.error('请至少添加一个动作')
      return
    }

    try {
      await updateWorkflow(workflowId, formData.value)
      window.$toast.success('工作流更新成功')
      router.push('/settings/workflows')
    } catch (error) {
      console.error('更新失败:', error)
      window.$toast.error(error.response?.data?.message || '更新失败')
    }
  }

  onMounted(() => {
    loadWorkflow()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md border border-gray-300 bg-white px-2 py-1 text-sm font-semibold text-gray-700 shadow-sm hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700;
  }

  .box-shadow {
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
  }
</style>
