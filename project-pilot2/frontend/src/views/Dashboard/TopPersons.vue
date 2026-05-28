<template>
  <div
    class="flex-1 rounded-3xl bg-white p-8 shadow-lg shadow-gray-200/50 transition-shadow duration-300 hover:shadow-xl dark:bg-gray-900 dark:shadow-none dark:hover:shadow-gray-950/50"
  >
    <p class="mb-6 text-sm font-medium uppercase tracking-wider text-gray-500 dark:text-gray-400">
      热门客户
    </p>

    <div v-if="loading" class="space-y-4">
      <div
        v-for="i in 5"
        :key="i"
        class="h-14 animate-pulse rounded-2xl bg-gray-100 dark:bg-gray-800"
      ></div>
    </div>

    <div v-else-if="error" class="py-8 text-center text-gray-400">
      <p>加载失败</p>
      <button
        class="mt-2 text-sm text-indigo-600 hover:underline dark:text-indigo-400"
        @click="loadStats"
      >
        重试
      </button>
    </div>

    <div v-else-if="persons.length" class="space-y-3">
      <div
        v-for="person in persons"
        :key="person.id"
        class="flex items-center gap-4 rounded-2xl bg-gray-50 px-5 py-4 dark:bg-gray-800/50"
      >
        <div
          class="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-indigo-500 text-sm font-semibold text-white dark:bg-indigo-600"
        >
          {{ person.name.charAt(0).toUpperCase() }}
        </div>
        <div class="min-w-0 flex-1">
          <p class="truncate font-medium text-gray-800 dark:text-white">{{ person.name }}</p>
          <p class="truncate text-xs text-gray-500 dark:text-gray-400">{{ person.organization }}</p>
        </div>
        <p class="shrink-0 font-semibold text-indigo-600 dark:text-indigo-400">
          {{ formatCurrency(person.revenue) }}
        </p>
      </div>
    </div>

    <div v-else class="py-8 text-center text-gray-400">暂无数据</div>
  </div>
</template>

<script setup>
  import { ref, watch } from 'vue'
  import { formatCurrency } from '@/utils/formatters'
  import { getTopPersons } from '@/api/dashboard'

  const props = defineProps({
    filters: { type: Object, required: true },
  })

  const loading = ref(true)
  const error = ref(false)
  const persons = ref([])

  const loadStats = async () => {
    loading.value = true
    error.value = false
    try {
      const response = await getTopPersons(props.filters)
      persons.value = response || []
    } catch (err) {
      console.error('加载热门客户失败', err)
      window.$toast.error('加载热门客户失败')
      error.value = true
      persons.value = []
    } finally {
      loading.value = false
    }
  }

  watch(() => `${props.filters.startDate}|${props.filters.endDate}`, loadStats, { immediate: true })
</script>
