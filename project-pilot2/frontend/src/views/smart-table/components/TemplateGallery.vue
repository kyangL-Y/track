<template>
  <div class="template-gallery">
    <!-- 头部 -->
    <div class="gallery-header">
      <div class="header-left">
        <h2 class="gallery-title">模板中心</h2>
        <p class="gallery-subtitle">选择模板快速创建多维表格</p>
      </div>
      <div class="header-right">
        <div class="search-box">
          <i class="fas fa-search search-icon"></i>
          <input v-model="searchQuery" type="text" placeholder="搜索模板..." class="search-input" />
        </div>
      </div>
    </div>

    <!-- 分类标签 -->
    <div class="category-tabs">
      <button
        v-for="cat in categories"
        :key="cat.value"
        :class="['category-tag', { active: activeCategory === cat.value }]"
        @click="activeCategory = cat.value"
      >
        <i v-if="cat.icon" :class="cat.icon"></i>
        {{ cat.label }}
      </button>
    </div>

    <!-- 模板列表 -->
    <div v-if="filteredTemplates.length > 0" class="template-grid">
      <div
        v-for="tpl in filteredTemplates"
        :key="tpl.id"
        class="template-card"
        @click="$emit('select', tpl)"
      >
        <!-- 缩略图 -->
        <div class="template-thumb" :style="getThumbStyle(tpl)">
          <div v-if="!tpl.thumbnail" class="thumb-placeholder">
            <i :class="tpl.icon || 'fas fa-table'"></i>
          </div>
          <img v-else :src="tpl.thumbnail" :alt="tpl.name" class="thumb-img" />
          <div class="thumb-overlay">
            <button class="use-btn">
              <i class="fas fa-plus"></i>
              使用模板
            </button>
          </div>
        </div>

        <!-- 信息区 -->
        <div class="template-info">
          <h3 class="template-name">{{ tpl.name }}</h3>
          <p class="template-desc">{{ tpl.description || '暂无描述' }}</p>
          <div class="template-meta">
            <span v-if="tpl.category" :class="['meta-tag', `tag-${tpl.categoryColor || 'blue'}`]">
              {{ tpl.categoryLabel || tpl.category }}
            </span>
            <span v-if="tpl.useCount" class="meta-count">
              <i class="fas fa-users"></i>
              {{ tpl.useCount }}人使用
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div v-else class="empty-state">
      <i class="fas fa-search"></i>
      <h3>未找到匹配模板</h3>
      <p>尝试调整搜索词或分类筛选</p>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed } from 'vue'

  const props = defineProps({
    templates: { type: Array, default: () => [] },
  })

  defineEmits(['select'])

  const searchQuery = ref('')
  const activeCategory = ref('all')

  const categories = [
    { value: 'all', label: '全部', icon: 'fas fa-th-large' },
    { value: 'project', label: '项目管理', icon: 'fas fa-project-diagram' },
    { value: 'hr', label: '人事行政', icon: 'fas fa-users' },
    { value: 'sales', label: '销售营销', icon: 'fas fa-chart-line' },
    { value: 'finance', label: '财务', icon: 'fas fa-calculator' },
    { value: 'product', label: '产品设计', icon: 'fas fa-palette' },
    { value: 'education', label: '教育培训', icon: 'fas fa-graduation-cap' },
    { value: 'other', label: '其他', icon: 'fas fa-ellipsis-h' },
  ]

  const filteredTemplates = computed(() => {
    let list = props.templates
    if (activeCategory.value !== 'all') {
      list = list.filter(t => t.category === activeCategory.value)
    }
    if (searchQuery.value.trim()) {
      const q = searchQuery.value.trim().toLowerCase()
      list = list.filter(
        t =>
          (t.name && t.name.toLowerCase().includes(q)) ||
          (t.description && t.description.toLowerCase().includes(q))
      )
    }
    return list
  })

  function getThumbStyle(tpl) {
    if (tpl.thumbColor) {
      return { background: tpl.thumbColor }
    }
    return {}
  }
</script>

