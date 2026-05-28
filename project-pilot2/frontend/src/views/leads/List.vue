<template>
  <div class="flex flex-col gap-3">
    <!-- 页面头部 -->
    <div class="flex items-center justify-between gap-3">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">线索管理</h1>

      <div class="flex items-center gap-3">
        <div
          data-tour="leads-view-switch"
          class="flex items-center gap-1 rounded-md border border-gray-200 p-0.5 dark:border-gray-700"
        >
          <button
            class="h-8 rounded px-2 text-xs transition-all"
            :class="
              viewType === 'kanban'
                ? 'bg-brandColor text-white'
                : 'hover:bg-gray-100 dark:hover:bg-gray-800'
            "
            @click="viewType = 'kanban'"
          >
            <span class="icon-kanban text-base"></span>
            看板
          </button>
          <button
            class="h-8 rounded px-2 text-xs transition-all"
            :class="
              viewType === 'table'
                ? 'bg-brandColor text-white'
                : 'hover:bg-gray-100 dark:hover:bg-gray-800'
            "
            @click="viewType = 'table'"
          >
            <span class="icon-table text-base"></span>
            列表
          </button>
        </div>
        <button
          v-if="viewType === 'table'"
          type="button"
          class="secondary-button h-8 rounded-md px-2.5 text-xs"
          @click="handleExport"
        >
          <span class="icon-download text-base"></span>
          导出
        </button>
        <button
          type="button"
          class="primary-button h-8 rounded-md px-2.5 text-xs"
          data-tour="leads-create"
          @click="router.push('/leads/create')"
        >
          <span class="icon-add text-base"></span>
          创建线索
        </button>
      </div>
    </div>

    <!-- 看板视图 -->
    <div v-if="viewType === 'kanban'" class="flex gap-4 pb-4">
      <div
        v-for="stage in stages"
        :key="stage.id"
        class="kanban-column flex min-w-0 flex-1 flex-col rounded-2xl bg-gray-50 shadow-sm dark:bg-gray-900"
        @dragover.prevent
        @dragenter.prevent="handleDragEnter($event, stage)"
        @dragleave="handleDragLeave($event)"
        @drop="handleDrop($event, stage)"
      >
        <!-- 阶段标题 -->
        <div
          class="flex items-center justify-between border-b border-gray-100 bg-white px-4 py-3 rounded-t-2xl dark:border-gray-800 dark:bg-gray-900"
        >
          <div class="flex items-center gap-2">
            <h3 class="font-semibold dark:text-white">{{ stage.name }}</h3>
            <span
              class="rounded-full bg-gray-200 px-2 py-0.5 text-xs dark:bg-gray-700 dark:text-gray-300"
            >
              {{ stage.leads.length }}
            </span>
          </div>
          <span class="text-sm text-gray-600 dark:text-gray-400">
            ¥{{ formatAmount(stage.totalValue) }}
          </span>
        </div>

        <!-- 线索卡片列表 -->
        <div class="flex flex-col gap-2 p-3 min-h-[100px]">
          <div
            v-for="lead in stage.leads"
            :key="lead.id"
            class="lead-card cursor-pointer rounded-lg border border-gray-200 bg-white p-3 transition-all hover:shadow-md dark:border-gray-700 dark:bg-gray-800"
            draggable="true"
            @dragstart="handleDragStart($event, lead, stage)"
            @dragend="handleDragEnd"
            @click="handleViewLead(lead.id)"
          >
            <!-- 线索标题 -->
            <h4 class="mb-2 font-semibold text-brandColor hover:underline">
              {{ lead.title }}
            </h4>

            <!-- 线索信息 -->
            <div class="mb-2 flex flex-col gap-1 text-sm text-gray-600 dark:text-gray-400">
              <div class="flex items-center gap-2">
                <span class="icon-user text-lg"></span>
                <span>{{ lead.person?.name || '-' }}</span>
              </div>
              <div class="flex items-center gap-2">
                <span class="icon-building text-lg"></span>
                <span>{{ lead.person?.organization || '-' }}</span>
              </div>
              <div class="flex items-center gap-2">
                <span class="icon-dollar text-lg"></span>
                <span class="font-semibold text-gray-900 dark:text-white">
                  ¥{{ formatAmount(lead.leadValue) }}
                </span>
              </div>
            </div>

            <!-- 标签 -->
            <div v-if="lead.tags && lead.tags.length" class="mb-2 flex flex-wrap gap-1">
              <span
                v-for="tag in lead.tags"
                :key="tag.id"
                class="rounded-full bg-blue-100 px-2 py-0.5 text-xs text-blue-800 dark:bg-blue-900 dark:text-blue-200"
              >
                {{ tag.name }}
              </span>
            </div>

            <!-- 底部信息 -->
            <div class="flex items-center justify-between text-xs text-gray-500 dark:text-gray-400">
              <span>{{ formatDate(lead.createdAt) }}</span>
              <div class="flex items-center gap-1">
                <img
                  v-if="lead.user?.imageUrl"
                  :src="lead.user.imageUrl"
                  :alt="lead.user.name"
                  class="h-6 w-6 rounded-full"
                />
                <div
                  v-else
                  class="flex h-6 w-6 items-center justify-center rounded-full bg-brandColor text-xs font-semibold text-white"
                >
                  {{ lead.user?.name?.charAt(0).toUpperCase() || '?' }}
                </div>
              </div>
            </div>

            <button
              type="button"
              class="secondary-button mt-2 w-full justify-center"
              :disabled="convertingLeadId === lead.id"
              @click.stop="handleConvertToClient(lead.id)"
            >
              <span class="icon-user text-base"></span>
              {{ convertingLeadId === lead.id ? '转换中...' : '转为客户' }}
            </button>
          </div>

          <!-- 空状态 -->
          <div
            v-if="stage.leads.length === 0"
            class="flex flex-col items-center justify-center py-8 text-gray-400"
          >
            <span class="icon-empty text-4xl"></span>
            <p class="mt-2 text-sm">暂无线索</p>
          </div>
        </div>
      </div>
    </div>

    <!-- 列表视图 -->
    <DataGrid
      v-else
      ref="datagridRef"
      :src="apiUrl"
      :is-multi-row="true"
      class="rounded-2xl overflow-hidden shadow-sm"
    >
      <template #header="{ isLoading, available, applied, selectAll, sort }">
        <div v-if="isLoading" class="shimmer h-[60px]"></div>
        <div v-else-if="available && available.columns">
          <!-- 表头实现（类似客户列表） -->
          <div
            class="row grid grid-cols-[.1fr_.3fr_.2fr_.2fr_.2fr_.2fr] grid-rows-1 items-center border-b border-gray-100 px-4 py-2.5 dark:border-gray-800 max-lg:hidden"
          >
            <div
              v-for="(columnGroup, index) in [
                ['id'],
                ['title'],
                ['person'],
                ['lead_value'],
                ['stage'],
                ['created_at'],
              ]"
              :key="index"
              class="flex select-none items-center gap-2.5"
            >
              <label
                v-if="index === 0"
                class="flex w-max cursor-pointer select-none items-center gap-1"
                for="mass_action_select_all_records"
              >
                <input
                  id="mass_action_select_all_records"
                  type="checkbox"
                  name="mass_action_select_all_records"
                  class="peer hidden"
                  :checked="['all', 'partial'].includes(applied.massActions.meta.mode)"
                  @change="selectAll"
                />
                <span
                  class="icon-checkbox-outline cursor-pointer rounded-md text-2xl text-gray-600 dark:text-gray-300"
                  :class="[
                    applied.massActions.meta.mode === 'all'
                      ? 'peer-checked:icon-checkbox-select peer-checked:text-brandColor'
                      : applied.massActions.meta.mode === 'partial'
                        ? 'peer-checked:icon-checkbox-multiple peer-checked:text-brandColor'
                        : '',
                  ]"
                ></span>
              </label>

              <p class="text-gray-600 dark:text-gray-300">
                <span
                  v-for="column in columnGroup"
                  :key="column"
                  class="after:content-['/'] last:after:content-['']"
                  :class="{
                    'font-medium text-gray-800 dark:text-white': applied.sort.column == column,
                    'cursor-pointer hover:text-gray-800 dark:hover:text-white':
                      available.columns.find(col => col.index === column)?.sortable,
                  }"
                  @click="
                    available.columns.find(col => col.index === column)?.sortable
                      ? sort(available.columns.find(col => col.index === column))
                      : {}
                  "
                >
                  {{ getColumnLabel(column) }}
                </span>
                <i
                  v-if="columnGroup.includes(applied.sort.column)"
                  class="align-text-bottom text-base text-gray-800 dark:text-white ltr:ml-1.5 rtl:mr-1.5"
                  :class="[applied.sort.order === 'asc' ? 'icon-stats-down' : 'icon-stats-up']"
                ></i>
              </p>
            </div>
          </div>
        </div>
      </template>

      <template #body="{ isLoading, available, applied, performAction }">
        <div v-if="isLoading" class="shimmer h-[600px]"></div>
        <div v-else-if="available && available.records">
          <div
            v-for="record in available.records"
            :key="record.id"
            class="row grid grid-cols-[.1fr_.3fr_.2fr_.2fr_.2fr_.2fr] grid-rows-1 border-b px-4 py-2.5 transition-all hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950 max-lg:hidden"
          >
            <!-- 复选框与 ID -->
            <div class="flex items-center gap-2.5">
              <input
                :id="`mass_action_select_record_${record.id}`"
                type="checkbox"
                :value="record.id"
                class="peer hidden"
                :checked="applied.massActions.indices.includes(record.id)"
                @change="
                  e => {
                    if (e.target.checked) {
                      applied.massActions.indices.push(record.id)
                    } else {
                      const index = applied.massActions.indices.indexOf(record.id)
                      if (index > -1) applied.massActions.indices.splice(index, 1)
                    }
                  }
                "
              />
              <label
                class="icon-checkbox-outline peer-checked:icon-checkbox-select cursor-pointer rounded-md text-2xl text-gray-600 peer-checked:text-brandColor dark:text-gray-300"
                :for="`mass_action_select_record_${record.id}`"
              ></label>
              <div class="flex flex-col gap-1.5 dark:text-gray-300">
                {{ record.id }}
              </div>
            </div>

            <!-- 线索标题 -->
            <div class="flex items-center dark:text-gray-300">
              <router-link
                :to="`/leads/${record.id}`"
                class="font-semibold text-brandColor hover:underline"
              >
                {{ record.title }}
              </router-link>
            </div>

            <!-- 联系人 -->
            <p class="flex items-center dark:text-gray-300">
              {{ record.person || '-' }}
            </p>

            <!-- 线索价值 -->
            <p class="flex items-center font-semibold dark:text-gray-300">
              ¥{{ formatAmount(record.lead_value) }}
            </p>

            <!-- 阶段 -->
            <p class="flex items-center dark:text-gray-300">
              <span
                class="rounded-full bg-blue-100 px-2 py-1 text-xs dark:bg-blue-900 dark:text-blue-200"
              >
                {{ record.stage }}
              </span>
            </p>

            <!-- 创建时间 + 操作 -->
            <div class="flex items-center justify-between">
              <span class="text-sm text-gray-600 dark:text-gray-400">
                {{ formatDate(record.created_at) }}
              </span>
              <div class="flex items-center gap-1">
                <button
                  type="button"
                  class="rounded-md px-2 py-1 text-xs font-medium text-brandColor transition-all hover:bg-gray-200 dark:hover:bg-gray-800"
                  :disabled="convertingLeadId === record.id"
                  :title="convertingLeadId === record.id ? '转换中...' : '转为客户'"
                  @click="handleConvertToClient(record.id)"
                >
                  {{ convertingLeadId === record.id ? '转换中' : '转客户' }}
                </button>
                <span
                  v-for="action in record.actions"
                  :key="action.index"
                  class="cursor-pointer rounded-md p-1.5 text-2xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800"
                  :class="action.icon"
                  :title="action.title"
                  @click="performAction(action)"
                ></span>
              </div>
            </div>
          </div>
        </div>
      </template>
    </DataGrid>

    <!-- 创建/编辑线索抽屉 -->
    <Drawer
      :is-active="showCreateDrawer"
      position="right"
      width="600px"
      :title="editingLead ? '编辑线索' : '创建线索'"
      @close="handleCloseDrawer"
    >
      <template #content>
        <div class="space-y-4 p-4">
          <div>
            <label class="block text-sm font-medium mb-1 dark:text-gray-300">
              线索标题
              <span class="text-red-500">*</span>
            </label>
            <Input
              v-model="leadForm.title"
              placeholder="请输入线索标题"
              :error="formErrors.title"
              required
            />
          </div>

          <div>
            <label class="block text-sm font-medium mb-1 dark:text-gray-300">线索价值</label>
            <Input v-model="leadForm.leadValue" type="number" placeholder="请输入线索价值" />
          </div>

          <div>
            <label class="block text-sm font-medium mb-1 dark:text-gray-300">联系人</label>
            <Input v-model="leadForm.person" placeholder="请输入联系人" />
          </div>

          <div>
            <label class="block text-sm font-medium mb-1 dark:text-gray-300">阶段</label>
            <Select v-model="leadForm.stageId" :options="stageOptions" placeholder="请选择阶段" />
          </div>

          <div>
            <label class="block text-sm font-medium mb-1 dark:text-gray-300">描述</label>
            <Textarea v-model="leadForm.description" placeholder="请输入描述" :rows="4" />
          </div>
        </div>
      </template>

      <template #footer>
        <div class="flex justify-end gap-2 border-t px-4 py-3 dark:border-gray-800">
          <button class="transparent-button" @click="handleCloseDrawer">取消</button>
          <button class="primary-button" @click="handleSaveLead">
            {{ editingLead ? '保存' : '创建' }}
          </button>
        </div>
      </template>
    </Drawer>
  </div>
