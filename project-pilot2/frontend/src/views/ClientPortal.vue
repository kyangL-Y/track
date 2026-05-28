<template>
  <div class="min-h-screen bg-gray-50 dark:bg-gray-900">
    <!-- Auth Screen -->
    <div
      v-if="!isAuthenticated"
      class="min-h-screen flex items-center justify-center bg-gradient-to-br from-brandColor to-brandColor/80"
    >
      <div
        class="bg-white dark:bg-gray-800 rounded-2xl p-12 w-[90%] max-w-md text-center shadow-2xl"
      >
        <div class="mb-8">
          <span class="icon-project text-5xl text-brandColor mb-3 block"></span>
          <h1 class="text-2xl font-bold text-gray-900 dark:text-white m-0">ProjectPilot</h1>
          <p class="text-gray-500 dark:text-gray-400 m-1 mt-2">客户门户</p>
        </div>
        <form class="text-left" @submit.prevent="authenticate">
          <div class="mb-5">
            <label class="block text-sm font-medium mb-1.5 text-gray-700 dark:text-gray-300">
              访问令牌
            </label>
            <input
              v-model="tokenInput"
              type="text"
              placeholder="请输入您的访问令牌"
              required
              class="w-full px-4 py-3 border border-gray-300 dark:border-gray-600 rounded-lg text-sm outline-none transition-all focus:border-brandColor focus:ring-2 focus:ring-brandColor/20 bg-white dark:bg-gray-700 text-gray-900 dark:text-white placeholder-gray-400"
            />
          </div>
          <button
            type="submit"
            :disabled="isAuthenticating"
            class="w-full py-3 bg-brandColor text-white border-none rounded-lg text-base cursor-pointer transition-all duration-200 hover:bg-brandColor/90 disabled:opacity-50 disabled:cursor-not-allowed font-medium"
          >
            {{ isAuthenticating ? '验证中...' : '进入门户' }}
          </button>
          <p v-if="authError" class="text-red-500 text-sm mt-3 text-center">{{ authError }}</p>
        </form>
      </div>
    </div>

    <!-- Portal Content -->
    <div v-else class="max-w-7xl mx-auto px-6">
      <!-- Loading Skeleton -->
      <div v-if="isLoading" class="py-12">
        <div class="animate-pulse">
          <div class="h-8 bg-gray-200 dark:bg-gray-700 rounded w-64 mb-8"></div>
          <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4 mb-8">
            <div
              v-for="i in 3"
              :key="i"
              class="bg-white dark:bg-gray-800 p-6 rounded-xl border border-gray-200 dark:border-gray-700"
            >
              <div class="h-12 bg-gray-200 dark:bg-gray-700 rounded w-12 mb-4"></div>
              <div class="h-8 bg-gray-200 dark:bg-gray-700 rounded w-16 mb-2"></div>
              <div class="h-4 bg-gray-200 dark:bg-gray-700 rounded w-32"></div>
            </div>
          </div>
          <div
            class="bg-white dark:bg-gray-800 rounded-xl border border-gray-200 dark:border-gray-700 p-6"
          >
            <div class="h-5 bg-gray-200 dark:bg-gray-700 rounded w-32 mb-4"></div>
            <div class="space-y-4">
              <div v-for="i in 3" :key="i" class="flex gap-3">
                <div class="w-2 h-2 bg-gray-200 dark:bg-gray-700 rounded-full mt-2"></div>
                <div class="flex-1">
                  <div class="h-4 bg-gray-200 dark:bg-gray-700 rounded w-3/4 mb-2"></div>
                  <div class="h-3 bg-gray-200 dark:bg-gray-700 rounded w-24"></div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Error State -->
      <div v-else-if="loadError" class="py-12 text-center">
        <span class="icon-error text-6xl text-red-500 block mb-4"></span>
        <h2 class="text-xl font-semibold text-gray-900 dark:text-white mb-2">加载失败</h2>
        <p class="text-gray-500 dark:text-gray-400 mb-4">{{ loadError }}</p>
        <button
          class="px-6 py-2 bg-brandColor text-white rounded-lg hover:bg-brandColor/90 transition-colors"
          @click="loadPortalData"
        >
          重试
        </button>
      </div>

      <!-- Actual Content -->
      <div v-else>
        <div class="flex items-center justify-between py-5">
          <div class="flex items-center gap-3">
            <span class="icon-project text-2xl text-brandColor"></span>
            <h1 class="text-xl font-bold text-gray-900 dark:text-white">ProjectPilot 客户门户</h1>
          </div>
          <div class="flex items-center gap-4">
            <span class="font-medium text-gray-700 dark:text-gray-300">{{ clientInfo.name }}</span>
            <button
              class="px-4 py-1.5 border border-gray-300 dark:border-gray-600 bg-white dark:bg-gray-800 rounded-lg cursor-pointer hover:bg-gray-50 dark:hover:bg-gray-700 transition-colors text-sm font-medium"
              @click="logout"
            >
              退出
            </button>
          </div>
        </div>

        <!-- Navigation Tabs -->
        <div
          class="flex gap-1 mb-6 bg-white dark:bg-gray-800 rounded-xl p-1 border border-gray-200 dark:border-gray-700"
        >
          <button
            v-for="tab in portalTabs"
            :key="tab.id"
            :class="[
              'flex-1 py-2.5 px-4 border-none rounded-lg text-sm cursor-pointer flex items-center justify-center gap-2 transition-all duration-200',
              activeTab === tab.id
                ? 'bg-brandColor text-white'
                : 'text-gray-500 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-700',
            ]"
            @click="activeTab = tab.id"
          >
            <span :class="getIconClass(tab.icon)"></span>
            {{ tab.name }}
          </button>
        </div>

        <!-- Dashboard -->
        <div v-if="activeTab === 'dashboard'" class="space-y-8">
          <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            <div
              class="flex gap-4 p-5 bg-white dark:bg-gray-800 rounded-xl border border-gray-200 dark:border-gray-700"
            >
              <div
                class="w-12 h-12 rounded-xl flex items-center justify-center text-xl bg-blue-100 dark:bg-blue-900/30 text-blue-600 dark:text-blue-400"
              >
                <span class="icon-projects"></span>
              </div>
              <div>
                <span class="text-3xl font-bold block text-gray-900 dark:text-white">
                  {{ projects.length }}
                </span>
                <span class="text-sm text-gray-500 dark:text-gray-400">进行中项目</span>
              </div>
            </div>
            <div
              class="flex gap-4 p-5 bg-white dark:bg-gray-800 rounded-xl border border-gray-200 dark:border-gray-700"
            >
              <div
                class="w-12 h-12 rounded-xl flex items-center justify-center text-xl bg-green-100 dark:bg-green-900/30 text-green-600 dark:text-green-400"
              >
                <span class="icon-note"></span>
              </div>
              <div>
                <span class="text-3xl font-bold block text-gray-900 dark:text-white">
                  {{ documents.length }}
                </span>
                <span class="text-sm text-gray-500 dark:text-gray-400">可访问文档</span>
              </div>
            </div>
            <div
              class="flex gap-4 p-5 bg-white dark:bg-gray-800 rounded-xl border border-gray-200 dark:border-gray-700"
            >
              <div
                class="w-12 h-12 rounded-xl flex items-center justify-center text-xl bg-yellow-100 dark:bg-yellow-900/30 text-yellow-600 dark:text-yellow-400"
              >
                <span class="icon-chart"></span>
              </div>
              <div>
                <span class="text-3xl font-bold block text-gray-900 dark:text-white">
                  {{ avgProgress }}%
                </span>
                <span class="text-sm text-gray-500 dark:text-gray-400">平均进度</span>
              </div>
            </div>
          </div>

          <!-- Recent Activity -->
          <div>
            <h2 class="text-lg font-semibold text-gray-900 dark:text-white mb-4">最近动态</h2>
            <div
              class="bg-white dark:bg-gray-800 rounded-xl border border-gray-200 dark:border-gray-700 p-4"
            >
              <div
                v-for="activity in recentActivities"
                :key="activity.id"
                class="flex gap-3 py-3 border-b border-gray-100 dark:border-gray-700 last:border-b-0"
              >
                <div class="w-2 h-2 bg-brandColor rounded-full mt-2 flex-shrink-0"></div>
                <div class="flex-1">
                  <span class="text-sm block text-gray-900 dark:text-white">
                    {{ activity.text }}
                  </span>
                  <span class="text-xs text-gray-400 dark:text-gray-500">
                    {{ formatDate(activity.date) }}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Projects -->
        <div v-if="activeTab === 'projects'" class="pb-10">
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div
              v-for="project in projects"
              :key="project.id"
              class="p-5 bg-white dark:bg-gray-800 rounded-xl border border-gray-200 dark:border-gray-700 cursor-pointer transition-all duration-200 hover:shadow-lg hover:-translate-y-0.5"
              @click="viewProject(project)"
            >
              <div class="flex items-center justify-between mb-4">
                <h3 class="font-semibold text-gray-900 dark:text-white">{{ project.name }}</h3>
                <span
                  class="px-2.5 py-1 rounded-full text-xs font-medium bg-blue-100 dark:bg-blue-900/30 text-blue-600 dark:text-blue-400"
                >
                  {{ project.status }}
                </span>
              </div>
              <div class="flex items-center gap-3 mb-3">
                <div class="flex-1 h-2 bg-gray-200 dark:bg-gray-700 rounded-full overflow-hidden">
                  <div
                    class="h-full bg-brandColor rounded-full transition-all duration-500"
                    :style="{ width: `${project.progress}%` }"
                  ></div>
                </div>
                <span class="text-sm font-semibold text-gray-700 dark:text-gray-300 min-w-[2.5rem]">
                  {{ project.progress }}%
                </span>
              </div>
              <div class="text-sm text-gray-500 dark:text-gray-400 mb-3">
                <span class="icon-calendar mr-1"></span>
                {{ formatDate(project.startDate) }} - {{ formatDate(project.endDate) }}
              </div>

              <!-- Milestones -->
              <div
                v-if="project.milestones"
                class="border-t border-gray-100 dark:border-gray-700 pt-3"
              >
                <div
                  v-for="milestone in project.milestones"
                  :key="milestone.name"
                  class="flex items-center gap-2 py-1 text-sm"
                >
                  <span
                    :class="
                      milestone.completed
                        ? 'icon-check-circle text-green-500 dark:text-green-400'
                        : 'icon-circle text-gray-400 dark:text-gray-600'
                    "
                  ></span>
                  <span class="text-gray-700 dark:text-gray-300">{{ milestone.name }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Documents -->
        <div v-if="activeTab === 'documents'" class="pb-10">
          <div
            class="bg-white dark:bg-gray-800 rounded-xl border border-gray-200 dark:border-gray-700 overflow-hidden"
          >
            <div
              v-for="doc in documents"
              :key="doc.id"
              class="flex items-center gap-4 p-5 border-b border-gray-100 dark:border-gray-700 last:border-b-0 cursor-pointer transition-colors hover:bg-gray-50 dark:hover:bg-gray-750"
              @click="viewDocument(doc)"
            >
              <div
                class="w-10 h-10 bg-blue-50 dark:bg-blue-900/20 rounded-lg flex items-center justify-center text-blue-600 dark:text-blue-400"
              >
                <span :class="getDocIcon(doc.type)"></span>
              </div>
              <div class="flex-1">
                <span class="font-medium text-gray-900 dark:text-white block">{{ doc.title }}</span>
                <span class="text-sm text-gray-500 dark:text-gray-400">
                  {{ doc.type }} · 更新于 {{ formatDate(doc.updatedAt) }}
                </span>
              </div>
              <button
                class="w-9 h-9 border-none bg-gray-100 dark:bg-gray-700 text-gray-500 dark:text-gray-400 rounded-lg cursor-pointer transition-all hover:bg-brandColor hover:text-white"
                @click.stop="downloadDocument(doc)"
              >
                <span class="icon-download"></span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { clientPortalApi } from '@/api'
  import { formatDate as _formatDate } from '@/utils/formatters'

  const isAuthenticated = ref(false)
  const isAuthenticating = ref(false)
  const tokenInput = ref('')
  const authError = ref('')
  const activeTab = ref('dashboard')
  const clientInfo = ref({})
  const projects = ref([])
  const documents = ref([])
  const recentActivities = ref([])
  const isLoading = ref(false)
  const loadError = ref('')
  let portalToken = ''

  const portalTabs = [
    { id: 'dashboard', name: '概览', icon: 'icon-dashboard' },
    { id: 'projects', name: '项目', icon: 'icon-projects' },
    { id: 'documents', name: '文档', icon: 'icon-note' },
  ]

  const avgProgress = computed(() => {
    if (projects.value.length === 0) return 0
    return Math.round(
      projects.value.reduce((sum, p) => sum + (p.progress || 0), 0) / projects.value.length
    )
  })

  const getIconClass = iconClass => {
    return iconClass.replace('fas fa-', 'icon-').replace('far fa-', 'icon-')
  }

  const authenticate = async () => {
    isAuthenticating.value = true
    authError.value = ''
    try {
      const response = await clientPortalApi.validateToken(tokenInput.value)
      const data = response.data || response
      if (data && data.clientId) {
        portalToken = tokenInput.value
        clientInfo.value = { id: data.clientId, name: `客户 ${data.clientId}` }
        isAuthenticated.value = true
        loadPortalData()
      } else {
        authError.value = '令牌无效或已过期'
      }
    } catch (_error) {
      authError.value = '验证失败，请检查令牌'
    } finally {
      isAuthenticating.value = false
    }
  }

  const loadPortalData = async () => {
    isLoading.value = true
    loadError.value = ''
    try {
      const [projectsRes, docsRes] = await Promise.all([
        clientPortalApi.getAccessibleProjects(clientInfo.value.id),
        clientPortalApi.getAccessibleDocuments(clientInfo.value.id),
      ])
      projects.value = projectsRes.data || projectsRes || []
      documents.value = docsRes.data || docsRes || []

      // Generate mock recent activities
      recentActivities.value = [
        { id: 1, text: '项目进度已更新', date: new Date().toISOString() },
        { id: 2, text: '新文档已上传', date: new Date(Date.now() - 86400000).toISOString() },
        { id: 3, text: '里程碑已完成', date: new Date(Date.now() - 172800000).toISOString() },
      ]
    } catch (error) {
      loadError.value = '加载数据失败，请重试'
      console.error('Load portal data failed:', error)
    } finally {
      isLoading.value = false
    }
  }

  const logout = () => {
    isAuthenticated.value = false
    portalToken = ''
    tokenInput.value = ''
    clientInfo.value = {}
    projects.value = []
    documents.value = []
    recentActivities.value = []
  }

  const formatDate = date => (date ? _formatDate(date) : '')

  const getDocIcon = type => {
    const icons = {
      文档: 'icon-word',
      PDF: 'icon-pdf',
      表格: 'icon-excel',
      图片: 'icon-image',
      演示: 'icon-ppt',
    }
    return icons[type] || 'icon-note'
  }

  const viewProject = async project => {
    try {
      const response = await clientPortalApi.getProjectProgress(clientInfo.value.id, project.id)
      const data = response.data || response
      project.milestones = data.milestones || []
      project.recentActivities = data.recentActivities || []
    } catch (error) {
      console.error('Load project progress failed:', error)
    }
  }

  const viewDocument = doc => {
    window.open(`/api/documents/${doc.id}/view?token=${portalToken}`, '_blank')
  }
  const downloadDocument = doc => {
    window.open(`/api/documents/${doc.id}/download?token=${portalToken}`, '_blank')
  }

  onMounted(() => {
    const urlToken = new URLSearchParams(window.location.search).get('token')
    if (urlToken) {
      tokenInput.value = urlToken
      authenticate()
    }
  })
</script>

<style></style>
