<template>
  <div class="flex flex-col gap-3">
    <!-- Header -->
    <div class="flex items-center justify-between">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">知识库</h1>
      <div class="flex items-center gap-2">
        <!-- Search Bar -->
        <div class="relative">
          <Input
            v-model="searchKeyword"
            placeholder="搜索文档..."
            class="w-60"
            @keydown.enter="handleSearch"
          />
          <button
            v-if="searchKeyword"
            class="absolute right-2 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
            @click="clearSearch"
          >
            ✕
          </button>
        </div>
        <button class="primary-button" data-tour="knowledge-create-space" @click="handleCreate">
          <span class="icon-add text-xl"></span>
          创建空间
        </button>
      </div>
    </div>

    <!-- Search Results -->
    <div
      v-if="showSearch"
      class="rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900"
    >
      <div
        class="flex items-center justify-between px-4 py-3 border-b border-gray-100 dark:border-gray-800"
      >
        <h3 class="text-sm font-semibold text-gray-700 dark:text-gray-200">
          搜索结果
          <span class="text-gray-400 font-normal">
            "{{ searchKeyword }}" ({{ searchResults.length }} 条)
          </span>
        </h3>
        <button
          class="text-xs text-gray-400 hover:text-gray-600 dark:hover:text-gray-300"
          @click="closeSearch"
        >
          关闭
        </button>
      </div>
      <LoadingSpinner v-if="searching" size="sm" />
      <div v-else-if="searchResults.length === 0" class="text-center text-gray-400 text-sm py-8">
        未找到相关文档
      </div>
      <div v-else class="divide-y divide-gray-100 dark:divide-gray-800">
        <div
          v-for="doc in searchResults"
          :key="doc.id"
          class="flex items-start gap-3 px-4 py-3 hover:bg-gray-50 dark:hover:bg-gray-800 cursor-pointer transition-colors"
          @click="goToDocument(doc)"
        >
          <span class="icon-document text-blue-500 text-lg mt-0.5"></span>
          <div class="flex-1 min-w-0">
            <h4 class="text-sm font-medium text-gray-800 dark:text-white truncate">
              {{ doc.title }}
            </h4>
            <p class="text-xs text-gray-500 dark:text-gray-400 line-clamp-2 mt-0.5">
              {{ getContentPreview(doc.content) }}
            </p>
            <div class="flex items-center gap-3 mt-1 text-xs text-gray-400">
              <span>更新于 {{ formatRelativeTime(doc.updatedAt) }}</span>
              <span v-if="doc.creatorName">{{ doc.creatorName }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Space Grid -->
    <LoadingSpinner v-if="loading" />

    <div
      v-else-if="spaces.length === 0"
      class="flex flex-col items-center justify-center py-20 text-gray-500"
    >
      <span class="icon-folder text-6xl text-gray-300 mb-4"></span>
      <p>暂无知识空间</p>
      <button class="primary-button mt-4" @click="handleCreate">创建第一个空间</button>
    </div>

    <div v-else class="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
      <div
        v-for="space in spaces"
        :key="space.id"
        class="group relative flex flex-col rounded-lg border border-gray-200 bg-white overflow-hidden transition-all duration-200 hover:border-brandColor hover:shadow-lg hover:-translate-y-0.5 dark:border-gray-800 dark:bg-gray-900 dark:hover:border-brandColor cursor-pointer"
        @click="handleView(space.id)"
      >
        <!-- Colored top accent bar -->
        <div
          class="absolute top-0 left-0 right-0 h-1"
          :style="{ background: getIconColor(space.icon) }"
        ></div>

        <!-- Card Header -->
        <div class="mb-3 flex items-start justify-between px-4 pt-4">
          <div class="flex items-center gap-3 min-w-0">
            <div
              class="flex h-11 w-11 shrink-0 items-center justify-center rounded-lg text-white text-xl shadow-sm"
              :style="{ background: getIconColor(space.icon) }"
            >
              <span :class="getIconClass(space.icon)"></span>
            </div>
            <div class="min-w-0 flex-1">
              <h3 class="font-semibold text-gray-800 dark:text-white line-clamp-1">
                {{ space.name }}
              </h3>
              <p class="text-xs text-gray-500 dark:text-gray-400 mt-0.5">
                {{ formatRelativeTime(space.createdAt) }}
              </p>
            </div>
          </div>

          <div class="opacity-0 transition-opacity group-hover:opacity-100 shrink-0">
            <button
              class="text-gray-400 hover:text-brandColor p-1 rounded"
              @click.stop="handleEdit(space)"
            >
              <span class="icon-edit"></span>
            </button>
          </div>
        </div>

        <!-- Description -->
        <p class="mb-4 px-4 text-sm text-gray-600 dark:text-gray-400 line-clamp-2 min-h-[40px]">
          {{ space.description || '暂无描述' }}
        </p>

        <!-- Tags & Stats -->
        <div
          class="mt-auto flex items-center justify-between border-t border-gray-100 px-4 pt-3 pb-4 dark:border-gray-800"
        >
          <div class="flex gap-1">
            <span
              class="inline-flex items-center rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-600 dark:bg-gray-800 dark:text-gray-400"
            >
              {{ getAccessLevelLabel(space.accessLevel) }}
            </span>
          </div>
          <div class="flex items-center gap-1.5 text-xs text-gray-500 dark:text-gray-400">
            <span class="icon-document text-sm"></span>
            <span>{{ space.documentCount || 0 }} 篇文档</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Create/Edit Drawer -->
    <Drawer
      :show="showDrawer"
      :title="isEdit ? '编辑空间' : '创建空间'"
      @close="showDrawer = false"
    >
      <form class="flex flex-col gap-4 p-4" @submit.prevent="handleSubmit">
        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            空间名称
          </label>
          <Input v-model="form.name" placeholder="请输入空间名称" required />
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">图标</label>
          <Select v-model="form.icon" :options="iconOptions" placeholder="请选择图标" />
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">描述</label>
          <Textarea v-model="form.description" placeholder="请输入空间描述" :rows="3" />
        </div>

        <div class="flex flex-col gap-1.5">
          <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
            访问级别
          </label>
          <Select
            v-model="form.accessLevel"
            :options="accessLevelOptions"
            placeholder="请选择访问级别"
          />
        </div>

        <div class="flex items-center gap-4 mt-2">
          <div class="flex items-center gap-2">
            <Checkbox id="allowShare" v-model="form.allowShare" />
            <label for="allowShare" class="text-sm text-gray-700 dark:text-gray-300">
              允许分享
            </label>
          </div>
          <div class="flex items-center gap-2">
            <Checkbox id="allowDownload" v-model="form.allowDownload" />
            <label for="allowDownload" class="text-sm text-gray-700 dark:text-gray-300">
              允许下载
            </label>
          </div>
        </div>

        <div class="flex justify-end gap-2 mt-4">
          <button
            type="button"
            class="px-4 py-2 text-sm border border-gray-300 rounded-md hover:bg-gray-50 dark:border-gray-600 dark:hover:bg-gray-800 dark:text-gray-300"
            @click="showDrawer = false"
          >
            取消
          </button>
          <button type="submit" class="primary-button" :disabled="submitting">
            {{ submitting ? '保存中...' : '保存' }}
          </button>
        </div>
      </form>
    </Drawer>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, reactive, onMounted, onUnmounted } from 'vue'
  import { useRouter } from 'vue-router'
  import Drawer from '@/components/Drawer.vue'
  import Input from '@/components/Form/Input.vue'
  import Select from '@/components/Form/Select.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import Checkbox from '@/components/Form/Checkbox.vue'
  import { getSpaces, createSpace, updateSpace, searchDocuments } from '@/api/knowledge'

  const router = useRouter()
  const loading = ref(false)
  const spaces = ref([])
  const showDrawer = ref(false)
  const isEdit = ref(false)
  const submitting = ref(false)
  const currentSpaceId = ref(null)

  // Search state
  const searchKeyword = ref('')
  const searchResults = ref([])
  const showSearch = ref(false)
  const searching = ref(false)

  const clearSearch = () => {
    searchKeyword.value = ''
    searchResults.value = []
    showSearch.value = false
  }

  const closeSearch = () => {
    showSearch.value = false
    searchResults.value = []
  }

  const form = reactive({
    name: '',
    icon: 'folder',
    description: '',
    accessLevel: 'team',
    allowShare: true,
    allowDownload: true,
  })

  const iconOptions = [
    { label: '文件夹', value: 'folder' },
    { label: '文档', value: 'document' },
    { label: '管理', value: 'management' },
    { label: '技术', value: 'tech' },
  ]

  const accessLevelOptions = [
    { label: '公开', value: 'public' },
    { label: '团队', value: 'team' },
    { label: '私有', value: 'private' },
  ]

  const loadSpaces = async () => {
    loading.value = true
    try {
      const response = await getSpaces()
      spaces.value = response || []
    } catch (error) {
      console.error('加载空间列表失败:', error)
      window.$toast.error('加载空间列表失败')
      spaces.value = []
    } finally {
      loading.value = false
    }
  }

  const handleCreate = () => {
    isEdit.value = false
    currentSpaceId.value = null
    Object.assign(form, {
      name: '',
      icon: 'folder',
      description: '',
      accessLevel: 'team',
      allowShare: true,
      allowDownload: true,
    })
    showDrawer.value = true
  }

  const handleEdit = space => {
    isEdit.value = true
    currentSpaceId.value = space.id
    Object.assign(form, {
      name: space.name,
      icon: space.icon,
      description: space.description,
      accessLevel: space.accessLevel,
      allowShare: space.allowShare,
      allowDownload: space.allowDownload,
    })
    showDrawer.value = true
  }

  const handleSubmit = async () => {
    if (!form.name) {
      window.$toast.error('请输入空间名称')
      return
    }

    submitting.value = true
    try {
      if (isEdit.value) {
        await updateSpace(currentSpaceId.value, form)
        window.$toast.success('更新成功')
      } else {
        await createSpace(form)
        window.$toast.success('创建成功')
      }
      showDrawer.value = false
      loadSpaces()
    } catch (error) {
      console.error('保存失败:', error)
      window.$toast.error('保存失败')
    } finally {
      submitting.value = false
    }
  }

  const handleView = id => {
    router.push(`/knowledge/spaces/${id}`)
  }

  const getIconColor = icon => {
    const colors = {
      folder: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
      document: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
      management: 'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
      tech: 'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
    }
    return colors[icon] || colors.folder
  }

  const getIconClass = icon => {
    const map = {
      folder: 'icon-folder',
      document: 'icon-document',
      management: 'icon-settings',
      tech: 'icon-code',
    }
    return map[icon] || 'icon-folder'
  }

  const getAccessLevelLabel = level => {
    const map = {
      public: '公开',
      team: '团队',
      private: '私有',
    }
    return map[level] || '未知'
  }

  const formatRelativeTime = time => {
    if (!time) return ''
    return new Date(time).toLocaleDateString()
  }

  // --- Search ---
  const handleSearch = async () => {
    if (!searchKeyword.value.trim()) return
    showSearch.value = true
    searching.value = true
    try {
      const res = await searchDocuments({
        keyword: searchKeyword.value.trim(),
        limit: 20,
        type: 'fulltext',
      })
      searchResults.value = Array.isArray(res) ? res : res?.records || res?.list || res?.data || []
    } catch (error) {
      console.error('搜索失败:', error)
      searchResults.value = []
      window.$toast.error('搜索失败')
    } finally {
      searching.value = false
    }
  }

  const goToDocument = doc => {
    if (doc.spaceId) {
      router.push(`/knowledge/spaces/${doc.spaceId}`)
    }
  }

  const getContentPreview = content => {
    if (!content) return '暂无内容'
    return content.replace(/[#*`[\]()>|-]/g, '').substring(0, 120)
  }

  const onAiRefresh = target => {
    if (typeof target !== 'string') return
    if (target.startsWith('document:')) loadSpaces()
  }

  onMounted(() => {
    loadSpaces()
    window.emitter?.on('ai-data-refresh', onAiRefresh)
  })

  onUnmounted(() => {
    window.emitter?.off('ai-data-refresh', onAiRefresh)
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }
</style>
