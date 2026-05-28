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
          <router-link to="/workflows" class="hover:text-brandColor">工作流</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">创建工作流</span>
        </div>
        <div class="text-xl font-bold dark:text-white">创建工作流</div>
      </div>
      <div class="flex items-center gap-x-2.5">
        <button class="primary-button" :disabled="saving" @click="handleSubmit">
          {{ saving ? '保存中...' : '保存' }}
        </button>
      </div>
    </div>

    <!-- Form -->
    <div class="flex gap-2.5 max-xl:flex-wrap">
      <div class="flex flex-1 flex-col gap-4 max-xl:flex-auto">
        <!-- 基本信息 -->
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">基本信息</p>
          <div class="grid gap-4">
            <div class="flex flex-col gap-1.5">
              <label class="text-xs font-medium text-gray-800 dark:text-white">
                名称
                <span class="text-red-600">*</span>
              </label>
              <input
                v-model="formData.name"
                type="text"
                placeholder="给工作流起个名字"
                class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              />
            </div>
            <div class="flex flex-col gap-1.5">
              <label class="text-xs font-medium text-gray-800 dark:text-white">描述</label>
              <input
                v-model="formData.description"
                type="text"
                placeholder="简单描述这个工作流的用途"
                class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              />
            </div>
          </div>
        </div>

        <!-- 自动化规则 -->
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-4 text-base font-semibold text-gray-800 dark:text-white">自动化规则</p>
          <NaturalLanguageRuleBuilder v-model="ruleData" />
        </div>

        <!-- 高级模式 -->
        <div
          class="rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900"
        >
          <button
            class="flex w-full items-center justify-between p-4 text-sm text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200"
            @click="showAdvanced = !showAdvanced"
          >
            <span>高级模式（可视化编辑器）</span>
            <span :class="showAdvanced ? 'rotate-180' : ''" class="transition-transform">▼</span>
          </button>
          <div v-if="showAdvanced" class="border-t border-gray-200 p-4 dark:border-gray-800">
            <p class="text-sm text-gray-500 dark:text-gray-400">
              可视化编辑器可在编辑页面中使用。请先保存工作流，然后在编辑页面切换到高级模式。
            </p>
          </div>
        </div>
      </div>

      <!-- 右侧说明 -->
      <div class="w-[360px] max-xl:w-full">
        <div
          class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <p class="mb-3 text-base font-semibold text-gray-800 dark:text-white">使用说明</p>
          <div class="space-y-3 text-sm text-gray-600 dark:text-gray-400">
            <div>
              <p class="mb-1 font-medium text-gray-700 dark:text-gray-300">触发事件</p>
              <p>选择什么情况下触发这个工作流，比如"新建线索"、"更新报价"等。</p>
            </div>
            <div>
              <p class="mb-1 font-medium text-gray-700 dark:text-gray-300">条件</p>
              <p>可选。只有满足条件时才执行动作。不设条件则每次触发都执行。</p>
            </div>
            <div>
              <p class="mb-1 font-medium text-gray-700 dark:text-gray-300">动作</p>
              <p>触发后要做什么：发通知、发邮件、更新字段、创建任务等。</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import NaturalLanguageRuleBuilder from '@/components/workflow/NaturalLanguageRuleBuilder.vue'
  import { createWorkflow } from '@/api/workflow'

  const router = useRouter()
  const route = useRoute()

  const saving = ref(false)
  const showAdvanced = ref(false)

  const formData = ref({ name: '', description: '' })
  const ruleData = ref({
    entityType: '',
    event: '',
    conditionType: 'and',
    conditions: [],
    actions: [],
  })

  onMounted(() => {
    if (route.query.template) {
      try {
        const tpl = JSON.parse(route.query.template)
        if (tpl.name) formData.value.name = tpl.name
        if (tpl.description) formData.value.description = tpl.description
        ruleData.value = {
          entityType: tpl.entityType || '',
          event: tpl.event || '',
          conditionType: tpl.conditionType || 'and',
          conditions: tpl.conditions || [],
          actions: tpl.actions || [],
        }
      } catch (e) {
        console.error('解析模板数据失败:', e)
      }
    }
  })

  async function handleSubmit() {
    if (!formData.value.name) {
      window.$toast?.error('请输入工作流名称')
      return
    }
    if (!ruleData.value.event) {
      window.$toast?.error('请选择触发事件')
      return
    }
    if (!ruleData.value.actions.length) {
      window.$toast?.error('请添加至少一个动作')
      return
    }

    saving.value = true
    try {
      await createWorkflow({
        ...formData.value,
        ...ruleData.value,
        status: 1,
      })
      window.$toast?.success('创建成功')
      router.push('/workflows')
    } catch (e) {
      window.$toast?.error('创建失败')
    } finally {
      saving.value = false
    }
  }
</script>
