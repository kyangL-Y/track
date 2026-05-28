<template>
  <div v-if="modelValue" class="afd-backdrop" @click.self="close">
    <div class="afd-dialog">
      <div class="afd-header">
        <h3 class="afd-title">添加字段</h3>
        <button class="afd-close" @click="close">
          <span class="icon-close text-xl"></span>
        </button>
      </div>

      <div class="afd-body">
        <div class="afd-field">
          <label class="afd-label">
            字段名称
            <span class="afd-required">*</span>
          </label>
          <input
            v-model="form.name"
            type="text"
            placeholder="例如：任务标题"
            class="afd-input"
            @keyup.enter="submit"
          />
        </div>

        <div class="afd-field">
          <label class="afd-label">
            字段类型
            <span class="afd-required">*</span>
          </label>
          <select v-model="form.fieldType" class="afd-input">
            <optgroup label="文本">
              <option value="text">单行文本</option>
              <option value="textarea">多行文本</option>
              <option value="url">链接</option>
              <option value="email">邮箱</option>
              <option value="phone">电话</option>
            </optgroup>
            <optgroup label="数字">
              <option value="number">数字</option>
              <option value="currency">货币</option>
              <option value="percent">百分比</option>
            </optgroup>
            <optgroup label="选择">
              <option value="select">单选</option>
              <option value="multi_select">多选</option>
              <option value="checkbox">复选框</option>
            </optgroup>
            <optgroup label="日期">
              <option value="date">日期</option>
              <option value="datetime">日期时间</option>
            </optgroup>
            <optgroup label="高级">
              <option value="rating">评分</option>
              <option value="progress">进度</option>
              <option value="formula">公式</option>
              <option value="attachment">附件</option>
            </optgroup>
            <optgroup label="AI 智能">
              <option value="ai_autofill">AI 自动填充</option>
              <option value="ai_classify">AI 分类</option>
              <option value="ai_summarize">AI 摘要</option>
              <option value="ai_extract">AI 提取</option>
              <option value="ai_translate">AI 翻译</option>
            </optgroup>
            <optgroup label="系统">
              <option value="created_time">创建时间</option>
              <option value="modified_time">修改时间</option>
              <option value="auto_number">自动编号</option>
            </optgroup>
          </select>
        </div>

        <div
          v-if="form.fieldType === 'select' || form.fieldType === 'multi_select'"
          class="afd-field"
        >
          <label class="afd-label">选项</label>
          <div v-for="(option, index) in form.options" :key="index" class="afd-option-row">
            <input v-model="option.name" type="text" placeholder="选项名称" class="afd-input" />
            <button class="afd-option-del" @click="removeOption(index)">删除</button>
          </div>
          <button class="afd-add-option" @click="addOption">+ 添加选项</button>
        </div>

        <div v-if="form.fieldType === 'formula'" class="afd-field">
          <label class="afd-label">公式表达式</label>
          <textarea
            v-model="form.formulaExpression"
            placeholder="例如: SUM({field_1}, {field_2}) 或 {field_1} + {field_2}"
            rows="3"
            class="afd-input afd-input--mono"
          ></textarea>
          <div class="afd-ai-box">
            <div class="afd-ai-box-header">
              <svg class="afd-ai-icon" viewBox="0 0 16 16" fill="none">
                <path d="M8 1a7 7 0 110 14A7 7 0 018 1z" stroke="currentColor" stroke-width="1.3" />
                <path
                  d="M5.5 7l2 2.5 3-4"
                  stroke="currentColor"
                  stroke-width="1.3"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                />
              </svg>
              <span class="afd-ai-box-title">AI 公式助手</span>
            </div>
            <input
              v-model="aiFormulaDescription"
              type="text"
              placeholder="用自然语言描述，如：计算总价乘以数量的合计"
              class="afd-input afd-input--sm"
              @keyup.enter="handleAiGenerateFormula"
            />
            <button
              type="button"
              class="afd-ai-btn"
              :disabled="!aiFormulaDescription || aiFormulaLoading"
              @click="handleAiGenerateFormula"
            >
              <svg v-if="aiFormulaLoading" class="afd-spin" viewBox="0 0 16 16" fill="none">
                <circle
                  cx="8"
                  cy="8"
                  r="6"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-dasharray="28"
                  stroke-dashoffset="8"
                  stroke-linecap="round"
                />
              </svg>
              {{ aiFormulaLoading ? '生成中...' : 'AI 生成公式' }}
            </button>
            <p v-if="aiFormulaExplanation" class="afd-ai-explanation">{{ aiFormulaExplanation }}</p>
          </div>
          <div class="afd-formula-hint">
            <p>
              <strong>支持的函数：</strong>
              SUM, AVG, MIN, MAX, COUNT, IF, CONCAT, ABS, ROUND
            </p>
            <p>
              <strong>字段引用：</strong>
              用 {field_key} 引用其他字段
            </p>
          </div>
        </div>

        <!-- AI 字段配置 -->
        <div v-if="isAiFieldType" class="afd-field">
          <div class="afd-ai-config">
            <div class="afd-ai-config-header">
              <svg class="afd-ai-icon" viewBox="0 0 20 20" fill="none">
                <path
                  d="M10 2a8 8 0 100 16 8 8 0 000-16z"
                  stroke="currentColor"
                  stroke-width="1.5"
                />
                <path
                  d="M7 10l2 2 4-4"
                  stroke="currentColor"
                  stroke-width="1.5"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                />
              </svg>
              <span class="afd-ai-config-title">{{ aiModeLabel }} 配置</span>
            </div>
            <label class="afd-label">AI 指令 (Prompt)</label>
            <textarea
              v-model="form.aiPrompt"
              :placeholder="aiPromptPlaceholder"
              rows="3"
              class="afd-input"
            ></textarea>
            <label class="afd-label" style="margin-top: var(--st-space-3)">
              源字段（AI 基于哪些字段生成）
            </label>
            <div class="afd-source-fields">
              <label
                v-for="f in availableFields"
                :key="f.fieldKey"
                class="afd-source-field"
                :class="form.aiSourceFields.includes(f.fieldKey) ? 'afd-source-field--active' : ''"
              >
                <input
                  type="checkbox"
                  :checked="form.aiSourceFields.includes(f.fieldKey)"
                  class="afd-source-checkbox"
                  @change="toggleAiSourceField(f.fieldKey)"
                />
                {{ f.name }}
              </label>
              <span v-if="!availableFields.length" class="afd-source-empty">将使用所有字段</span>
            </div>
          </div>
        </div>
      </div>

      <div class="afd-footer">
        <button class="afd-btn afd-btn--secondary" @click="close">取消</button>
        <button :disabled="!form.name || loading" class="afd-btn afd-btn--primary" @click="submit">
          {{ loading ? '添加中...' : '添加字段' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, watch, computed } from 'vue'
  import { aiGenerateFormula } from '@/api/smartTable'

  const props = defineProps({
    modelValue: Boolean,
    fields: { type: Array, default: () => [] },
  })

  const emit = defineEmits(['update:modelValue', 'submit'])

  const form = ref({
    name: '',
    fieldType: 'text',
    options: [],
    formulaExpression: '',
    aiPrompt: '',
    aiSourceFields: [],
  })

  const loading = ref(false)
  const aiFormulaDescription = ref('')
  const aiFormulaLoading = ref(false)
  const aiFormulaExplanation = ref('')

  const AI_FIELD_TYPES = [
    'ai_autofill',
    'ai_classify',
    'ai_summarize',
    'ai_extract',
    'ai_translate',
  ]
  const isAiFieldType = computed(() => AI_FIELD_TYPES.includes(form.value.fieldType))

  const availableFields = computed(() => props.fields || [])

  const aiModeLabel = computed(() => {
    const map = {
      ai_autofill: 'AI 自动填充',
      ai_classify: 'AI 分类',
      ai_summarize: 'AI 摘要',
      ai_extract: 'AI 提取',
      ai_translate: 'AI 翻译',
    }
    return map[form.value.fieldType] || 'AI'
  })

  const aiPromptPlaceholder = computed(() => {
    const map = {
      ai_autofill: '例如：根据项目名称和描述，生成一段营销文案',
      ai_classify: '例如：将客户按行业分为"互联网/金融/制造/教育/其他"',
      ai_summarize: '例如：总结会议记录的核心要点',
      ai_extract: '例如：从合同文本中提取甲方名称和金额',
      ai_translate: '例如：翻译为英文',
    }
    return map[form.value.fieldType] || '请输入 AI 指令'
  })

  function toggleAiSourceField(fieldKey) {
    const idx = form.value.aiSourceFields.indexOf(fieldKey)
    if (idx >= 0) form.value.aiSourceFields.splice(idx, 1)
    else form.value.aiSourceFields.push(fieldKey)
  }

  async function handleAiGenerateFormula() {
    if (!aiFormulaDescription.value || aiFormulaLoading.value) return
    aiFormulaLoading.value = true
    aiFormulaExplanation.value = ''
    try {
      const fieldInfo = (props.fields || []).map(f => ({
        key: f.fieldKey,
        name: f.name,
        type: f.fieldType,
      }))
      const res = await aiGenerateFormula({
        description: aiFormulaDescription.value,
        fields: fieldInfo,
      })
      if (res?.data) {
        form.value.formulaExpression = res.data.formula || ''
        aiFormulaExplanation.value = res.data.explanation || ''
      }
    } catch (e) {
      aiFormulaExplanation.value = 'AI 生成失败，请手动输入公式'
    } finally {
      aiFormulaLoading.value = false
    }
  }

  watch(
    () => props.modelValue,
    val => {
      if (val) {
        form.value = {
          name: '',
          fieldType: 'text',
          options: [],
          formulaExpression: '',
          aiPrompt: '',
          aiSourceFields: [],
        }
        aiFormulaDescription.value = ''
        aiFormulaExplanation.value = ''
      }
    }
  )

  watch(
    () => form.value.fieldType,
    newType => {
      if (newType === 'select' || newType === 'multi_select') {
        if (form.value.options.length === 0) {
          form.value.options = [
            { name: '选项1', color: '#409EFF' },
            { name: '选项2', color: '#67C23A' },
          ]
        }
      }
    }
  )

  function addOption() {
    form.value.options.push({ name: '', color: '#909399' })
  }

  function removeOption(index) {
    form.value.options.splice(index, 1)
  }

  function close() {
    emit('update:modelValue', false)
  }

  function extractFieldRefs(formula) {
    const refs = []
    const regex = /\{([^}]+)\}/g
    let match
    while ((match = regex.exec(formula)) !== null) {
      refs.push(match[1])
    }
    return refs
  }

  async function submit() {
    if (!form.value.name || loading.value) return

    loading.value = true
    try {
      // 构造提交数据，确保 options 符合后端 Map<String, Object> 的要求
      const submitData = {
        name: form.value.name,
        fieldType: form.value.fieldType,
        // 如果不是选择类型，options 设为 null，避免传空数组导致后端反序列化失败
        options: null,
      }

      if (['select', 'multi_select'].includes(form.value.fieldType)) {
        // 选择类型需要包装 options
        submitData.options = {
          options: form.value.options,
        }
      }

      if (form.value.fieldType === 'formula') {
        submitData.options = {
          formula: form.value.formulaExpression,
          referencedFields: extractFieldRefs(form.value.formulaExpression),
        }
      }

      if (AI_FIELD_TYPES.includes(form.value.fieldType)) {
        const aiModeMap = {
          ai_autofill: 'autofill',
          ai_classify: 'classify',
          ai_summarize: 'summarize',
          ai_extract: 'extract',
          ai_translate: 'translate',
        }
        submitData.fieldType = 'ai_autofill'
        submitData.options = {
          aiMode: aiModeMap[form.value.fieldType] || 'autofill',
          prompt: form.value.aiPrompt,
          sourceFields: form.value.aiSourceFields,
          model: 'qwen',
        }
      }

      if (['created_time', 'modified_time', 'auto_number'].includes(form.value.fieldType)) {
        submitData.options = { systemField: true }
      }

      await emit('submit', submitData)
      close()
    } finally {
      loading.value = false
    }
  }
