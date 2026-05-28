<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center">
      <button
        type="button"
        class="inline-flex items-center gap-1 text-sm text-brandColor hover:underline"
        @click="router.push('/leads')"
      >
        <span class="icon-left-arrow text-xs"></span>
        返回线索列表
      </button>
    </div>

    <div class="flex gap-3 max-lg:flex-wrap">
      <!-- 左侧面板 -->
      <div
        class="max-lg:min-w-full max-lg:max-w-full lg:sticky lg:top-[73px] flex min-w-[394px] max-w-[394px] flex-col self-start rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900 [&>div:last-child]:border-b-0"
      >
        <!-- 线索信息 -->
        <div class="flex w-full flex-col gap-2 border-b border-gray-200 p-4 dark:border-gray-800">
          <!-- 标签（包含腐烂天数提示） -->
          <Tags v-model="displayTags" @add="handleAddTag" @remove="handleRemoveTag" />

          <!-- 标题 -->
          <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">
            {{ lead.title }}
          </h1>

          <!-- 活动操作按钮 -->
          <div class="flex flex-wrap gap-2">
            <button class="secondary-button flex items-center gap-1" @click="handleAddFile">
              <span class="icon-file text-xl"></span>
              添加文件
            </button>

            <button class="secondary-button flex items-center gap-1" @click="handleAddNote">
              <span class="icon-note text-xl"></span>
              添加备注
            </button>

            <button class="secondary-button flex items-center gap-1" @click="handleAddActivity">
              <span class="icon-activity text-xl"></span>
              添加活动
            </button>

            <button
              class="primary-button flex items-center gap-1"
              :disabled="isConvertingToClient"
              @click="handleConvertToClient"
            >
              <span class="icon-user text-xl"></span>
              {{ isConvertingToClient ? '转换中...' : '转为客户' }}
            </button>
          </div>
        </div>

        <!-- 线索属性-->
        <div class="flex w-full flex-col gap-4 border-b border-gray-200 p-4 dark:border-gray-800">
          <Accordion title="关于线索" :default-open="true">
            <div class="space-y-3">
              <!-- 线索价值-->
              <div>
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">线索价值</label>
                <p class="mt-1 text-lg font-semibold text-brandColor">
                  {{ formatCurrency(lead.leadValue) }}
                </p>
              </div>

              <!-- 销售管道-->
              <div>
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">销售管道</label>
                <p class="mt-1 dark:text-white">{{ lead.pipeline?.name || '-' }}</p>
              </div>

              <!-- 当前阶段 -->
              <div>
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">当前阶段</label>
                <p class="mt-1 dark:text-white">{{ lead.stage?.name || '-' }}</p>
              </div>

              <!-- 预计成交日期 -->
              <div v-if="lead.expectedCloseDate">
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">
                  预计成交日期
                </label>
                <p class="mt-1 dark:text-white">{{ formatDate(lead.expectedCloseDate) }}</p>
              </div>

              <!-- 来源 -->
              <div v-if="lead.source">
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">来源</label>
                <p class="mt-1 dark:text-white">{{ lead.source }}</p>
              </div>

              <!-- 创建时间 -->
              <div>
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">创建时间</label>
                <p class="mt-1 dark:text-white">{{ formatDate(lead.createdAt) }}</p>
              </div>

              <!-- 编辑按钮 -->
              <button class="primary-button w-full" @click="handleEdit">
                <span class="icon-edit text-xl"></span>
                编辑线索信息
              </button>
            </div>
          </Accordion>
        </div>

        <!-- 联系人信息-->
        <div
          v-if="lead.person"
          class="flex w-full flex-col gap-4 border-b border-gray-200 p-4 dark:border-gray-800"
        >
          <Accordion title="联系人" :default-open="true">
            <div class="flex gap-2">
              <!-- 联系人头像-->
              <div
                class="flex h-10 w-10 items-center justify-center rounded-full bg-brandColor text-sm font-semibold text-white"
              >
                {{ lead.person.name.charAt(0).toUpperCase() }}
              </div>

              <!-- 联系人详情-->
              <div class="flex flex-col gap-1">
                <router-link
                  :to="`/clients/${lead.person.id}`"
                  class="font-semibold text-brandColor hover:underline"
                >
                  {{ lead.person.name }}
                </router-link>

                <span v-if="lead.person.jobTitle" class="text-sm dark:text-white">
                  {{ lead.person.jobTitle }}
                  <span v-if="lead.person.organization">@ {{ lead.person.organization }}</span>
                </span>

                <!-- 邮箱 -->
                <div
                  v-if="lead.person.emails && lead.person.emails.length"
                  class="flex flex-col gap-1"
                >
                  <a
                    v-for="(email, index) in lead.person.emails"
                    :key="index"
                    :href="`mailto:${email.value}`"
                    class="text-sm text-brandColor hover:underline"
                  >
                    {{ email.value }}
                    <span class="text-gray-500">({{ email.label }})</span>
                  </a>
                </div>

                <!-- 联系电话 -->
                <div
                  v-if="lead.person.contactNumbers && lead.person.contactNumbers.length"
                  class="flex flex-col gap-1"
                >
                  <a
                    v-for="(phone, index) in lead.person.contactNumbers"
                    :key="index"
                    :href="`tel:${phone.value}`"
                    class="text-sm text-brandColor hover:underline"
                  >
                    {{ phone.value }}
                    <span class="text-gray-500">({{ phone.label }})</span>
                  </a>
                </div>
              </div>
            </div>
          </Accordion>
        </div>
      </div>

      <!-- 右侧面板 -->
      <div class="flex w-full flex-col gap-3 rounded-lg">
        <!-- 阶段导航 -->
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
        >
          <div
            class="flex w-full max-w-full"
            :class="{ 'opacity-50 pointer-events-none': isUpdatingStage }"
          >
            <!-- 普通阶段-->
            <div
              v-for="stage in normalStages"
              :key="stage.id"
              class="stage relative flex h-7 cursor-pointer items-center justify-center bg-white pl-7 pr-4 dark:bg-gray-900 first:rounded-l-lg"
              :class="{
                '!bg-green-500 text-white dark:text-gray-900 after:bg-green-500':
                  currentStage.sortOrder >= stage.sortOrder && currentStage.code !== 'lost',
                '!bg-red-500 text-white dark:text-gray-900 after:bg-red-500':
                  currentStage.code === 'lost',
              }"
              @click="updateStage(stage)"
            >
              <span class="z-20 whitespace-nowrap text-sm font-medium">
                {{ stage.name }}
              </span>
            </div>

            <!-- 赢单/输单下拉 -->
            <Dropdown position="bottom-right">
              <template #trigger>
                <div
                  class="relative flex h-7 min-w-24 cursor-pointer items-center justify-center rounded-r-lg bg-white pl-7 pr-4 dark:bg-gray-900"
                  :class="{
                    '!bg-green-500 text-white dark:text-gray-900 after:bg-green-500':
                      currentStage.code === 'won',
                    '!bg-red-500 text-white dark:text-gray-900 after:bg-red-500':
                      currentStage.code === 'lost',
                  }"
                >
                  <span class="z-20 whitespace-nowrap text-sm font-medium">赢单/输单</span>
                  <span class="icon-down-arrow text-2xl"></span>
                </div>
              </template>
              <template #content>
                <div
                  v-for="stage in finalStages"
                  :key="stage.id"
                  class="px-4 py-2 hover:bg-gray-100 cursor-pointer dark:hover:bg-gray-800"
                  @click="openStageModal(stage)"
                >
                  {{ stage.name }}
                </div>
              </template>
            </Dropdown>
          </div>
        </div>

        <!-- 活动时间线-->
        <div
          class="rounded-xl border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900"
        >
          <!-- 标签页-->
          <div class="flex border-b border-gray-200 dark:border-gray-800">
            <button
              v-for="tab in tabs"
              :key="tab.key"
              class="px-4 py-3 text-sm font-medium transition-all"
              :class="
                activeTab === tab.key
                  ? 'border-b-2 border-brandColor text-brandColor'
                  : 'text-gray-600 hover:text-gray-800 dark:text-gray-400 dark:hover:text-gray-300'
              "
              @click="activeTab = tab.key"
            >
              {{ tab.label }}
            </button>
          </div>

          <!-- 标签页内容-->
          <div class="p-4">
            <!-- 全部活动 -->
            <div v-if="activeTab === 'all'" class="space-y-4">
              <div
                v-for="activity in activities"
                :key="activity.id"
                class="flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
              >
                <div
                  class="flex h-10 w-10 items-center justify-center rounded-full bg-gray-100 dark:bg-gray-800"
                >
                  <span
                    :class="getActivityIcon(activity)"
                    class="text-xl text-gray-600 dark:text-gray-400"
                  ></span>
                </div>
                <div class="flex-1">
                  <div class="flex items-start justify-between">
                    <div>
                      <p class="font-medium dark:text-white">{{ activity.title }}</p>
                      <p class="text-sm text-gray-600 dark:text-gray-400">
                        {{ activity.comment || activity.content || activity.description }}
                      </p>
                    </div>
                    <div class="flex items-center gap-2">
                      <span class="text-xs text-gray-500">
                        {{ formatDate(activity.createdAt) }}
                      </span>
                      <button
                        class="icon-edit rounded p-1 text-base text-gray-500 transition hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-800"
                        title="编辑活动"
                        @click="handleEditLeadActivity(activity)"
                      ></button>
                      <button
                        class="icon-delete rounded p-1 text-base text-red-500 transition hover:bg-red-50 dark:hover:bg-red-900/20"
                        title="删除活动"
                        @click="handleDeleteLeadActivity(activity)"
                      ></button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 空状态-->
              <div
                v-if="activities.length === 0"
                class="flex flex-col items-center justify-center py-12 text-gray-400"
              >
                <span class="icon-activity text-6xl"></span>
                <p class="mt-2">暂无活动记录</p>
              </div>
            </div>

            <!-- 描述 -->
            <div v-else-if="activeTab === 'description'" class="dark:text-white">
              {{ lead.description || '暂无描述' }}
            </div>

            <!-- 产品 -->
            <div v-else-if="activeTab === 'products'">
              <div v-if="lead.products && lead.products.length" class="space-y-2">
                <div
                  v-for="product in lead.products"
                  :key="product.id"
                  class="flex items-center justify-between border-b border-gray-100 pb-2 last:border-0 dark:border-gray-800"
                >
                  <div>
                    <p class="font-medium dark:text-white">{{ product.name }}</p>
                    <p class="text-sm text-gray-600 dark:text-gray-400">
                      数量: {{ product.quantity }} × {{ formatCurrency(product.price) }}
                    </p>
                  </div>
                  <p class="font-semibold text-brandColor">
                    {{ formatCurrency(product.quantity * product.price) }}
                  </p>
                </div>
                <button class="text-brandColor text-sm hover:underline" @click="handleAddProduct">
                  + 添加产品
                </button>
              </div>
              <div v-else class="flex flex-col items-center justify-center py-12 text-gray-400">
                <span class="icon-product text-6xl"></span>
                <p class="mt-2">暂无产品</p>
                <button class="secondary-button mt-4" @click="handleAddProduct">添加产品</button>
              </div>
            </div>

            <!-- 报价 -->
            <div v-else-if="activeTab === 'quotes'" class="text-center text-gray-400 py-12">
              暂无报价记录
            </div>

            <!-- 邮件 -->
            <div v-else-if="activeTab === 'emails'" class="text-center text-gray-400 py-12">
              暂无邮件记录
            </div>

            <!-- 文件 -->
            <div v-else-if="activeTab === 'files'" class="text-center text-gray-400 py-12">
              暂无文件
            </div>

            <!-- 备注 -->
            <div v-else-if="activeTab === 'notes'">
              <div v-if="notes.length === 0" class="text-center text-gray-400 py-12">暂无备注</div>
              <div v-else class="space-y-4">
                <div
                  v-for="note in notes"
                  :key="note.id"
                  class="flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
                >
                  <div
                    class="flex h-8 w-8 flex-shrink-0 items-center justify-center rounded-full bg-yellow-100 text-yellow-600 dark:bg-yellow-900 dark:text-yellow-300"
                  >
                    <span class="icon-note text-sm"></span>
                  </div>
                  <div class="flex-1">
                    <div class="flex items-start justify-between">
                      <p class="text-sm text-gray-700 dark:text-gray-300 whitespace-pre-wrap">
                        {{ note.comment || note.content }}
                      </p>
                      <div class="ml-2 flex flex-shrink-0 items-center gap-2">
                        <span class="text-xs text-gray-500">
                          {{ formatDate(note.createdAt) }}
                        </span>
                        <button
                          class="icon-edit rounded p-1 text-base text-gray-500 transition hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-800"
                          title="编辑备注"
                          @click="handleEditLeadNote(note)"
                        ></button>
                        <button
                          class="icon-delete rounded p-1 text-base text-red-500 transition hover:bg-red-50 dark:hover:bg-red-900/20"
                          title="删除备注"
                          @click="handleDeleteLeadNote(note)"
                        ></button>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 通话 -->
            <div v-else-if="activeTab === 'calls'" class="text-center text-gray-400 py-12">
              暂无通话记录
            </div>
          </div>
        </div>
      </div>

      <!-- 阶段更新模态框 -->
      <Modal v-model="showStageModal" title="需要更多信息">
        <div class="space-y-4">
          <!-- 赢单价值-->
          <div v-if="nextStage?.code === 'won'">
            <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
              赢单价值
            </label>
            <input
              v-model="stageFormData.leadValue"
              type="number"
              step="0.01"
              class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            />
          </div>

          <!-- 输单原因 -->
          <div v-else-if="nextStage?.code === 'lost'">
            <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
              输单原因
            </label>
            <textarea
              v-model="stageFormData.lostReason"
              rows="3"
              class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            ></textarea>
          </div>

          <!-- 关闭时间 -->
          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
              关闭时间
            </label>
            <input
              v-model="stageFormData.closedAt"
              type="datetime-local"
              class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            />
          </div>
        </div>

        <template #footer>
          <button class="secondary-button" @click="showStageModal = false">取消</button>
          <button class="primary-button" @click="handleStageUpdate">保存</button>
        </template>
      </Modal>

      <!-- 添加备注模态框 -->
      <Modal v-model="showNoteModal" title="添加备注">
        <div class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
              备注内容
              <span class="text-red-500">*</span>
            </label>
            <textarea
              v-model="noteForm.content"
              rows="5"
              placeholder="请输入备注内容.."
              class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            ></textarea>
          </div>
        </div>

        <template #footer>
          <button
            class="secondary-button"
            :disabled="isSubmittingNote"
            @click="showNoteModal = false"
          >
            取消
          </button>
          <button class="primary-button" :disabled="isSubmittingNote" @click="submitNote">
            {{ isSubmittingNote ? '提交中..' : '保存' }}
          </button>
        </template>
      </Modal>

      <!-- 添加活动模态框 -->
      <Modal v-model="showActivityModal" title="添加活动">
        <div class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
              活动标题
              <span class="text-red-500">*</span>
            </label>
            <input
              v-model="activityForm.title"
              type="text"
              placeholder="请输入活动标题"
              class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            />
          </div>

          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
              活动类型
            </label>
            <select
              v-model="activityForm.type"
              class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            >
              <option v-for="type in activityTypes" :key="type.value" :value="type.value">
                {{ type.label }}
              </option>
            </select>
          </div>

          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
                开始时间
              </label>
              <input
                v-model="activityForm.scheduleFrom"
                type="datetime-local"
                class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              />
            </div>
            <div>
              <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
                结束时间
              </label>
              <input
                v-model="activityForm.scheduleTo"
                type="datetime-local"
                class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              />
            </div>
          </div>

          <div>
            <label class="block text-sm font-medium text-gray-700 dark:text-gray-300 mb-1">
              备注
            </label>
            <textarea
              v-model="activityForm.comment"
              rows="3"
              placeholder="请输入活动备注.."
              class="w-full rounded border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
            ></textarea>
          </div>
        </div>

        <template #footer>
          <button
            class="secondary-button"
            :disabled="isSubmittingActivity"
            @click="showActivityModal = false"
          >
            取消
          </button>
          <button class="primary-button" :disabled="isSubmittingActivity" @click="submitActivity">
            {{ isSubmittingActivity ? '提交中..' : '保存' }}
          </button>
        </template>
      </Modal>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted, reactive } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import Tags from '@/components/Tags.vue'
  import Accordion from '@/components/Accordion.vue'
  import Dropdown from '@/components/Dropdown.vue'
  import Modal from '@/components/Modal.vue'
  import { formatDate, formatCurrency as _fc } from '@/utils/formatters'
  import {
    getLead,
    updateLead,
    convertLead,
    convertLeadToClient,
    getLeadStages,
    getLeadPipelineStages,
    getLeadActivities,
    createLeadActivity,
    getLeadNotes,
    createLeadNote,
    addLeadTag,
    removeLeadTag,
  } from '@/api/lead'
  import { updateActivity, deleteActivity } from '@/api/activity'

  const route = useRoute()
  const router = useRouter()
  const leadId = route.params.id

  // 加载状态
  const isLoading = ref(true)

  // 线索数据
  const lead = ref({
    id: null,
    title: '',
    description: '',
    leadValue: 0,
    expectedCloseDate: '',
    source: '',
    pipeline: null,
    stage: null,
    tags: [],
    person: null,
    products: [],
    createdAt: '',
    rottenDays: 0,
  })

  // 活动数据
  const activities = ref([])
  const notes = ref([])

  // 阶段相关
  const currentStage = ref({})
  const stages = ref([])
  const isUpdatingStage = ref(false)
  const showStageModal = ref(false)
  const nextStage = ref(null)
  const stageFormData = ref({
    leadValue: 0,
    lostReason: '',
    closedAt: '',
  })

  // 备注模态框
  const showNoteModal = ref(false)
  const noteForm = reactive({
    content: '',
  })
  const isSubmittingNote = ref(false)

  // 活动模态框
  const showActivityModal = ref(false)
  const activityForm = reactive({
    title: '',
    type: 'call',
    comment: '',
    scheduleFrom: '',
    scheduleTo: '',
  })
  const isSubmittingActivity = ref(false)
  const isConvertingToClient = ref(false)

  // 活动类型图标映射
  const activityIconMap = {
    call: 'icon-phone',
    email: 'icon-email',
    meeting: 'icon-meeting',
    note: 'icon-note',
    task: 'icon-task',
    lunch: 'icon-calendar',
    deadline: 'icon-clock',
  }

  const getActivityIcon = activity => {
    return activity.icon || activityIconMap[activity.type] || 'icon-activity'
  }

  const normalizeContactItems = items => {
    if (!Array.isArray(items)) return []
    return items
      .map(item => {
        if (typeof item === 'string') {
          return { value: item, label: '' }
        }
        return item?.value ? item : null
      })
      .filter(Boolean)
  }

  // 活动类型选项
  const activityTypes = [
    { value: 'call', label: '电话' },
    { value: 'meeting', label: '会议' },
    { value: 'lunch', label: '午餐' },
    { value: 'task', label: '任务' },
    { value: 'deadline', label: '截止日期' },
  ]

  // 标签页
  const activeTab = ref('all')
  const tabs = [
    { key: 'all', label: '全部' },
    { key: 'description', label: '描述' },
    { key: 'products', label: '产品' },
    { key: 'quotes', label: '报价' },
    { key: 'emails', label: '邮件' },
    { key: 'files', label: '文件' },
    { key: 'notes', label: '备注' },
    { key: 'calls', label: '通话' },
  ]

  // 计算属性：普通阶段（非赢单输单）
  const normalStages = computed(() => {
    return stages.value.filter(s => !['won', 'lost'].includes(s.code))
  })

  // 计算属性：最终阶段（赢单/输单）
  const finalStages = computed(() => {
    return stages.value.filter(s => ['won', 'lost'].includes(s.code))
  })

  // 计算属性：显示的标签（包含腐烂天数）
  const displayTags = computed(() => {
    const tags = [...(lead.value.tags || [])]
    if (lead.value.rottenDays > 0) {
      tags.unshift({
        id: 'rotten',
        name: `腐烂 ${lead.value.rottenDays} 天`,
        color: '#FEE2E2',
      })
    }
    return tags
  })

  // 加载线索数据
  const loadLead = async () => {
    isLoading.value = true
    try {
      const response = await getLead(leadId)
      const data = response
      lead.value = {
        ...data,
        person: data.person
          ? {
              ...data.person,
              emails: normalizeContactItems(data.person.emails),
              contactNumbers: normalizeContactItems(data.person.contactNumbers),
              organization: data.person.organization?.name || data.person.organizationName || '',
            }
          : null,
      }
      currentStage.value = data.stage || {}
      // 加载阶段列表
      if (data.leadPipelineId) {
        loadStages(data.leadPipelineId)
      } else {
        loadStages()
      }
    } catch (error) {
      console.error('加载线索失败', error)
      window.$toast.error('加载线索失败')
      router.push('/leads')
    } finally {
      isLoading.value = false
    }
  }

  // 加载阶段列表
  const loadStages = async pipelineId => {
    try {
      const response = pipelineId ? await getLeadPipelineStages(pipelineId) : await getLeadStages()
      stages.value = response || []
    } catch (error) {
      console.error('加载阶段失败', error)
      // 使用默认阶段
      stages.value = [
        { id: 1, name: '新线索', code: 'new', sortOrder: 1 },
        { id: 2, name: '需求分析', code: 'qualification', sortOrder: 2 },
        { id: 3, name: '方案报价', code: 'proposal', sortOrder: 3 },
        { id: 4, name: '商务谈判', code: 'negotiation', sortOrder: 4 },
        { id: 5, name: '赢单', code: 'won', sortOrder: 5 },
        { id: 6, name: '输单', code: 'lost', sortOrder: 6 },
      ]
    }
  }

  // 加载活动记录
  const loadActivities = async () => {
    try {
      const response = await getLeadActivities(leadId)
      activities.value = response || []
    } catch (error) {
      console.error('加载活动失败', error)
      activities.value = []
    }
  }

  // 加载备注
  const loadNotes = async () => {
    try {
      const response = await getLeadNotes(leadId)
      notes.value = response || []
    } catch (error) {
      console.error('加载备注失败', error)
      notes.value = []
    }
  }

  // 格式化货币
  const formatCurrency = amount => {
    if (!amount) return '¥0.00'
    return _fc(amount, { decimals: true })
  }

  // 添加标签
  const handleAddTag = async tag => {
    try {
      await addLeadTag(leadId, tag)
      window.$toast.success('标签添加成功')
      loadLead()
    } catch (error) {
      console.error('添加标签失败', error)
      window.$toast.error('标签添加失败')
    }
  }

  // 移除标签
  const handleRemoveTag = async tag => {
    if (tag.id === 'rotten') return // 不允许移除腐烂标签
    try {
      await removeLeadTag(leadId, tag.id)
      window.$toast.success('标签移除成功')
      loadLead()
    } catch (error) {
      console.error('移除标签失败', error)
      window.$toast.error('标签移除失败')
    }
  }

  // 更新阶段（点击阶段导航时）
  const updateStage = async stage => {
    if (currentStage.value.id === stage.id) return

    isUpdatingStage.value = true
    try {
      await updateLead(leadId, {
        leadStageId: stage.id,
      })
      currentStage.value = stage
      lead.value.stage = stage
      lead.value.leadStageId = stage.id
      window.$toast.success('阶段更新成功')
      loadActivities()
    } catch (error) {
      console.error('更新阶段失败', error)
      window.$toast.error('阶段更新失败')
    } finally {
      isUpdatingStage.value = false
    }
  }

  // 打开阶段模态框（赢单输单）
  const openStageModal = stage => {
    if (currentStage.value.id === stage.id) return

    nextStage.value = stage
    stageFormData.value = {
      leadValue: lead.value.leadValue,
      lostReason: '',
      closedAt: new Date().toISOString().slice(0, 16),
    }
    showStageModal.value = true
  }

  // 处理阶段更新（赢单输单）
  const handleStageUpdate = async () => {
    isUpdatingStage.value = true
    try {
      // 调用状态转换API
      const params = {
        status: nextStage.value.code === 'won' ? 1 : 2,
        lostReason: stageFormData.value.lostReason,
      }
      await convertLead(leadId, params)

      // 同时更新阶段
      await updateLead(leadId, {
        leadStageId: nextStage.value.id,
        leadValue: stageFormData.value.leadValue,
      })

      currentStage.value = nextStage.value
      lead.value.stage = nextStage.value
      showStageModal.value = false
      window.$toast.success('阶段更新成功')
      loadActivities()
      loadLead()
    } catch (error) {
      console.error('更新阶段失败', error)
      window.$toast.error('阶段更新失败')
    } finally {
      isUpdatingStage.value = false
    }
  }

  // 编辑线索
  const handleEdit = () => {
    router.push(`/leads/${leadId}/edit`)
  }

  // 添加文件
  const handleAddFile = () => {
    window.$toast.info('添加文件功能开发中')
  }

  // 打开添加备注模态框
  const handleAddNote = () => {
    noteForm.content = ''
    showNoteModal.value = true
  }

  // 提交备注
  const submitNote = async () => {
    if (!noteForm.content.trim()) {
      window.$toast.warning('请输入备注内容')
      return
    }

    isSubmittingNote.value = true
    try {
      await createLeadNote(leadId, {
        content: noteForm.content,
      })
      window.$toast.success('备注添加成功')
      showNoteModal.value = false
      noteForm.content = ''
      loadNotes()
    } catch (error) {
      console.error('添加备注失败', error)
      window.$toast.error('添加备注失败')
    } finally {
      isSubmittingNote.value = false
    }
  }

  // 打开添加活动模态框
  const handleAddActivity = () => {
    activityForm.title = ''
    activityForm.type = 'call'
    activityForm.comment = ''
    activityForm.scheduleFrom = ''
    activityForm.scheduleTo = ''
    showActivityModal.value = true
  }

  // 提交活动
  const submitActivity = async () => {
    if (!activityForm.title.trim()) {
      window.$toast.warning('请输入活动标题')
      return
    }

    isSubmittingActivity.value = true
    try {
      await createLeadActivity(leadId, {
        title: activityForm.title,
        type: activityForm.type,
        comment: activityForm.comment,
        scheduleFrom: activityForm.scheduleFrom || null,
        scheduleTo: activityForm.scheduleTo || null,
      })
      window.$toast.success('活动添加成功')
      showActivityModal.value = false
      loadActivities()
    } catch (error) {
      console.error('添加活动失败', error)
      window.$toast.error('添加活动失败')
    } finally {
      isSubmittingActivity.value = false
    }
  }

  const handleEditLeadActivity = async activity => {
    const originalTitle = activity?.title || ''
    const originalComment = activity?.comment || activity?.content || activity?.description || ''
    const nextTitle = window.prompt('编辑活动标题', originalTitle)
    if (nextTitle === null) return
    const nextComment = window.prompt('编辑活动备注', originalComment)
    if (nextComment === null) return

    const title = nextTitle.trim()
    if (!title) {
      window.$toast.warning('活动标题不能为空')
      return
    }

    try {
      await updateActivity(activity.id, {
        leadId: Number(leadId),
        type: activity.type || 'task',
        title,
        comment: nextComment.trim(),
        scheduleFrom: activity.scheduleFrom || null,
        scheduleTo: activity.scheduleTo || null,
      })
      window.$toast.success('活动更新成功')
      loadActivities()
    } catch (error) {
      console.error('编辑活动失败', error)
      window.$toast.error('编辑活动失败')
    }
  }

  const handleDeleteLeadActivity = async activity => {
    if (!window.confirm('确认删除这条活动吗？')) return
    try {
      await deleteActivity(activity.id)
      window.$toast.success('活动删除成功')
      loadActivities()
    } catch (error) {
      console.error('删除活动失败', error)
      window.$toast.error('删除活动失败')
    }
  }

  const handleEditLeadNote = async note => {
    const original = note?.comment || note?.content || ''
    const nextContent = window.prompt('编辑备注', original)
    if (nextContent === null) return
    const content = nextContent.trim()
    if (!content) {
      window.$toast.warning('备注内容不能为空')
      return
    }
    try {
      await updateActivity(note.id, {
        leadId: Number(leadId),
        type: 'note',
        title: note.title || '备注',
        comment: content,
      })
      window.$toast.success('备注更新成功')
      loadNotes()
      loadActivities()
    } catch (error) {
      console.error('编辑备注失败', error)
      window.$toast.error('编辑备注失败')
    }
  }

  const handleDeleteLeadNote = async note => {
    if (!window.confirm('确认删除这条备注吗？')) return
    try {
      await deleteActivity(note.id)
      window.$toast.success('备注删除成功')
      loadNotes()
      loadActivities()
    } catch (error) {
      console.error('删除备注失败', error)
      window.$toast.error('删除备注失败')
    }
  }

  // 添加产品
  const handleAddProduct = () => {
    router.push(`/leads/${leadId}/edit`)
  }

  const handleConvertToClient = async () => {
    isConvertingToClient.value = true
    try {
      const result = await convertLeadToClient(leadId)
      const clientId = result?.clientId
      window.$toast.success('已转换为客户')
      if (clientId) {
        router.push(`/clients/${clientId}`)
      } else {
        router.push('/clients')
      }
    } catch (error) {
      console.error('转换客户失败', error)
      window.$toast.error('转换客户失败')
    } finally {
      isConvertingToClient.value = false
    }
  }

  onMounted(() => {
    loadLead()
    loadActivities()
    loadNotes()
  })
</script>

<style scoped>
  /* 阶段箭头样式 */
  .stage::after {
    content: '';
    position: absolute;
    right: -14px;
    top: 0;
    width: 0;
    height: 0;
    border-top: 14px solid transparent;
    border-bottom: 14px solid transparent;
    border-left: 14px solid white;
    z-index: 10;
  }

  .stage.dark::after {
    border-left-color: rgb(17 24 39);
  }

  .stage:last-child::after {
    display: none;
  }
</style>
