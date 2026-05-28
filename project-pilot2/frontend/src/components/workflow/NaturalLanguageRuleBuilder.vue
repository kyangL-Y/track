<template>
  <div class="space-y-4">
    <!-- 触发段：当 [___] 时 -->
    <div
      class="flex items-center gap-2 rounded-lg border border-blue-200 bg-blue-50 p-4 dark:border-blue-800 dark:bg-blue-900/20"
    >
      <span class="shrink-0 text-sm font-semibold text-blue-700 dark:text-blue-300">当</span>
      <select
        :value="triggerKey"
        class="flex-1 rounded-lg border border-blue-300 bg-white px-3 py-2 text-sm font-medium text-blue-800 focus:border-brandColor focus:outline-none dark:border-blue-700 dark:bg-gray-800 dark:text-blue-200 custom-select"
        @change="onTriggerChange"
      >
        <option value="" disabled>请选择触发事件</option>
        <option v-for="t in triggerOptions" :key="t.event" :value="t.event">
          {{ t.label }}
        </option>
      </select>
      <span class="shrink-0 text-sm font-semibold text-blue-700 dark:text-blue-300">时</span>
    </div>

    <!-- 条件段：如果 [___] [___] [___] -->
    <div
      class="rounded-lg border border-amber-200 bg-amber-50 p-4 dark:border-amber-800 dark:bg-amber-900/20"
    >
      <div class="mb-3 flex items-center justify-between">
        <span class="text-sm font-semibold text-amber-700 dark:text-amber-300">
          如果满足以下条件
        </span>
        <div class="flex items-center gap-2">
          <button
            v-for="ct in conditionTypeOptions"
            :key="ct.value"
            class="rounded-md px-2.5 py-1 text-xs font-medium transition-colors"
            :class="
              conditionType === ct.value
                ? 'bg-amber-600 text-white'
                : 'bg-white text-amber-700 hover:bg-amber-100 dark:bg-gray-800 dark:text-amber-300'
            "
            @click="conditionType = ct.value"
          >
            {{ ct.label }}
          </button>
        </div>
      </div>
      <!-- PLACEHOLDER_CONDITIONS -->
      <!-- 条件列表 -->
      <div
        v-if="conditions.length === 0"
        class="mb-3 text-sm text-amber-600/70 dark:text-amber-400/70"
      >
        暂无条件，触发事件发生时将直接执行动作
      </div>
      <div v-for="(cond, idx) in conditions" :key="idx" class="mb-2 flex items-center gap-2">
        <span v-if="idx > 0" class="shrink-0 text-xs text-amber-600 dark:text-amber-400">
          {{ conditionType === 'and' ? '并且' : '或者' }}
        </span>
        <FieldPicker
          :model-value="cond.field"
          :entity-type="entityType"
          class="max-w-[160px]"
          @update:model-value="val => updateCondition(idx, 'field', val)"
        />
        <select
          :value="cond.operator"
          class="rounded-lg border border-amber-300 bg-white px-2 py-2 text-sm dark:border-amber-700 dark:bg-gray-800 dark:text-white custom-select"
          @change="e => updateCondition(idx, 'operator', e.target.value)"
        >
          <option value="" disabled>操作</option>
          <option v-for="op in operatorOptions" :key="op.value" :value="op.value">
            {{ op.label }}
          </option>
        </select>
        <SmartValueInput
          :model-value="cond.value"
          :field-type="getCondFieldType(cond.field)"
          :field-options="getCondFieldOptions(cond.field)"
          class="max-w-[160px]"
          @update:model-value="val => updateCondition(idx, 'value', val)"
        />
        <button
          class="shrink-0 rounded p-1 text-amber-500 hover:bg-amber-100 hover:text-red-500 dark:hover:bg-amber-900"
          @click="removeCondition(idx)"
        >
          <span class="text-lg leading-none">&times;</span>
        </button>
      </div>
      <button
        class="mt-1 rounded-md border border-dashed border-amber-400 px-3 py-1.5 text-xs text-amber-700 hover:bg-amber-100 dark:border-amber-600 dark:text-amber-300 dark:hover:bg-amber-900/40"
        @click="addCondition"
      >
        + 添加条件
      </button>
    </div>

    <!-- 动作段：就 [___] -->
    <div
      class="rounded-lg border border-green-200 bg-green-50 p-4 dark:border-green-800 dark:bg-green-900/20"
    >
      <div class="mb-3 flex items-center justify-between">
        <span class="text-sm font-semibold text-green-700 dark:text-green-300">就执行以下动作</span>
      </div>
      <!-- PLACEHOLDER_ACTIONS -->
      <!-- 动作列表 -->
      <div
        v-if="actions.length === 0"
        class="mb-3 text-sm text-green-600/70 dark:text-green-400/70"
      >
        请添加至少一个动作
      </div>
      <div
        v-for="(action, idx) in actions"
        :key="idx"
        class="mb-3 rounded-lg border border-green-200 bg-white p-3 dark:border-green-800 dark:bg-gray-800"
      >
        <div class="mb-2 flex items-center justify-between">
          <select
            :value="action.type"
            class="rounded-lg border border-green-300 bg-white px-3 py-2 text-sm font-medium dark:border-green-700 dark:bg-gray-800 dark:text-white custom-select"
            @change="e => updateActionType(idx, e.target.value)"
          >
            <option value="" disabled>选择动作</option>
            <option v-for="at in actionTypeOptions" :key="at.value" :value="at.value">
              {{ at.label }}
            </option>
          </select>
          <button
            class="rounded p-1 text-green-500 hover:bg-green-100 hover:text-red-500 dark:hover:bg-green-900"
            @click="removeAction(idx)"
          >
            <span class="text-lg leading-none">&times;</span>
          </button>
        </div>
        <!-- 动作配置 -->
        <ActionConfig
          :action="action"
          :entity-type="entityType"
          @update="data => updateActionConfig(idx, data)"
        />
      </div>
      <button
        class="mt-1 rounded-md border border-dashed border-green-400 px-3 py-1.5 text-xs text-green-700 hover:bg-green-100 dark:border-green-600 dark:text-green-300 dark:hover:bg-green-900/40"
        @click="addAction"
      >
        + 添加动作
      </button>
    </div>
  </div>
