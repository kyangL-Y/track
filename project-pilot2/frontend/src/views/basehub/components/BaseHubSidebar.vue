<template>
  <aside class="basehub-sidebar">
    <div class="basehub-brand">
      <p class="basehub-overline">BaseHub</p>
      <h1>智能表格 2.0</h1>
      <p>独立于旧 smartTable 的新工作区。</p>
    </div>

    <form class="basehub-card basehub-form" @submit.prevent="handleSubmit">
      <div class="basehub-form-header">
        <strong>创建 Base</strong>
        <span>{{ saving ? '提交中' : '就地创建' }}</span>
      </div>
      <input
        v-model.trim="form.name"
        class="basehub-input"
        type="text"
        placeholder="例如：销售运营台账"
        @input="clearNameError"
      />
      <textarea
        v-model.trim="form.description"
        class="basehub-textarea"
        rows="3"
        placeholder="描述这个 Base 的用途"
      ></textarea>
      <p v-if="nameError" class="basehub-error">{{ nameError }}</p>
      <button class="basehub-primary" type="submit" :disabled="saving || !form.name">
        新建 Base
      </button>
    </form>

    <div class="basehub-card">
      <div class="basehub-section-header">
        <strong>Base 列表</strong>
        <span>{{ bases.length }}</span>
      </div>
      <button
        v-for="base in bases"
        :key="base.id"
        type="button"
        class="basehub-nav-item"
        :class="{ 'is-active': currentBaseId === base.id }"
        @click="$emit('select-base', base.id)"
      >
        <span class="basehub-nav-dot"></span>
        <span class="basehub-nav-copy">
          <strong>{{ base.name }}</strong>
          <small>{{ base.visibility || 'private' }}</small>
        </span>
      </button>
      <p v-if="!bases.length && !loading" class="basehub-empty-inline">
        还没有 Base，先在上方创建一个。
      </p>
    </div>
  </aside>
</template>

<script setup>
  import { reactive, ref } from 'vue'

  defineProps({
    loading: {
      type: Boolean,
      default: false,
    },
    saving: {
      type: Boolean,
      default: false,
    },
    bases: {
      type: Array,
      default: () => [],
    },
    currentBaseId: {
      type: Number,
      default: null,
    },
  })

  const emit = defineEmits(['create-base', 'select-base'])

  const form = reactive({
    name: '',
    description: '',
  })
  const nameError = ref('')

  function clearNameError() {
    if (nameError.value) {
      nameError.value = ''
    }
  }

  function handleSubmit() {
    if (!form.name) {
      nameError.value = '请输入 Base 名称后再创建。'
      window.$toast?.warning?.(nameError.value)
      return
    }
    nameError.value = ''
    emit('create-base', {
      name: form.name,
      description: form.description,
    })
    form.name = ''
    form.description = ''
  }
</script>

<style scoped>
  .basehub-sidebar {
    display: flex;
    flex-direction: column;
    gap: 16px;
    border-right: 1px solid rgba(148, 163, 184, 0.24);
    background: rgba(255, 255, 255, 0.78);
    padding: 20px 16px;
    backdrop-filter: blur(16px);
  }

  .basehub-brand h1 {
    margin: 0;
    color: #0f172a;
    font-size: 28px;
    line-height: 1.1;
  }

  .basehub-brand p {
    margin: 6px 0 0;
    color: #475569;
    font-size: 13px;
    line-height: 1.5;
  }

  .basehub-overline {
    margin: 0 0 8px;
    color: #2563eb;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.16em;
    text-transform: uppercase;
  }

  .basehub-card {
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 18px 40px -26px rgba(15, 23, 42, 0.4);
    backdrop-filter: blur(12px);
    padding: 16px;
  }

  .basehub-form {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .basehub-form-header,
  .basehub-section-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 10px;
  }

  .basehub-form-header strong,
  .basehub-section-header strong {
    color: #0f172a;
    font-size: 14px;
  }

  .basehub-form-header span,
  .basehub-section-header span {
    color: #64748b;
    font-size: 12px;
  }

  .basehub-input,
  .basehub-textarea {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
  }

  .basehub-textarea {
    resize: vertical;
  }

  .basehub-primary {
    border: none;
    border-radius: 14px;
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    color: #fff;
    cursor: pointer;
    font: inherit;
    font-weight: 600;
    padding: 10px 14px;
  }

  .basehub-primary:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  .basehub-error {
    margin: -2px 0 0;
    color: #b91c1c;
    font-size: 12px;
  }

  .basehub-nav-item {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    border: 1px solid transparent;
    border-radius: 16px;
    background: transparent;
    cursor: pointer;
    padding: 10px 12px;
    text-align: left;
  }

  .basehub-nav-item.is-active {
    border-color: rgba(37, 99, 235, 0.22);
    background: rgba(219, 234, 254, 0.9);
  }

  .basehub-nav-dot {
    width: 10px;
    height: 10px;
    border-radius: 999px;
    background: linear-gradient(135deg, #2563eb 0%, #14b8a6 100%);
    flex-shrink: 0;
  }

  .basehub-nav-copy strong {
    display: block;
    color: #0f172a;
  }

  .basehub-nav-copy small,
  .basehub-empty-inline {
    color: #64748b;
    font-size: 12px;
  }
</style>
