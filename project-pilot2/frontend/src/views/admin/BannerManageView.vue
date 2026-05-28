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
          <span class="text-gray-800 dark:text-white">横幅管理</span>
        </div>
        <div class="text-xl font-bold dark:text-white">横幅管理</div>
      </div>
      <button class="primary-button" @click="openCreate">新建横幅</button>
    </div>

    <!-- 搜索 -->
    <div class="flex gap-2">
      <input
        v-model="keyword"
        type="text"
        class="flex-1 rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
        placeholder="搜索横幅标题..."
        @keyup.enter="loadList"
      />
      <button
        class="rounded-md bg-gray-100 px-4 py-2 text-sm hover:bg-gray-200 dark:bg-gray-700 dark:hover:bg-gray-600 dark:text-gray-200"
        @click="loadList"
      >
        搜索
      </button>
    </div>

    <!-- 列表 -->
    <div v-if="loading" class="py-12 text-center text-gray-400">加载中...</div>
    <div
      v-else-if="list.length === 0"
      class="rounded-lg border border-gray-200 bg-white p-12 text-center dark:border-gray-800 dark:bg-gray-900"
    >
      <div class="text-gray-400">暂无横幅</div>
    </div>
    <div v-else class="grid gap-3">
      <div
        v-for="item in list"
        :key="item.id"
        class="flex items-center justify-between rounded-lg border border-gray-200 bg-white p-4 transition-all hover:shadow-md dark:border-gray-800 dark:bg-gray-900"
      >
        <div class="flex-1">
          <div class="mb-1 flex items-center gap-2">
            <span class="font-medium text-gray-800 dark:text-white">
              {{ item.title || '(无标题)' }}
            </span>
            <span class="rounded-full px-2 py-0.5 text-xs" :class="statusClass(item.status)">
              {{ statusLabel(item.status) }}
            </span>
            <span class="rounded-full px-2 py-0.5 text-xs" :class="levelClass(item.level)">
              {{ item.level }}
            </span>
            <span v-if="item.closable" class="text-xs text-gray-400">可关闭</span>
          </div>
          <div class="text-sm text-gray-500 dark:text-gray-400">
            <span>{{ item.message?.slice(0, 80) }}</span>
            <span v-if="item.startAt" class="ml-3">
              {{ item.startAt }} ~ {{ item.endAt || '永久' }}
            </span>
          </div>
        </div>
        <div class="flex items-center gap-2">
          <button
            v-if="item.status === 0"
            class="rounded-md px-2.5 py-1.5 text-xs text-green-600 hover:bg-green-50 dark:hover:bg-green-900/20"
            @click="publish(item)"
          >
            发布
          </button>
          <button
            v-if="item.status === 1"
            class="rounded-md px-2.5 py-1.5 text-xs text-amber-600 hover:bg-amber-50 dark:hover:bg-amber-900/20"
            @click="offline(item)"
          >
            下线
          </button>
          <button
            class="rounded-md px-2.5 py-1.5 text-xs text-brandColor hover:bg-blue-50 dark:hover:bg-blue-900/20"
            @click="openEdit(item)"
          >
            编辑
          </button>
          <button
            class="rounded-md px-2.5 py-1.5 text-xs text-red-500 hover:bg-red-50 dark:hover:bg-red-900/20"
            @click="remove(item)"
          >
            删除
          </button>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div v-if="total > pageSize" class="flex justify-center gap-2 py-2">
      <button
        class="rounded-md border px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700 dark:text-gray-300"
        :disabled="page <= 1"
        @click="(page--, loadList())"
      >
        上一页
      </button>
      <span class="px-2 py-1 text-sm text-gray-500">
        {{ page }} / {{ Math.ceil(total / pageSize) }}
      </span>
      <button
        class="rounded-md border px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700 dark:text-gray-300"
        :disabled="page >= Math.ceil(total / pageSize)"
        @click="(page++, loadList())"
      >
        下一页
      </button>
    </div>

    <!-- 编辑/新建弹窗 -->
    <div
      v-if="showDialog"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/50"
      @click.self="showDialog = false"
    >
      <div class="w-full max-w-lg rounded-lg bg-white p-6 shadow-xl dark:bg-gray-900">
        <h3 class="mb-4 text-lg font-semibold dark:text-white">
          {{ editingId ? '编辑横幅' : '新建横幅' }}
        </h3>
        <div class="space-y-3">
          <div>
            <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
              标题
            </label>
            <input
              v-model="form.title"
              type="text"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
            />
          </div>
          <div>
            <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
              消息内容
            </label>
            <textarea
              v-model="form.message"
              rows="3"
              class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
            ></textarea>
          </div>
          <div class="grid grid-cols-3 gap-3">
            <div>
              <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
                级别
              </label>
              <select
                v-model="form.level"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
              >
                <option value="INFO">INFO</option>
                <option value="WARNING">WARNING</option>
                <option value="ERROR">ERROR</option>
                <option value="SUCCESS">SUCCESS</option>
              </select>
            </div>
            <div>
              <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
                优先级
              </label>
              <input
                v-model.number="form.priority"
                type="number"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
              />
            </div>
            <div>
              <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
                可关闭
              </label>
              <select
                v-model="form.closable"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
              >
                <option :value="true">是</option>
                <option :value="false">否</option>
              </select>
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
                受众类型
              </label>
              <select
                v-model="form.audienceType"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
              >
                <option value="ALL">全部用户</option>
                <option value="USER_IDS">指定用户</option>
              </select>
            </div>
            <div v-if="form.audienceType === 'USER_IDS'">
              <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
                用户ID
              </label>
              <input
                v-model="userIdsStr"
                type="text"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
                placeholder="1,2,3"
              />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
                开始时间
              </label>
              <input
                v-model="form.startAt"
                type="datetime-local"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
              />
            </div>
            <div>
              <label class="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300">
                结束时间
              </label>
              <input
                v-model="form.endAt"
                type="datetime-local"
                class="w-full rounded-md border border-gray-300 px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-800 dark:text-white"
              />
            </div>
          </div>
        </div>
        <div class="mt-4 flex justify-end gap-2">
          <button
            class="rounded-md border px-4 py-2 text-sm dark:border-gray-600 dark:text-gray-300"
            @click="showDialog = false"
          >
            取消
          </button>
          <button
            class="rounded-md bg-brandColor px-4 py-2 text-sm text-white hover:bg-blue-700 disabled:opacity-50"
            :disabled="saving"
            @click="handleSave"
          >
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, onMounted } from 'vue'
  import { adminBannerApi } from '@/api/banners'

  const list = ref([])
  const loading = ref(false)
  const page = ref(1)
  const pageSize = 10
  const total = ref(0)
  const keyword = ref('')

  const showDialog = ref(false)
  const editingId = ref(null)
  const saving = ref(false)
  const userIdsStr = ref('')

  const defaultForm = () => ({
    title: '',
    message: '',
    level: 'INFO',
    position: 'TOP',
    audienceType: 'ALL',
    audienceConfig: null,
    startAt: '',
    endAt: '',
    priority: 0,
    closable: true,
  })
  const form = ref(defaultForm())

  const statusLabel = s => ({ 0: '草稿', 1: '已发布', 2: '已下线' })[s] ?? '未知'
  const statusClass = s =>
    ({
      0: 'bg-gray-100 text-gray-500 dark:bg-gray-800 dark:text-gray-400',
      1: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400',
      2: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-400',
    })[s] ?? ''
  const levelClass = l =>
    ({
      INFO: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-400',
      WARNING: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-400',
      ERROR: 'bg-red-100 text-red-700 dark:bg-red-900/30 dark:text-red-400',
      SUCCESS: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400',
    })[l] ?? ''

  const loadList = async () => {
    loading.value = true
    try {
      const res = await adminBannerApi.list({
        page: page.value,
        size: pageSize,
        keyword: keyword.value || undefined,
      })
      list.value = res?.records ?? []
      total.value = res?.total ?? 0
    } catch (e) {
      window.$toast?.error('加载失败')
    } finally {
      loading.value = false
    }
  }

  const openCreate = () => {
    editingId.value = null
    form.value = defaultForm()
    userIdsStr.value = ''
    showDialog.value = true
  }

  const openEdit = item => {
    editingId.value = item.id
    form.value = {
      title: item.title || '',
      message: item.message || '',
      level: item.level || 'INFO',
      position: item.position || 'TOP',
      audienceType: item.audienceType || 'ALL',
      audienceConfig: item.audienceConfig,
      startAt: item.startAt ? item.startAt.replace(' ', 'T').slice(0, 16) : '',
      endAt: item.endAt ? item.endAt.replace(' ', 'T').slice(0, 16) : '',
      priority: item.priority ?? 0,
      closable: item.closable ?? true,
    }
    userIdsStr.value = item.audienceConfig?.userIds?.join(',') || ''
    showDialog.value = true
  }

  const handleSave = async () => {
    saving.value = true
    try {
      const payload = { ...form.value }
      if (payload.audienceType === 'USER_IDS' && userIdsStr.value.trim()) {
        payload.audienceConfig = {
          userIds: userIdsStr.value
            .split(',')
            .map(s => Number(s.trim()))
            .filter(Boolean),
        }
      }
      if (!payload.startAt) delete payload.startAt
      if (!payload.endAt) delete payload.endAt

      if (editingId.value) {
        await adminBannerApi.update(editingId.value, payload)
      } else {
        await adminBannerApi.create(payload)
      }
      window.$toast?.success('保存成功')
      showDialog.value = false
      loadList()
    } catch (e) {
      window.$toast?.error('保存失败')
    } finally {
      saving.value = false
    }
  }

  const publish = async item => {
    try {
      await adminBannerApi.publish(item.id)
      window.$toast?.success('发布成功')
      loadList()
    } catch (e) {
      window.$toast?.error('发布失败')
    }
  }

  const offline = async item => {
    try {
      await adminBannerApi.offline(item.id)
      window.$toast?.success('已下线')
      loadList()
    } catch (e) {
      window.$toast?.error('操作失败')
    }
  }

  const remove = async item => {
    if (!confirm(`确定删除横幅「${item.title || item.id}」？`)) return
    try {
      await adminBannerApi.delete(item.id)
      window.$toast?.success('删除成功')
      loadList()
    } catch (e) {
      window.$toast?.error('删除失败')
    }
  }

  onMounted(loadList)
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700;
  }
</style>
