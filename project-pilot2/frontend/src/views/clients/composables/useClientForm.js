import { ref, reactive, computed } from 'vue'
import { getOrganizations } from '@/api/organization'
import { extractList } from '@/utils/formatters'

export function useClientForm() {
  const form = reactive({
    name: '',
    jobTitle: '',
    emails: [{ value: '', label: 'work' }],
    contactNumbers: [{ value: '', label: 'work' }],
    organizationId: '',
    address: '',
  })

  const errors = reactive({
    name: '',
    jobTitle: '',
  })

  const organizations = ref([])

  const organizationOptions = computed(() => {
    return organizations.value.map(organization => ({
      label: organization.name,
      value: organization.id,
    }))
  })

  const addEmail = () => {
    form.emails.push({ value: '', label: 'work' })
  }

  const removeEmail = index => {
    form.emails.splice(index, 1)
  }

  const addPhone = () => {
    form.contactNumbers.push({ value: '', label: 'work' })
  }

  const removePhone = index => {
    form.contactNumbers.splice(index, 1)
  }

  const loadOrganizations = async () => {
    try {
      const data = await getOrganizations()
      organizations.value = extractList(data)
    } catch (error) {
      console.error('加载组织失败:', error)
      organizations.value = []
    }
  }

  const validate = () => {
    let isValid = true
    errors.name = ''
    errors.jobTitle = ''

    const trimmedName = form.name ? form.name.trim() : ''

    if (!trimmedName) {
      errors.name = '请输入客户名称'
      isValid = false
    } else if (trimmedName.length < 2) {
      errors.name = '客户名称至少 2 个字符'
      isValid = false
    } else if (trimmedName.length > 100) {
      errors.name = '客户名称最多 100 个字符'
      isValid = false
    }

    if (form.jobTitle && form.jobTitle.length > 100) {
      errors.jobTitle = '职位最多 100 个字符'
      isValid = false
    }

    return isValid
  }

  const buildPayload = () => ({
    name: form.name.trim(),
    jobTitle: form.jobTitle ? form.jobTitle.trim() : null,
    emails: form.emails.filter(e => e.value && e.value.trim()).map(e => e.value.trim()),
    contactNumbers: form.contactNumbers
      .filter(p => p.value && p.value.trim())
      .map(p => p.value.trim()),
    organizationId: form.organizationId || null,
    address: form.address ? form.address.trim() : null,
  })

  return {
    form,
    errors,
    organizations,
    organizationOptions,
    addEmail,
    removeEmail,
    addPhone,
    removePhone,
    loadOrganizations,
    validate,
    buildPayload,
  }
}
