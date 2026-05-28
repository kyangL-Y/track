<template>
  <div
    v-if="modelValue"
    class="fixed inset-0 z-50 flex items-center justify-center bg-black bg-opacity-50"
    @click.self="close"
  >
    <div
      class="bg-white dark:bg-gray-900 rounded-lg w-[600px] max-h-[80vh] flex flex-col shadow-xl"
    >
      <div
        class="flex items-center justify-between px-6 py-4 border-b border-gray-200 dark:border-gray-700"
      >
        <h3 class="text-lg font-semibold">收集表管理</h3>
        <button class="text-gray-400 hover:text-gray-600" @click="close">
          <span class="icon-close text-lg"></span>
        </button>
      </div>

      <div class="flex-1 overflow-y-auto p-6">
        <!-- Existing forms list -->
        <div v-if="forms.length > 0 && !editing" class="space-y-3 mb-4">
          <div
            v-for="form in forms"
            :key="form.id"
            class="border border-gray-200 dark:border-gray-700 rounded-lg p-3"
          >
            <div class="flex items-center justify-between mb-2">
              <span class="font-medium text-sm">{{ form.name }}</span>
              <div class="flex items-center gap-2">
                <span
                  class="text-xs px-2 py-0.5 rounded-full"
                  :class="
                    form.enabled ? 'bg-green-100 text-green-600' : 'bg-gray-100 text-gray-500'
                  "
                >
                  {{ form.enabled ? '启用' : '禁用' }}
                </span>
                <button
                  class="text-gray-400 hover:text-brandColor text-xs"
                  @click="startEdit(form)"
                >
                  <span class="icon-edit"></span>
                </button>
                <button
                  class="text-gray-400 hover:text-red-500 text-xs"
                  @click="handleDelete(form)"
                >
                  <span class="icon-delete"></span>
                </button>
              </div>
            </div>
            <div class="flex items-center gap-2 text-xs text-gray-500">
              <span>
                回复: {{ form.responseCount || 0
                }}{{ form.maxResponses ? '/' + form.maxResponses : '' }}
              </span>
              <span v-if="form.expiresAt">· 截止: {{ form.expiresAt?.slice(0, 10) }}</span>
            </div>
            <div class="mt-2 flex items-center gap-2">
              <input
                :value="formUrl(form.token)"
                readonly
                class="flex-1 text-xs px-2 py-1 bg-gray-50 dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded"
              />
              <button
                class="text-xs px-2 py-1 bg-brandColor text-white rounded hover:opacity-90"
                @click="copyLink(form.token)"
              >
                复制链接
              </button>
            </div>
          </div>
        </div>

        <!-- Create/Edit form -->
        <div v-if="editing" class="space-y-4">
          <div>
            <label class="block text-sm font-medium mb-1">表单名称</label>
            <input
              v-model="editForm.name"
              type="text"
              placeholder="例如：客户反馈收集"
              class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800"
            />
          </div>
          <div>
            <label class="block text-sm font-medium mb-2">选择字段</label>
            <div class="space-y-1 max-h-[200px] overflow-y-auto">
              <label
                v-for="field in fields"
                :key="field.id"
                class="flex items-center gap-2 px-3 py-1.5 rounded hover:bg-gray-50 dark:hover:bg-gray-800 cursor-pointer"
              >
                <input
                  type="checkbox"
                  :checked="isFieldSelected(field.fieldKey)"
                  class="w-3.5 h-3.5 rounded"
                  @change="toggleField(field)"
                />
                <span class="text-sm">{{ field.name }}</span>
                <span class="text-xs text-gray-400 ml-auto">{{ field.fieldType }}</span>
              </label>
            </div>
          </div>
          <div v-if="editForm.fields.length > 0">
            <label class="block text-sm font-medium mb-2">字段排序</label>
            <draggable
              v-model="editForm.fields"
              item-key="fieldKey"
              handle=".drag-handle"
              class="space-y-1"
            >
              <template #item="{ element }">
                <div
                  class="flex items-center gap-2 px-3 py-1.5 rounded bg-gray-50 dark:bg-gray-800 group"
                >
                  <span
                    class="icon-drag text-gray-400 cursor-move drag-handle opacity-0 group-hover:opacity-100 transition-opacity"
                  ></span>
                  <span class="text-sm flex-1">{{ element.name }}</span>
                  <span class="text-xs text-gray-400">{{ element.fieldType }}</span>
                </div>
              </template>
            </draggable>
          </div>
          <div class="grid grid-cols-2 gap-4">
            <div>
              <label class="block text-sm font-medium mb-1">过期时间（可选）</label>
              <input
                v-model="editForm.expiresAt"
                type="datetime-local"
                class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 text-sm"
              />
            </div>
            <div>
              <label class="block text-sm font-medium mb-1">最大回复数（可选）</label>
              <input
                v-model.number="editForm.maxResponses"
                type="number"
                min="0"
                placeholder="不限"
                class="w-full px-3 py-2 border border-gray-300 dark:border-gray-600 rounded-lg dark:bg-gray-800 text-sm"
              />
            </div>
          </div>
          <label class="flex items-center gap-2 cursor-pointer">
            <input v-model="editForm.enabled" type="checkbox" class="w-3.5 h-3.5 rounded" />
            <span class="text-sm">启用表单</span>
          </label>
        </div>

        <!-- Empty state -->
        <div v-if="forms.length === 0 && !editing" class="text-center py-8 text-gray-400">
          <span class="icon-form text-4xl block mb-2 opacity-40"></span>
          <p class="text-sm">暂无收集表</p>
          <p class="text-xs mt-1">创建收集表以通过链接收集数据</p>
        </div>
      </div>

      <div class="px-6 py-4 border-t border-gray-200 dark:border-gray-700 flex justify-between">
        <button
          v-if="!editing"
          class="px-4 py-2 bg-brandColor text-white rounded-lg hover:opacity-90 text-sm"
          @click="startCreate"
        >
          <span class="icon-add mr-1"></span>
          新建收集表
        </button>
        <div v-if="editing" class="flex gap-3 ml-auto">
          <button
            class="px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-800 text-sm"
            @click="editing = false"
          >
            取消
          </button>
          <button
            :disabled="!editForm.name"
            class="px-4 py-2 bg-brandColor text-white rounded-lg hover:opacity-90 disabled:opacity-50 text-sm"
            @click="saveForm"
          >
            保存
          </button>
        </div>
        <button
          v-if="!editing"
          class="px-4 py-2 border border-gray-300 dark:border-gray-600 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-800 text-sm"
          @click="close"
        >
          关闭
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
  import { ref, watch } from 'vue'
  import {
    getTableForms,
    createTableForm,
    updateTableForm,
    deleteTableForm,
  } from '@/api/smartTableForm'
  import draggable from 'vuedraggable'

  const props = defineProps({
    modelValue: Boolean,
    tableId: { type: [Number, String], default: null },
    fields: { type: Array, default: () => [] },
  })
  const emit = defineEmits(['update:modelValue'])

  const forms = ref([])
  const editing = ref(false)
  const editingId = ref(null)
  const editForm = ref({ name: '', fields: [], expiresAt: '', maxResponses: null, enabled: true })

  watch(
    () => props.modelValue,
    async val => {
      if (val && props.tableId) {
        try {
          forms.value = (await getTableForms(props.tableId)) || []
        } catch (e) {
          console.error('加载收集表失败:', e)
          window.$toast?.error('加载收集表失败，请稍后重试')
        }
        editing.value = false
      }
    }
  )

  function close() {
    emit('update:modelValue', false)
  }
  function formUrl(token) {
    return `${window.location.origin}/public/form/${token}`
  }
  function copyLink(token) {
    navigator.clipboard.writeText(formUrl(token))
    window.$toast?.success('链接已复制')
  }
  function isFieldSelected(key) {
    return editForm.value.fields.some(f => f.fieldKey === key)
  }
  function toggleField(field) {
    const idx = editForm.value.fields.findIndex(f => f.fieldKey === field.fieldKey)
    if (idx >= 0) editForm.value.fields.splice(idx, 1)
    else
      editForm.value.fields.push({
        fieldKey: field.fieldKey,
        name: field.name,
        fieldType: field.fieldType,
        required: field.required,
        options: field.options,
      })
  }
  function startCreate() {
    editingId.value = null
    editForm.value = {
      name: '',
      fields: props.fields
        .filter(f => f.fieldType !== 'formula')
        .map(f => ({
          fieldKey: f.fieldKey,
          name: f.name,
          fieldType: f.fieldType,
          required: f.required,
          options: f.options,
        })),
      expiresAt: '',
      maxResponses: null,
      enabled: true,
    }
    editing.value = true
  }
  function startEdit(form) {
    editingId.value = form.id
    editForm.value = {
      name: form.name,
      fields: form.fields || [],
      expiresAt: form.expiresAt ? form.expiresAt.slice(0, 16) : '',
      maxResponses: form.maxResponses,
      enabled: !!form.enabled,
    }
    editing.value = true
  }
  async function saveForm() {
    if (!editForm.value.name) return
    const payload = {
      name: editForm.value.name,
      fields: editForm.value.fields,
      settings: {},
      enabled: editForm.value.enabled ? 1 : 0,
      expiresAt: editForm.value.expiresAt || null,
      maxResponses: editForm.value.maxResponses || null,
    }
    try {
      if (editingId.value) await updateTableForm(props.tableId, editingId.value, payload)
      else await createTableForm(props.tableId, payload)
      forms.value = (await getTableForms(props.tableId)) || []
      editing.value = false
      window.$toast?.success(editingId.value ? '收集表已更新' : '收集表已创建')
    } catch (e) {
      console.error('保存收集表失败:', e)
      window.$toast?.error('保存收集表失败，请稍后重试')
    }
  }
  async function handleDelete(form) {
    if (!confirm(`确定删除收集表「${form.name}」？`)) return
    try {
      await deleteTableForm(props.tableId, form.id)
      forms.value = forms.value.filter(f => f.id !== form.id)
      window.$toast?.success('收集表已删除')
    } catch (e) {
      console.error('删除收集表失败:', e)
      window.$toast?.error('删除收集表失败，请稍后重试')
    }
  }
</script>
