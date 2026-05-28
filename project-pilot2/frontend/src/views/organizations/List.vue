<template>
  <div class="flex flex-col gap-3">
    <!-- 页面头部 -->
    <div class="flex items-center justify-between gap-3">
      <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">组织管理</h1>
      <router-link to="/organizations/create" class="primary-button h-8 rounded-md px-2.5 text-xs">
        <span class="icon-add text-base"></span>
        创建组织
      </router-link>
    </div>

    <!-- Data Grid -->
    <div class="rounded-2xl bg-white shadow-sm overflow-hidden dark:bg-gray-900">
      <!-- Header -->
      <div
        class="grid grid-cols-[.1fr_.3fr_.3fr_.2fr_.1fr] items-center border-b border-gray-100 bg-gray-50 px-4 py-3 dark:border-gray-800 dark:bg-gray-900"
      >
        <div class="flex items-center gap-2.5">
          <input
            type="checkbox"
            class="w-4 h-4 text-brandColor bg-gray-100 border-gray-300 rounded focus:ring-brandColor"
            :checked="selectAllChecked"
            @change="toggleSelectAll"
          />
          <span class="font-medium text-gray-600 dark:text-gray-300">ID</span>
        </div>
        <div
          class="font-medium text-gray-600 dark:text-gray-300 cursor-pointer"
          @click="sortBy('name')"
        >
          组织名称
          <i
            v-if="sortColumn === 'name'"
            :class="sortOrder === 'asc' ? 'icon-arrow-up' : 'icon-arrow-down'"
            class="ml-1"
          ></i>
        </div>
        <div class="font-medium text-gray-600 dark:text-gray-300">地址</div>
        <div
          class="font-medium text-gray-600 dark:text-gray-300 cursor-pointer"
          @click="sortBy('createdAt')"
        >
          创建时间
          <i
            v-if="sortColumn === 'createdAt'"
            :class="sortOrder === 'asc' ? 'icon-arrow-up' : 'icon-arrow-down'"
            class="ml-1"
          ></i>
        </div>
        <div class="font-medium text-gray-600 dark:text-gray-300">操作</div>
      </div>

      <!-- Loading State -->
      <LoadingSpinner v-if="loading" />

      <!-- Empty State -->
      <div
        v-else-if="organizations.length === 0"
        class="flex flex-col items-center justify-center py-20"
      >
        <p class="text-gray-400">暂无组织数据</p>
        <router-link to="/organizations/create" class="primary-button mt-4">
          创建第一个组织
        </router-link>
      </div>

      <!-- Data Rows -->
      <div v-else>
        <div
          v-for="record in organizations"
          :key="record.id"
          class="grid grid-cols-[.1fr_.3fr_.3fr_.2fr_.1fr] items-center border-b border-gray-100 px-4 py-3 transition-all hover:bg-gray-50 dark:border-gray-800 dark:hover:bg-gray-950"
        >
          <div class="flex items-center gap-2.5">
            <input
              type="checkbox"
              :checked="selectedIds.includes(record.id)"
              class="w-4 h-4 text-brandColor bg-gray-100 border-gray-300 rounded focus:ring-brandColor"
              @change="toggleSelect(record.id)"
            />
            <span class="dark:text-gray-300">{{ record.id }}</span>
          </div>

          <div class="flex items-center gap-1.5 dark:text-gray-300">
            <div
              class="flex h-9 w-9 items-center justify-center rounded-full bg-green-500 text-sm font-semibold text-white"
            >
              {{ record.name ? record.name.charAt(0).toUpperCase() : '?' }}
            </div>
            <div class="flex flex-col">
              <router-link
                :to="`/organizations/${record.id}/edit`"
                class="font-semibold text-brandColor hover:underline"
              >
                {{ record.name }}
              </router-link>
              <!-- Show associated contacts count -->
              <span v-if="record.contactsCount !== undefined" class="text-xs text-gray-500">
                {{ record.contactsCount }} 个联系人
              </span>
            </div>
          </div>

          <p class="flex items-center dark:text-gray-300">
            {{ formatAddress(record.address) || '-' }}
          </p>

          <p class="flex items-center dark:text-gray-300">
            {{ formatDateTime(record.createdAt) }}
          </p>

          <div class="flex items-center gap-1">
            <router-link
              :to="`/organizations/${record.id}/edit`"
              class="cursor-pointer rounded-md p-1.5 text-2xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800"
              title="编辑"
            >
              <i class="icon-edit"></i>
            </router-link>
            <button
              class="cursor-pointer rounded-md p-1.5 text-2xl transition-all hover:bg-gray-200 dark:hover:bg-gray-800 text-red-500"
              title="删除"
              @click="handleDelete(record)"
            >
              <i class="icon-delete"></i>
            </button>
          </div>
        </div>
      </div>

      <!-- Pagination -->
      <div
        v-if="total > perPage"
        class="flex items-center justify-between border-t border-gray-200 px-4 py-3 dark:border-gray-800"
      >
        <div class="text-sm text-gray-600 dark:text-gray-400">共 {{ total }} 条记录</div>
        <div class="flex items-center gap-2">
          <button
            :disabled="currentPage === 1"
            class="rounded-md border border-gray-300 px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700"
            @click="changePage(currentPage - 1)"
          >
            上一页
          </button>
          <span class="text-sm text-gray-600 dark:text-gray-400">
            {{ currentPage }} / {{ Math.ceil(total / perPage) }}
          </span>
          <button
            :disabled="currentPage >= Math.ceil(total / perPage)"
            class="rounded-md border border-gray-300 px-3 py-1 text-sm disabled:opacity-50 dark:border-gray-700"
            @click="changePage(currentPage + 1)"
          >
            下一页
          </button>
        </div>
      </div>

      <!-- Mass Actions -->
      <div
        v-if="selectedIds.length > 0"
        class="border-t border-gray-200 px-4 py-3 dark:border-gray-800"
      >
        <div class="flex items-center gap-4">
          <span class="text-sm text-gray-600 dark:text-gray-400">
            已选择 {{ selectedIds.length }} 条记录
          </span>
          <button class="text-sm text-red-500 hover:text-red-700" @click="handleBatchDelete">
            批量删除
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, computed, onMounted } from 'vue'
  import { formatDate, extractList } from '@/utils/formatters'
  import {
    getOrganizations,
    deleteOrganization,
    batchDeleteOrganizations,
  } from '@/api/organization'

  // State
  const loading = ref(false)
  const organizations = ref([])
  const total = ref(0)
  const currentPage = ref(1)
  const perPage = ref(15)
  const sortColumn = ref('createdAt')
  const sortOrder = ref('desc')
  const selectedIds = ref([])

  // Computed
  const selectAllChecked = computed(() => {
    if (organizations.value.length === 0) return false
    return organizations.value.every(org => selectedIds.value.includes(org.id))
  })

  // Load organizations
  const loadOrganizations = async () => {
    loading.value = true
    try {
      const response = await getOrganizations({
        page: currentPage.value,
        perPage: perPage.value,
        sortBy: sortColumn.value,
        sortOrder: sortOrder.value,
      })

      const data = response
      const records = extractList(data)

      organizations.value = records.map(item => ({
        id: item.id,
        name: item.name,
        address: item.address,
        createdAt: item.createdAt || item.created_at,
        contactsCount: item.contactsCount || item.contacts_count,
      }))

      total.value = data.total || records.length
    } catch (error) {
      console.error('加载组织失败:', error)
      window.$toast?.error('加载组织失败')
      organizations.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  // Format address
  const formatAddress = address => {
    if (!address) return ''
    if (typeof address === 'string') return address
    // Handle address object format { country, state, city, street, postcode }
    const parts = []
    if (address.country) parts.push(address.country)
    if (address.state) parts.push(address.state)
    if (address.city) parts.push(address.city)
    if (address.street) parts.push(address.street)
    return parts.join(' ')
  }

  // Format datetime
  const formatDateTime = dateStr => {
    if (!dateStr) return '-'
    if (isNaN(new Date(dateStr).getTime())) return dateStr
    return formatDate(dateStr)
  }

  // Sort
  const sortBy = column => {
    if (sortColumn.value === column) {
      sortOrder.value = sortOrder.value === 'asc' ? 'desc' : 'asc'
    } else {
      sortColumn.value = column
      sortOrder.value = 'asc'
    }
    loadOrganizations()
  }

  // Change page
  const changePage = page => {
    currentPage.value = page
    selectedIds.value = []
    loadOrganizations()
  }

  // Toggle select all
  const toggleSelectAll = () => {
    if (selectAllChecked.value) {
      selectedIds.value = []
    } else {
      selectedIds.value = organizations.value.map(org => org.id)
    }
  }

  // Toggle select single
  const toggleSelect = id => {
    const index = selectedIds.value.indexOf(id)
    if (index > -1) {
      selectedIds.value.splice(index, 1)
    } else {
      selectedIds.value.push(id)
    }
  }

  // Delete single
  const handleDelete = async record => {
    if (!confirm(`确定要删除组织 "${record.name}" 吗？`)) return

    try {
      await deleteOrganization(record.id)
      window.$toast?.success('删除成功')
      loadOrganizations()
    } catch (error) {
      console.error('删除失败:', error)
      window.$toast?.error('删除失败')
    }
  }

  // Batch delete
  const handleBatchDelete = async () => {
    if (!confirm(`确定要删除选中的 ${selectedIds.value.length} 个组织吗？`)) return

    try {
      await batchDeleteOrganizations(selectedIds.value)
      window.$toast?.success('批量删除成功')
      selectedIds.value = []
      loadOrganizations()
    } catch (error) {
      console.error('批量删除失败:', error)
      window.$toast?.error('批量删除失败')
    }
  }

  // Load data on mount
  onMounted(() => {
    loadOrganizations()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-2 rounded-xl bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }
</style>
