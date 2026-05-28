import { ref, computed } from 'vue'
import {
  getLeadStages,
  getLeadPipelineStages,
  getLeadPipelines,
  getLeadSources,
  getLeadTypes,
} from '@/api/lead'
import { getProducts } from '@/api/product'
import { getPersons } from '@/api/person'
import { getUsers } from '@/api/user'
import { extractList } from '@/utils/formatters'

// Re-export for backward compatibility with consumers that import from here
export { extractList }

function normalizeContactValues(values) {
  return values.map(value => (typeof value === 'string' ? value.trim() : '')).filter(Boolean)
}

export function buildLeadPersonPayload(person = {}) {
  return {
    name: typeof person.name === 'string' ? person.name.trim() : '',
    emails: normalizeContactValues([person.email]),
    contactNumbers: normalizeContactValues([person.phone]),
  }
}

/**
 * 线索表单共享逻辑：选项加载、产品表格、验证
 * 用于 Create.vue 和 Edit.vue
 */
export function useLeadFormOptions() {
  const products = ref([])
  const persons = ref([])
  const pipelines = ref([])
  const stages = ref([])
  const sources = ref([])
  const types = ref([])
  const users = ref([])

  const productOptions = computed(() =>
    products.value.map(p => ({ label: p.name, value: String(p.id) }))
  )
  const personOptions = computed(() =>
    persons.value.map(p => ({ label: p.name, value: String(p.id) }))
  )
  const pipelineOptions = computed(() =>
    pipelines.value.map(p => ({ label: p.name, value: String(p.id) }))
  )
  const stageOptions = computed(() =>
    stages.value.map(s => ({ label: s.name, value: String(s.id) }))
  )
  const sourceOptions = computed(() =>
    sources.value.map(s => ({ label: s.name, value: String(s.id) }))
  )
  const typeOptions = computed(() => types.value.map(t => ({ label: t.name, value: String(t.id) })))
  const userOptions = computed(() => users.value.map(u => ({ label: u.name, value: String(u.id) })))

  const loadProducts = async () => {
    try {
      products.value = extractList(await getProducts())
    } catch (e) {
      console.error('加载产品失败:', e)
    }
  }
  const loadPersons = async () => {
    try {
      persons.value = extractList(await getPersons({ perPage: 100 }))
    } catch (e) {
      console.error('加载联系人失败', e)
    }
  }
  const loadPipelines = async () => {
    try {
      pipelines.value = extractList(await getLeadPipelines())
    } catch (e) {
      console.error('加载销售管道失败', e)
    }
  }
  const loadStages = async pipelineId => {
    try {
      const response = pipelineId ? await getLeadPipelineStages(pipelineId) : await getLeadStages()
      stages.value = response || []
    } catch (e) {
      console.error('加载阶段失败:', e)
    }
  }
  const loadSources = async () => {
    try {
      sources.value = extractList(await getLeadSources())
    } catch (e) {
      console.error('加载来源失败:', e)
    }
  }
  const loadTypes = async () => {
    try {
      types.value = extractList(await getLeadTypes())
    } catch (e) {
      console.error('加载类型失败:', e)
    }
  }
  const loadUsers = async () => {
    try {
      users.value = extractList(await getUsers())
    } catch (e) {
      console.error('加载用户失败:', e)
    }
  }

  const loadAllOptions = ({ includeUsers = true } = {}) => {
    const loaders = [
      loadProducts(),
      loadPersons(),
      loadPipelines(),
      loadStages(),
      loadSources(),
      loadTypes(),
    ]

    if (includeUsers) loaders.push(loadUsers())

    return Promise.all(loaders)
  }

  return {
    products,
    persons,
    pipelines,
    stages,
    sources,
    types,
    users,
    productOptions,
    personOptions,
    pipelineOptions,
    stageOptions,
    sourceOptions,
    typeOptions,
    userOptions,
    loadProducts,
    loadPersons,
    loadPipelines,
    loadStages,
    loadSources,
    loadTypes,
    loadUsers,
    loadAllOptions,
  }
}

/**
 * 产品表格行计算逻辑
 */
export function useProductTable(products) {
  const calculateItem = item => {
    item.amount = (Number(item.quantity) || 0) * (Number(item.price) || 0)
  }

  const normalizeProduct = product => {
    const quantity = product?.quantity ?? 1
    const price = product?.price ?? 0
    return {
      id: product?.id || null,
      productId: product?.productId || product?.product_id || String(product?.id || ''),
      name: product?.name || '',
      quantity,
      price,
      amount: quantity * price,
    }
  }

  const handleProductChange = (item, productId) => {
    const product = products.value.find(p => String(p.id) === String(productId))
    item.productId = productId
    item.name = product?.name || ''
    item.price = product?.price ?? item.price
    if (!item.quantity) item.quantity = 1
    calculateItem(item)
  }

  const addProduct = formProducts => {
    formProducts.push({ productId: '', name: '', quantity: '', price: '', amount: 0 })
  }

  const removeProduct = (formProducts, index) => {
    formProducts.splice(index, 1)
  }

  return { calculateItem, normalizeProduct, handleProductChange, addProduct, removeProduct }
}
