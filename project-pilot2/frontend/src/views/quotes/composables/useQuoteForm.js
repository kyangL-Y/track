import { ref, reactive, computed } from 'vue'
import { getPersons } from '@/api/person'
import { getLeads } from '@/api/lead'
import { getProducts } from '@/api/product'
import { extractList } from '@/utils/formatters'

function getStringQuery(query, key) {
  return typeof query?.[key] === 'string' ? query[key].trim() : ''
}

export function hydrateQuoteFormFromQuery(form, query = {}) {
  const routePersonId = getStringQuery(query, 'personId')
  const routeLeadId = getStringQuery(query, 'leadId')
  const routeSubject = getStringQuery(query, 'subject')
  const routeExpiredAt = getStringQuery(query, 'expiredAt')

  if (routePersonId) {
    form.personId = routePersonId
  }

  if (routeLeadId) {
    form.leadId = routeLeadId
  }

  if (routeSubject && !form.subject) {
    form.subject = routeSubject
  }

  if (routeExpiredAt && !form.expiredAt) {
    form.expiredAt = routeExpiredAt
  }
}

export function useQuoteForm() {
  const persons = ref([])
  const leads = ref([])
  const products = ref([])

  const form = reactive({
    subject: '',
    description: '',
    personId: '',
    leadId: '',
    expiredAt: '',
    items: [{ productId: '', quantity: 1, price: 0, discount: 0, total: 0 }],
  })

  const errors = reactive({
    subject: '',
    personId: '',
    expiredAt: '',
  })

  const totals = computed(() => {
    let subTotal = 0
    let discount = 0
    let grandTotal = 0

    form.items.forEach(item => {
      const quantity = Number(item.quantity) || 0
      const price = Number(item.price) || 0
      const itemDiscount = Number(item.discount) || 0

      subTotal += quantity * price
      discount += itemDiscount
      grandTotal += Number(item.total) || 0
    })

    return { subTotal, discount, grandTotal }
  })

  const calculateItem = item => {
    const quantity = Number(item.quantity) || 0
    const price = Number(item.price) || 0
    const discount = Number(item.discount) || 0

    item.total = quantity * price - discount
  }

  const onProductChange = item => {
    const product = products.value.find(p => p.id === item.productId)
    if (product) {
      item.price = product.price
      calculateItem(item)
    }
  }

  const addItem = () => {
    form.items.push({ productId: '', quantity: 1, price: 0, discount: 0, total: 0 })
  }

  const removeItem = index => {
    if (form.items.length > 1) {
      form.items.splice(index, 1)
    }
  }

  const formatCurrency = value => {
    return new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY' }).format(value || 0)
  }

  const loadPersons = async () => {
    try {
      const data = await getPersons()
      persons.value = extractList(data)
    } catch (error) {
      console.error('加载客户失败:', error)
    }
  }

  const loadLeads = async () => {
    try {
      const data = await getLeads()
      leads.value = extractList(data)
    } catch (error) {
      console.error('加载线索失败:', error)
    }
  }

  const loadProducts = async () => {
    try {
      const data = await getProducts()
      products.value = extractList(data)
    } catch (error) {
      console.error('加载产品失败:', error)
    }
  }

  const validate = () => {
    let isValid = true
    errors.subject = ''
    errors.personId = ''
    errors.expiredAt = ''

    if (!form.subject) {
      errors.subject = '请输入主题'
      isValid = false
    }
    if (!form.personId) {
      errors.personId = '请选择客户'
      isValid = false
    }
    if (!form.expiredAt) {
      errors.expiredAt = '请选择过期时间'
      isValid = false
    }

    return isValid
  }

  const buildPayload = () => {
    return {
      subject: form.subject,
      description: form.description,
      personId: form.personId ? parseInt(form.personId) : null,
      leadId: form.leadId ? parseInt(form.leadId) : null,
      expiredAt: form.expiredAt,
      subTotal: totals.value.subTotal,
      discountAmount: totals.value.discount,
      grandTotal: totals.value.grandTotal,
      items: form.items
        .filter(item => item.productId)
        .map(item => ({
          productId: parseInt(item.productId),
          quantity: parseInt(item.quantity),
          price: parseFloat(item.price),
          discount: parseFloat(item.discount) || 0,
        })),
    }
  }

  return {
    form,
    errors,
    persons,
    leads,
    products,
    totals,
    calculateItem,
    onProductChange,
    addItem,
    removeItem,
    formatCurrency,
    loadPersons,
    loadLeads,
    loadProducts,
    validate,
    buildPayload,
  }
}
