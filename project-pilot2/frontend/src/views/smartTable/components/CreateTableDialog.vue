<template>
  <div v-if="modelValue" class="ctd-backdrop" @click.self="close">
    <div class="ctd-dialog" data-tour="smart-table-create-dialog">
      <div class="ctd-header">
        <h3 class="ctd-title">新建表格</h3>
        <button class="ctd-close" @click="close">
          <span class="icon-close text-xl"></span>
        </button>
      </div>

      <!-- Tabs -->
      <div class="ctd-tabs">
        <button
          class="ctd-tab"
          :class="activeTab === 'blank' ? 'ctd-tab--active' : ''"
          @click="activeTab = 'blank'"
        >
          空白表格
        </button>
        <button
          class="ctd-tab"
          :class="activeTab === 'template' ? 'ctd-tab--active' : ''"
          @click="activeTab = 'template'"
        >
          从模板创建
        </button>
      </div>

      <!-- Blank tab -->
      <div v-if="activeTab === 'blank'" class="ctd-body">
        <div class="ctd-field">
          <label class="ctd-label">
            表格名称
            <span class="ctd-required">*</span>
          </label>
          <input
            ref="nameInputRef"
            v-model="form.name"
            type="text"
            placeholder="例如：项目任务管理"
            class="ctd-input"
            data-tour="smart-table-name-input"
            @keyup.enter="submit"
          />
          <p class="ctd-helper">先起一个你一眼就能认出来的名字，后面还能再改。</p>
        </div>
        <div class="ctd-field">
          <label class="ctd-label">图标</label>
          <div class="ctd-icon-grid">
            <button
              v-for="icon in iconOptions"
              :key="icon"
              class="ctd-icon-btn"
              :class="form.icon === icon ? 'ctd-icon-btn--active' : ''"
              @click="form.icon = icon"
            >
              <span :class="icon" class="text-xl"></span>
            </button>
          </div>
        </div>
        <div class="ctd-field">
          <label class="ctd-label">描述（可选）</label>
          <textarea
            v-model="form.description"
            placeholder="简要描述这个表格的用途"
            rows="3"
            class="ctd-input ctd-input--textarea"
          ></textarea>
        </div>
      </div>

      <!-- Template tab -->
      <div v-else class="ctd-body">
        <TemplateGallery :selected="selectedTemplate" @select="selectedTemplate = $event" />
        <div v-if="selectedTemplate" class="ctd-field" style="margin-top: var(--st-space-3)">
          <label class="ctd-label">表格名称（可选，默认使用模板名称）</label>
          <input
            v-model="templateName"
            type="text"
            :placeholder="selectedTemplate.name"
            class="ctd-input"
          />
        </div>
      </div>

      <div class="ctd-footer">
        <button class="ctd-btn ctd-btn--secondary" @click="close">取消</button>
        <button
          :disabled="submitDisabled || loading"
          class="ctd-btn ctd-btn--primary"
          @click="submit"
        >
          {{ loading ? '创建中...' : '创建表格' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, watch, nextTick } from 'vue'
  import TemplateGallery from './TemplateGallery.vue'

  const props = defineProps({ modelValue: Boolean })
  const emit = defineEmits(['update:modelValue', 'submit', 'submitTemplate'])

  const iconOptions = [
    'icon-list',
    'icon-kanban',
    'icon-folder',
    'icon-file',
    'icon-tag',
    'icon-bookmark',
    'icon-organization',
    'icon-user',
  ]

  const activeTab = ref('blank')
  const form = ref({ name: '', icon: 'icon-list', description: '' })
  const selectedTemplate = ref(null)
  const templateName = ref('')
  const loading = ref(false)
  const nameInputRef = ref(null)

  const submitDisabled = computed(() => {
    if (activeTab.value === 'blank') return !form.value.name
    return !selectedTemplate.value
  })

  watch(
    () => props.modelValue,
    val => {
      if (val) {
        activeTab.value = 'blank'
        form.value = { name: '', icon: 'icon-list', description: '' }
        selectedTemplate.value = null
        templateName.value = ''
        nextTick(() => {
          nameInputRef.value?.focus?.()
          nameInputRef.value?.select?.()
        })
      }
    }
  )

  function close() {
    if (loading.value) return
    loading.value = false
    emit('update:modelValue', false)
  }

  function submit() {
    if (submitDisabled.value || loading.value) return
    loading.value = true
    if (activeTab.value === 'blank') {
      emit('submit', { ...form.value })
    } else {
      emit('submitTemplate', {
        templateId: selectedTemplate.value.id,
        name: templateName.value || null,
      })
    }
    loading.value = false
  }
</script>

<style scoped>
  .ctd-backdrop {
    position: fixed;
    inset: 0;
    z-index: 50;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(4px);
  }

  .ctd-dialog {
    width: min(600px, calc(100vw - 32px));
    max-height: calc(100vh - 48px);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    border-radius: var(--st-dialog-radius);
    background: var(--st-dialog-bg);
    box-shadow: var(--st-dialog-shadow);
  }

  .ctd-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-5) var(--st-space-6);
    border-bottom: 1px solid var(--st-border);
  }

  .ctd-title {
    font-size: 16px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .ctd-close {
    display: inline-flex;
    width: 32px;
    height: 32px;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-md);
    color: var(--st-text-muted);
    transition: all var(--st-transition-fast);
  }

  .ctd-close:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .ctd-tabs {
    display: flex;
    border-bottom: 1px solid var(--st-border);
    padding: 0 var(--st-space-6);
  }

  .ctd-tab {
    padding: var(--st-space-3) var(--st-space-4);
    font-size: 13px;
    font-weight: 500;
    color: var(--st-text-muted);
    border-bottom: 2px solid transparent;
    margin-bottom: -1px;
    transition: all var(--st-transition-fast);
  }

  .ctd-tab:hover {
    color: var(--st-text-secondary);
  }

  .ctd-tab--active {
    color: var(--st-brand);
    border-bottom-color: var(--st-brand);
    font-weight: 600;
  }

  .ctd-body {
    flex: 1;
    overflow-y: auto;
    padding: var(--st-space-5) var(--st-space-6);
    display: flex;
    flex-direction: column;
    gap: var(--st-space-4);
  }

  .ctd-field {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-2);
  }

  .ctd-label {
    font-size: 13px;
    font-weight: 600;
    color: var(--st-text-secondary);
  }

  .ctd-required {
    color: var(--st-error);
    margin-left: 2px;
  }

  .ctd-input {
    width: 100%;
    min-height: 38px;
    border: 1px solid var(--st-border);
    border-radius: var(--st-radius-md);
    background: var(--st-bg-surface);
    padding: var(--st-space-2) var(--st-space-3);
    font-size: 14px;
    color: var(--st-text-primary);
    outline: none;
    transition:
      border-color var(--st-transition-fast),
      box-shadow var(--st-transition-fast);
  }

  .ctd-input:focus {
    border-color: var(--st-border-brand);
    box-shadow: 0 0 0 3px var(--st-brand-light);
  }

  .ctd-input--textarea {
    min-height: 80px;
    resize: vertical;
  }

  .ctd-icon-grid {
    display: flex;
    flex-wrap: wrap;
    gap: var(--st-space-2);
  }

  .ctd-icon-btn {
    width: 40px;
    height: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-md);
    border: 2px solid var(--st-border);
    color: var(--st-text-secondary);
    transition: all var(--st-transition-fast);
  }

  .ctd-icon-btn:hover {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
  }

  .ctd-icon-btn--active {
    border-color: var(--st-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .ctd-footer {
    display: flex;
    justify-content: flex-end;
    gap: var(--st-space-3);
    padding: var(--st-space-4) var(--st-space-6);
    border-top: 1px solid var(--st-border);
  }

  .ctd-btn {
    display: inline-flex;
    height: 38px;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-md);
    padding: 0 var(--st-space-4);
    font-size: 14px;
    font-weight: 600;
    transition: all var(--st-transition-fast);
  }

  .ctd-btn--secondary {
    border: 1px solid var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .ctd-btn--secondary:hover {
    background: var(--st-bg-hover);
  }

  .ctd-btn--primary {
    background: var(--st-brand-gradient);
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-brand);
  }

  .ctd-btn--primary:hover {
    opacity: 0.92;
  }

  .ctd-btn--primary:disabled {
    opacity: 0.5;
    cursor: not-allowed;
    box-shadow: none;
  }
</style>