</template>

<script setup>
  import { ref, reactive, onMounted, watch } from 'vue'
  import { useRouter } from 'vue-router'
  import DataGrid from '@/components/DataGrid/index.vue'
  import Drawer from '@/components/Drawer.vue'
  import Input from '@/components/Form/Input.vue'
  import Select from '@/components/Form/Select.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import { formatDate } from '@/utils/formatters'
  import { getLeads, createLead, updateLead, getLeadStages, convertLeadToClient } from '@/api/lead'

  const router = useRouter()
  const datagridRef = ref(null)

  // 视图类型
  const viewType = ref('kanban') // 'kanban' 或 'table'

  // API URL
  const apiUrl = '/leads'

  // 创建/编辑抽屉
  const showCreateDrawer = ref(false)
  const editingLead = ref(null)

  // 线索表单
  const leadForm = reactive({
    title: '',
    leadValue: '',
    person: '',
    leadStageId: '',
    description: '',
  })

  const formErrors = reactive({
    title: '',
  })

  // 阶段数据（看板视图）
  const stages = ref([])

  // 阶段选项
  const stageOptions = ref([])

  // 拖拽状态
  const draggedLead = ref(null)
  const draggedFromStage = ref(null)
  const isDragging = ref(false)
  const convertingLeadId = ref(null)

  // 列标签映射
  const columnLabels = {
    id: 'ID',
    title: '线索标题',
    person: '联系人',
    lead_value: '线索价值',
    stage: '阶段',
    created_at: '创建时间',
  }

  // 获取列标签
  const getColumnLabel = columnIndex => {
    return columnLabels[columnIndex] || columnIndex
  }

  // 格式化金额
  const formatAmount = amount => {
    if (!amount) return '0'
    return Number(amount).toLocaleString('zh-CN', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })
  }

  // 加载阶段配置
  const loadStageConfig = async () => {
    try {
      const response = await getLeadStages()
      const stagesData = response || []
      stageOptions.value = stagesData.map(s => ({
        value: String(s.id),
        label: s.name,
      }))
      return stagesData
    } catch (error) {
      console.error('加载阶段配置失败', error)
      // 返回默认阶段配置
      const defaultStages = [
        { id: 1, name: '新线索' },
        { id: 2, name: '联系中' },
        { id: 3, name: '需求确认' },
        { id: 4, name: '方案报价' },
        { id: 5, name: '谈判中' },
        { id: 6, name: '成交' },
      ]
      stageOptions.value = defaultStages.map(s => ({
        value: String(s.id),
        label: s.name,
      }))
      return defaultStages
    }
  }

  // 加载看板数据
  const loadKanbanData = async () => {
    try {
      const stageConfig = await loadStageConfig()

      const response = await getLeads({ perPage: 200 })
      const responseData = response
      const leads = responseData?.records || responseData || []

      // 按阶段分组
      stages.value = stageConfig.map(stage => {
        const stageLeads = leads.filter(lead => lead.leadStageId === stage.id)
        return {
          id: stage.id,
          name: stage.name,
          leads: stageLeads.map(lead => ({
            id: lead.id,
            title: lead.title,
            leadValue: lead.leadValue || 0,
            leadStageId: lead.leadStageId,
            person: {
              name: lead.person || lead.personName || '-',
              organization: lead.organizationName || '-',
            },
            tags: lead.tags || [],
            createdAt: lead.createdAt,
            user: {
              name: lead.userName || lead.user?.name || '-',
              imageUrl: lead.userImageUrl || lead.user?.imageUrl,
            },
          })),
          totalValue: stageLeads.reduce((sum, lead) => sum + (Number(lead.leadValue) || 0), 0),
        }
      })
    } catch (error) {
      console.error('加载看板数据失败', error)
      window.$toast.error('加载数据失败')
    }
  }

  // 拖拽开始
  const handleDragStart = (event, lead, fromStage) => {
    isDragging.value = true
    draggedLead.value = lead
    draggedFromStage.value = fromStage
    event.dataTransfer.effectAllowed = 'move'
    event.dataTransfer.setData(
      'text/plain',
      JSON.stringify({ leadId: lead.id, fromStageId: fromStage.id })
    )

    // 添加拖拽样式
    event.target.classList.add('opacity-50')
  }

  // 拖拽结束
  const handleDragEnd = event => {
    isDragging.value = false
    draggedLead.value = null
    draggedFromStage.value = null
    event.target.classList.remove('opacity-50')

    // 移除所有高亮
    document.querySelectorAll('.kanban-column').forEach(col => {
      col.classList.remove('bg-blue-50', 'dark:bg-blue-900/20')
    })
  }

  // 拖拽进入目标区域
  const handleDragEnter = (event, _stage) => {
    if (!isDragging.value) return
    event.currentTarget.classList.add('bg-blue-50', 'dark:bg-blue-900/20')
  }

  // 拖拽离开目标区域
  const handleDragLeave = event => {
    event.currentTarget.classList.remove('bg-blue-50', 'dark:bg-blue-900/20')
  }

  // 放置
  const handleDrop = async (event, toStage) => {
    event.preventDefault()
    event.currentTarget.classList.remove('bg-blue-50', 'dark:bg-blue-900/20')

    if (!draggedLead.value || !draggedFromStage.value) return
    if (draggedFromStage.value.id === toStage.id) return

    const lead = draggedLead.value
    const fromStage = draggedFromStage.value

    // 乐观更新 UI
    const fromStageIndex = stages.value.findIndex(s => s.id === fromStage.id)
    const toStageIndex = stages.value.findIndex(s => s.id === toStage.id)

    if (fromStageIndex !== -1 && toStageIndex !== -1) {
      // 从源阶段移除
      const leadIndex = stages.value[fromStageIndex].leads.findIndex(l => l.id === lead.id)
      if (leadIndex !== -1) {
        stages.value[fromStageIndex].leads.splice(leadIndex, 1)
        stages.value[fromStageIndex].totalValue -= Number(lead.leadValue) || 0
      }

      // 更新线索的阶段ID
      lead.leadStageId = toStage.id

      // 添加到目标阶段
      stages.value[toStageIndex].leads.push(lead)
      stages.value[toStageIndex].totalValue += Number(lead.leadValue) || 0
    }

    // 调用 API 更新
    try {
      await updateLead(lead.id, {
        leadStageId: toStage.id,
      })
      window.$toast.success('线索阶段已更新')
    } catch (error) {
      console.error('更新线索阶段失败', error)
      window.$toast.error('更新失败，正在恢复')
      // 回滚 UI
      loadKanbanData()
    }
  }

  // 查看线索详情
  const handleViewLead = id => {
    router.push(`/leads/${id}`)
  }

  // 转为客户
  const handleConvertToClient = async leadId => {
    if (!leadId || convertingLeadId.value === leadId) return

    const shouldConvert = window.confirm('确认将该线索转为客户吗？')
    if (!shouldConvert) return

    convertingLeadId.value = leadId
    try {
      const result = await convertLeadToClient(leadId)
      const clientId = result?.clientId
      window.$toast.success('已转换为客户')

      if (viewType.value === 'kanban') {
        loadKanbanData()
      } else if (datagridRef.value) {
        datagridRef.value.get()
      }

      if (clientId) {
        router.push(`/clients/${clientId}`)
      }
    } catch (error) {
      console.error('转客户失败', error)
      window.$toast.error('转客户失败')
    } finally {
      convertingLeadId.value = null
    }
  }

  // 关闭抽屉
  const handleCloseDrawer = () => {
    showCreateDrawer.value = false
    editingLead.value = null
    resetForm()
  }

  // 重置表单
  const resetForm = () => {
    leadForm.title = ''
    leadForm.leadValue = ''
    leadForm.person = ''
    leadForm.leadStageId = ''
    leadForm.description = ''
    formErrors.title = ''
  }

  // 保存线索
  const handleSaveLead = async () => {
    formErrors.title = ''

    if (!leadForm.title.trim()) {
      formErrors.title = '请输入线索标题'
      return
    }

    try {
      const payload = {
        title: leadForm.title,
        description: leadForm.description,
        leadValue: leadForm.leadValue ? Number(leadForm.leadValue) : null,
        leadStageId: leadForm.leadStageId ? Number(leadForm.leadStageId) : null,
      }

      if (editingLead.value) {
        await updateLead(editingLead.value.id, payload)
        window.$toast.success('线索更新成功')
      } else {
        await createLead(payload)
        window.$toast.success('线索创建成功')
      }

      handleCloseDrawer()
      if (viewType.value === 'kanban') {
        loadKanbanData()
      } else if (datagridRef.value) {
        datagridRef.value.get()
      }
    } catch (error) {
      console.error('保存线索失败', error)
      window.$toast.error('保存失败，请稍后重试')
    }
  }

  // 导出功能
  const handleExport = async () => {
    try {
      const response = await getLeads({ perPage: 10000 })
      const responseData = response
      const leads = responseData?.records || responseData || []

      if (leads.length === 0) {
        window.$toast.warning('暂无数据可导出')
        return
      }

      // 构建 CSV 内容
      const headers = ['ID', '线索标题', '描述', '线索价值', '状态', '创建时间']
      const statusMap = { 0: '进行中', 1: '已赢单', 2: '已输单' }

      const csvRows = [
        headers.join(','),
        ...leads.map(lead =>
          [
            lead.id,
            `"${(lead.title || '').replace(/"/g, '""')}"`,
            `"${(lead.description || '').replace(/"/g, '""')}"`,
            lead.leadValue || 0,
            statusMap[lead.status] || '未知',
            lead.createdAt || '',
          ].join(',')
        ),
      ]

      const csvContent = '\uFEFF' + csvRows.join('\n') // 添加 BOM 以支持中文
      const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
      const link = document.createElement('a')
      const url = URL.createObjectURL(blob)

      link.setAttribute('href', url)
      link.setAttribute('download', `线索列表_${new Date().toISOString().slice(0, 10)}.csv`)
      link.style.visibility = 'hidden'
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      URL.revokeObjectURL(url)

      window.$toast.success('导出成功')
    } catch (error) {
      console.error('导出失败', error)
      window.$toast.error('导出失败，请稍后重试')
    }
  }

  // 监听视图切换
  watch(viewType, newVal => {
    if (newVal === 'kanban') {
      loadKanbanData()
    }
  })

  onMounted(() => {
    if (viewType.value === 'kanban') {
      loadKanbanData()
    }
  })
</script>

<style scoped>
  .shimmer {
    background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
    background-size: 200% 100%;
    animation: shimmer 1.5s infinite;
  }

  @keyframes shimmer {
    0% {
      background-position: 200% 0;
    }
    100% {
      background-position: -200% 0;
    }
  }

  .dark .shimmer {
    background: linear-gradient(90deg, #1f2937 25%, #374151 50%, #1f2937 75%);
    background-size: 200% 100%;
  }

  .lead-card {
    transition:
      transform 0.2s ease,
      box-shadow 0.2s ease,
      opacity 0.2s ease;
  }

  .lead-card:active {
    cursor: grabbing;
  }

  .lead-card.opacity-50 {
    opacity: 0.5;
  }

  .kanban-column {
    transition: background-color 0.2s ease;
  }
</style>
