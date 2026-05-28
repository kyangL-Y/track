<template>
  <div class="dashboard-builder">
    <!-- 工具栏 -->
    <div class="dashboard-toolbar">
      <div class="toolbar-left">
        <h2 class="dashboard-title">{{ title || '仪表盘' }}</h2>
      </div>
      <div class="toolbar-right">
        <button class="toolbar-btn" @click="isEditing = !isEditing">
          <i :class="isEditing ? 'fas fa-check' : 'fas fa-edit'"></i>
          {{ isEditing ? '完成' : '编辑' }}
        </button>
        <button v-if="isEditing" class="toolbar-btn" @click="addCard">
          <i class="fas fa-plus"></i>
          添加卡片
        </button>
      </div>
    </div>

    <!-- 卡片网格 -->
    <div v-if="cards.length > 0" class="dashboard-grid">
      <div
        v-for="(card, index) in cards"
        :key="card.id"
        :class="['dashboard-card', { 'is-editing': isEditing }]"
        :style="getCardStyle(card)"
      >
        <!-- 拖拽手柄 -->
        <div
          v-if="isEditing"
          class="drag-handle"
          draggable="true"
          @dragstart="onDragStart($event, index)"
          @dragover.prevent
          @drop="onDrop($event, index)"
        >
          <i class="fas fa-grip-vertical"></i>
        </div>

        <!-- 卡片头部 -->
        <div class="card-header">
          <h3 class="card-title">{{ card.title }}</h3>
          <div class="card-actions">
            <button v-if="isEditing" class="card-action-btn" @click="editCard(card)">
              <i class="fas fa-cog"></i>
            </button>
            <button v-if="isEditing" class="card-action-btn danger" @click="removeCard(index)">
              <i class="fas fa-times"></i>
            </button>
            <button v-else class="card-action-btn" @click="$emit('card-expand', card)">
              <i class="fas fa-expand-alt"></i>
            </button>
          </div>
        </div>

        <!-- 卡片内容 -->
        <div class="card-body">
          <!-- 数值卡 -->
          <div v-if="card.type === 'number'" class="number-widget">
            <div class="number-value">{{ card.value ?? '--' }}</div>
            <div v-if="card.label" class="number-label">{{ card.label }}</div>
            <div
              v-if="card.trend != null"
              :class="['number-trend', card.trend >= 0 ? 'up' : 'down']"
            >
              <i :class="card.trend >= 0 ? 'fas fa-arrow-up' : 'fas fa-arrow-down'"></i>
              {{ Math.abs(card.trend) }}%
            </div>
          </div>

          <!-- 图表卡 -->
          <div v-else-if="card.type === 'chart'" class="chart-widget">
            <div class="chart-placeholder">
              <i class="fas fa-chart-bar"></i>
              <span>图表区域</span>
            </div>
          </div>

          <!-- 列表卡 -->
          <div v-else-if="card.type === 'list'" class="list-widget">
            <div v-for="(item, i) in card.items || []" :key="i" class="list-item">
              <span class="list-item-label">{{ item.label }}</span>
              <span class="list-item-value">{{ item.value }}</span>
            </div>
            <div v-if="!card.items || card.items.length === 0" class="empty-list">暂无数据</div>
          </div>

          <!-- 进度卡 -->
          <div v-else-if="card.type === 'progress'" class="progress-widget">
            <div class="progress-header">
              <span class="progress-label">{{ card.label || '完成度' }}</span>
              <span class="progress-value">{{ card.value ?? 0 }}%</span>
            </div>
            <div class="progress-bar">
              <div class="progress-fill" :style="{ width: `${card.value ?? 0}%` }"></div>
            </div>
          </div>

          <!-- 默认空状态 -->
          <div v-else class="empty-widget">
            <i class="fas fa-chart-pie"></i>
            <span>点击配置卡片</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div v-else class="empty-state">
      <i class="fas fa-tachometer-alt"></i>
      <h3>暂无仪表盘卡片</h3>
      <p>点击"编辑"按钮添加你的第一个卡片</p>
      <button
        class="add-btn"
        @click="
          isEditing = true
          addCard()
        "
      >
        <i class="fas fa-plus"></i>
        添加卡片
      </button>
    </div>
  </div>
</template>

