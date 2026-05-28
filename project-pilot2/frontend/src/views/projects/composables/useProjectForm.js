import { ref, reactive, computed } from 'vue'
import { getPersons } from '@/api/person'
import { extractList, showApiError } from '@/utils/formatters'

function getStringQuery(query, key) {
  return typeof query?.[key] === 'string' ? query[key].trim() : ''
}

export function hydrateProjectFormFromQuery(form, query = {}) {
  const routeClientId = getStringQuery(query, 'clientId')
  const routeType = getStringQuery(query, 'type')
  const routeName = getStringQuery(query, 'name')
  const routeDescription = getStringQuery(query, 'description')

  if (routeType) {
    form.type = routeType
  } else if (routeClientId) {
    form.type = '大客户合作'
  }

  if (routeClientId) {
    form.clientId = routeClientId
  }

  if (routeName) {
    form.name = routeName
  }

  if (routeDescription) {
    form.description = routeDescription
  }
}

export function useProjectForm() {
  const clients = ref([])

  const form = reactive({
    name: '',
    type: '',
    clientId: '',
    startDate: '',
    endDate: '',
    budget: '',
    description: '',
  })

  const errors = reactive({
    name: '',
  })

  const typeOptions = [
    { label: '大客户合作', value: '大客户合作' },
    { label: '内部活动', value: '内部活动' },
    { label: '供应商对接', value: '供应商对接' },
    { label: '市场推广', value: '市场推广' },
    { label: '其他', value: '其他' },
  ]

  const clientOptions = computed(() => {
    return clients.value.map(client => ({
      label: client.name,
      value: client.id,
    }))
  })

  const loadClients = async () => {
    try {
      const response = await getPersons({ page: 1, perPage: 200 })
      clients.value = extractList(response)
    } catch (error) {
      showApiError(error, '加载客户列表失败')
    }
  }

  const validate = () => {
    let isValid = true
    errors.name = ''
    if (!form.name) {
      errors.name = '请输入项目名称'
      isValid = false
    }
    return isValid
  }

  const toNullable = value => {
    if (value === '' || value === undefined || value === null) return null
    return value
  }

  const buildPayload = () => ({
    name: form.name?.trim() || '',
    type: form.type,
    clientId: form.type === '大客户合作' && form.clientId ? Number(form.clientId) : null,
    startDate: toNullable(form.startDate),
    endDate: toNullable(form.endDate),
    budget: toNullable(form.budget),
    description: toNullable(form.description?.trim()),
  })

  return { form, errors, clients, typeOptions, clientOptions, loadClients, validate, buildPayload }
}