<style scoped>
  .template-gallery {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--st-bg-body);
    border-radius: var(--st-radius-lg);
    overflow: hidden;
  }

  /* ── 头部 ── */
  .gallery-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-5) var(--st-space-6);
    background: var(--st-bg-surface);
    border-bottom: 1px solid var(--st-border-light);
  }

  .header-left {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-1);
  }

  .gallery-title {
    margin: 0;
    font-size: var(--st-text-xl);
    font-weight: var(--st-font-weight-semibold);
    color: var(--st-text-primary);
  }

  .gallery-subtitle {
    margin: 0;
    font-size: var(--st-text-md);
    color: var(--st-text-muted);
  }

  .search-box {
    position: relative;
  }

  .search-icon {
    position: absolute;
    left: var(--st-space-3);
    top: 50%;
    transform: translateY(-50%);
    color: var(--st-text-muted);
    font-size: var(--st-text-sm);
  }

  .search-input {
    padding: var(--st-space-2) var(--st-space-3) var(--st-space-2) var(--st-space-8);
    background: var(--st-bg-sunken);
    border: 1px solid transparent;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    color: var(--st-text-primary);
    outline: none;
    width: 240px;
    transition: all var(--st-transition-fast);
  }

  .search-input:focus {
    background: var(--st-bg-surface);
    border-color: var(--st-border-focus);
    box-shadow: var(--st-shadow-brand);
  }

  .search-input::placeholder {
    color: var(--st-text-disabled);
  }

  /* ── 分类标签 ── */
  .category-tabs {
    display: flex;
    gap: var(--st-space-2);
    padding: var(--st-space-3) var(--st-space-6);
    background: var(--st-bg-surface);
    border-bottom: 1px solid var(--st-border-light);
    overflow-x: auto;
    flex-shrink: 0;
  }

  .category-tag {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    padding: var(--st-space-1) var(--st-space-3);
    border: none;
    background: transparent;
    color: var(--st-text-secondary);
    font-size: var(--st-text-sm);
    font-weight: var(--st-font-weight-medium);
    border-radius: var(--st-radius-full);
    cursor: pointer;
    white-space: nowrap;
    transition: all var(--st-transition-fast);
  }

  .category-tag:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .category-tag.active {
    background: var(--st-bg-active);
    color: var(--st-brand);
  }

  /* ── 模板网格 ── */
  .template-grid {
    flex: 1;
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
    gap: var(--st-space-4);
    padding: var(--st-space-4) var(--st-space-6);
    overflow-y: auto;
    align-content: start;
  }

  .template-card {
    background: var(--st-bg-surface);
    border-radius: var(--st-radius-lg);
    overflow: hidden;
    box-shadow: var(--st-shadow-sm);
    cursor: pointer;
    transition:
      box-shadow var(--st-transition-normal),
      transform var(--st-transition-normal);
  }

  .template-card:hover {
    box-shadow: var(--st-shadow-md);
    transform: translateY(-2px);
  }

  /* ── 缩略图 ── */
  .template-thumb {
    position: relative;
    padding-top: 56.25%; /* 16:9 */
    background: var(--st-bg-sunken);
    overflow: hidden;
  }

  .thumb-placeholder {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 36px;
    color: var(--st-text-disabled);
  }

  .thumb-img {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .thumb-overlay {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--st-bg-overlay);
    opacity: 0;
    transition: opacity var(--st-transition-normal);
  }

  .template-card:hover .thumb-overlay {
    opacity: 1;
  }

  .use-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-2);
    padding: var(--st-space-2) var(--st-space-4);
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    border: none;
    border-radius: var(--st-radius-sm);
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    cursor: pointer;
    transition: background var(--st-transition-fast);
  }

  .use-btn:hover {
    background: var(--st-brand-hover);
  }

  /* ── 信息区 ── */
  .template-info {
    padding: var(--st-space-3) var(--st-space-4);
  }

  .template-name {
    margin: 0;
    font-size: var(--st-text-md);
    font-weight: var(--st-font-weight-medium);
    color: var(--st-text-primary);
    line-height: var(--st-line-height-tight);
  }

  .template-desc {
    margin: var(--st-space-1) 0 0;
    font-size: var(--st-text-sm);
    color: var(--st-text-muted);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  .template-meta {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
    margin-top: var(--st-space-2);
  }

  .meta-tag {
    display: inline-flex;
    align-items: center;
    padding: 1px var(--st-space-2);
    border-radius: var(--st-radius-full);
    font-size: var(--st-text-xs);
    font-weight: var(--st-font-weight-medium);
  }

  .tag-blue {
    background: var(--st-tag-blue-bg);
    color: var(--st-tag-blue-text);
  }
  .tag-green {
    background: var(--st-tag-green-bg);
    color: var(--st-tag-green-text);
  }
  .tag-yellow {
    background: var(--st-tag-yellow-bg);
    color: var(--st-tag-yellow-text);
  }
  .tag-red {
    background: var(--st-tag-red-bg);
    color: var(--st-tag-red-text);
  }
  .tag-purple {
    background: var(--st-tag-purple-bg);
    color: var(--st-tag-purple-text);
  }
  .tag-cyan {
    background: var(--st-tag-cyan-bg);
    color: var(--st-tag-cyan-text);
  }
  .tag-orange {
    background: var(--st-tag-orange-bg);
    color: var(--st-tag-orange-text);
  }
  .tag-gray {
    background: var(--st-tag-gray-bg);
    color: var(--st-tag-gray-text);
  }

  .meta-count {
    font-size: var(--st-text-xs);
    color: var(--st-text-muted);
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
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
</style>
