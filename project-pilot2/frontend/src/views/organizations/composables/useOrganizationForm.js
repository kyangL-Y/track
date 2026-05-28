import { reactive } from 'vue'

export function useOrganizationForm() {
  const form = reactive({
    name: '',
    address: {
      country: '',
      state: '',
      city: '',
      street: '',
      postcode: '',
    },
  })

  const errors = reactive({
    name: '',
  })

  const validate = () => {
    let isValid = true
    errors.name = ''

    if (!form.name) {
      errors.name = '请输入组织名称'
      isValid = false
    } else if (form.name.length > 100) {
      errors.name = '组织名称最多100个字符'
      isValid = false
    }

    return isValid
  }

  const buildPayload = () => {
    const addressData = {}
    Object.keys(form.address).forEach(key => {
      if (form.address[key]) {
        addressData[key] = form.address[key]
      }
    })

    return {
      name: form.name,
      address: Object.keys(addressData).length > 0 ? addressData : null,
    }
  }

  return { form, errors, validate, buildPayload }
}
