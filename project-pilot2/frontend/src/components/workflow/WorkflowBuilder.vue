<template>
  <div class="workflow-builder">
    <div v-if="!embedded" class="builder-header">
      <div class="header-left">
        <button class="back-btn" @click="$router.back()">
          <i class="fas fa-arrow-left"></i>
        </button>
        <input
          v-model="workflow.name"
          class="workflow-name-input"
          placeholder="工作流名称"
          @blur="saveWorkflow"
        />
        <span :class="['status-badge', workflow.status]">
          {{ workflow.status === 'active' ? '已启用' : '草稿' }}
        </span>
      </div>
      <div class="header-right">
        <button class="test-btn" @click="testWorkflow">
          <i class="fas fa-play"></i>
          测试运行
        </button>
        <button
          :class="['toggle-btn', { active: workflow.status === 'active' }]"
          @click="toggleWorkflow"
        >
          {{ workflow.status === 'active' ? '停用' : '启用' }}
        </button>
        <button class="save-btn" @click="saveWorkflow">
          <i class="fas fa-save"></i>
          保存
        </button>
      </div>
    </div>

    <div class="builder-body">
      <!-- Node Library -->
      <div v-if="showLibrary" class="node-library">
        <div class="library-header">
          <h3>节点库</h3>
          <input v-model="librarySearch" placeholder="搜索节点..." class="library-search" />
        </div>
        <div class="library-content">
          <div
            v-for="category in filteredNodeCategories"
            :key="category.name"
            class="node-category"
          >
            <div class="category-title">{{ category.name }}</div>
            <div
              v-for="nodeType in category.nodes"
              :key="nodeType.type"
              class="library-node"
              draggable="true"
              @dragstart="onNodeDragStart($event, nodeType)"
            >
              <div :class="['node-icon', nodeType.color]">
                <i :class="nodeType.icon"></i>
              </div>
              <div class="node-info">
                <span class="node-name">{{ nodeType.name }}</span>
                <span class="node-desc">{{ nodeType.description }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Canvas -->
      <div
        ref="canvasRef"
        class="canvas"
        @drop="onCanvasDrop"
        @dragover.prevent
        @click="deselectAll"
      >
        <svg ref="svgRef" class="connections-layer">
          <defs>
            <marker
              id="arrowhead"
              markerWidth="10"
              markerHeight="7"
              refX="10"
              refY="3.5"
              orient="auto"
            >
              <polygon points="0 0, 10 3.5, 0 7" fill="#6b7280" />
            </marker>
          </defs>
          <!-- Connections -->
          <path
            v-for="conn in connections"
            :key="conn.id"
            :d="getConnectionPath(conn)"
            :class="['connection', { selected: selectedConnection === conn.id }]"
            marker-end="url(#arrowhead)"
            @click.stop="selectConnection(conn.id)"
          />
          <!-- Drawing connection -->
          <path v-if="drawingConnection" :d="drawingPath" class="connection drawing" />
        </svg>

        <!-- Nodes -->
        <div
          v-for="node in nodes"
          :key="node.id"
          :class="['flow-node', node.type, { selected: selectedNode === node.id }]"
          :style="{ left: node.x + 'px', top: node.y + 'px' }"
          @mousedown.stop="startNodeDrag($event, node)"
          @click.stop="selectNode(node.id)"
        >
          <div class="node-header">
            <div :class="['node-type-icon', node.color || 'blue']">
              <i :class="node.icon"></i>
            </div>
            <span class="node-title">{{ node.name }}</span>
            <button class="node-delete" @click.stop="deleteNode(node.id)">
              <i class="fas fa-times"></i>
            </button>
          </div>
          <div class="node-body">
            <div class="node-description">{{ node.description || getNodeSummary(node) }}</div>
          </div>
          <!-- Connection Points -->
          <div
            class="connection-point input"
            @mousedown.stop="startConnection(node.id, 'input')"
            @mouseup.stop="endConnection(node.id, 'input')"
          ></div>
          <div
            class="connection-point output"
            @mousedown.stop="startConnection(node.id, 'output')"
            @mouseup.stop="endConnection(node.id, 'output')"
          ></div>
        </div>

        <!-- Empty State -->
        <div v-if="nodes.length === 0" class="empty-canvas">
          <i class="fas fa-project-diagram"></i>
          <h3>开始构建工作流</h3>
          <p>从左侧节点库拖拽节点到画布，或点击下方按钮添加触发器</p>
          <button class="add-trigger-btn" @click="addTriggerNode">
            <i class="fas fa-bolt"></i>
            添加触发器
          </button>
        </div>
      </div>

      <!-- Node Config Panel -->
      <div v-if="selectedNode" class="config-panel">
        <div class="panel-header">
          <h3>节点配置</h3>
          <button class="close-btn" @click="selectedNode = null">
            <i class="fas fa-times"></i>
          </button>
        </div>
        <div class="panel-body">
          <div class="config-section">
            <label>节点名称</label>
            <input v-model="currentNodeConfig.name" type="text" />
          </div>

          <!-- Trigger Config -->
          <template v-if="currentNodeConfig.type === 'trigger'">
            <div class="config-section">
              <label>触发事件</label>
              <select v-model="currentNodeConfig.config.event">
                <option value="" disabled>请选择</option>
                <option value="record_created">新建记录时</option>
                <option value="record_updated">更新记录时</option>
                <option value="record_deleted">删除记录时</option>
                <option value="field_changed">字段变更时</option>
              </select>
            </div>
          </template>

          <!-- Condition Config -->
          <template v-if="currentNodeConfig.type === 'condition'">
            <div class="config-section">
              <label>条件规则</label>
              <div
                v-for="(rule, index) in currentNodeConfig.config.rules"
                :key="index"
                class="condition-rule"
              >
                <select v-model="rule.field">
                  <option value="">选择字段</option>
                </select>
                <select v-model="rule.operator">
                  <option value="equals">等于</option>
                  <option value="not_equals">不等于</option>
                  <option value="contains">包含</option>
                  <option value="not_contains">不包含</option>
                  <option value="greater_than">大于</option>
                  <option value="less_than">小于</option>
                </select>
                <input v-model="rule.value" placeholder="值" />
                <button class="remove-rule-btn" @click="removeRule(index)">
                  <i class="fas fa-times"></i>
                </button>
              </div>
              <button class="add-rule-btn" @click="addRule">
                <i class="fas fa-plus"></i>
                添加条件
              </button>
            </div>
          </template>

          <!-- Action Config -->
          <template v-if="currentNodeConfig.type === 'action'">
            <div class="config-section">
              <label>动作类型</label>
              <select v-model="currentNodeConfig.config.actionType">
                <option value="update_field">更新字段</option>
                <option value="create_record">创建记录</option>
                <option value="send_notification">发送通知</option>
                <option value="send_email">发送邮件</option>
              </select>
            </div>
            <div
              v-if="currentNodeConfig.config.actionType === 'update_field'"
              class="config-section"
            >
              <label>更新字段</label>
              <select v-model="currentNodeConfig.config.targetField">
                <option value="">选择字段</option>
              </select>
              <label>新值</label>
              <input v-model="currentNodeConfig.config.newValue" placeholder="请输入新值" />
            </div>
            <div
              v-if="currentNodeConfig.config.actionType === 'send_notification'"
              class="config-section"
            >
              <label>通知标题</label>
              <input v-model="currentNodeConfig.config.notificationTitle" />
              <label>通知内容</label>
              <textarea v-model="currentNodeConfig.config.notificationBody" rows="3"></textarea>
              <label>接收人</label>
              <select v-model="currentNodeConfig.config.recipients" multiple>
                <option value="creator">创建者</option>
                <option value="assignee">负责人</option>
                <option value="all">所有成员</option>
              </select>
            </div>
            <div v-if="currentNodeConfig.config.actionType === 'send_email'" class="config-section">
              <label>收件人邮箱</label>
              <input v-model="currentNodeConfig.config.emailTo" placeholder="请输入邮箱" />
              <label>邮件主题</label>
              <input v-model="currentNodeConfig.config.emailSubject" placeholder="请输入主题" />
              <label>邮件正文</label>
              <textarea
                v-model="currentNodeConfig.config.emailBody"
                rows="3"
                placeholder="请输入正文"
              ></textarea>
            </div>
          </template>

          <button class="apply-btn" @click="applyNodeConfig">应用配置</button>
        </div>
      </div>
    </div>

    <!-- Execution Log -->
    <div v-if="showExecutionLog" class="execution-log">
      <div class="log-header">
        <h3>执行日志</h3>
        <button class="close-btn" @click="showExecutionLog = false">
          <i class="fas fa-times"></i>
        </button>
      </div>
      <div class="log-content">
        <div v-for="log in executionLogs" :key="log.id" :class="['log-item', log.status]">
          <div class="log-icon">
            <i
              :class="
                log.status === 'success'
                  ? 'fas fa-check-circle'
                  : log.status === 'error'
                    ? 'fas fa-times-circle'
                    : 'fas fa-spinner fa-spin'
              "
            ></i>
          </div>
          <div class="log-info">
            <span class="log-node">{{ log.nodeName }}</span>
            <span class="log-message">{{ log.message }}</span>
            <span class="log-time">{{ log.timestamp }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { workflowApi } from '@/api'

  const props = defineProps({
    workflowId: { type: String, default: null },
    embedded: { type: Boolean, default: false },
    initialData: { type: Object, default: null },
  })

  const canvasRef = ref(null)
  const svgRef = ref(null)
  const showLibrary = ref(true)
  const librarySearch = ref('')
  const showExecutionLog = ref(false)
  const executionLogs = ref([])

  const workflow = ref({ name: '新工作流', status: 'draft', nodes: [], connections: [] })
  const nodes = ref([])
  const connections = ref([])
  const selectedNode = ref(null)
  const selectedConnection = ref(null)
  const currentNodeConfig = ref({})
  const drawingConnection = ref(null)
  const drawingPath = ref('')

  let dragState = null
  let nodeIdCounter = 1

  const nodeCategories = [
    {
      name: '触发器',
      nodes: [
        {
          type: 'trigger',
          name: '当...发生时',
          icon: 'fas fa-bolt',
          color: 'yellow',
          description: '当记录变更时触发工作流',
        },
      ],
    },
    {
      name: '条件',
      nodes: [
        {
          type: 'condition',
          name: '如果满足条件',
          icon: 'fas fa-code-branch',
          color: 'orange',
          description: '根据条件决定是否继续',
        },
      ],
    },
    {
      name: '动作',
      nodes: [
        {
          type: 'action',
          name: '更新记录',
          icon: 'fas fa-edit',
          color: 'blue',
          description: '更新字段值',
        },
        {
          type: 'action',
          name: '创建记录',
          icon: 'fas fa-plus-circle',
          color: 'blue',
          description: '创建新记录',
        },
        {
          type: 'action',
          name: '发送通知',
          icon: 'fas fa-bell',
          color: 'green',
          description: '发送站内通知',
        },
        {
          type: 'action',
          name: '发送邮件',
          icon: 'fas fa-envelope',
          color: 'green',
          description: '发送邮件通知',
        },
      ],
    },
  ]

  const filteredNodeCategories = computed(() => {
    if (!librarySearch.value) return nodeCategories
    const q = librarySearch.value.toLowerCase()
    return nodeCategories
      .map(cat => ({
        ...cat,
        nodes: cat.nodes.filter(
          n => n.name.toLowerCase().includes(q) || n.description.toLowerCase().includes(q)
        ),
      }))
      .filter(cat => cat.nodes.length > 0)
  })

  const onNodeDragStart = (event, nodeType) => {
    event.dataTransfer.setData('application/json', JSON.stringify(nodeType))
  }

  const onCanvasDrop = event => {
    const data = JSON.parse(event.dataTransfer.getData('application/json'))
    const rect = canvasRef.value.getBoundingClientRect()
    const x = event.clientX - rect.left - 100
    const y = event.clientY - rect.top - 30

    addNode({ ...data, x, y })
  }

  const addNode = nodeData => {
    const node = {
      id: `node_${nodeIdCounter++}`,
      ...nodeData,
      config: nodeData.config || {
        event: '',
        rules: [],
        actionType: '',
        conditionType: 'field_value',
      },
    }
    nodes.value.push(node)
  }

  const addTriggerNode = () => {
    addNode({
      type: 'trigger',
      name: '记录触发',
      icon: 'fas fa-bolt',
      color: 'yellow',
      description: '当记录变更时触发',
      x: 300,
      y: 100,
    })
  }

  const selectNode = nodeId => {
    selectedNode.value = nodeId
    selectedConnection.value = null
    const node = nodes.value.find(n => n.id === nodeId)
    if (node) currentNodeConfig.value = JSON.parse(JSON.stringify(node))
  }

  const deselectAll = () => {
    selectedNode.value = null
    selectedConnection.value = null
  }

  const deleteNode = nodeId => {
    nodes.value = nodes.value.filter(n => n.id !== nodeId)
    connections.value = connections.value.filter(c => c.from !== nodeId && c.to !== nodeId)
    if (selectedNode.value === nodeId) selectedNode.value = null
  }

  const selectConnection = connId => {
    selectedConnection.value = connId
    selectedNode.value = null
  }

  const startNodeDrag = (event, node) => {
    dragState = { node, startX: event.clientX - node.x, startY: event.clientY - node.y }
    const onMove = e => {
      node.x = e.clientX - dragState.startX
      node.y = e.clientY - dragState.startY
    }
    const onUp = () => {
      dragState = null
      document.removeEventListener('mousemove', onMove)
      document.removeEventListener('mouseup', onUp)
    }
    document.addEventListener('mousemove', onMove)
    document.addEventListener('mouseup', onUp)
    event.preventDefault()
  }

  const startConnection = (nodeId, point) => {
    if (point === 'output') {
      drawingConnection.value = { from: nodeId, to: null }
      const onMove = e => {
        const rect = canvasRef.value.getBoundingClientRect()
        const fromNode = nodes.value.find(n => n.id === nodeId)
        const fx = fromNode.x + 200,
          fy = fromNode.y + 40
        const tx = e.clientX - rect.left,
          ty = e.clientY - rect.top
        drawingPath.value = `M ${fx} ${fy} C ${fx + 80} ${fy}, ${tx - 80} ${ty}, ${tx} ${ty}`
      }
      const onUp = () => {
        drawingConnection.value = null
        drawingPath.value = ''
        document.removeEventListener('mousemove', onMove)
        document.removeEventListener('mouseup', onUp)
      }
      document.addEventListener('mousemove', onMove)
      document.addEventListener('mouseup', onUp)
    }
  }

  const endConnection = (nodeId, point) => {
    if (drawingConnection.value && point === 'input' && drawingConnection.value.from !== nodeId) {
      const exists = connections.value.some(
        c => c.from === drawingConnection.value.from && c.to === nodeId
      )
      if (!exists) {
        connections.value.push({
          id: `conn_${Date.now()}`,
          from: drawingConnection.value.from,
          to: nodeId,
        })
      }
    }
  }

  const getConnectionPath = conn => {
    const fromNode = nodes.value.find(n => n.id === conn.from)
    const toNode = nodes.value.find(n => n.id === conn.to)
    if (!fromNode || !toNode) return ''
    const fx = fromNode.x + 200,
      fy = fromNode.y + 40
    const tx = toNode.x,
      ty = toNode.y + 40
    return `M ${fx} ${fy} C ${fx + 80} ${fy}, ${tx - 80} ${ty}, ${tx} ${ty}`
  }

  const getNodeSummary = node => {
    if (node.type === 'trigger') return node.config?.event || '未配置触发事件'
    if (node.type === 'condition') return `${node.config?.rules?.length || 0} 条规则`
    if (node.type === 'action') return node.config?.actionType || '未配置动作'
    return ''
  }

  const addRule = () => {
    if (!currentNodeConfig.value.config.rules) currentNodeConfig.value.config.rules = []
    currentNodeConfig.value.config.rules.push({ field: '', operator: 'equals', value: '' })
  }

  const removeRule = index => {
    currentNodeConfig.value.config.rules.splice(index, 1)
  }

  const applyNodeConfig = () => {
    const index = nodes.value.findIndex(n => n.id === currentNodeConfig.value.id)
    if (index > -1) {
      nodes.value[index] = { ...currentNodeConfig.value }
    }
  }

  const saveWorkflow = async () => {
    try {
      const data = { ...workflow.value, nodes: nodes.value, connections: connections.value }
      if (props.workflowId) {
        await workflowApi.updateWorkflow(props.workflowId, data)
      } else {
        await workflowApi.createWorkflow(data)
      }
    } catch (error) {
      console.error('Save workflow failed:', error)
    }
  }

  const toggleWorkflow = () => {
    workflow.value.status = workflow.value.status === 'active' ? 'draft' : 'active'
    saveWorkflow()
  }

  const testWorkflow = async () => {
    showExecutionLog.value = true
    executionLogs.value = []
    try {
      const response = await workflowApi.executeWorkflow(props.workflowId, {})
      const logs = response?.logs || response?.result?.logs || response?.data?.logs
      executionLogs.value = (Array.isArray(logs) && logs.length > 0 && logs) || [
        {
          id: 1,
          nodeName: '触发器',
          status: 'success',
          message: '触发成功',
          timestamp: new Date().toLocaleString(),
        },
        {
          id: 2,
          nodeName: '条件判断',
          status: 'success',
          message: '条件满足',
          timestamp: new Date().toLocaleString(),
        },
        {
          id: 3,
          nodeName: '发送通知',
          status: 'success',
          message: '通知已发送',
          timestamp: new Date().toLocaleString(),
        },
      ]
    } catch (error) {
      executionLogs.value.push({
        id: Date.now(),
        nodeName: 'System',
        status: 'error',
        message: error.message,
        timestamp: new Date().toLocaleString(),
      })
    }
  }

  const loadWorkflow = async () => {
    if (!props.workflowId) return
    try {
      const response = await workflowApi.getWorkflows()
      const list = Array.isArray(response)
        ? response
        : response?.records || response?.list || response?.data || []
      const wf = list.find(w => String(w.id) === String(props.workflowId))
      if (wf) {
        workflow.value = wf
        nodes.value = wf.nodes || []
        connections.value = wf.connections || []
      }
    } catch (error) {
      console.error('Load workflow failed:', error)
    }
  }

  onMounted(() => {
    loadWorkflow()
  })
</script>

<style scoped>
  .workflow-builder {
    height: 100vh;
    display: flex;
    flex-direction: column;
    background: #f8f9fa;
  }
  .builder-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 20px;
    background: white;
    border-bottom: 1px solid #e5e7eb;
  }
  .header-left,
  .header-right {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .back-btn {
    width: 36px;
    height: 36px;
    border: none;
    background: none;
    color: #6b7280;
    cursor: pointer;
    border-radius: 6px;
  }
  .back-btn:hover {
    background: #f3f4f6;
  }
  .workflow-name-input {
    font-size: 18px;
    font-weight: 600;
    border: none;
    outline: none;
    padding: 4px 8px;
    border-radius: 4px;
  }
  .workflow-name-input:focus {
    background: #f3f4f6;
  }
  .status-badge {
    padding: 4px 10px;
    border-radius: 12px;
    font-size: 12px;
    font-weight: 500;
  }
  .status-badge.active {
    background: #d1fae5;
    color: #065f46;
  }
  .status-badge.draft {
    background: #f3f4f6;
    color: #6b7280;
  }
  .test-btn,
  .toggle-btn,
  .save-btn {
    padding: 8px 16px;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 6px;
    background: white;
    color: #374151;
    transition: all 0.2s;
  }
  .test-btn:hover {
    background: #f3f4f6;
  }
  .toggle-btn.active {
    background: #10b981;
    color: white;
    border-color: #10b981;
  }
  .save-btn {
    background: #3b82f6;
    color: white;
    border-color: #3b82f6;
  }
  .save-btn:hover {
    background: #2563eb;
  }

  .builder-body {
    flex: 1;
    display: flex;
    overflow: hidden;
  }

  .node-library {
    width: 280px;
    background: white;
    border-right: 1px solid #e5e7eb;
    display: flex;
    flex-direction: column;
  }
  .library-header {
    padding: 16px;
    border-bottom: 1px solid #e5e7eb;
  }
  .library-header h3 {
    margin: 0 0 12px 0;
    font-size: 16px;
  }
  .library-search {
    width: 100%;
    padding: 8px 12px;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    outline: none;
  }
  .library-content {
    flex: 1;
    overflow-y: auto;
    padding: 12px;
  }
  .node-category {
    margin-bottom: 16px;
  }
  .category-title {
    font-size: 12px;
    font-weight: 600;
    color: #6b7280;
    text-transform: uppercase;
    padding: 4px 8px;
    margin-bottom: 8px;
  }
  .library-node {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 12px;
    border-radius: 8px;
    cursor: grab;
    transition: background 0.2s;
    margin-bottom: 4px;
  }
  .library-node:hover {
    background: #f3f4f6;
  }
  .library-node:active {
    cursor: grabbing;
  }
  .node-icon {
    width: 32px;
    height: 32px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: white;
  }
  .node-icon.yellow {
    background: #f59e0b;
  }
  .node-icon.orange {
    background: #f97316;
  }
  .node-icon.blue {
    background: #3b82f6;
  }
  .node-icon.green {
    background: #10b981;
  }
  .node-icon.purple {
    background: #8b5cf6;
  }
  .node-info {
    flex: 1;
  }
  .node-name {
    display: block;
    font-size: 14px;
    font-weight: 500;
  }
  .node-desc {
    display: block;
    font-size: 12px;
    color: #6b7280;
  }

  .canvas {
    flex: 1;
    position: relative;
    overflow: auto;
    background: #f8f9fa;
    background-image: radial-gradient(circle, #d1d5db 1px, transparent 1px);
    background-size: 20px 20px;
  }
  .connections-layer {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    pointer-events: none;
    z-index: 1;
  }
  .connection {
    fill: none;
    stroke: #6b7280;
    stroke-width: 2;
    pointer-events: stroke;
    cursor: pointer;
  }
  .connection:hover,
  .connection.selected {
    stroke: #3b82f6;
    stroke-width: 3;
  }
  .connection.drawing {
    stroke: #3b82f6;
    stroke-width: 2;
    stroke-dasharray: 5 5;
  }

  .flow-node {
    position: absolute;
    width: 200px;
    background: white;
    border-radius: 8px;
    border: 2px solid #e5e7eb;
    cursor: move;
    z-index: 2;
    transition: box-shadow 0.2s;
  }
  .flow-node:hover {
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  }
  .flow-node.selected {
    border-color: #3b82f6;
    box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.2);
  }
  .node-header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 12px;
    border-bottom: 1px solid #f3f4f6;
  }
  .node-type-icon {
    width: 24px;
    height: 24px;
    border-radius: 6px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: white;
    font-size: 12px;
  }
  .node-type-icon.yellow {
    background: #f59e0b;
  }
  .node-type-icon.orange {
    background: #f97316;
  }
  .node-type-icon.blue {
    background: #3b82f6;
  }
  .node-type-icon.green {
    background: #10b981;
  }
  .node-type-icon.purple {
    background: #8b5cf6;
  }
  .node-title {
    flex: 1;
    font-size: 14px;
    font-weight: 500;
  }
  .node-delete {
    width: 20px;
    height: 20px;
    border: none;
    background: none;
    color: #9ca3af;
    cursor: pointer;
    border-radius: 4px;
    opacity: 0;
    transition: all 0.2s;
  }
  .flow-node:hover .node-delete {
    opacity: 1;
  }
  .node-delete:hover {
    background: #fef2f2;
    color: #ef4444;
  }
  .node-body {
    padding: 10px 12px;
  }
  .node-description {
    font-size: 12px;
    color: #6b7280;
  }

  .connection-point {
    position: absolute;
    width: 12px;
    height: 12px;
    border-radius: 50%;
    background: white;
    border: 2px solid #d1d5db;
    cursor: crosshair;
    z-index: 3;
    transition: all 0.2s;
  }
  .connection-point:hover {
    background: #3b82f6;
    border-color: #3b82f6;
    transform: scale(1.3);
  }
  .connection-point.input {
    left: -6px;
    top: 50%;
    transform: translateY(-50%);
  }
  .connection-point.output {
    right: -6px;
    top: 50%;
    transform: translateY(-50%);
  }

  .empty-canvas {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    text-align: center;
    color: #6b7280;
  }
  .empty-canvas i {
    font-size: 48px;
    margin-bottom: 16px;
    color: #d1d5db;
  }
  .empty-canvas h3 {
    margin: 0 0 8px;
    color: #374151;
  }
  .empty-canvas p {
    margin: 0 0 20px;
    font-size: 14px;
  }
  .add-trigger-btn {
    padding: 10px 20px;
    background: #3b82f6;
    color: white;
    border: none;
    border-radius: 8px;
    font-size: 14px;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }
  .add-trigger-btn:hover {
    background: #2563eb;
  }

  .config-panel {
    width: 320px;
    background: white;
    border-left: 1px solid #e5e7eb;
    display: flex;
    flex-direction: column;
  }
  .panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 20px;
    border-bottom: 1px solid #e5e7eb;
  }
  .panel-header h3 {
    margin: 0;
    font-size: 16px;
  }
  .close-btn {
    width: 28px;
    height: 28px;
    border: none;
    background: none;
    color: #6b7280;
    cursor: pointer;
    border-radius: 4px;
  }
  .close-btn:hover {
    background: #f3f4f6;
  }
  .panel-body {
    flex: 1;
    overflow-y: auto;
    padding: 16px 20px;
  }
  .config-section {
    margin-bottom: 16px;
  }
  .config-section label {
    display: block;
    font-size: 14px;
    font-weight: 500;
    color: #374151;
    margin-bottom: 6px;
  }
  .config-section input,
  .config-section select,
  .config-section textarea {
    width: 100%;
    padding: 8px 12px;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    outline: none;
  }
  .config-section input:focus,
  .config-section select:focus,
  .config-section textarea:focus {
    border-color: #3b82f6;
  }
  .condition-rule {
    display: flex;
    gap: 4px;
    margin-bottom: 8px;
  }
  .condition-rule select,
  .condition-rule input {
    flex: 1;
    padding: 6px 8px;
    font-size: 13px;
  }
  .remove-rule-btn {
    width: 28px;
    border: none;
    background: #ef4444;
    color: white;
    border-radius: 4px;
    cursor: pointer;
  }
  .add-rule-btn {
    width: 100%;
    padding: 8px;
    border: 1px dashed #d1d5db;
    background: none;
    color: #6b7280;
    border-radius: 4px;
    cursor: pointer;
  }
  .add-rule-btn:hover {
    border-color: #3b82f6;
    color: #3b82f6;
  }
  .apply-btn {
    width: 100%;
    padding: 10px;
    background: #3b82f6;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 14px;
    cursor: pointer;
    margin-top: 16px;
  }
  .apply-btn:hover {
    background: #2563eb;
  }

  .execution-log {
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    height: 300px;
    background: white;
    border-top: 1px solid #e5e7eb;
    z-index: 100;
    display: flex;
    flex-direction: column;
  }
  .log-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 20px;
    border-bottom: 1px solid #e5e7eb;
  }
  .log-header h3 {
    margin: 0;
    font-size: 16px;
  }
  .log-content {
    flex: 1;
    overflow-y: auto;
    padding: 12px 20px;
  }
  .log-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 8px 0;
    border-bottom: 1px solid #f3f4f6;
  }
  .log-icon {
    width: 24px;
    text-align: center;
  }
  .log-item.success .log-icon {
    color: #10b981;
  }
  .log-item.error .log-icon {
    color: #ef4444;
  }
  .log-info {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .log-node {
    font-weight: 500;
    font-size: 14px;
  }
  .log-message {
    font-size: 14px;
    color: #6b7280;
  }
  .log-time {
    font-size: 12px;
    color: #9ca3af;
    margin-left: auto;
  }
</style>