</template>

<script setup>
  import { ref, computed, watch } from 'vue'
  import { triggerOptions, operatorOptions, actionTypeOptions } from './i18n'
  import { getFieldMeta, getFieldsForEntity } from './fieldMeta'
  import FieldPicker from './FieldPicker.vue'
  import SmartValueInput from './SmartValueInput.vue'
  import ActionConfig from './ActionConfig.vue'

  const props = defineProps({
    modelValue: { type: Object, default: () => ({}) },
  })
  const emit = defineEmits(['update:modelValue'])

  // 内部状态
  const entityType = ref(props.modelValue.entityType || '')
  const event = ref(props.modelValue.event || '')
  const conditionType = ref(props.modelValue.conditionType || 'and')
  const conditions = ref(props.modelValue.conditions || [])
  const actions = ref(props.modelValue.actions || [])

  // 触发选项的 key（用 event 做唯一标识）
  const triggerKey = computed(() => event.value)

  // 条件类型选项
  const conditionTypeOptions = [
    { value: 'and', label: '全部满足' },
    { value: 'or', label: '任一满足' },
  ]

  // 触发事件变更
  function onTriggerChange(e) {
    const selected = triggerOptions.find(t => t.event === e.target.value)
    if (selected) {
      entityType.value = selected.entityType
      event.value = selected.event
      // 切换实体类型时清空条件（字段不再适用）
      if (props.modelValue.entityType && props.modelValue.entityType !== selected.entityType) {
        conditions.value = []
      }
    }
  }

  // 条件操作
  function addCondition() {
    conditions.value.push({ field: '', operator: 'equals', value: '' })
  }
  function removeCondition(idx) {
    conditions.value.splice(idx, 1)
  }
  function updateCondition(idx, key, val) {
    conditions.value[idx][key] = val
  }
  function getCondFieldType(fieldName) {
    const meta = getFieldMeta(entityType.value, fieldName)
    return meta?.type || 'text'
  }
  function getCondFieldOptions(fieldName) {
    const meta = getFieldMeta(entityType.value, fieldName)
    return meta?.options || []
  }

  // 动作操作
  function addAction() {
    actions.value.push({ type: '' })
  }
  function removeAction(idx) {
    actions.value.splice(idx, 1)
  }
  function updateActionType(idx, type) {
    // 切换类型时重置配置
    actions.value[idx] = { type }
  }
  function updateActionConfig(idx, data) {
    actions.value[idx] = { ...actions.value[idx], ...data }
  }

  // 同步到父组件
  watch(
    [entityType, event, conditionType, conditions, actions],
    () => {
      emit('update:modelValue', {
        entityType: entityType.value,
        event: event.value,
        conditionType: conditionType.value,
        conditions: conditions.value,
        actions: actions.value,
      })
    },
    { deep: true }
  )

  // 外部数据变更时同步
  watch(
    () => props.modelValue,
    val => {
      if (val.entityType !== undefined) entityType.value = val.entityType
      if (val.event !== undefined) event.value = val.event
      if (val.conditionType !== undefined) conditionType.value = val.conditionType
      if (val.conditions !== undefined) conditions.value = val.conditions
      if (val.actions !== undefined) actions.value = val.actions
    },
    { deep: true }
  )
</script>
