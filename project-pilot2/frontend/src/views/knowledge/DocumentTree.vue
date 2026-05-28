<template>
  <div
    class="flex flex-col gap-3"
    :class="
      isFullscreen ? 'fixed inset-0 z-50 bg-gray-100 dark:bg-gray-950 p-4' : 'h-[calc(100vh-100px)]'
    "
  >
    <!-- Header -->
    <div class="flex items-center justify-between">
      <div class="flex items-center gap-2">
        <button class="text-gray-500 hover:text-brandColor" @click="router.push('/knowledge')">
          <span class="icon-left-arrow text-xl"></span>
        </button>
        <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">
          {{ spaceName || '加载中...' }}
        </h1>
      </div>
      <div class="flex items-center gap-2">
        <button class="secondary-button" @click="showMembers = !showMembers">
          <span class="text-sm">👥</span>
          成员
        </button>
        <button class="primary-button" @click="showTemplateModal = true">
          <span class="icon-add text-xl"></span>
          新建文档
        </button>
      </div>
    </div>

    <div class="flex flex-1 gap-3 overflow-hidden">
      <!-- Left Tree -->
      <div
        v-show="!isFullscreen"
        class="w-80 flex flex-col rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900"
      >
        <div class="p-3 border-b border-gray-200 dark:border-gray-800">
          <Input v-model="filterText" placeholder="搜索文档..." class="w-full" />
        </div>
        <div class="flex-1 overflow-y-auto p-2">
          <div v-if="loading" class="flex justify-center py-4">
            <div
              class="h-6 w-6 animate-spin rounded-full border-2 border-gray-200 border-t-brandColor"
            ></div>
          </div>
          <div v-else class="flex flex-col gap-0.5">
            <div
              v-for="node in filteredTreeData"
              :key="node.id"
              class="group relative flex items-center gap-2 py-2 rounded-md cursor-pointer transition-all duration-150"
              :class="
                currentDocument?.id === node.id
                  ? 'bg-blue-50 text-brandColor dark:bg-blue-900/20'
                  : 'hover:bg-gray-50 dark:hover:bg-gray-800 text-gray-700 dark:text-gray-300'
              "
              :style="{ paddingLeft: 12 + (node.depth ?? 0) * 16 + 'px' }"
              @click="handleNodeClick(node)"
            >
              <!-- Active indicator bar -->
              <div
                v-if="currentDocument?.id === node.id"
                class="absolute left-0 top-1/2 -translate-y-1/2 w-1 h-5 rounded-r bg-brandColor"
              ></div>
              <span
                :class="
                  node.type === 'folder'
                    ? 'icon-folder text-yellow-500 shrink-0'
                    : 'icon-document text-blue-500 shrink-0'
                "
              ></span>
              <span class="truncate flex-1 min-w-0">{{ node.title }}</span>
              <button
                class="opacity-0 group-hover:opacity-100 text-red-400 hover:text-red-600 hover:bg-red-50 dark:hover:bg-red-900/20 text-xs p-1 rounded transition-opacity"
                title="删除"
                @click.stop="handleDeleteDocument(node)"
              >
                ✕
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- Right Preview / Editor -->
      <div
        class="flex-1 flex rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900 overflow-hidden"
      >
        <!-- Main Content Area -->
        <div class="flex-1 flex flex-col min-w-0">
          <div v-if="currentDocument" class="flex flex-col h-full">
            <!-- View Mode Header -->
            <div
              v-if="!isEditing"
              class="flex items-center justify-between border-b border-gray-200 px-6 py-4 dark:border-gray-800"
            >
              <h2 class="text-2xl font-bold text-gray-800 dark:text-white truncate">
                {{ currentDocument.title }}
              </h2>
              <div class="flex items-center gap-2">
                <button
                  class="icon-btn"
                  :class="isFavorited ? 'text-yellow-500' : ''"
                  :title="isFavorited ? '取消收藏' : '收藏'"
                  @click="toggleFavorite"
                >
                  <i :class="isFavorited ? 'fas fa-star' : 'far fa-star'"></i>
                </button>
                <button
                  class="icon-btn"
                  :class="isFollowed ? 'text-blue-500' : ''"
                  :title="isFollowed ? '取消关注' : '关注'"
                  @click="toggleFollow"
                >
                  <i :class="isFollowed ? 'fas fa-bell' : 'far fa-bell'"></i>
                </button>
                <button
                  class="icon-btn"
                  :class="showComments ? 'text-brandColor bg-blue-50 dark:bg-blue-900/20' : ''"
                  title="评论"
                  @click="toggleComments"
                >
                  <i class="far fa-comment-dots"></i>
                  <span v-if="comments.length" class="text-xs ml-0.5">{{ comments.length }}</span>
                </button>
                <button
                  class="icon-btn"
                  :class="showVersions ? 'text-brandColor bg-blue-50 dark:bg-blue-900/20' : ''"
                  title="版本历史"
                  @click="toggleVersions"
                >
                  <i class="fas fa-history"></i>
                </button>
                <div class="relative">
                  <button
                    class="icon-btn"
                    :class="showExportMenu ? 'text-brandColor bg-blue-50 dark:bg-blue-900/20' : ''"
                    title="导出"
                    @click="showExportMenu = !showExportMenu"
                  >
                    <i class="fas fa-download"></i>
                  </button>
                  <div
                    v-if="showExportMenu"
                    class="absolute right-0 mt-1 w-48 bg-white dark:bg-gray-800 rounded-lg shadow-lg border border-gray-200 dark:border-gray-700 py-1 z-10"
                  >
                    <button
                      class="w-full text-left px-4 py-2 text-sm text-gray-700 dark:text-gray-200 hover:bg-gray-50 dark:hover:bg-gray-700 flex items-center gap-2"
                      @click="exportMarkdown"
                    >
                      <span>📄</span>
                      <span>导出 Markdown</span>
                    </button>
                    <button
                      class="w-full text-left px-4 py-2 text-sm text-gray-700 dark:text-gray-200 hover:bg-gray-50 dark:hover:bg-gray-700 flex items-center gap-2"
                      @click="exportHTML"
                    >
                      <span>📝</span>
                      <span>导出 HTML</span>
                    </button>
                    <button
                      class="w-full text-left px-4 py-2 text-sm text-gray-700 dark:text-gray-200 hover:bg-gray-50 dark:hover:bg-gray-700 flex items-center gap-2"
                      @click="copyToClipboard"
                    >
                      <span>📋</span>
                      <span>复制到剪贴板</span>
                    </button>
                  </div>
                </div>
                <button class="secondary-button" @click="handleEdit">编辑</button>
              </div>
            </div>

            <!-- Edit Mode Header -->
            <div
              v-else
              class="flex items-center justify-between border-b border-gray-200 px-4 py-3 dark:border-gray-800 bg-gray-50 dark:bg-gray-800/50"
            >
              <Input v-model="editForm.title" class="w-1/3" placeholder="文档标题" />
              <div class="flex items-center gap-2">
                <span class="hidden text-xs text-gray-400 md:inline-flex">所见即所得编辑</span>
                <span v-if="autoSaveStatus" class="text-xs text-gray-400 mr-1">
                  {{ autoSaveStatus }}
                </span>
                <button
                  class="icon-btn"
                  :title="isFullscreen ? '退出全屏' : '全屏编辑'"
                  @click="isFullscreen = !isFullscreen"
                >
                  <i :class="isFullscreen ? 'fas fa-compress' : 'fas fa-expand'"></i>
                </button>
                <button class="secondary-button" @click="cancelEdit">取消</button>
                <button class="primary-button" @click="saveDocument">保存</button>
              </div>
            </div>

            <!-- Meta Info (View Mode) -->
            <div
              v-if="!isEditing"
              class="flex items-center gap-4 px-6 py-2 border-b border-gray-100 bg-gray-50/50 dark:border-gray-800 dark:bg-gray-800/50 text-xs text-gray-500"
            >
              <span>创建人: {{ currentDocument.creatorName || 'Unknown' }}</span>
              <span>更新时间: {{ formatTime(currentDocument.updatedAt) }}</span>
              <span>字数: {{ (currentDocument.content || '').length }}</span>
            </div>

            <!-- Content Area -->
            <div class="flex-1 overflow-hidden">
              <div v-if="!isEditing" class="h-full overflow-y-auto px-6 py-6">
                <div class="mx-auto w-full max-w-4xl">
                  <div
                    v-safe-html="renderedContent"
                    class="knowledge-rendered-content prose dark:prose-invert max-w-none"
                  ></div>
                </div>
              </div>
              <div v-else class="flex h-full flex-col bg-slate-50/40 dark:bg-gray-900">
                <div
                  class="flex items-center justify-between border-b border-gray-200 px-4 py-2 text-xs text-gray-500 dark:border-gray-800 dark:text-gray-400"
                >
                  <span>编辑结果即最终展示效果</span>
                  <span>自动转 Markdown 保存 · Ctrl/Cmd + S 保存</span>
                </div>
                <div class="min-h-0 flex-1 p-4">
                  <BlockEditor
                    ref="editorRef"
                    v-model="editForm.html"
                    class="knowledge-block-editor h-full"
                    :document-id="String(currentDocument.id)"
                    placeholder="开始编写文档内容，看到的就是最终展示效果"
                    @update="handleEditorUpdate"
                  />
                </div>
              </div>
            </div>
          </div>

          <div v-else class="flex flex-col items-center justify-center h-full text-gray-400">
            <span class="icon-document text-6xl mb-4 text-gray-300"></span>
            <p>请选择左侧文档查看详情</p>
          </div>
        </div>

        <!-- Right Sidebar: Comments Panel -->
        <div
          v-if="currentDocument && !isEditing && showComments"
          class="w-96 flex flex-col border-l border-gray-200 dark:border-gray-700 bg-gray-50 dark:bg-gray-800/50"
        >
          <div
            class="flex items-center justify-between px-4 py-3 border-b border-gray-200 dark:border-gray-700"
          >
            <h3 class="text-sm font-semibold text-gray-700 dark:text-gray-200">
              评论 ({{ comments.length }})
            </h3>
            <div class="flex items-center gap-2">
              <select
                v-model="commentFilter"
                class="text-xs border border-gray-200 dark:border-gray-600 rounded px-2 py-1 bg-white dark:bg-gray-700 dark:text-gray-200"
              >
                <option value="all">全部</option>
                <option value="open">未解决</option>
                <option value="resolved">已解决</option>
              </select>
              <button
                class="text-gray-400 hover:text-gray-600 dark:hover:text-gray-300"
                @click="showComments = false"
              >
                ✕
              </button>
            </div>
          </div>

          <!-- Comment List -->
          <div class="flex-1 overflow-y-auto px-4 py-3 space-y-4">
            <div v-if="commentsLoading" class="flex justify-center py-8">
              <div
                class="h-5 w-5 animate-spin rounded-full border-2 border-gray-200 border-t-brandColor"
              ></div>
            </div>
            <div
              v-else-if="filteredComments.length === 0"
              class="text-center text-gray-400 text-sm py-8"
            >
              暂无评论
            </div>
            <div
              v-for="comment in filteredComments"
              v-else
              :key="comment.id"
              class="bg-white dark:bg-gray-800 rounded-lg shadow-sm border border-gray-100 dark:border-gray-700"
            >
              <!-- Main Comment -->
              <div class="p-3">
                <div class="flex items-center justify-between mb-2">
                  <div class="flex items-center gap-2">
                    <div
                      class="w-6 h-6 rounded-full bg-brandColor text-white text-xs flex items-center justify-center"
                    >
                      {{ (comment.userName || 'U').charAt(0) }}
                    </div>
                    <span class="text-sm font-medium text-gray-700 dark:text-gray-200">
                      {{ comment.userName || '用户' + comment.userId }}
                    </span>
                    <span class="text-xs text-gray-400">
                      {{ formatTimeAgo(comment.createdAt) }}
                    </span>
                  </div>
                  <div class="flex items-center gap-1">
                    <span
                      v-if="comment.status === 'resolved'"
                      class="text-xs bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-400 px-1.5 py-0.5 rounded"
                    >
                      已解决
                    </span>
                    <span
                      v-else
                      class="text-xs bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-400 px-1.5 py-0.5 rounded"
                    >
                      待处理
                    </span>
                  </div>
                </div>
                <!-- Quoted text -->
                <div
                  v-if="comment.quoteText"
                  class="mb-2 pl-3 border-l-2 border-gray-300 dark:border-gray-600 text-xs text-gray-500 dark:text-gray-400 italic"
                >
                  {{ comment.quoteText }}
                </div>
                <p class="text-sm text-gray-600 dark:text-gray-300 whitespace-pre-wrap">
                  {{ comment.content }}
                </p>
                <!-- Comment actions -->
                <div
                  class="flex items-center gap-2 mt-2 pt-2 border-t border-gray-50 dark:border-gray-700/50"
                >
                  <button
                    class="text-xs text-gray-400 hover:text-brandColor"
                    @click="startReply(comment)"
                  >
                    回复
                  </button>
                  <button
                    v-if="comment.status === 'open'"
                    class="text-xs text-gray-400 hover:text-green-600"
                    @click="resolveComment(comment.id)"
                  >
                    标记解决
                  </button>
                  <button
                    v-else
                    class="text-xs text-gray-400 hover:text-blue-600"
                    @click="reopenComment(comment.id)"
                  >
                    重新打开
                  </button>
                  <button
                    class="text-xs text-gray-400 hover:text-red-500"
                    @click="deleteComment(comment.id)"
                  >
                    删除
                  </button>
                </div>
              </div>
              <!-- Replies -->
              <div
                v-if="comment.replies && comment.replies.length"
                class="border-t border-gray-100 dark:border-gray-700 bg-gray-50/50 dark:bg-gray-800/80"
              >
                <div
                  v-for="reply in comment.replies"
                  :key="reply.id"
                  class="px-3 py-2 border-b border-gray-50 dark:border-gray-700/50 last:border-b-0"
                >
                  <div class="flex items-center gap-2 mb-1">
                    <div
                      class="w-5 h-5 rounded-full bg-gray-400 text-white text-xs flex items-center justify-center"
                    >
                      {{ (reply.userName || 'U').charAt(0) }}
                    </div>
                    <span class="text-xs font-medium text-gray-600 dark:text-gray-300">
                      {{ reply.userName || '用户' + reply.userId }}
                    </span>
                    <span class="text-xs text-gray-400">{{ formatTimeAgo(reply.createdAt) }}</span>
                  </div>
                  <p class="text-xs text-gray-500 dark:text-gray-400 whitespace-pre-wrap ml-7">
                    {{ reply.content }}
                  </p>
                  <div class="ml-7 mt-1">
                    <button
                      class="text-xs text-gray-400 hover:text-red-500"
                      @click="deleteComment(reply.id)"
                    >
                      删除
                    </button>
                  </div>
                </div>
              </div>
              <!-- Reply Input (for this comment) -->
              <div
                v-if="replyTarget?.id === comment.id"
                class="border-t border-gray-100 dark:border-gray-700 p-3"
              >
                <textarea
                  v-model="replyContent"
                  rows="2"
                  class="w-full text-sm border border-gray-200 dark:border-gray-600 rounded-md p-2 bg-white dark:bg-gray-700 dark:text-gray-200 focus:outline-none focus:ring-1 focus:ring-brandColor resize-none"
                  placeholder="输入回复..."
                ></textarea>
                <div class="flex justify-end gap-2 mt-2">
                  <button class="text-xs text-gray-400 hover:text-gray-600" @click="cancelReply">
                    取消
                  </button>
                  <button
                    class="text-xs bg-brandColor text-white px-3 py-1 rounded hover:bg-blue-700"
                    @click="submitReply(comment.id)"
                  >
                    回复
                  </button>
                </div>
              </div>
            </div>
          </div>

          <!-- New Comment Input -->
          <div class="border-t border-gray-200 dark:border-gray-700 p-4">
            <textarea
              v-model="newComment"
              rows="3"
              class="w-full text-sm border border-gray-200 dark:border-gray-600 rounded-md p-2 bg-white dark:bg-gray-700 dark:text-gray-200 focus:outline-none focus:ring-1 focus:ring-brandColor resize-none"
              placeholder="添加评论..."
            ></textarea>
            <div class="flex justify-end mt-2">
              <button
                class="text-sm bg-brandColor text-white px-4 py-1.5 rounded-md hover:bg-blue-700 disabled:opacity-50"
                :disabled="!newComment.trim()"
                @click="submitComment"
              >
                发表评论
              </button>
            </div>
          </div>
        </div>

        <!-- Right Sidebar: Version History Panel -->
        <div
          v-if="currentDocument && !isEditing && showVersions"
          class="w-96 flex flex-col border-l border-gray-200 dark:border-gray-700 bg-gray-50 dark:bg-gray-800/50"
        >
          <div
            class="flex items-center justify-between px-4 py-3 border-b border-gray-200 dark:border-gray-700"
          >
            <h3 class="text-sm font-semibold text-gray-700 dark:text-gray-200">版本历史</h3>
            <button
              class="text-gray-400 hover:text-gray-600 dark:hover:text-gray-300"
              @click="showVersions = false"
            >
              ✕
            </button>
          </div>
          <div class="flex-1 overflow-y-auto">
            <div v-if="versionsLoading" class="flex justify-center py-8">
              <div
                class="h-5 w-5 animate-spin rounded-full border-2 border-gray-200 border-t-brandColor"
              ></div>
            </div>
            <div v-else-if="versions.length === 0" class="text-center text-gray-400 text-sm py-8">
              暂无版本记录
            </div>
            <div v-else class="divide-y divide-gray-100 dark:divide-gray-700">
              <div
                v-for="ver in versions"
                :key="ver.id"
                class="px-4 py-3 hover:bg-white dark:hover:bg-gray-800 transition-colors"
              >
                <div class="flex items-center justify-between">
                  <div>
                    <span class="text-sm font-medium text-gray-700 dark:text-gray-200">
                      v{{ ver.version }}
                    </span>
                    <span class="text-xs text-gray-400 ml-2">{{ formatTime(ver.createdAt) }}</span>
                  </div>
                  <button
                    v-if="ver.version !== currentDocument.version"
                    class="text-xs text-brandColor hover:text-blue-700"
                    @click="restoreVersion(ver.version)"
                  >
                    恢复
                  </button>
                  <span v-else class="text-xs text-green-500">当前版本</span>
                </div>
                <p v-if="ver.changeLog" class="text-xs text-gray-500 dark:text-gray-400 mt-1">
                  {{ ver.changeLog }}
                </p>
                <p class="text-xs text-gray-400 mt-1">{{ ver.title }}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Members Management Modal -->
    <div
      v-if="showMembers"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/50"
      @click.self="showMembers = false"
    >
      <div
        class="bg-white dark:bg-gray-900 rounded-xl shadow-2xl w-[500px] max-h-[70vh] flex flex-col border border-gray-200 dark:border-gray-700"
      >
        <div
          class="flex items-center justify-between px-6 py-4 border-b border-gray-200 dark:border-gray-700"
        >
          <h3 class="text-lg font-bold text-gray-800 dark:text-white">空间成员管理</h3>
          <button
            class="text-gray-400 hover:text-gray-600 dark:hover:text-gray-300 text-xl"
            @click="showMembers = false"
          >
            ✕
          </button>
        </div>

        <!-- Add Member -->
        <div class="px-6 py-3 border-b border-gray-100 dark:border-gray-800">
          <div class="flex gap-2">
            <input
              v-model="newMemberUserId"
              type="number"
              class="flex-1 text-sm border border-gray-200 dark:border-gray-600 rounded-md px-3 py-1.5 bg-white dark:bg-gray-800 dark:text-gray-200 focus:outline-none focus:ring-1 focus:ring-brandColor"
              placeholder="输入用户ID"
            />
            <select
              v-model="newMemberPrivilege"
              class="text-sm border border-gray-200 dark:border-gray-600 rounded-md px-2 py-1.5 bg-white dark:bg-gray-800 dark:text-gray-200"
            >
              <option value="viewer">浏览者</option>
              <option value="editor">编辑者</option>
              <option value="admin">管理员</option>
            </select>
            <button
              class="text-sm bg-brandColor text-white px-4 py-1.5 rounded-md hover:bg-blue-700"
              @click="addMember"
            >
              添加
            </button>
          </div>
        </div>

        <!-- Member List -->
        <div class="flex-1 overflow-y-auto">
          <div v-if="membersLoading" class="flex justify-center py-8">
            <div
              class="h-5 w-5 animate-spin rounded-full border-2 border-gray-200 border-t-brandColor"
            ></div>
          </div>
          <div v-else-if="members.length === 0" class="text-center text-gray-400 text-sm py-8">
            暂无成员
          </div>
          <div v-else class="divide-y divide-gray-100 dark:divide-gray-800">
            <div
              v-for="member in members"
              :key="member.id"
              class="flex items-center justify-between px-6 py-3 hover:bg-gray-50 dark:hover:bg-gray-800"
            >
              <div class="flex items-center gap-3">
                <div
                  class="w-8 h-8 rounded-full bg-brandColor text-white text-sm flex items-center justify-center"
                >
                  {{ (member.userName || 'U').charAt(0) }}
                </div>
                <div>
                  <span class="text-sm font-medium text-gray-700 dark:text-gray-200">
                    {{ member.userName || '用户' + member.userId }}
                  </span>
                  <span class="text-xs text-gray-400 ml-2">ID: {{ member.userId }}</span>
                </div>
              </div>
              <div class="flex items-center gap-2">
                <select
                  :value="member.privilege"
                  class="text-xs border border-gray-200 dark:border-gray-600 rounded px-2 py-1 bg-white dark:bg-gray-700 dark:text-gray-200"
                  @change="updateMemberPrivilege(member.id, $event.target.value)"
                >
                  <option value="viewer">浏览者</option>
                  <option value="editor">编辑者</option>
                  <option value="admin">管理员</option>
                </select>
                <button
                  class="text-xs text-red-400 hover:text-red-600"
                  @click="removeMember(member.id)"
                >
                  移除
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Template Picker Modal -->
    <div
      v-if="showTemplateModal"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/50"
      @click.self="showTemplateModal = false"
    >
      <div
        class="bg-white dark:bg-gray-900 rounded-xl shadow-2xl w-[700px] max-h-[80vh] flex flex-col border border-gray-200 dark:border-gray-700"
      >
        <!-- Modal Header -->
        <div
          class="flex items-center justify-between px-6 py-4 border-b border-gray-200 dark:border-gray-700"
        >
          <h3 class="text-lg font-bold text-gray-800 dark:text-white">新建文档</h3>
          <button
            class="text-gray-400 hover:text-gray-600 dark:hover:text-gray-300 text-xl"
            @click="showTemplateModal = false"
          >
            ✕
          </button>
        </div>

        <!-- Category Filter -->
        <div
          class="flex items-center gap-2 px-6 py-3 border-b border-gray-100 dark:border-gray-800"
        >
          <button
            v-for="cat in templateCategories"
            :key="cat.value"
            class="px-3 py-1 text-xs rounded-full transition-colors"
            :class="
              selectedCategory === cat.value
                ? 'bg-brandColor text-white'
                : 'bg-gray-100 text-gray-600 hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-300 dark:hover:bg-gray-700'
            "
            @click="selectedCategory = cat.value"
          >
            {{ cat.label }}
          </button>
        </div>

        <!-- Template Grid -->
        <div class="flex-1 overflow-y-auto p-6">
          <div class="grid grid-cols-3 gap-4">
            <!-- Blank Document Option -->
            <div
              class="group flex flex-col items-center gap-3 p-4 rounded-lg border-2 border-dashed border-gray-300 dark:border-gray-600 hover:border-brandColor dark:hover:border-brandColor cursor-pointer transition-colors"
              @click="handleCreateDocument"
            >
              <div
                class="w-12 h-12 rounded-lg bg-gray-100 dark:bg-gray-800 flex items-center justify-center text-2xl text-gray-400 group-hover:text-brandColor"
              >
                +
              </div>
              <span class="text-sm font-medium text-gray-600 dark:text-gray-300">空白文档</span>
              <span class="text-xs text-gray-400">从零开始</span>
            </div>

            <!-- Template Cards -->
            <div
              v-for="tpl in filteredTemplates"
              :key="tpl.id"
              class="group flex flex-col gap-3 p-4 rounded-lg border border-gray-200 dark:border-gray-700 hover:border-brandColor hover:shadow-md dark:hover:border-brandColor cursor-pointer transition-all"
              @click="handleCreateFromTemplate(tpl)"
            >
              <div
                class="w-12 h-12 rounded-lg bg-blue-50 dark:bg-blue-900/20 flex items-center justify-center text-2xl"
              >
                {{ getCategoryIcon(tpl.category) }}
              </div>
              <div>
                <span class="text-sm font-medium text-gray-700 dark:text-gray-200 block">
                  {{ tpl.name }}
                </span>
                <span class="text-xs text-gray-400 line-clamp-2 mt-1">
                  {{ tpl.description || '暂无描述' }}
                </span>
              </div>
              <div class="flex items-center gap-2 mt-auto">
                <span
                  v-if="tpl.category"
                  class="text-xs bg-gray-100 dark:bg-gray-800 text-gray-500 dark:text-gray-400 px-2 py-0.5 rounded"
                >
                  {{ tpl.category }}
                </span>
                <span class="text-xs text-gray-400">{{ tpl.usageCount || 0 }}次使用</span>
              </div>
            </div>
          </div>

          <div
            v-if="filteredTemplates.length === 0 && templatesLoaded"
            class="text-center text-gray-400 text-sm py-8"
          >
            暂无模板，请选择"空白文档"开始
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import BlockEditor from '@/components/document/BlockEditor.vue'
  import { DOCUMENT_TEMPLATES, TEMPLATE_CATEGORIES, getCategoryIcon } from './templates.js'
  import { extractList, formatTime, formatTimeAgo } from './utils.js'
  import { useMarkdownEditor } from './composables/useMarkdownEditor.js'
  import { useDocumentComments } from './composables/useDocumentComments.js'
  import { useDocumentVersions } from './composables/useDocumentVersions.js'
  import { useDocumentActions } from './composables/useDocumentActions.js'
  import { useSpaceMembers } from './composables/useSpaceMembers.js'
  import { useDocumentExport } from './composables/useDocumentExport.js'
  import {
    getSpace,
    getDocumentTree,
    getDocument,
    createDocumentInSpace,
    deleteDocument,
  } from '@/api/knowledge'

  const route = useRoute()
  const router = useRouter()
  const spaceId = computed(() => route.params.id)

  // --- Core tree state ---
  const loading = ref(false)
  const spaceName = ref('')
  const treeData = ref([])
  const currentDocument = ref(null)
  const filterText = ref('')

  const filteredTreeData = computed(() => {
    if (!filterText.value) return treeData.value
    return treeData.value.filter(n =>
      n.title.toLowerCase().includes(filterText.value.toLowerCase())
    )
  })

  // --- Composables ---
  const editor = useMarkdownEditor(currentDocument, spaceId, treeData)
  const {
    isEditing,
    isFullscreen,
    autoSaveStatus,
    editorRef,
    editForm,
    renderedContent,
    handleEditorUpdate,
    handleGlobalKeydown,
    handleEdit,
    cancelEdit,
    saveDocument,
    cleanup: editorCleanup,
  } = editor

  const commentsCmp = useDocumentComments(currentDocument)
  const {
    showComments,
    commentsLoading,
    comments,
    newComment,
    replyTarget,
    replyContent,
    commentFilter,
    filteredComments,
    toggleComments: _toggleComments,
    submitComment,
    startReply,
    cancelReply,
    submitReply,
    resolveComment,
    reopenComment,
    deleteComment,
  } = commentsCmp

  const versionsCmp = useDocumentVersions(currentDocument)
  const {
    showVersions,
    versionsLoading,
    versions,
    toggleVersions: _toggleVersions,
    restoreVersion,
  } = versionsCmp

  // Coordinate comments/versions panels (only one open at a time)
  const toggleComments = () => {
    showVersions.value = false
    _toggleComments()
  }
  const toggleVersions = () => {
    showComments.value = false
    _toggleVersions()
  }

  const { isFavorited, isFollowed, toggleFavorite, toggleFollow, checkDocumentStatus } =
    useDocumentActions(currentDocument)

  const {
    showMembers,
    membersLoading,
    members,
    newMemberUserId,
    newMemberPrivilege,
    loadMembers,
    addMember,
    updateMemberPrivilege,
    removeMember,
  } = useSpaceMembers(spaceId)

  const { showExportMenu, exportMarkdown, exportHTML, copyToClipboard } = useDocumentExport(
    currentDocument,
    renderedContent
  )

  // --- Template state ---
  const showTemplateModal = ref(false)
  const templates = ref(DOCUMENT_TEMPLATES)
  const templatesLoaded = ref(true)
  const selectedCategory = ref('all')
  const templateCategories = TEMPLATE_CATEGORIES

  const filteredTemplates = computed(() => {
    if (selectedCategory.value === 'all') return templates.value
    return templates.value.filter(t => t.category === selectedCategory.value)
  })

  // --- Document tree CRUD ---
  const loadDocumentTree = async () => {
    loading.value = true
    try {
      const spaceRes = await getSpace(spaceId.value)
      const space = spaceRes?.data || spaceRes
      spaceName.value = space?.name || '知识空间'
      const res = await getDocumentTree(spaceId.value)
      treeData.value = extractList(res)
    } catch (error) {
      console.error('加载文档树失败:', error)
      window.$toast.error('加载文档树失败')
      treeData.value = []
    } finally {
      loading.value = false
    }
  }

  const handleNodeClick = async node => {
    if (node.type === 'folder') return
    if (isEditing.value) {
      if (!confirm('当前文档未保存，确定要切换吗？')) return
      isEditing.value = false
    }
    try {
      const res = await getDocument(node.id)
      currentDocument.value = res?.data || res
      showComments.value = false
      showVersions.value = false
      comments.value = []
      versions.value = []
      checkDocumentStatus()
    } catch (error) {
      console.error('加载文档详情失败:', error)
      window.$toast.error('加载文档详情失败')
    }
  }

  const handleCreateDocument = async () => {
    try {
      const res = await createDocumentInSpace(spaceId.value, {
        title: '未命名文档',
        content: '',
      })
      const newDoc = res?.data || res
      treeData.value.push(newDoc)
      currentDocument.value = newDoc
      showTemplateModal.value = false
      handleEdit()
      window.$toast.success('文档创建成功')
    } catch (error) {
      console.error('创建文档失败:', error)
      window.$toast.error('创建文档失败')
    }
  }

  const handleDeleteDocument = async node => {
    if (!confirm(`确定要删除文档「${node.title}」吗？`)) return
    try {
      await deleteDocument(node.id)
      treeData.value = treeData.value.filter(n => n.id !== node.id)
      if (currentDocument.value?.id === node.id) {
        currentDocument.value = null
        isEditing.value = false
      }
      window.$toast.success('文档已删除')
    } catch (error) {
      console.error('删除文档失败:', error)
      window.$toast.error('删除文档失败')
    }
  }

  const handleCreateFromTemplate = async tpl => {
    try {
      const res = await createDocumentInSpace(spaceId.value, {
        title: tpl.name,
        content: tpl.content,
      })
      const newDoc = res?.data || res
      treeData.value.push(newDoc)
      currentDocument.value = newDoc
      showTemplateModal.value = false
      handleEdit()
      window.$toast.success('已从模板创建文档')
    } catch (e) {
      console.error('从模板创建失败:', e)
      window.$toast.error('从模板创建失败')
    }
  }

  // --- Lifecycle ---
  onMounted(() => {
    loadDocumentTree()
    document.addEventListener('keydown', handleGlobalKeydown)
    document.addEventListener('click', e => {
      if (showExportMenu.value && !e.target.closest('.relative')) {
        showExportMenu.value = false
      }
    })
  })

  watch(showMembers, val => {
    if (val) loadMembers()
  })

  onUnmounted(() => {
    document.removeEventListener('keydown', handleGlobalKeydown)
    editorCleanup()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-white px-3 py-1.5 text-sm font-semibold text-gray-900 shadow-sm ring-1 ring-inset ring-gray-300 hover:bg-gray-50 dark:bg-gray-800 dark:text-gray-200 dark:ring-gray-700 dark:hover:bg-gray-700;
  }

  .icon-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 32px;
    height: 32px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: #64748b;
    font-size: 14px;
    cursor: pointer;
    transition: all 0.15s;
  }
  .icon-btn:hover {
    background: #f1f5f9;
    color: #334155;
  }
  :deep(.dark) .icon-btn:hover {
    background: #1e293b;
    color: #e2e8f0;
  }

  .knowledge-block-editor {
    height: 100%;
  }

  :deep(.knowledge-block-editor .block-editor) {
    @apply h-full border-gray-200 shadow-sm dark:border-gray-800;
  }

  :deep(.knowledge-block-editor .editor-toolbar) {
    @apply sticky top-0 z-10 border-gray-200 bg-white/90 backdrop-blur dark:border-gray-800 dark:bg-gray-900/90;
  }

  :deep(.knowledge-block-editor .editor-content) {
    @apply h-[calc(100%-57px)] max-h-none min-h-0 bg-white dark:bg-gray-900;
  }

  :deep(.knowledge-block-editor .editor-content .ProseMirror) {
    @apply mx-auto min-h-full max-w-4xl px-6 py-6 text-[15px] leading-7 text-slate-800 dark:text-slate-100;
  }

  :deep(.knowledge-rendered-content) {
    @apply text-[15px] leading-7 text-slate-800 dark:text-slate-100;
  }

  :deep(.prose pre) {
    @apply bg-gray-900 rounded-lg overflow-x-auto;
  }

  :deep(.prose pre code) {
    @apply text-sm leading-relaxed;
  }

  :deep(.prose code:not(pre code)) {
    @apply bg-gray-100 dark:bg-gray-800 px-1.5 py-0.5 rounded text-sm text-red-600 dark:text-red-400;
  }

  :deep(.prose table) {
    @apply w-full border-collapse;
  }

  :deep(.prose th),
  :deep(.prose td) {
    @apply border border-gray-300 dark:border-gray-600 px-3 py-2 text-sm;
  }

  :deep(.prose th) {
    @apply bg-gray-50 dark:bg-gray-800 font-semibold;
  }

  :deep(.prose img) {
    @apply rounded-lg shadow-md max-w-full;
  }

  :deep(.prose blockquote) {
    @apply border-l-4 border-brandColor bg-blue-50/50 dark:bg-blue-900/10 pl-4 py-2 italic;
  }

  :deep(.prose a) {
    @apply text-brandColor hover:underline;
  }
</style>
