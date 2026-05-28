<template>
  <form class="flex flex-col gap-4" @submit.prevent="handleSubmit">
    <!-- General Information -->
    <div class="space-y-4">
      <h3 class="text-lg font-semibold text-gray-800 dark:text-white">基本信息</h3>

      <!-- Title -->
      <div class="flex flex-col gap-1.5">
        <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
          标题
        </label>
        <Input v-model="formData.title" placeholder="输入活动标题" required />
      </div>

      <!-- Type -->
      <div class="flex flex-col gap-1.5">
        <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
          类型
        </label>
        <Select v-model="formData.type" :options="typeOptions" placeholder="请选择类型" required />
      </div>

      <!-- Schedule From -->
      <div class="flex flex-col gap-1.5">
        <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
          开始时间
        </label>
        <Input v-model="formData.scheduleFrom" type="datetime-local" required />
      </div>

      <!-- Schedule To -->
      <div class="flex flex-col gap-1.5">
        <label class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
          结束时间
        </label>
        <Input v-model="formData.scheduleTo" type="datetime-local" required />
      </div>

      <!-- Location -->
      <div class="flex flex-col gap-1.5">
        <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">地点</label>
        <Input v-model="formData.location" placeholder="输入活动地点" />
      </div>

      <!-- Comment -->
      <div class="flex flex-col gap-1.5">
        <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">备注</label>
        <Textarea v-model="formData.comment" placeholder="输入活动备注" :rows="4" />
      </div>

      <!-- Lead -->
      <div class="flex flex-col gap-1.5">
        <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">关联线索</label>
        <Select v-model="formData.leadId" :options="leadOptions" placeholder="请选择线索" />
      </div>

      <!-- Participants -->
      <div class="flex flex-col gap-1.5">
        <label class="flex gap-1 text-xs font-medium text-gray-800 dark:text-white">参与人员</label>
        <div class="relative">
          <div
            class="flex flex-wrap gap-2 p-2 border border-gray-300 rounded-lg dark:border-gray-700 dark:bg-gray-800 min-h-[42px]"
          >
            <!-- Selected participants -->
            <span
              v-for="participant in selectedParticipants"
              :key="participant.id + '-' + participant.type"
              class="inline-flex items-center gap-1 px-2 py-1 bg-gray-100 dark:bg-gray-700 rounded text-sm text-gray-800 dark:text-gray-200"
            >
              {{ participant.name }}
              <i
                class="icon-cross-large cursor-pointer text-sm hover:text-red-500"
                @click="removeParticipant(participant)"
              ></i>
            </span>

            <!-- Search input -->
            <input
              v-model="participantSearch"
              type="text"
              class="flex-1 min-w-[120px] outline-none bg-transparent text-sm dark:text-white placeholder-gray-400"
              placeholder="搜索参与人员..."
              @input="searchParticipants"
            />
          </div>

          <!-- Search results dropdown -->
          <div
            v-if="participantSearch.length >= 2 && showParticipantDropdown"
            class="absolute z-10 w-full mt-1 bg-white dark:bg-gray-800 border border-gray-300 dark:border-gray-700 rounded-lg shadow-lg max-h-60 overflow-y-auto"
          >
            <div class="p-2">
              <div class="mb-2">
                <h4 class="text-xs font-semibold text-gray-500 dark:text-gray-400 mb-1 px-2">
                  用户
                </h4>
                <div
                  v-if="searchResults.users.length === 0"
                  class="text-sm text-gray-500 dark:text-gray-400 px-2 py-1"
                >
                  未找到结果
                </div>
                <div
                  v-for="user in searchResults.users"
                  :key="'user-' + user.id"
                  class="px-2 py-1.5 hover:bg-gray-100 dark:hover:bg-gray-700 cursor-pointer rounded text-sm text-gray-800 dark:text-gray-200"
                  @click="addParticipant('user', user)"
                >
                  {{ user.name }}
                </div>
              </div>

              <div>
                <h4 class="text-xs font-semibold text-gray-500 dark:text-gray-400 mb-1 px-2">
                  联系人
                </h4>
                <div
                  v-if="searchResults.persons.length === 0"
                  class="text-sm text-gray-500 dark:text-gray-400 px-2 py-1"
                >
                  未找到结果
                </div>
                <div
                  v-for="person in searchResults.persons"
                  :key="'person-' + person.id"
                  class="px-2 py-1.5 hover:bg-gray-100 dark:hover:bg-gray-700 cursor-pointer rounded text-sm text-gray-800 dark:text-gray-200"
                  @click="addParticipant('person', person)"
                >
                  {{ person.name }}
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Is Done -->
      <div class="flex items-center gap-2">
        <Checkbox id="isDone" v-model="formData.isDone" label="标记为已完成" />
      </div>
    </div>

    <!-- Form Actions -->
    <div class="flex justify-end gap-2 pt-4 border-t border-gray-200 dark:border-gray-800">
      <button
        type="button"
        class="px-4 py-2 text-sm font-medium text-gray-700 bg-white border border-gray-300 rounded-md shadow-sm hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-brandColor dark:bg-gray-800 dark:text-gray-300 dark:border-gray-600 dark:hover:bg-gray-700"
        @click="$emit('cancel')"
      >
        取消
      </button>
      <button type="submit" class="primary-button">保存</button>
    </div>
  </form>