</script>

<style scoped>
  .afd-backdrop {
    position: fixed;
    inset: 0;
    z-index: 50;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--st-bg-overlay);
    backdrop-filter: blur(4px);
  }

  .afd-dialog {
    width: min(500px, calc(100vw - 32px));
    max-height: calc(100vh - 48px);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    border-radius: var(--st-dialog-radius);
    background: var(--st-dialog-bg);
    box-shadow: var(--st-dialog-shadow);
  }

  .afd-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: var(--st-space-5) var(--st-space-6);
    border-bottom: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .afd-title {
    font-size: 16px;
    font-weight: 700;
    color: var(--st-text-primary);
  }

  .afd-close {
    display: inline-flex;
    width: 32px;
    height: 32px;
    align-items: center;
    justify-content: center;
    border-radius: var(--st-radius-md);
    color: var(--st-text-muted);
    transition: all var(--st-transition-fast);
  }

  .afd-close:hover {
    background: var(--st-bg-hover);
    color: var(--st-text-primary);
  }

  .afd-body {
    flex: 1;
    overflow-y: auto;
    padding: var(--st-space-5) var(--st-space-6);
    display: flex;
    flex-direction: column;
    gap: var(--st-space-4);
  }

  .afd-field {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-2);
  }

  .afd-label {
    font-size: 13px;
    font-weight: 600;
    color: var(--st-text-secondary);
  }

  .afd-required {
    color: var(--st-error);
    margin-left: 2px;
  }

  .afd-input {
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

  .afd-input:focus {
    border-color: var(--st-border-brand);
    box-shadow: 0 0 0 3px var(--st-brand-light);
  }

  .afd-input--mono {
    font-family: monospace;
    font-size: 13px;
    min-height: 80px;
    resize: vertical;
  }

  .afd-input--sm {
    font-size: 12px;
    min-height: 32px;
  }

  .afd-option-row {
    display: flex;
    gap: var(--st-space-2);
  }

  .afd-option-del {
    padding: 0 var(--st-space-3);
    border-radius: var(--st-radius-md);
    font-size: 13px;
    color: var(--st-error);
    transition: background var(--st-transition-fast);
  }

  .afd-option-del:hover {
    background: var(--st-error-light);
  }

  .afd-add-option {
    width: 100%;
    padding: var(--st-space-2) var(--st-space-3);
    border: 2px dashed var(--st-border);
    border-radius: var(--st-radius-md);
    font-size: 13px;
    color: var(--st-text-muted);
    transition: all var(--st-transition-fast);
  }

  .afd-add-option:hover {
    border-color: var(--st-border-brand);
    color: var(--st-brand);
    background: var(--st-brand-light);
  }

  .afd-ai-box {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-2);
    padding: var(--st-space-3);
    border-radius: var(--st-radius-md);
    border: 1px solid var(--st-border-brand);
    background: var(--st-brand-light);
  }

  .afd-ai-box-header {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
  }

  .afd-ai-box-title {
    font-size: 12px;
    font-weight: 700;
    color: var(--st-brand);
  }

  .afd-ai-icon {
    width: 16px;
    height: 16px;
    color: var(--st-brand);
    flex-shrink: 0;
  }

  .afd-ai-btn {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    align-self: flex-start;
    padding: var(--st-space-1) var(--st-space-3);
    border-radius: var(--st-radius-sm);
    font-size: 12px;
    font-weight: 600;
    background: var(--st-brand);
    color: var(--st-text-on-brand);
    transition: opacity var(--st-transition-fast);
  }

  .afd-ai-btn:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  .afd-spin {
    width: 12px;
    height: 12px;
    animation: spin 0.8s linear infinite;
  }

  @keyframes spin {
    to {
      transform: rotate(360deg);
    }
  }

  .afd-ai-explanation {
    font-size: 11px;
    color: var(--st-brand);
  }

  .afd-formula-hint {
    font-size: 12px;
    color: var(--st-text-muted);
    display: flex;
    flex-direction: column;
    gap: var(--st-space-1);
  }

  .afd-ai-config {
    display: flex;
    flex-direction: column;
    gap: var(--st-space-3);
    padding: var(--st-space-4);
    border-radius: var(--st-radius-md);
    border: 1px solid var(--st-border-brand);
    background: var(--st-brand-light);
  }

  .afd-ai-config-header {
    display: flex;
    align-items: center;
    gap: var(--st-space-2);
  }

  .afd-ai-config-title {
    font-size: 13px;
    font-weight: 700;
    color: var(--st-brand);
  }

  .afd-source-fields {
    display: flex;
    flex-wrap: wrap;
    gap: var(--st-space-2);
  }

  .afd-source-chip {
    display: inline-flex;
    align-items: center;
    gap: var(--st-space-1);
    padding: var(--st-space-1) var(--st-space-2);
    border-radius: var(--st-radius-sm);
    border: 1px solid var(--st-border);
    background: var(--st-bg-surface);
    font-size: 12px;
    color: var(--st-text-secondary);
    cursor: pointer;
    transition: all var(--st-transition-fast);
  }

  .afd-source-chip--active {
    border-color: var(--st-border-brand);
    background: var(--st-brand-light);
    color: var(--st-brand);
  }

  .afd-footer {
    display: flex;
    justify-content: flex-end;
    gap: var(--st-space-3);
    padding: var(--st-space-4) var(--st-space-6);
    border-top: 1px solid var(--st-border);
    flex-shrink: 0;
  }

  .afd-btn {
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

  .afd-btn--secondary {
    border: 1px solid var(--st-border);
    background: var(--st-bg-sunken);
    color: var(--st-text-secondary);
  }

  .afd-btn--secondary:hover {
    background: var(--st-bg-hover);
  }

  .afd-btn--primary {
    background: var(--st-brand-gradient);
    color: var(--st-text-on-brand);
    box-shadow: var(--st-shadow-brand);
  }

  .afd-btn--primary:hover {
    opacity: 0.92;
  }

  .afd-btn--primary:disabled {
    opacity: 0.5;
    cursor: not-allowed;
    box-shadow: none;
  }
</style>
