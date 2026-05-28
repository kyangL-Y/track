<template>
  <div class="tg-root">
    <div v-if="loading" class="tg-loading">
      <span class="icon-loading animate-spin text-2xl"></span>
    </div>
    <template v-else>
      <div class="tg-cats">
        <button
          v-for="cat in categories"
          :key="cat"
          class="tg-cat"
          :class="activeCategory === cat ? 'tg-cat--active' : ''"
          @click="activeCategory = cat"
        >
          {{ cat }}
        </button>
      </div>
      <div class="tg-grid">
        <div
          v-for="tpl in filteredTemplates"
          :key="tpl.id"
          class="tg-card"
          :class="selected?.id === tpl.id ? 'tg-card--selected' : ''"
          @click="$emit('select', tpl)"
        >
          <div class="tg-card-head">
            <span :class="tpl.icon || 'icon-table'" class="tg-card-icon"></span>
            <span class="tg-card-name">{{ tpl.name }}</span>
          </div>
          <p class="tg-card-desc">{{ tpl.description }}</p>
          <div class="tg-card-fields">
            <span v-for="(f, i) in (tpl.fields || []).slice(0, 4)" :key="i" class="tg-field-tag">
              {{ f.name }}
            </span>
            <span v-if="(tpl.fields || []).length > 4" class="tg-field-more">
              +{{ tpl.fields.length - 4 }}
            </span>
          </div>
        </div>
      </div>
      <div v-if="filteredTemplates.length === 0" class="tg-empty">该分类暂无模板</div>
    </template>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { getSmartTableTemplates } from '@/api/smartTable'

  defineProps({ selected: { type: Object, default: null } })
  defineEmits(['select'])

  const loading = ref(false)
  const templates = ref([])
  const activeCategory = ref('全部')

  const categories = computed(() => {
    const cats = [...new Set(templates.value.map(t => t.category))]
    return ['全部', ...cats]
  })

  const filteredTemplates = computed(() => {
    if (activeCategory.value === '全部') return templates.value
    return templates.value.filter(t => t.category === activeCategory.value)
  })

  onMounted(async () => {
    loading.value = true
    try {
      templates.value = (await getSmartTableTemplates()) || []
    } catch (e) {
      console.error('加载模板失败:', e)
      window.$toast?.error('加载模板失败，请稍后重试')
    } finally {
      loading.value = false
    }
  })
</script>

<style scoped>
  .tg-root {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-3);
  }

  .tg-loading {
    display: flex;
    justify-content: center;
    padding: var(--st-space-8) 0;
    color: var(--st-text-muted);
  }

  .tg-cats {
    display: flex;
    flex-wrap: wrap;
    gap: var(--st-space-2);
  }

  .tg-cat {
    padding: var(--st-space-1) var(--st-space-3);
    border-radius: 999px;
    border: 1px solid var(--st-border);
    font-size: 12px;
    color: var(--st-text-secondary);
    background: var(--st-bg-surface);
    transition: all var(--st-transition-fast);
  }

  .tg-cat:hover {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
  }

  .tg-cat--active {
    background: var(--st-brand-gradient);
    border-color: transparent;
    color: var(--st-text-on-brand);
  }

  .tg-grid {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: var(--st-space-3);
    max-height: 400px;
    overflow-y: auto;
  }

  .tg-card {
    border: 1px solid var(--st-border);
    border-radius: var(--st-radius-lg);
    padding: var(--st-space-3);
    cursor: pointer;
    background: var(--st-bg-surface);
    box-shadow: var(--st-shadow-sm);
    transition: all var(--st-transition-base);
  }

  .tg-card:hover {
    box-shadow: var(--st-shadow-md);
    transform: translateY(-1px);
    border-color: var(--st-border-brand);
  }

  .tg-card--selected {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    box-shadow: var(--st-shadow-brand);
  }

  .tg-card-head {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
    margin-bottom: var(--st-space-2);
  }

  .tg-card-icon {
    font-size: 18px;
    color: var(--st-brand);
  }

  .tg-card-name {
    font-size: 13px;
    font-weight: 600;
    color: var(--st-text-primary);
  }

  .tg-card-desc {
    font-size: 12px;
    color: var(--st-text-muted);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  .tg-card-fields {
    display: flex;
    flex-wrap: wrap;
    gap: var(--st-space-1);
    margin-top: var(--st-space-2);
  }

  .tg-field-tag {
    font-size: 10px;
    padding: 1px var(--st-space-2);
    border-radius: var(--st-radius-sm);
    background: var(--st-bg-elevated);
    color: var(--st-text-muted);
  }

  .tg-field-more {
    font-size: 10px;
    color: var(--st-text-disabled);
  }

  .tg-empty {
    text-align: center;
    padding: var(--st-space-8) 0;
    font-size: 13px;
    color: var(--st-text-muted);
  }
</style>
