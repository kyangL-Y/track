<template>
  <div v-if="showSelector" class="block-selector" :style="position">
    <div class="selector-content">
      <input
        ref="searchInput"
        v-model="searchQuery"
        placeholder="输入块类型..."
        class="search-input"
        @keydown.down.prevent="highlightNext"
        @keydown.up.prevent="highlightPrev"
        @keydown.enter.prevent="selectHighlighted"
        @keydown.escape.prevent="closeSelector"
      />

      <div class="block-list">
        <div v-for="category in filteredCategories" :key="category.name" class="category">
          <div class="category-title">{{ category.name }}</div>
          <div
            v-for="block in category.blocks"
            :key="block.type"
            :class="['block-item', { highlighted: highlightedIndex === block.index }]"
            @click="selectBlock(block)"
            @mouseenter="highlightedIndex = block.index"
          >
            <i :class="block.icon"></i>
            <div class="block-info">
              <div class="block-title">{{ block.title }}</div>
              <div class="block-description">{{ block.description }}</div>
            </div>
            <div class="block-shortcut">{{ block.shortcut }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'

  // Props
  const props = defineProps({
    showSelector: {
      type: Boolean,
      default: false,
    },
    position: {
      type: Object,
      default: () => ({ left: '0px', top: '0px' }),
    },
  })

  // Emits
  const emit = defineEmits(['select-block', 'close'])

  // Refs
  const searchInput = ref(null)
  const searchQuery = ref('')
  const highlightedIndex = ref(0)

  // Block categories and types
  const blockCategories = [
    {
      name: '基础块',
      blocks: [
        {
          type: 'paragraph',
          title: '文本',
          description: '开始输入纯文本',
          icon: 'fas fa-paragraph',
          shortcut: '1',
          keywords: ['text', 'paragraph', '文本', '段落'],
        },
        {
          type: 'heading1',
          title: '标题 1',
          description: '大标题',
          icon: 'fas fa-heading',
          shortcut: '1',
          keywords: ['h1', 'heading', '标题'],
        },
        {
          type: 'heading2',
          title: '标题 2',
          description: '中标题',
          icon: 'fas fa-heading',
          shortcut: '2',
          keywords: ['h2', 'heading', '标题'],
        },
        {
          type: 'heading3',
          title: '标题 3',
          description: '小标题',
          icon: 'fas fa-heading',
          shortcut: '3',
          keywords: ['h3', 'heading', '标题'],
        },
      ],
    },
    {
      name: '列表',
      blocks: [
        {
          type: 'bulletList',
          title: '无序列表',
          description: '创建简单的无序列表',
          icon: 'fas fa-list-ul',
          shortcut: '•',
          keywords: ['bullet', 'list', 'ul', '无序', '列表'],
        },
        {
          type: 'orderedList',
          title: '有序列表',
          description: '创建有序列表',
          icon: 'fas fa-list-ol',
          shortcut: '1.',
          keywords: ['number', 'list', 'ol', '有序', '列表'],
        },
        {
          type: 'todoList',
          title: '待办列表',
          description: '创建可勾选的任务列表',
          icon: 'fas fa-check-square',
          shortcut: '[]',
          keywords: ['todo', 'task', 'check', '待办', '任务'],
        },
        {
          type: 'toggleList',
          title: '折叠列表',
          description: '创建可折叠的列表',
          icon: 'fas fa-chevron-right',
          shortcut: '>',
          keywords: ['toggle', 'fold', 'collapse', '折叠'],
        },
      ],
    },
    {
      name: '媒体',
      blocks: [
        {
          type: 'image',
          title: '图片',
          description: '上传或嵌入图片',
          icon: 'fas fa-image',
          shortcut: '',
          keywords: ['image', 'picture', 'img', '图片', '图像'],
        },
        {
          type: 'video',
          title: '视频',
          description: '嵌入 YouTube 或其他视频',
          icon: 'fas fa-video',
          shortcut: '',
          keywords: ['video', 'youtube', 'vimeo', '视频'],
        },
        {
          type: 'audio',
          title: '音频',
          description: '嵌入音频文件',
          icon: 'fas fa-music',
          shortcut: '',
          keywords: ['audio', 'music', 'sound', '音频', '音乐'],
        },
        {
          type: 'file',
          title: '文件',
          description: '上传并嵌入文件',
          icon: 'fas fa-file',
          shortcut: '',
          keywords: ['file', 'attachment', 'upload', '文件', '附件'],
        },
      ],
    },
    {
      name: '高级',
      blocks: [
        {
          type: 'code',
          title: '代码块',
          description: '添加代码片段',
          icon: 'fas fa-code',
          shortcut: '```',
          keywords: ['code', 'snippet', 'program', '代码', '编程'],
        },
        {
          type: 'quote',
          title: '引用',
          description: '添加引用块',
          icon: 'fas fa-quote-left',
          shortcut: '"',
          keywords: ['quote', 'citation', '引用', '引文'],
        },
        {
          type: 'callout',
          title: '标注',
          description: '突出显示重要信息',
          icon: 'fas fa-sticky-note',
          shortcut: '! ',
          keywords: ['callout', 'note', 'alert', '标注', '提示'],
        },
        {
          type: 'divider',
          title: '分割线',
          description: '添加视觉分割',
          icon: 'fas fa-minus',
          shortcut: '---',
          keywords: ['divider', 'separator', '分割线', '分隔符'],
        },
        {
          type: 'table',
          title: '表格',
          description: '创建表格',
          icon: 'fas fa-table',
          shortcut: '',
          keywords: ['table', 'grid', '表格'],
        },
        {
          type: 'formula',
          title: '公式',
          description: '添加数学公式 (KaTeX)',
          icon: 'fas fa-square-root-alt',
          shortcut: '',
          keywords: ['formula', 'math', 'equation', '公式', '数学'],
        },
        {
          type: 'embed',
          title: '嵌入',
          description: '嵌入外部内容',
          icon: 'fas fa-external-link-alt',
          shortcut: '',
          keywords: ['embed', 'iframe', '外部', '嵌入'],
        },
        {
          type: 'bookmark',
          title: '书签',
          description: '添加网页书签预览',
          icon: 'fas fa-bookmark',
          shortcut: '',
          keywords: ['bookmark', 'link', 'url', '书签', '链接'],
        },
        {
          type: 'database',
          title: '数据库视图',
          description: '创建结构化数据表格',
          icon: 'fas fa-database',
          shortcut: '',
          keywords: ['database', 'table', 'view', '数据库', '表格视图'],
        },
        {
          type: 'mermaid',
          title: 'Mermaid 图表',
          description: '创建流程图、时序图等',
          icon: 'fas fa-project-diagram',
          shortcut: '',
          keywords: ['mermaid', 'diagram', 'chart', '流程图', '图表'],
        },
      ],
    },
  ]

  // Flatten blocks with index for navigation
  const allBlocks = computed(() => {
    const blocks = []
    let index = 0
    blockCategories.forEach(category => {
      category.blocks.forEach(block => {
        blocks.push({
          ...block,
          category: category.name,
          index: index++,
        })
      })
    })
    return blocks
  })

  // Filter blocks based on search
  const filteredCategories = computed(() => {
    if (!searchQuery.value) {
      return blockCategories.map(category => ({
        ...category,
        blocks: category.blocks.map(block => ({
          ...block,
          index: allBlocks.value.findIndex(b => b.type === block.type),
        })),
      }))
    }

    const query = searchQuery.value.toLowerCase()
    const matched = new Set()

    // Filter blocks
    const filtered = blockCategories
      .map(category => ({
        ...category,
        blocks: category.blocks
          .filter(block => {
            const match =
              block.title.toLowerCase().includes(query) ||
              block.description.toLowerCase().includes(query) ||
              block.keywords.some(k => k.includes(query))
            if (match) matched.add(block.type)
            return match
          })
          .map(block => ({
            ...block,
            index: allBlocks.value.findIndex(b => b.type === block.type),
          })),
      }))
      .filter(category => category.blocks.length > 0)

    return filtered
  })

  // Navigation methods
  const highlightNext = () => {
    const total = allBlocks.value.filter(block =>
      filteredCategories.value.some(cat => cat.blocks.some(b => b.type === block.type))
    ).length
    highlightedIndex.value = (highlightedIndex.value + 1) % total
  }

  const highlightPrev = () => {
    const total = allBlocks.value.filter(block =>
      filteredCategories.value.some(cat => cat.blocks.some(b => b.type === block.type))
    ).length
    highlightedIndex.value = (highlightedIndex.value - 1 + total) % total
  }

  const selectHighlighted = () => {
    const blocks = allBlocks.value.filter(block =>
      filteredCategories.value.some(cat => cat.blocks.some(b => b.type === block.type))
    )
    if (blocks[highlightedIndex.value]) {
      selectBlock(blocks[highlightedIndex.value])
    }
  }

  const selectBlock = block => {
    emit('select-block', block)
    closeSelector()
  }

  const closeSelector = () => {
    emit('close')
    searchQuery.value = ''
    highlightedIndex.value = 0
  }

  // Handle keyboard shortcuts
  const handleKeydown = e => {
    if (!props.showSelector) return

    // Prevent default for our shortcuts
    if (['ArrowUp', 'ArrowDown', 'Enter', 'Escape'].includes(e.key)) {
      e.preventDefault()
    }
  }

  // Watch for show selector changes
  watch(
    () => props.showSelector,
    show => {
      if (show) {
        setTimeout(() => {
          searchInput.value?.focus()
        }, 100)
        highlightedIndex.value = 0
      }
    }
  )

  // Lifecycle
  onMounted(() => {
    document.addEventListener('keydown', handleKeydown)
  })

  onBeforeUnmount(() => {
    document.removeEventListener('keydown', handleKeydown)
  })
</script>

<style scoped>
  .block-selector {
    position: fixed;
    z-index: 1000;
    background: white;
    border-radius: 8px;
    box-shadow: 0 10px 40px rgba(0, 0, 0, 0.15);
    width: 320px;
    max-height: 400px;
    overflow: hidden;
  }

  .selector-content {
    padding: 8px;
  }

  .search-input {
    width: 100%;
    padding: 8px 12px;
    border: 1px solid #e5e7eb;
    border-radius: 6px;
    font-size: 14px;
    outline: none;
    margin-bottom: 8px;
  }

  .search-input:focus {
    border-color: #3b82f6;
    box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.1);
  }

  .block-list {
    max-height: 320px;
    overflow-y: auto;
  }

  .category {
    margin-bottom: 16px;
  }

  .category:last-child {
    margin-bottom: 0;
  }

  .category-title {
    padding: 4px 8px;
    font-size: 12px;
    font-weight: 600;
    color: #6b7280;
    text-transform: uppercase;
    letter-spacing: 0.05em;
  }

  .block-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 8px;
    border-radius: 6px;
    cursor: pointer;
    transition: background-color 0.1s;
  }

  .block-item:hover,
  .block-item.highlighted {
    background-color: #f3f4f6;
  }

  .block-item i {
    width: 24px;
    text-align: center;
    color: #6b7280;
  }

  .block-info {
    flex: 1;
  }

  .block-title {
    font-size: 14px;
    font-weight: 500;
    color: #111827;
  }

  .block-description {
    font-size: 12px;
    color: #6b7280;
    margin-top: 2px;
  }

  .block-shortcut {
    font-size: 12px;
    color: #9ca3af;
    font-family: monospace;
    background: #f9fafb;
    padding: 2px 6px;
    border-radius: 4px;
  }
</style>
