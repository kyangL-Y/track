import { reactive } from 'vue'

export function useProductForm() {
  const form = reactive({
    sku: '',
    name: '',
    description: '',
    quantity: '',
    price: '',
  })

  const errors = reactive({
    sku: '',
    name: '',
    quantity: '',
    price: '',
  })

  const validate = () => {
    let isValid = true
    errors.sku = ''
    errors.name = ''
    errors.quantity = ''
    errors.price = ''

    if (!form.sku) {
      errors.sku = '请输入SKU'
      isValid = false
    }
    if (!form.name) {
      errors.name = '请输入产品名称'
      isValid = false
    }
    if (form.quantity === '') {
      errors.quantity = '请输入库存'
      isValid = false
    }
    if (!form.price && form.price !== 0) {
      errors.price = '请输入价格'
      isValid = false
    }

    return isValid
  }

  const buildPayload = () => ({
    sku: form.sku,
    name: form.name,
    description: form.description,
    quantity: parseInt(form.quantity),
    price: parseFloat(form.price),
  })

  return { form, errors, validate, buildPayload }
}
