<template>
  <div class="relative">
    <button
      type="button"
      class="relative z-[1001] rounded-md p-2 transition-colors duration-200 hover:bg-gray-100 dark:hover:bg-gray-800"
      aria-label="打开通知中心"
      :aria-expanded="showPanel ? 'true' : 'false'"
      @click="togglePanel"
    >
      <span
        class="icon-notification text-lg text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200"
      ></span>
      <span
        v-if="unreadCount > 0"
        class="absolute right-0.5 top-0.5 flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-red-500 px-1 text-[11px] font-semibold text-white"
      >
        {{ unreadCount > 99 ? '99+' : unreadCount }}
      </span>
    </button>

    <div
      v-if="showPanel"
      class="absolute right-0 top-full z-[1000] flex max-h-[min(70vh,600px)] w-[min(400px,calc(100vw-1rem))] flex-col overflow-hidden rounded-xl border border-gray-200 bg-white shadow-[0_10px_40px_rgba(0,0,0,0.15)] dark:border-gray-700 dark:bg-gray-800 dark:shadow-[0_10px_40px_rgba(0,0,0,0.4)]"
      @click.stop
    >
      <div
        class="flex items-center justify-between border-b border-gray-200 px-5 py-4 dark:border-gray-700"
      >
        <h3 class="m-0 text-base font-semibold dark:text-white">通知</h3>
        <div class="flex items-center gap-2">
          <button
            class="border-none bg-transparent text-sm text-brandColor disabled:cursor-not-allowed disabled:text-gray-400"
            :disabled="unreadCount === 0"
            @click="confirmMarkAllRead"
          >
            全部已读
          </button>
          <button
            class="flex h-7 w-7 items-center justify-center rounded text-gray-500 transition-colors hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-700"
            aria-label="打开通知设置"
            @click="openSettings"
          >
            <span class="icon-setting"></span>
          </button>
          <button
            class="flex h-7 w-7 items-center justify-center rounded text-gray-500 transition-colors hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-700"
            aria-label="关闭通知面板"
            @click="closePanel"
          >
            <span class="icon-cross-large"></span>
          </button>
        </div>
      </div>

      <div class="flex border-b border-gray-200 px-5 dark:border-gray-700">
        <button
          v-for="tab in tabs"
          :key="tab.id"
          :class="[
            'flex items-center gap-1.5 border-b-2 bg-transparent px-4 py-2.5 text-sm transition-all duration-200',
            activeTab === tab.id
              ? 'border-brandColor text-brandColor'
              : 'border-transparent text-gray-500 dark:text-gray-400',
          ]"
          @click="activeTab = tab.id"
        >
          {{ tab.name }}
          <span
            v-if="tab.count > 0"
            class="rounded-lg bg-red-500 px-1.5 py-px text-[11px] text-white"
          >
            {{ tab.count }}
          </span>
        </button>
      </div>

      <div class="flex-1 overflow-y-auto">
        <div
          v-if="filteredNotifications.length === 0"
          class="py-10 text-center text-gray-400 dark:text-gray-500"
        >
          <span class="icon-notification mb-3 block text-4xl"></span>
          <p>暂无通知</p>
        </div>

        <div
          v-for="notification in filteredNotifications"
          :key="notification.id"
          :class="[
            'group/item flex cursor-pointer gap-3 border-b px-5 py-3.5 transition-colors duration-200',
            notification.read
              ? 'border-gray-100 hover:bg-gray-50 dark:border-gray-700 dark:hover:bg-gray-700/50'
              : 'border-gray-100 bg-blue-50 hover:bg-blue-100 dark:border-gray-700 dark:bg-blue-900/20 dark:hover:bg-blue-900/30',
          ]"
          @click="handleNotificationClick(notification)"
        >
          <div
            :class="[
              'flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-full',
              getNotificationIconClass(notification.type),
            ]"
          >
            <span :class="getNotificationIcon(notification.type)"></span>
          </div>
          <div class="min-w-0 flex-1">
            <div class="mb-0.5 text-sm font-medium text-gray-900 dark:text-gray-100">
              {{ notification.title }}
            </div>
            <div class="line-clamp-2 text-[13px] text-gray-500 dark:text-gray-400">
              {{ notification.body || notification.content }}
            </div>
            <div class="mt-1 flex flex-wrap gap-2 text-xs text-gray-400 dark:text-gray-500">
              <span>{{ formatTime(notification.createdAt) }}</span>
              <span v-if="notification.source">{{ notification.source }}</span>
            </div>
          </div>
          <div
            class="flex gap-1 opacity-0 transition-opacity duration-200 group-hover/item:opacity-100"
          >
            <button
              v-if="!notification.read"
              class="flex h-6 w-6 items-center justify-center rounded border-none bg-transparent text-gray-400 transition-colors hover:bg-emerald-100 hover:text-emerald-500 dark:hover:bg-emerald-900/50"
              title="标记已读"
              @click.stop="markAsRead(notification.id)"
            >
              <span class="icon-tick"></span>
            </button>
            <button
              class="flex h-6 w-6 items-center justify-center rounded border-none bg-transparent text-gray-400 transition-colors hover:bg-red-100 hover:text-red-500 dark:hover:bg-red-900/50"
              title="忽略"
              @click.stop="dismissNotification(notification.id)"
            >
              <span class="icon-cross-large"></span>
            </button>
          </div>
        </div>
      </div>

      <div
        v-if="showMarkAllConfirm"
        class="border-t border-gray-100 bg-amber-50 px-5 py-4 dark:border-gray-700 dark:bg-amber-900/20"
      >
        <p class="mb-2 text-sm text-amber-700 dark:text-amber-300">
          确定将 {{ unreadCount }} 条通知标为已读？
        </p>
        <div class="flex gap-2">
          <button
            class="rounded-md bg-amber-500 px-3 py-1.5 text-xs text-white transition-colors hover:bg-amber-600"
            @click="markAllAsRead"
          >
            确定
          </button>
          <button
            class="rounded-md border border-gray-200 bg-white px-3 py-1.5 text-xs transition-colors hover:bg-gray-50 dark:border-gray-600 dark:bg-gray-700 dark:text-gray-300 dark:hover:bg-gray-600"
            @click="showMarkAllConfirm = false"
          >
            取消
          </button>
        </div>
      </div>

      <div v-if="hasMore" class="px-5 py-3 text-center">
        <button
          :disabled="isLoading"
          class="rounded-md border border-gray-200 bg-white px-5 py-2 text-sm transition-colors hover:bg-gray-50 disabled:cursor-not-allowed dark:border-gray-600 dark:bg-gray-700 dark:text-gray-300 dark:hover:bg-gray-600"
          @click="loadMore"
        >
          {{ isLoading ? '加载中...' : '加载更多' }}
        </button>
      </div>
    </div>

    <div v-if="showPanel" class="fixed inset-0 z-[998]" @click="closePanel"></div>

    <div
      v-if="showSettings"
      class="fixed inset-0 z-[2000] flex items-center justify-center bg-black/50 px-3 py-4"
      @click="closeSettings"
    >
      <div
        class="flex max-h-[min(88vh,720px)] w-[min(560px,96vw)] flex-col overflow-hidden rounded-xl bg-white dark:bg-gray-800"
        @click.stop
      >
        <div
          class="flex items-center justify-between border-b border-gray-200 px-5 py-4 dark:border-gray-700 sm:px-6 sm:py-5"
        >
          <div>
            <h3 class="m-0 text-lg dark:text-white">通知设置</h3>
            <p class="mt-1 text-xs text-gray-500 dark:text-gray-400">
              调整通知接收方式与免打扰策略
            </p>
          </div>
          <button
            class="flex h-8 w-8 items-center justify-center rounded text-gray-500 transition-colors hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-700"
            aria-label="关闭通知设置"
            @click="closeSettings"
          >
            <span class="icon-cross-large"></span>
          </button>
        </div>

        <div class="flex-1 overflow-y-auto px-5 py-5 sm:px-6">
          <div
            v-if="isLoadingPreferences"
            class="py-10 text-center text-sm text-gray-500 dark:text-gray-400"
          >
            加载设置中...
          </div>

          <div v-else class="space-y-6">
            <section>
              <h4 class="mb-3 text-sm font-semibold text-gray-700 dark:text-gray-300">通知渠道</h4>
              <div
                class="divide-y divide-gray-100 rounded-lg border border-gray-100 px-4 dark:divide-gray-700 dark:border-gray-700"
              >
                <div class="flex items-center justify-between gap-4 py-3">
                  <div class="flex-1">
                    <span class="block text-sm font-medium dark:text-white">站内通知</span>
                    <span class="block text-xs text-gray-500 dark:text-gray-400">
                      在应用内接收通知
                    </span>
                  </div>
                  <label class="toggle-switch">
                    <input v-model="preferences.inApp" type="checkbox" />
                    <span class="slider"></span>
                  </label>
                </div>
                <div class="flex items-center justify-between gap-4 py-3">
                  <div class="flex-1">
                    <span class="block text-sm font-medium dark:text-white">邮件通知</span>
                    <span class="block text-xs text-gray-500 dark:text-gray-400">
                      通过邮件接收重要通知
                    </span>
                  </div>
                  <label class="toggle-switch">
                    <input v-model="preferences.email" type="checkbox" />
                    <span class="slider"></span>
                  </label>
                </div>
                <div class="flex items-center justify-between gap-4 py-3">
                  <div class="flex-1">
                    <span class="block text-sm font-medium dark:text-white">浏览器推送</span>
                    <span class="block text-xs text-gray-500 dark:text-gray-400">
                      接收浏览器推送通知
                    </span>
                  </div>
                  <label class="toggle-switch">
                    <input v-model="preferences.push" type="checkbox" />
                    <span class="slider"></span>
                  </label>
                </div>
                <div class="flex items-center justify-between gap-4 py-3">
                  <div class="flex-1">
                    <span class="block text-sm font-medium dark:text-white">桌面提醒</span>
                    <span class="block text-xs text-gray-500 dark:text-gray-400">
                      系统桌面弹窗提示
                    </span>
                  </div>
                  <label class="toggle-switch">
                    <input v-model="preferences.desktop" type="checkbox" />
                    <span class="slider"></span>
                  </label>
                </div>
                <div class="flex items-center justify-between gap-4 py-3">
                  <div class="flex-1">
                    <span class="block text-sm font-medium dark:text-white">声音提醒</span>
                    <span class="block text-xs text-gray-500 dark:text-gray-400">播放提示音</span>
                  </div>
                  <label class="toggle-switch">
                    <input v-model="preferences.sound" type="checkbox" />
                    <span class="slider"></span>
                  </label>
                </div>
              </div>
            </section>

            <section>
              <h4 class="mb-3 text-sm font-semibold text-gray-700 dark:text-gray-300">通知类型</h4>
              <div
                class="divide-y divide-gray-100 rounded-lg border border-gray-100 px-4 dark:divide-gray-700 dark:border-gray-700"
              >
                <div
                  v-for="type in notificationTypes"
                  :key="type.id"
                  class="flex items-center justify-between gap-4 py-3"
                >
                  <div class="flex-1">
                    <span class="block text-sm font-medium dark:text-white">{{ type.name }}</span>
                    <span class="block text-xs text-gray-500 dark:text-gray-400">
                      {{ type.description }}
                    </span>
                  </div>
                  <label class="toggle-switch">
                    <input v-model="preferences.types[type.id]" type="checkbox" />
                    <span class="slider"></span>
                  </label>
                </div>
              </div>
            </section>

            <section>
              <h4 class="mb-3 text-sm font-semibold text-gray-700 dark:text-gray-300">接收频率</h4>
              <select
                v-model="preferences.frequency"
                class="w-full rounded-lg border border-gray-200 bg-white px-3 py-2 text-sm dark:border-gray-600 dark:bg-gray-700 dark:text-white"
              >
                <option value="realtime">实时</option>
                <option value="hourly">每小时汇总</option>
                <option value="daily">每日汇总</option>
              </select>
            </section>

            <section>
              <h4 class="mb-3 text-sm font-semibold text-gray-700 dark:text-gray-300">免打扰</h4>
              <div class="rounded-lg border border-gray-100 px-4 py-3 dark:border-gray-700">
                <div class="flex items-center justify-between gap-4">
                  <div class="flex-1">
                    <span class="block text-sm font-medium dark:text-white">免打扰模式</span>
                    <span class="block text-xs text-gray-500 dark:text-gray-400">暂停所有通知</span>
                  </div>
                  <label class="toggle-switch">
                    <input v-model="preferences.doNotDisturb" type="checkbox" />
                    <span class="slider"></span>
                  </label>
                </div>
                <div
                  v-if="preferences.doNotDisturb"
                  class="mt-4 grid gap-3 rounded-md bg-gray-50 p-3 dark:bg-gray-700 sm:grid-cols-2"
                >
                  <label class="space-y-1 text-sm text-gray-700 dark:text-gray-300">
                    <span class="block text-xs text-gray-500 dark:text-gray-400">开始时间</span>
                    <input
                      v-model="preferences.dndStart"
                      type="time"
                      class="w-full rounded border border-gray-200 bg-white px-2 py-1.5 dark:border-gray-600 dark:bg-gray-600 dark:text-white"
                    />
                  </label>
                  <label class="space-y-1 text-sm text-gray-700 dark:text-gray-300">
                    <span class="block text-xs text-gray-500 dark:text-gray-400">结束时间</span>
                    <input
                      v-model="preferences.dndEnd"
                      type="time"
                      class="w-full rounded border border-gray-200 bg-white px-2 py-1.5 dark:border-gray-600 dark:bg-gray-600 dark:text-white"
                    />
                  </label>
                </div>
              </div>
            </section>
          </div>
        </div>

        <div
          class="flex items-center justify-end gap-2 border-t border-gray-200 px-5 py-4 dark:border-gray-700 sm:px-6"
        >
          <button
            class="rounded-md border border-gray-200 bg-white px-4 py-2 text-sm transition-colors hover:bg-gray-50 dark:border-gray-600 dark:bg-gray-700 dark:text-gray-300 dark:hover:bg-gray-600"
            @click="closeSettings"
          >
            取消
          </button>
          <button
            class="rounded-md bg-brandColor px-4 py-2 text-sm text-white transition-colors hover:bg-blue-600 disabled:cursor-not-allowed disabled:opacity-60"
            :disabled="isSavingPreferences"
            @click="savePreferences"
          >
            {{ isSavingPreferences ? '保存中...' : '保存设置' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
  import { useRouter } from 'vue-router'
  import { notificationApi } from '@/api'
  import { useWebSocket } from '@/composables/useWebSocket'
  import { useUserStore } from '@/stores/user'

  const router = useRouter()
  const userStore = useUserStore()
  const { connected, connect, subscribe, unsubscribe, disconnect } = useWebSocket()

  function createDefaultPreferences() {
    return {
      inApp: true,
      email: true,
      push: false,
      sound: true,
      desktop: true,
      frequency: 'realtime',
      doNotDisturb: false,
      dndStart: '22:00',
      dndEnd: '08:00',
      types: {
        task: true,
        mention: true,
        comment: true,
        system: true,
        workflow: true,
        reminder: true,
      },
    }
  }

  function normalizePreferences(raw = {}) {
    const defaults = createDefaultPreferences()
    return {
      ...defaults,
      ...raw,
      inApp: raw.inApp ?? raw.in_app ?? defaults.inApp,
      email: raw.email ?? defaults.email,
      push: raw.push ?? defaults.push,
      sound: raw.sound ?? defaults.sound,
      desktop: raw.desktop ?? defaults.desktop,
      frequency: raw.frequency ?? defaults.frequency,
      doNotDisturb: raw.doNotDisturb ?? raw.do_not_disturb ?? defaults.doNotDisturb,
      dndStart: raw.dndStart ?? raw.dnd_start ?? defaults.dndStart,
      dndEnd: raw.dndEnd ?? raw.dnd_end ?? defaults.dndEnd,
      types: {
        ...defaults.types,
        ...(raw.types || {}),
      },
    }
  }

  function normalizeNotification(raw) {
    return {
      ...(raw || {}),
      ...((raw && raw.data) || {}),
    }
  }

  const showPanel = ref(false)
  const showSettings = ref(false)
  const showMarkAllConfirm = ref(false)
  const activeTab = ref('all')
  const notifications = ref([])
  const isLoading = ref(false)
  const isLoadingPreferences = ref(false)
  const isSavingPreferences = ref(false)
  const hasMore = ref(true)
  const page = ref(1)
  const preferences = ref(createDefaultPreferences())

  const notificationTypes = [
    { id: 'task', name: '任务通知', description: '任务分配、状态变更' },
    { id: 'mention', name: '@提及', description: '有人在评论中提及你' },
    { id: 'comment', name: '评论通知', description: '新评论和回复' },
    { id: 'system', name: '系统通知', description: '系统更新和公告' },
    { id: 'workflow', name: '工作流通知', description: '自动化工作流触发' },
    { id: 'reminder', name: '到期提醒', description: '任务到期和逾期提醒' },
  ]

  const tabs = computed(() => [
    { id: 'all', name: '全部', count: unreadCount.value },
    { id: 'unread', name: '未读', count: unreadCount.value },
    {
      id: 'task',
      name: '任务',
      count: notifications.value.filter(n => n.type === 'task' && !n.read).length,
    },
    {
      id: 'project',
      name: '项目',
      count: notifications.value.filter(
        n => (n.type === 'workflow' || n.type === 'system') && !n.read
      ).length,
    },
    {
      id: 'mention',
      name: '@我',
      count: notifications.value.filter(n => n.type === 'mention' && !n.read).length,
    },
  ])

  const unreadCount = computed(() => notifications.value.filter(n => !n.read).length)
  const filteredNotifications = computed(() => {
    switch (activeTab.value) {
      case 'unread':
        return notifications.value.filter(n => !n.read)
      case 'task':
        return notifications.value.filter(n => n.type === 'task' || n.type === 'reminder')
      case 'project':
        return notifications.value.filter(n => n.type === 'workflow' || n.type === 'system')
      case 'mention':
        return notifications.value.filter(n => n.type === 'mention' || n.type === 'comment')
      default:
        return notifications.value
    }
  })
  const hasAuthContext = computed(() => Boolean(userStore.token && userStore.userInfo?.userId))
  const notificationTopic = computed(
    () => `/topic/notifications/${userStore.userInfo?.userId || ''}`
  )

  function closePanel() {
    showPanel.value = false
    showMarkAllConfirm.value = false
  }

  function closeSettings() {
    showSettings.value = false
  }

  function togglePanel() {
    if (showPanel.value) {
      closePanel()
      return
    }
    showSettings.value = false
    showPanel.value = true
    showMarkAllConfirm.value = false
    activeTab.value = 'all'
    page.value = 1
    loadNotifications(true)
  }

  async function openSettings() {
    closePanel()
    showSettings.value = true
    if (!hasAuthContext.value) {
      preferences.value = createDefaultPreferences()
      return
    }

    isLoadingPreferences.value = true
    try {
      const savedPreferences = await notificationApi.getPreferences(userStore.userInfo.userId)
      preferences.value = normalizePreferences(savedPreferences || {})
    } catch (error) {
      console.error('Failed to load notification preferences:', error)
      preferences.value = createDefaultPreferences()
    } finally {
      isLoadingPreferences.value = false
    }
  }

  const getNotificationIcon = type => {
    const icons = {
      task: 'icon-activity',
      mention: 'icon-mail',
      comment: 'icon-message',
      system: 'icon-info',
      workflow: 'icon-setting',
    }
    return icons[type] || 'icon-notification'
  }

  const getNotificationIconClass = type => {
    const classes = {
      task: 'bg-blue-100 text-blue-500 dark:bg-blue-900/50',
      mention: 'bg-amber-100 text-amber-500 dark:bg-amber-900/50',
      comment: 'bg-emerald-100 text-emerald-500 dark:bg-emerald-900/50',
      system: 'bg-gray-100 text-gray-500 dark:bg-gray-700',
      workflow: 'bg-purple-100 text-purple-500 dark:bg-purple-900/50',
    }
    return classes[type] || 'bg-gray-100 text-gray-500 dark:bg-gray-700'
  }

  const formatTime = date => {
    if (!date) return ''
    const now = new Date()
    const d = new Date(date)
    const diff = (now - d) / 1000
    if (diff < 60) return '刚刚'
    if (diff < 3600) return `${Math.floor(diff / 60)} 分钟前`
    if (diff < 86400) return `${Math.floor(diff / 3600)} 小时前`
    if (diff < 604800) return `${Math.floor(diff / 86400)} 天前`
    return d.toLocaleDateString('zh-CN')
  }

  const loadNotifications = async (reset = false) => {
    if (!hasAuthContext.value || isLoading.value) return
    isLoading.value = true
    try {
      const list = await notificationApi.getNotifications(userStore.userInfo.userId, {
        page: reset ? 1 : page.value,
        limit: 20,
      })
      const normalizedList = (list || []).map(normalizeNotification)
      if (reset) {
        notifications.value = normalizedList
        page.value = 1
      } else {
        notifications.value.push(...normalizedList)
      }
      hasMore.value = (list || []).length === 20
    } catch (error) {
      console.error('Failed to load notifications:', error)
    } finally {
      isLoading.value = false
    }
  }

  const loadMore = () => {
    page.value += 1
    loadNotifications()
  }

  const markAsRead = async id => {
    try {
      await notificationApi.markAsRead(id)
      const target = notifications.value.find(notification => notification.id === id)
      if (target) target.read = true
    } catch (error) {
      console.error('Failed to mark notification as read:', error)
    }
  }

  const confirmMarkAllRead = () => {
    showMarkAllConfirm.value = true
  }

  const markAllAsRead = async () => {
    if (!hasAuthContext.value) return
    showMarkAllConfirm.value = false
    try {
      await notificationApi.markAllAsRead(userStore.userInfo.userId)
      notifications.value.forEach(notification => {
        notification.read = true
      })
    } catch (error) {
      console.error('Failed to mark all notifications as read:', error)
    }
  }

  const dismissNotification = async id => {
    try {
      await notificationApi.dismissNotification(id)
      const index = notifications.value.findIndex(notification => notification.id === id)
      if (index > -1) notifications.value.splice(index, 1)
    } catch (error) {
      console.error('Failed to dismiss notification:', error)
    }
  }

  const handleNotificationClick = notification => {
    if (!notification.read) {
      markAsRead(notification.id)
    }
    if (notification.actionUrl) {
      router.push(notification.actionUrl)
      closePanel()
    }
  }

  const savePreferences = async () => {
    if (!hasAuthContext.value) {
      closeSettings()
      return
    }
    isSavingPreferences.value = true
    try {
      await notificationApi.updatePreferences(userStore.userInfo.userId, preferences.value)
      closeSettings()
    } catch (error) {
      console.error('Failed to save preferences:', error)
    } finally {
      isSavingPreferences.value = false
    }
  }

  const connectStomp = () => {
    if (!hasAuthContext.value) return
    connect()
    subscribe(notificationTopic.value, notification => {
      notifications.value.unshift(normalizeNotification(notification))
    })
  }

  const handleKeydown = event => {
    if (event.key !== 'Escape') return
    if (showSettings.value) {
      closeSettings()
      return
    }
    if (showPanel.value) {
      closePanel()
    }
  }

  watch(
    hasAuthContext,
    enabled => {
      if (enabled) {
        loadNotifications(true)
        connectStomp()
        return
      }
      notifications.value = []
      closePanel()
      closeSettings()
      if (notificationTopic.value) unsubscribe(notificationTopic.value)
      if (connected.value) disconnect()
    },
    { immediate: true }
  )

  onMounted(() => {
    document.addEventListener('keydown', handleKeydown)
  })

  onBeforeUnmount(() => {
    document.removeEventListener('keydown', handleKeydown)
    unsubscribe(notificationTopic.value)
    disconnect()
  })
</script>