</template>

<script setup>
  import { ref, reactive, watch, onMounted, computed } from 'vue'
  import Input from '@/components/Form/Input.vue'
  import Select from '@/components/Form/Select.vue'
  import Textarea from '@/components/Form/Textarea.vue'
  import Checkbox from '@/components/Form/Checkbox.vue'
  import { getLeads } from '@/api/lead'
  import { searchUsers } from '@/api/user'
  import { searchPersons } from '@/api/person'
  import { extractList } from '@/utils/formatters'

  const props = defineProps({
    activity: {
      type: Object,
      default: null,
    },
  })

  const emit = defineEmits(['save', 'cancel'])

  // State
  const formData = reactive({
    title: '',
    type: '',
    scheduleFrom: '',
    scheduleTo: '',
    location: '',
    comment: '',
    leadId: '',
    isDone: false,
    participants: {
      users: [],
      persons: [],
    },
  })

  const leads = ref([])
  const participantSearch = ref('')
  const showParticipantDropdown = ref(false)
  const selectedParticipants = ref([])
  const searchResults = reactive({
    users: [],
    persons: [],
  })

  // Options for Select components
  const typeOptions = [
    { label: '电话', value: 'call' },
    { label: '会议', value: 'meeting' },
    { label: '午餐', value: 'lunch' },
    { label: '任务', value: 'task' },
    { label: '邮件', value: 'email' },
    { label: '截止日期', value: 'deadline' },
  ]

  const leadOptions = computed(() => {
    return leads.value.map(lead => ({
      label: lead.title,
      value: lead.id,
    }))
  })

  // Initialize form data
  const initializeForm = () => {
    if (props.activity) {
      formData.title = props.activity.title || ''
      formData.type = props.activity.type || ''
      formData.scheduleFrom = props.activity.scheduleFrom
        ? formatDateTimeForInput(props.activity.scheduleFrom)
        : ''
      formData.scheduleTo = props.activity.scheduleTo
        ? formatDateTimeForInput(props.activity.scheduleTo)
        : ''
      formData.location = props.activity.location || ''
      formData.comment = props.activity.comment || props.activity.description || ''
      formData.leadId = props.activity.leadId || ''
      formData.isDone = props.activity.isDone || false

      // Initialize participants if available
      if (props.activity.participants) {
        selectedParticipants.value = props.activity.participants
      }
    } else {
      // Reset form for new activity
      formData.title = ''
      formData.type = ''
      formData.scheduleFrom = ''
      formData.scheduleTo = ''
      formData.location = ''
      formData.comment = ''
      formData.leadId = ''
      formData.isDone = false
      selectedParticipants.value = []
    }
  }

  // Format datetime for input
  const formatDateTimeForInput = dateStr => {
    if (!dateStr) return ''
    const date = new Date(dateStr)
    if (isNaN(date.getTime())) return dateStr
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    const hours = String(date.getHours()).padStart(2, '0')
    const minutes = String(date.getMinutes()).padStart(2, '0')
    return `${year}-${month}-${day}T${hours}:${minutes}`
  }

  // Load leads
  const loadLeads = async () => {
    try {
      const response = await getLeads()
      const data = response
      leads.value = extractList(data)
    } catch (error) {
      console.error('加载线索失败:', error)
      leads.value = []
    }
  }

  // Search participants
  let searchTimeout = null
  const searchParticipants = () => {
    if (participantSearch.value.length < 2) {
      showParticipantDropdown.value = false
      return
    }

    clearTimeout(searchTimeout)
    searchTimeout = setTimeout(async () => {
      try {
        // Search users
        const usersResponse = await searchUsers({ keyword: participantSearch.value })
        searchResults.users = extractList(usersResponse)

        // Search persons
        const personsResponse = await searchPersons({ keyword: participantSearch.value })
        searchResults.persons = extractList(personsResponse)

        showParticipantDropdown.value = true
      } catch (error) {
        console.error('搜索参与人员失败:', error)
        searchResults.users = []
        searchResults.persons = []
        showParticipantDropdown.value = true
      }
    }, 300)
  }

  // Add participant
  const addParticipant = (type, participant) => {
    const exists = selectedParticipants.value.some(p => p.id === participant.id && p.type === type)
    if (!exists) {
      selectedParticipants.value.push({ ...participant, type })
    }
    participantSearch.value = ''
    showParticipantDropdown.value = false
  }

  // Remove participant
  const removeParticipant = participant => {
    selectedParticipants.value = selectedParticipants.value.filter(
      p => !(p.id === participant.id && p.type === participant.type)
    )
  }

  // Handle submit
  const handleSubmit = () => {
    // Prepare participants data
    formData.participants = {
      users: selectedParticipants.value.filter(p => p.type === 'user').map(p => p.id),
      persons: selectedParticipants.value.filter(p => p.type === 'person').map(p => p.id),
    }

    emit('save', formData)
  }

  // Watch for activity changes
  watch(
    () => props.activity,
    () => {
      initializeForm()
    },
    { immediate: true }
  )

  // Load data on mount
  onMounted(() => {
    loadLeads()
  })
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-3 py-1.5 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:opacity-50 disabled:cursor-not-allowed;
  }
</style>