<script setup>
  import { ref } from 'vue'

  const props = defineProps({
    title: { type: String, default: '' },
    initialCards: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['card-expand', 'cards-update'])

  const isEditing = ref(false)
  const dragIndex = ref(null)

  const cards = ref(props.initialCards.length > 0 ? [...props.initialCards] : [])

  function getCardStyle(card) {
    const span = card.span || 1
    return { gridColumn: `span ${span}` }
  }

  function addCard() {
    cards.value.push({
      id: `card-${Date.now()}`,
      type: 'number',
      title: '新卡片',
      value: null,
      label: '',
      span: 1,
    })
    emit('cards-update', cards.value)
  }

  function removeCard(index) {
    cards.value.splice(index, 1)
    emit('cards-update', cards.value)
  }

  function editCard(card) {
    // This would open a card configuration modal
    console.log('Edit card:', card)
  }

  function onDragStart(event, index) {
    dragIndex.value = index
    event.dataTransfer.effectAllowed = 'move'
  }

  function onDrop(event, targetIndex) {
    if (dragIndex.value === null || dragIndex.value === targetIndex) return
    const item = cards.value.splice(dragIndex.value, 1)[0]
    cards.value.splice(targetIndex, 0, item)
    dragIndex.value = null
    emit('cards-update', cards.value)
  }
</script>

<style scoped>
  .dashboard-builder {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--st-bg-body);
    border-radius: var(--st-radius-lg);
    overflow: hidden;
  }

  /* ── 工具栏 ── */
  .dashboard-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-3) var(--st-space-4);
    background: var(--st-bg-surface);
    border-bottom: 1px solid var(--st-border-light);
  }

  .toolbar-left {
    display: flex;
    align-items: center;
    gap: var(--st-space-3);
  }

  .dashboard-title {
    margin: 0;
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .toolbar-right {
    display: flex;
    gap: var(--st-space-2);
  }

  .toolbar-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    padding: var(--st-space-1) var(--st-space-3);
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    color: var(--st-text-primary);
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .toolbar-btn:hover {
    background: var(--st-bg-hover);
  }

  /* ── 卡片网格 ── */
  .dashboard-grid {
    flex: 1;
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
    gap: var(--st-space-4);
    padding: var(--st-space-4);
    overflow-y: auto;
    align-content: start;
  }

  .dashboard-card {
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    box-shadow: var(--st-shadow-sm);
    display: flex;
    flex-direction: column;
    transition: box-shadow var(--st-transition-normal);
    position: relative;
  }

  .dashboard-card:hover {
    box-shadow: var(--st-shadow-md);
  }

  .dashboard-card.is-editing {
    border: 1px dashed var(--st-border);
  }

  /* ── 拖拽手柄 ── */
  .drag-handle {
    position: absolute;
    top: var(--st-space-3);
    left: var(--st-space-2);
    width: 20px;
    height: 20px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--st-text-disabled);
    cursor: grab;
    border-radius: var(--st-radius-xs);
    transition: color var(--st-transition-fast);
  }

  .drag-handle:hover {
    color: var(--st-text-secondary);
  }

  .drag-handle:active {
    cursor: grabbing;
  }

  /* ── 卡片头部 ── */
  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-3) var(--st-space-4);
    border-bottom: 1px solid var(--st-border-light);
  }

  .card-title {
    margin: 0;
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
  }

  .card-actions {
    display: flex;
    gap: var(--st-space-1);
  }

  .card-action-btn {
    width: 24px;
    height: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: none;
    background: transparent;
    color: var(--st-text-muted);
    border-radius: var(--st-radius-sm);
    cursor: pointer;
    font-size: var(--st-text-sm);
    transition: all var(--st-transition-fast);
  }

  .card-action-btn:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-secondary);
  }

  .card-action-btn.danger:hover {
    background: var(--st-tag-red-bg);
    color: var(--st-danger);
  }

  /* ── 卡片内容 ── */
  .card-body {
    padding: var(--st-space-4);
    flex: 1;
  }

  /* 数值卡 */
  .number-widget {
    text-align: center;
    padding: var(--st-space-2) 0;
  }

  .number-value {
    font-size: var(--st-text-2xl);
    font-weight: var(--st-font-weight-bold);
    color: var(--st-text-primary);
    line-height: var(--st-line-height-tight);
  }

  .number-label {
    font-size: var(--st-text-sm);
    color: var(--st-text-muted);
    margin-top: var(--st-space-1);
  }

  .number-trend {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    margin-top: var(--st-space-2);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    padding: 2px var(--st-space-2);
    border-radius: var(--st-radius-full);
  }

  .number-trend.up {
    color: var(--st-success);
    background: var(--st-tag-green-bg);
  }

  .number-trend.down {
    color: var(--st-danger);
    background: var(--st-tag-red-bg);
  }

  /* 图表卡 */
  .chart-placeholder {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-2);
    height: 120px;
    color: var(--st-text-disabled);
    font-size: var(--st-text-sm);
  }

  .chart-placeholder i {
    font-size: 32px;
  }

  /* 列表卡 */
  .list-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-2) 0;
    border-bottom: 1px solid var(--st-border-light);
  }

  .list-item:last-child {
    border-bottom: none;
  }

  .list-item-label {
    font-size: var(--st-text-md);
    color: var(--st-text-primary);
  }

  .list-item-value {
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-secondary);
  }

  .empty-list {
    text-align: center;
    color: var(--st-text-muted);
    font-size: var(--st-text-sm);
    padding: var(--st-space-4) 0;
  }

  /* 进度卡 */
  .progress-header {
    display: flex;
    justify-content: space-between;
    margin-bottom: var(--st-space-2);
  }

  .progress-label {
    font-size: var(--st-text-sm);
    color: var(--st-text-secondary);
  }

  .progress-value {
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .progress-bar {
    width: 100%;
    height: 8px;
    background: var(--st-progress-bg);
    border-radius: var(--st-radius-full);
    overflow: hidden;
  }

  .progress-fill {
    height: 100%;
    background: var(--st-progress-fill);
    border-radius: var(--st-radius-full);
    transition: width var(--st-transition-slow);
  }

  /* 空widget */
  .empty-widget {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-2);
    height: 100px;
    color: var(--st-text-disabled);
    font-size: var(--st-text-sm);
  }

  .empty-widget i {
    font-size: 28px;
  }

  /* ── 空状态 ── */
  .empty-state {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: var(--st-space-3);
    color: var(--st-text-muted);
  }

  .empty-state i {
    font-size: 48px;
    color: var(--st-text-disabled);
  }

  .empty-state h3 {
    margin: 0;
    font-size: var(--st-text-lg);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-secondary);
  }

  .empty-state p {
    margin: 0;
    font-size: var(--st-text-md);
  }

  .add-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-2);
    padding: var(--st-space-2) var(--st-space-5);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    border: none;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: background var(--st-transition-fast);
    margin-top: var(--st-space-2);
  }

  .add-btn:hover {
    background: var(--st-brand-hover);
  }
</style>
