<template>
  <div class="w-full">
    <select
      :value="modelValue"
      :disabled="disabled"
      class="w-full rounded-lg border border-gray-300 px-4 py-2 focus:border-brandColor focus:outline-none disabled:bg-gray-100 disabled:cursor-not-allowed dark:border-gray-700 dark:bg-gray-800 dark:text-white dark:disabled:bg-gray-900 custom-select"
      :class="error ? 'border-red-500 focus:border-red-500' : ''"
      @change="handleChange"
    >
      <option value="" disabled>{{ loading ? '加载中...' : '请选择用户' }}</option>
      <option v-for="user in userOptions" :key="user.value" :value="user.value">
        {{ user.label }}
      </option>
    </select>
    <p v-if="error" class="mt-1 text-sm text-red-500">{{ error }}</p>
  </div>
</template>

<script setup>
  import { ref, computed, onMounted } from 'vue'
  import { getUsers } from '@/api/user'

  const props = defineProps({
    modelValue: { type: [String, Number], default: '' },
    disabled: { type: Boolean, default: false },
    error: { type: String, default: '' },
  })

  const emit = defineEmits(['update:modelValue', 'change'])

  const users = ref([])
  const loading = ref(false)

  const userOptions = computed(() =>
    users.value.map(u => ({ value: String(u.id), label: u.name || u.username || `用户${u.id}` }))
  )

  const extractList = response => {
    if (Array.isArray(response)) return response
    if (Array.isArray(response?.records)) return response.records
    if (Array.isArray(response?.list)) return response.list
    if (Array.isArray(response?.data)) return response.data
    return []
  }

  const loadUsers = async () => {
    loading.value = true
    try {
      const response = await getUsers()
      users.value = extractList(response)
    } catch (e) {
      console.error('加载用户失败:', e)
    } finally {
      loading.value = false
    }
  }

  function handleChange(event) {
    emit('update:modelValue', event.target.value)
    emit('change', event.target.value)
  }

  onMounted(loadUsers)
</script>
