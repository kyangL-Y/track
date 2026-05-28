<template>
  <div class="h-screen flex flex-col bg-gray-50 dark:bg-gray-900">
    <div
      class="flex items-center justify-between px-4 py-2 lg:px-6 bg-white dark:bg-gray-800 border-b border-gray-200 dark:border-gray-700 min-h-[52px]"
    >
      <div class="flex items-center gap-3">
        <button
          class="w-9 h-9 flex items-center justify-center border-none bg-transparent text-gray-500 dark:text-gray-400 cursor-pointer rounded-md hover:bg-gray-100 dark:hover:bg-gray-700 hover:text-gray-700 dark:hover:text-gray-200 transition-all duration-200"
          @click="goBack"
        >
          <i class="icon-left-arrow"></i>
        </button>
        <div class="flex-1">
          <input
            v-if="isEditingTitle"
            ref="titleInput"
            v-model="documentTitle"
            class="text-lg font-semibold border border-brandColor rounded-md px-2 py-1 outline-none bg-white dark:bg-gray-700 dark:text-white"
            @blur="saveTitle"
            @keydown.enter="saveTitle"
          />
          <h1
            v-else
            class="text-lg font-semibold text-slate-900 dark:text-slate-100 cursor-pointer m-0 px-2 py-1 rounded-md hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors duration-200"
            @click="editTitle"
          >
            {{ docData.title || '未命名文档' }}
          </h1>
          <div class="flex gap-3 mt-1">
            <span class="flex items-center gap-1 text-sm text-gray-500 dark:text-gray-400">
              <i class="icon-user text-xs"></i>
              {{ docData.createdByName || '我' }}
            </span>
            <span class="flex items-center gap-1 text-sm text-gray-500 dark:text-gray-400">
              <i class="icon-calendar text-xs"></i>
              {{ formatDate(docData.updatedAt) }}
            </span>
            <span v-if="isCollaborating" class="flex items-center gap-1 text-sm text-emerald-500">
              <i class="icon-contact text-xs"></i>
              {{ activeUsers.length }} 人正在编辑
            </span>
          </div>
        </div>
      </div>

      <div class="flex gap-1.5">
        <button
          class="w-9 h-9 flex items-center justify-center border-none bg-transparent text-gray-500 dark:text-gray-400 cursor-pointer rounded-md hover:bg-gray-100 dark:hover:bg-gray-700 transition-all duration-200"
          title="分享"
          @click="toggleShare"
        >
          <i class="icon-forward"></i>
        </button>
        <button
          :class="[
            'w-9 h-9 flex items-center justify-center border-none cursor-pointer rounded-md transition-all duration-200',
            showComments
              ? 'bg-brandColor text-white hover:bg-blue-600'
              : 'bg-transparent text-gray-500 dark:text-gray-400 hover:bg-gray-100 dark:hover:bg-gray-700',
          ]"
          title="评论"
          @click="toggleComments"
        >
          <i class="icon-message"></i>
        </button>
        <button
          class="w-9 h-9 flex items-center justify-center border-none bg-transparent text-gray-500 dark:text-gray-400 cursor-pointer rounded-md hover:bg-gray-100 dark:hover:bg-gray-700 transition-all duration-200"
          title="更多"
          @click="showMoreMenu = !showMoreMenu"
        >
          <i class="icon-more"></i>
        </button>
      </div>
    </div>

    <div class="flex-1 flex overflow-hidden">
      <!-- Left Sidebar - Table of Contents -->
      <div
        v-if="showTOC"
        class="w-full lg:w-[300px] bg-white dark:bg-gray-800 border-l-0 border-r border-gray-200 dark:border-gray-700 flex flex-col fixed lg:relative inset-y-0 right-0 lg:inset-auto z-[var(--z-modal,1050)] lg:z-auto"
      >
        <div
          class="flex items-center justify-between px-5 py-4 border-b border-gray-200 dark:border-gray-700"
        >
          <h3 class="m-0 text-base font-semibold dark:text-white">大纲</h3>
          <button
            class="w-7 h-7 flex items-center justify-center border-none bg-transparent text-gray-500 dark:text-gray-400 cursor-pointer rounded hover:bg-gray-100 dark:hover:bg-gray-700 transition-all duration-200"
            @click="showTOC = false"
          >
            <i class="icon-cross-large"></i>
          </button>
        </div>
        <div class="flex-1 px-5 py-4 overflow-y-auto">
          <div
            v-for="heading in headings"
            :key="heading.id"
            :class="[
              'px-3 py-1.5 cursor-pointer rounded-md text-sm text-gray-700 dark:text-gray-300 hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors duration-200 mb-0.5',
              heading.level === 2 ? 'pl-6 text-[13px]' : '',
              heading.level === 3 ? 'pl-9 text-xs' : '',
            ]"
            @click="scrollToHeading(heading)"
          >
            {{ heading.text }}
          </div>
        </div>
      </div>

      <!-- Main Editor -->
      <div class="flex-1 flex flex-col relative">
        <BlockEditor
          ref="blockEditor"
          v-model="documentContent"
          :document-id="documentId"
          :editable="!isReadOnly"
          :enable-collaboration="enableCollaboration"
          :user="currentUser"
          @update="handleUpdate"
          @block-add="handleBlockAdd"
          @block-update="handleBlockUpdate"
          @block-delete="handleBlockDelete"
        />

        <!-- Block Selector -->
        <BlockSelector
          :show-selector="showBlockSelector"
          :position="blockSelectorPosition"
          @select-block="handleSelectBlock"
          @close="closeBlockSelector"
        />
      </div>

      <!-- Mobile backdrop for comments sidebar -->
      <div
        v-if="showComments"
        class="fixed inset-0 bg-black/30 z-[var(--z-modal-backdrop,1040)] lg:hidden"
        @click="showComments = false"
      ></div>

      <!-- Right Sidebar - Comments/Activity -->
      <div
        v-if="showComments"
        class="w-full lg:w-[300px] bg-white dark:bg-gray-800 border-l border-gray-200 dark:border-gray-700 flex flex-col fixed lg:relative inset-y-0 right-0 lg:inset-auto z-[var(--z-modal,1050)] lg:z-auto"
      >
        <div
          class="flex items-center justify-between px-5 py-4 border-b border-gray-200 dark:border-gray-700"
        >
          <h3 class="m-0 text-base font-semibold dark:text-white">评论与活动</h3>
          <button
            class="w-7 h-7 flex items-center justify-center border-none bg-transparent text-gray-500 dark:text-gray-400 cursor-pointer rounded hover:bg-gray-100 dark:hover:bg-gray-700 transition-all duration-200"
            @click="showComments = false"
          >
            <i class="icon-cross-large"></i>
          </button>
        </div>
        <div class="flex-1 flex flex-col overflow-hidden">
          <div
            v-if="comments.length === 0"
            class="flex-1 flex flex-col items-center justify-center text-gray-400 dark:text-gray-500"
          >
            <i class="icon-message text-5xl mb-4"></i>
            <p>暂无评论</p>
          </div>
          <div
            v-for="comment in comments"
            :key="comment.id"
            class="flex gap-3 px-5 py-4 border-b border-gray-100 dark:border-gray-700"
          >
            <div class="w-8 h-8 rounded-full overflow-hidden flex-shrink-0">
              <img
                :src="comment.userAvatar"
                :alt="comment.userName"
                class="w-full h-full object-cover"
              />
            </div>
            <div class="flex-1">
              <div class="flex items-center gap-2 mb-1">
                <span class="font-medium text-sm dark:text-white">{{ comment.userName }}</span>
                <span class="text-xs text-gray-400 dark:text-gray-500">
                  {{ formatDate(comment.createdAt) }}
                </span>
              </div>
              <div class="text-sm leading-relaxed dark:text-gray-300">{{ comment.content }}</div>
            </div>
          </div>

          <!-- Add comment -->
          <div class="px-5 py-4 border-t border-gray-200 dark:border-gray-700">
            <textarea
              v-model="newComment"
              placeholder="添加评论..."
              class="w-full min-h-[80px] px-3 py-2 border border-gray-200 dark:border-gray-600 rounded-md resize-y outline-none text-sm bg-white dark:bg-gray-700 dark:text-white focus:border-brandColor transition-colors duration-200"
              @keydown.ctrl.enter="addComment"
            ></textarea>
            <button
              :disabled="!newComment.trim()"
              class="mt-2 px-4 py-1.5 bg-brandColor text-white border-none rounded-md text-sm cursor-pointer hover:bg-blue-600 transition-colors duration-200 disabled:bg-gray-400 disabled:cursor-not-allowed"
              @click="addComment"
            >
              发送
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Share Modal -->
    <div
      v-if="showShareModal"
      class="fixed inset-0 bg-black/50 flex items-center justify-center z-[var(--z-modal,1050)]"
      @click="closeShareModal"
    >
      <div
        class="bg-white dark:bg-gray-800 rounded-xl w-[calc(100vw-2rem)] max-w-[500px] overflow-hidden"
        @click.stop
      >
        <div
          class="flex items-center justify-between px-6 py-5 border-b border-gray-200 dark:border-gray-700"
        >
          <h2 class="m-0 text-lg font-semibold dark:text-white">分享文档</h2>
          <button
            class="w-7 h-7 flex items-center justify-center border-none bg-transparent text-gray-500 dark:text-gray-400 cursor-pointer rounded hover:bg-gray-100 dark:hover:bg-gray-700 transition-all duration-200"
            @click="closeShareModal"
          >
            <i class="icon-cross-large"></i>
          </button>
        </div>
        <div class="p-6">
          <div class="mb-5">
            <label class="block mb-2 text-sm font-medium dark:text-gray-300">分享链接</label>
            <div class="flex gap-2">
              <input
                :value="shareLink"
                readonly
                class="flex-1 px-3 py-2 border border-gray-200 dark:border-gray-600 rounded-md text-sm bg-gray-50 dark:bg-gray-700 dark:text-white"
              />
              <button
                class="px-4 py-2 bg-brandColor text-white border-none rounded-md text-sm cursor-pointer hover:bg-blue-600 transition-colors duration-200"
                @click="copyShareLink"
              >
                复制
              </button>
            </div>
          </div>

          <div>
            <label class="block mb-2 text-sm font-medium dark:text-gray-300">权限设置</label>
            <select
              v-model="sharePermission"
              class="w-full px-3 py-2 border border-gray-200 dark:border-gray-600 rounded-md text-sm outline-none bg-white dark:bg-gray-700 dark:text-white"
            >
              <option value="view">仅查看</option>
              <option value="comment">可评论</option>
              <option value="edit">可编辑</option>
            </select>
          </div>
        </div>
      </div>
    </div>

    <!-- More Menu -->
    <div
      v-if="showMoreMenu"
      class="absolute top-[60px] right-4 lg:right-6 bg-white dark:bg-gray-800 rounded-lg shadow-[0_4px_20px_rgba(0,0,0,0.15)] dark:shadow-[0_4px_20px_rgba(0,0,0,0.4)] overflow-hidden z-[var(--z-dropdown,1000)]"
      @click.stop
    >
      <button
        class="flex items-center gap-3 w-full px-4 py-2.5 border-none bg-transparent text-sm text-gray-700 dark:text-gray-300 cursor-pointer hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors duration-200 text-left"
        @click="exportDocument"
      >
        <i class="icon-download w-4 text-center"></i>
        导出文档
      </button>
      <button
        class="flex items-center gap-3 w-full px-4 py-2.5 border-none bg-transparent text-sm text-gray-700 dark:text-gray-300 cursor-pointer hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors duration-200 text-left"
        @click="duplicateDocument"
      >
        <i class="icon-file w-4 text-center"></i>
        复制文档
      </button>
      <button
        class="flex items-center gap-3 w-full px-4 py-2.5 border-none bg-transparent text-sm text-gray-700 dark:text-gray-300 cursor-pointer hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors duration-200 text-left"
        @click="showHistory = true"
      >
        <i class="icon-calendar w-4 text-center"></i>
        查看历史
      </button>
      <button
        class="flex items-center gap-3 w-full px-4 py-2.5 border-none bg-transparent text-sm text-red-500 dark:text-red-400 cursor-pointer hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors duration-200 text-left"
        @click="deleteDocument"
      >
        <i class="icon-delete w-4 text-center"></i>
        删除文档
      </button>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import BlockEditor from '@/components/document/BlockEditor.vue'
  import BlockSelector from '@/components/document/BlockSelector.vue'
  import { documentApi } from '@/api'
  import { useUserStore } from '@/stores/user'
  import { formatDate as _formatDate } from '@/utils/formatters'

  // Router
  const route = useRoute()
  const router = useRouter()

  // Stores
  const userStore = useUserStore()

  // Refs
  const blockEditor = ref(null)
  const titleInput = ref(null)
  let documentId = route.params.id
  const docData = ref({})
  const documentContent = ref('')
  const documentTitle = ref('')
  const isEditingTitle = ref(false)

  // UI States
  const showTOC = ref(false)
  const showComments = ref(false)
  const showShareModal = ref(false)
  const showMoreMenu = ref(false)
  const showHistory = ref(false)
  const isReadOnly = ref(false)
  const enableCollaboration = ref(false)
  const isCollaborating = ref(false)

  // Block Selector
  const showBlockSelector = ref(false)
  const blockSelectorPosition = ref({ left: '0px', top: '0px' })

  // Comments
  const comments = ref([])
  const newComment = ref('')

  // Collaboration
  const activeUsers = ref([])
  const currentUser = computed(() => ({
    name: userStore.user?.name || 'Anonymous',
    color: userStore.user?.color || '#f783ac',
    avatar:
      userStore.user?.avatar ||
      `https://api.dicebear.com/7.x/avataaars/svg?seed=${userStore.user?.name || 'Anonymous'}`,
  }))

  // Share
  const shareLink = computed(() => `${window.location.origin}/shared/${docData.value.shareToken}`)
  const sharePermission = ref('view')

  // Table of Contents
  const headings = ref([])

  // Methods
  const loadDocument = async () => {
    try {
      const response = await documentApi.getDocument(documentId)
      docData.value = response.data
      documentContent.value = response.data.content || ''
      documentTitle.value = response.data.title
      isReadOnly.value = !response.data.canEdit
      enableCollaboration.value = response.data.enableCollaboration
      await loadComments()
    } catch (error) {
      console.error('Failed to load document:', error)
      router.push('/404')
    }
  }

  const saveDocument = async () => {
    try {
      await documentApi.updateDocument(documentId, {
        title: documentTitle.value,
        content: documentContent.value,
      })
    } catch (error) {
      console.error('Failed to save document:', error)
    }
  }

  const editTitle = () => {
    isEditingTitle.value = true
    nextTick(() => {
      titleInput.value?.focus()
      titleInput.value?.select()
    })
  }

  const saveTitle = async () => {
    isEditingTitle.value = false
    if (documentTitle.value !== docData.value.title) {
      await saveDocument()
      docData.value.title = documentTitle.value
    }
  }

  const handleUpdate = async _data => {
    // Debounced save
    if (window.saveTimeout) {
      clearTimeout(window.saveTimeout)
    }
    window.saveTimeout = setTimeout(() => {
      saveDocument()
    }, 1000)

    // Update headings for TOC
    updateHeadings()
  }

  const updateHeadings = () => {
    // Extract headings from document content for TOC
    if (!documentContent.value) {
      headings.value = []
      return
    }

    // Parse headings from HTML content without injecting into the live DOM.
    // DOMParser doesn't execute scripts and keeps this as a pure parse step.
    const doc = new DOMParser().parseFromString(documentContent.value, 'text/html')
    const headingElements = doc.querySelectorAll('h1, h2, h3')

    headings.value = Array.from(headingElements).map((heading, index) => ({
      id: `heading-${index}`,
      text: heading.textContent,
      level: parseInt(heading.tagName.charAt(1)),
    }))
  }

  // Other methods
  const loadComments = async () => {
    try {
      const response = await documentApi.getComments(documentId)
      comments.value = response.data || []
    } catch (error) {
      console.error('Failed to load comments:', error)
    }
  }

  const addComment = async () => {
    if (!newComment.value.trim()) return

    try {
      const response = await documentApi.addComment(documentId, {
        content: newComment.value.trim(),
      })
      comments.value.unshift(response.data)
      newComment.value = ''
    } catch (error) {
      console.error('Failed to add comment:', error)
    }
  }

  const formatDate = date => (date ? _formatDate(date) : '')

  const toggleShare = () => {
    showShareModal.value = !showShareModal.value
    showMoreMenu.value = false
  }

  const closeShareModal = () => {
    showShareModal.value = false
  }

  const copyShareLink = async () => {
    try {
      await navigator.clipboard.writeText(shareLink.value)
      // Show toast notification
    } catch (error) {
      console.error('Failed to copy link:', error)
    }
  }

  const toggleComments = () => {
    showComments.value = !showComments.value
    showTOC.value = false
  }

  const scrollToHeading = heading => {
    const element = document.getElementById(heading.id)
    if (element) {
      element.scrollIntoView({ behavior: 'smooth' })
    }
  }

  const exportDocument = () => {
    showMoreMenu.value = false
    // Export logic
  }

  const duplicateDocument = async () => {
    showMoreMenu.value = false
    try {
      const response = await documentApi.duplicateDocument(documentId)
      router.push(`/documents/${response.data.id}`)
    } catch (error) {
      console.error('Failed to duplicate document:', error)
    }
  }

  const deleteDocument = async () => {
    showMoreMenu.value = false
    if (confirm('确定要删除这个文档吗？此操作不可撤销。')) {
      try {
        await documentApi.deleteDocument(documentId)
        router.push('/knowledge')
      } catch (error) {
        console.error('Failed to delete document:', error)
      }
    }
  }

  const handleBlockAdd = _block => {
    // Handle block addition
  }

  const handleBlockUpdate = _block => {
    // Handle block update
  }

  const handleBlockDelete = _blockId => {
    // Handle block deletion
  }

  const handleSelectBlock = _type => {
    // Handle block selection
  }

  const closeBlockSelector = () => {
    showBlockSelector.value = false
  }

  const goBack = () => {
    router.go(-1)
  }

  onMounted(() => {
    loadDocument()

    // Close dropdowns when clicking outside
    document.addEventListener('click', e => {
      if (!e.target.closest('.relative')) {
        showMoreMenu.value = false
      }
    })
  })

  onBeforeUnmount(() => {
    if (window.saveTimeout) {
      clearTimeout(window.saveTimeout)
    }
  })
</script>
