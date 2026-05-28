<template>
  <section class="basehub-card gallery-panel">
    <header class="gallery-header">
      <div>
        <strong>Gallery 视图</strong>
        <p>用卡片方式展示记录，适合对外演示和领导汇报。</p>
      </div>
      <span>{{ cards.length }} / {{ viewState?.totalRows || 0 }}</span>
    </header>

    <p v-if="error" class="gallery-error">{{ error }}</p>

    <div v-if="loading" class="gallery-grid">
      <article
        v-for="index in 6"
        :key="`skeleton-${index}`"
        class="gallery-card skeleton"
      ></article>
    </div>

    <div v-else-if="!cards.length" class="gallery-empty">
      当前没有可展示记录。可以先新增记录，或者调整筛选条件。
    </div>

    <div v-else class="gallery-grid">
      <article
        v-for="card in cards"
        :key="card.rowId"
        class="gallery-card"
        :class="{ active: Number(activeRecordId) === Number(card.rowId) }"
        @click="$emit('select-record', card.rowId)"
      >
        <div class="gallery-cover">
          <img v-if="card.cover?.url" :src="card.cover.url" :alt="card.title" loading="lazy" />
          <div v-else class="gallery-cover-fallback">
            <span>{{ resolveCoverFallback(card) }}</span>
          </div>
          <small v-if="card.cover?.count > 1" class="gallery-cover-count">
            {{ card.cover.count }} 个附件
          </small>
        </div>

        <div class="gallery-body">
          <h4 :title="card.title">{{ card.title || `记录 #${card.rowId}` }}</h4>
          <p v-if="card.subtitle" class="gallery-subtitle" :title="card.subtitle">
            {{ card.subtitle }}
          </p>
          <ul v-if="card.meta.length" class="gallery-meta">
            <li v-for="item in card.meta" :key="`${card.rowId}-${item.label}`">
              <span>{{ item.label }}</span>
              <strong :title="item.value">{{ item.value }}</strong>
            </li>
          </ul>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup>
  import { computed } from 'vue'

  const props = defineProps({
    fields: {
      type: Array,
      default: () => [],
    },
    rows: {
      type: Array,
      default: () => [],
    },
    viewState: {
      type: Object,
      default: () => ({}),
    },
    loading: {
      type: Boolean,
      default: false,
    },
    error: {
      type: String,
      default: '',
    },
    activeRecordId: {
      type: Number,
      default: null,
    },
  })

  defineEmits(['select-record'])

  const cards = computed(() => {
    const source = Array.isArray(props.viewState?.cards) ? props.viewState.cards : []
    if (!source.length) return []

    const titleFieldId = Number(props.viewState?.titleFieldId)
    const subtitleFieldId = Number(props.viewState?.subtitleFieldId)
    const coverFieldId = Number(props.viewState?.coverFieldId)
    const previewFields = props.fields
      .filter(field => ![titleFieldId, subtitleFieldId, coverFieldId].includes(Number(field.id)))
      .slice(0, 2)

    return source.map(item => ({
      ...item,
      meta: previewFields
        .map(field => ({
          label: field.name,
          value: String(item?.row?.values?.[field.id] ?? '').trim(),
        }))
        .filter(entry => entry.value),
    }))
  })

  function resolveCoverFallback(card) {
    if (card?.cover?.name) {
      return card.cover.name
    }
    const first = String(card?.title || '')
      .trim()
      .charAt(0)
    return first || '#'
  }
</script>

<style scoped>
  .basehub-card {
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 18px 40px -26px rgba(15, 23, 42, 0.4);
    backdrop-filter: blur(12px);
    padding: 16px;
  }

  .gallery-panel {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .gallery-header {
    display: flex;
    justify-content: space-between;
    gap: 12px;
  }

  .gallery-header strong {
    color: #0f172a;
    font-size: 15px;
  }

  .gallery-header p {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .gallery-header span {
    color: #64748b;
    font-size: 12px;
  }

  .gallery-error {
    margin: 0;
    color: #b91c1c;
    font-size: 13px;
  }

  .gallery-empty {
    border: 1px dashed rgba(148, 163, 184, 0.45);
    border-radius: 14px;
    background: rgba(248, 250, 252, 0.8);
    color: #64748b;
    font-size: 13px;
    padding: 16px;
  }

  .gallery-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
    gap: 12px;
  }

  .gallery-card {
    display: flex;
    flex-direction: column;
    border: 1px solid rgba(226, 232, 240, 0.95);
    border-radius: 16px;
    background: #fff;
    cursor: pointer;
    overflow: hidden;
    transition:
      transform 0.18s ease,
      box-shadow 0.18s ease,
      border-color 0.18s ease;
  }

  .gallery-card:hover {
    border-color: rgba(37, 99, 235, 0.35);
    box-shadow: 0 16px 30px -24px rgba(37, 99, 235, 0.6);
    transform: translateY(-2px);
  }

  .gallery-card.active {
    border-color: rgba(37, 99, 235, 0.5);
    box-shadow: 0 16px 30px -22px rgba(37, 99, 235, 0.7);
  }

  .gallery-card.skeleton {
    height: 250px;
    background: linear-gradient(120deg, #f1f5f9 0%, #e2e8f0 50%, #f1f5f9 100%);
    background-size: 220% 100%;
    animation: skeleton-wave 1.1s linear infinite;
    cursor: default;
  }

  .gallery-cover {
    position: relative;
    aspect-ratio: 16 / 9;
    background: linear-gradient(140deg, #bfdbfe 0%, #dbeafe 45%, #ccfbf1 100%);
  }

  .gallery-cover img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .gallery-cover-fallback {
    display: grid;
    place-items: center;
    width: 100%;
    height: 100%;
    color: #0f172a;
    font-size: 16px;
    font-weight: 700;
    text-align: center;
    padding: 8px;
  }

  .gallery-cover-count {
    position: absolute;
    right: 8px;
    bottom: 8px;
    border-radius: 999px;
    background: rgba(15, 23, 42, 0.7);
    color: #fff;
    font-size: 11px;
    padding: 4px 8px;
  }

  .gallery-body {
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding: 12px;
  }

  .gallery-body h4 {
    margin: 0;
    color: #0f172a;
    font-size: 14px;
    line-height: 1.4;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .gallery-subtitle {
    margin: 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.4;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .gallery-meta {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .gallery-meta li {
    display: flex;
    justify-content: space-between;
    gap: 8px;
    font-size: 12px;
  }

  .gallery-meta span {
    color: #64748b;
  }

  .gallery-meta strong {
    color: #334155;
    max-width: 60%;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    text-align: right;
  }

  @keyframes skeleton-wave {
    0% {
      background-position: 100% 0;
    }
    100% {
      background-position: -100% 0;
    }
  }
</style>
