<template>
  <div class="grid gap-2">
    <!-- 发送通知 -->
    <template v-if="action.type === 'notification'">
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">通知谁</label>
        <UserPicker
          :model-value="action.userId || ''"
          @update:model-value="val => update({ userId: val })"
        />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">通知标题</label>
        <input
          :value="action.title || ''"
          placeholder="请输入通知标题"
          class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
          @input="e => update({ title: e.target.value })"
        />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">通知内容</label>
        <input
          :value="action.content || ''"
          placeholder="请输入通知内容"
          class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
          @input="e => update({ content: e.target.value })"
        />
      </div>
    </template>

    <!-- 发送邮件 -->
    <template v-else-if="action.type === 'send_email'">
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">收件人邮箱</label>
        <input
          :value="action.to || ''"
          placeholder="请输入邮箱地址"
          type="email"
          class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
          @input="e => update({ to: e.target.value })"
        />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">邮件主题</label>
        <input
          :value="action.subject || ''"
          placeholder="请输入邮件主题"
          class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
          @input="e => update({ subject: e.target.value })"
        />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">邮件正文</label>
        <textarea
          :value="action.body || ''"
          placeholder="请输入邮件正文"
          rows="2"
          class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
          @input="e => update({ body: e.target.value })"
        />
      </div>
    </template>

    <!-- 更新字段 -->
    <template v-else-if="action.type === 'update_field'">
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">要更新的字段</label>
        <FieldPicker
          :model-value="action.fieldName || ''"
          :entity-type="entityType"
          @update:model-value="val => update({ fieldName: val, entityType })"
        />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">新值</label>
        <SmartValueInput
          :model-value="action.fieldValue || ''"
          :field-type="getFieldType(action.fieldName)"
          :field-options="getFieldOptions(action.fieldName)"
          @update:model-value="val => update({ fieldValue: val })"
        />
      </div>
    </template>

    <!-- 创建任务 -->
    <template v-else-if="action.type === 'create_task'">
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">任务标题</label>
        <input
          :value="action.title || ''"
          placeholder="请输入任务标题"
          class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
          @input="e => update({ title: e.target.value })"
        />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs text-gray-600 dark:text-gray-400">任务描述</label>
        <input
          :value="action.description || ''"
          placeholder="请输入任务描述"
          class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white"
          @input="e => update({ description: e.target.value })"
        />
      </div>
      <div class="grid grid-cols-2 gap-2">
        <div class="flex flex-col gap-1">
          <label class="text-xs text-gray-600 dark:text-gray-400">优先级</label>
          <select
            :value="action.priority || 'medium'"
            class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white custom-select"
            @change="e => update({ priority: e.target.value })"
          >
            <option value="low">低</option>
            <option value="medium">中</option>
            <option value="high">高</option>
            <option value="urgent">紧急</option>
          </select>
        </div>
        <div class="flex flex-col gap-1">
          <label class="text-xs text-gray-600 dark:text-gray-400">状态</label>
          <select
            :value="action.status || 'todo'"
            class="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm dark:border-gray-700 dark:bg-gray-800 dark:text-white custom-select"
            @change="e => update({ status: e.target.value })"
          >
            <option value="todo">待办</option>
            <option value="in_progress">进行中</option>
          </select>
        </div>
      </div>
    </template>

    <!-- 未选择动作类型 -->
    <div v-else-if="!action.type" class="text-sm text-gray-400">请先选择动作类型</div>
  </div>
</template>

<script setup>
  import { getFieldMeta } from './fieldMeta'
  import UserPicker from './UserPicker.vue'
  import FieldPicker from './FieldPicker.vue'
  import SmartValueInput from './SmartValueInput.vue'

  const props = defineProps({
    action: { type: Object, required: true },
    entityType: { type: String, default: '' },
  })
  const emit = defineEmits(['update'])

  function update(data) {
    emit('update', data)
  }

  function getFieldType(fieldName) {
    const meta = getFieldMeta(props.entityType, fieldName)
    return meta?.type || 'text'
  }

  function getFieldOptions(fieldName) {
    const meta = getFieldMeta(props.entityType, fieldName)
    return meta?.options || []
  }
</script>
