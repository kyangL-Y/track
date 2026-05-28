<template>
  <div class="flex flex-col gap-4">
    <div
      class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
    >
      <div class="flex flex-col gap-2">
        <div class="flex items-center gap-2 text-gray-500">
          <router-link to="/dashboard" class="hover:text-brandColor">总览</router-link>
          <span>/</span>
          <span class="text-gray-800 dark:text-white">发送通知</span>
        </div>
        <div class="text-xl font-bold dark:text-white">发送通知</div>
      </div>
    </div>

    <div
      class="rounded-lg border border-gray-200 bg-white p-6 dark:border-gray-800 dark:bg-gray-900"
    >
      <!-- 发送模式 -->
      <div class="mb-6 flex gap-4">
        <button
          class="rounded-md px-4 py-2 text-sm font-medium transition-colors"
          :class="
            mode === 'single'
              ? 'bg-brandColor text-white'
              : 'bg-gray-100 text-gray-600 hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-300'
          "
          @click="mode = 'single'"
        >
          单个发送
        </button>
        <button
          class="rounded-md px-4 py-2 text-sm font-medium transition-colors"
          :class="
            mode === 'batch'
              ? 'bg-brandColor text-white'
              : 'bg-gray-100 text-gray-600 hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-300'
          "
          @click="mode = 'batch'"
        >
          批量发送
        </button>
      </div>

      <div class="space-y-4">
        <!-- 用户ID -->
        <div v-if="mode === 'single'">
          <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
            用户ID
          </label>
          <input
            v-model.number="form.userId"
            type="number"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
            placeholder="输入目标用户ID"
          />
        </div>
        <div v-else>
          <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
            用户ID列表（逗号分隔）
          </label>
          <input
            v-model="batchUserIdsStr"
            type="text"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
            placeholder="例: 1,2,3,5"
          />
        </div>

        <!-- 类型 -->
        <div>
          <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
            通知类型
          </label>
          <select
            v-model="form.type"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
          >
            <option value="SYSTEM">系统通知</option>
            <option value="ANNOUNCEMENT">公告</option>
            <option value="TASK">任务</option>
            <option value="PROJECT">项目</option>
          </select>
        </div>

        <!-- 标题 -->
        <div>
          <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
            标题
          </label>
          <input
            v-model="form.title"
            type="text"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
            placeholder="通知标题"
          />
        </div>

        <!-- 内容 -->
        <div>
          <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
            内容
          </label>
          <textarea
            v-model="form.content"
            rows="4"
            class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
            placeholder="通知内容"
          ></textarea>
        </div>

        <div class="flex justify-end pt-2">
          <button
            class="rounded-md bg-brandColor px-6 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:opacity-50"
            :disabled="sending"
            @click="handleSend"
          >
            {{ sending ? '发送中...' : '发送' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref } from 'vue'
  import { adminNotificationApi } from '@/api/adminNotifications'

  const mode = ref('single')
  const sending = ref(false)
  const batchUserIdsStr = ref('')

  const form = ref({
    userId: null,
    type: 'SYSTEM',
    title: '',
    content: '',
  })

  const handleSend = async () => {
    if (mode.value === 'single') {
      if (!form.value.userId) return window.$toast?.error('请输入用户ID')
    } else {
      if (!batchUserIdsStr.value.trim()) return window.$toast?.error('请输入用户ID列表')
    }
    if (!form.value.title.trim()) return window.$toast?.error('请输入标题')

    sending.value = true
    try {
      if (mode.value === 'single') {
        await adminNotificationApi.send({
          userId: form.value.userId,
          type: form.value.type,
          title: form.value.title,
          content: form.value.content,
        })
      } else {
        const userIds = batchUserIdsStr.value
          .split(',')
          .map(s => Number(s.trim()))
          .filter(Boolean)
        await adminNotificationApi.batchSend({
          userIds,
          type: form.value.type,
          title: form.value.title,
          content: form.value.content,
        })
      }
      window.$toast?.success('发送成功')
      form.value = { userId: null, type: 'SYSTEM', title: '', content: '' }
      batchUserIdsStr.value = ''
    } catch (e) {
      window.$toast?.error('发送失败')
    } finally {
      sending.value = false
    }
  }
</script>
