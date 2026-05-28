/* eslint-disable vue/one-component-per-file */
import { defineComponent } from 'vue'
import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Create from '../Create.vue'
import Edit from '../Edit.vue'

const createLead = vi.fn()
const getCurrentUser = vi.fn()
const createPerson = vi.fn()
const getLead = vi.fn()
const updateLead = vi.fn()
const loadStages = vi.fn()
const loadAllOptions = vi.fn(() => Promise.resolve())
const writeOnboardingFlowContext = vi.fn()
const isMainOnboardingActive = vi.fn(() => false)
const routerPush = vi.fn()
let routeMock = { params: {}, query: {} }

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush }),
  useRoute: () => routeMock,
}))

vi.mock('@/api/auth', () => ({
  getCurrentUser: (...args) => getCurrentUser(...args),
}))

vi.mock('@/api/lead', () => ({
  createLead: (...args) => createLead(...args),
  getLead: (...args) => getLead(...args),
  updateLead: (...args) => updateLead(...args),
}))

vi.mock('@/api/person', () => ({
  createPerson: (...args) => createPerson(...args),
}))

vi.mock('@/composables/onboardingState', () => ({
  writeOnboardingFlowContext: (...args) => writeOnboardingFlowContext(...args),
}))

vi.mock('@/composables/useAppOnboarding', () => ({
  isMainOnboardingActive: (...args) => isMainOnboardingActive(...args),
}))

vi.mock('../composables/useLeadForm', () => ({
  buildLeadPersonPayload: person => ({
    name: typeof person?.name === 'string' ? person.name.trim() : '',
    emails: typeof person?.email === 'string' && person.email.trim() ? [person.email.trim()] : [],
    contactNumbers:
      typeof person?.phone === 'string' && person.phone.trim() ? [person.phone.trim()] : [],
  }),
  useLeadFormOptions: () => ({
    productOptions: [],
    personOptions: [],
    pipelineOptions: [],
    stageOptions: [],
    sourceOptions: [],
    typeOptions: [],
    loadStages,
    loadAllOptions,
    products: { value: [] },
  }),
  useProductTable: () => ({
    calculateItem: vi.fn(),
    normalizeProduct: vi.fn(product => product),
    handleProductChange: vi.fn(),
    addProduct: vi.fn(),
    removeProduct: vi.fn(),
  }),
}))

const RouterLinkStub = defineComponent({
  name: 'RouterLink',
  props: {
    to: {
      type: [String, Object],
      default: undefined,
    },
  },
  template: '<a><slot /></a>',
})

const InputStub = defineComponent({
  name: 'InputStubComponent',
  props: {
    modelValue: {
      type: [String, Number, null],
      default: '',
    },
    error: {
      type: String,
      default: '',
    },
  },
  emits: ['update:modelValue'],
  template:
    '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
})

const TextareaStub = defineComponent({
  name: 'TextareaStubComponent',
  props: {
    modelValue: {
      type: String,
      default: '',
    },
    error: {
      type: String,
      default: '',
    },
  },
  emits: ['update:modelValue'],
  template:
    '<textarea :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
})

const SelectStub = defineComponent({
  name: 'SelectStubComponent',
  props: {
    modelValue: {
      type: [String, Number, null],
      default: '',
    },
    options: {
      type: Array,
      default: () => [],
    },
    placeholder: {
      type: String,
      default: '',
    },
    error: {
      type: String,
      default: '',
    },
  },
  emits: ['update:modelValue', 'change'],
  template:
    '<select :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value); $emit(\'change\', $event.target.value)"><slot /></select>',
})

const AccordionStub = defineComponent({
  name: 'Accordion',
  template: '<div><slot name="header" /><slot name="content" /></div>',
})

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
}

describe('leads create flow', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    createLead.mockResolvedValue({ id: 66 })
    updateLead.mockResolvedValue({})
    getCurrentUser.mockResolvedValue({ id: 12, username: 'alice' })
    window.$toast = {
      success: vi.fn(),
      error: vi.fn(),
      info: vi.fn(),
    }
  })

  it('hides the assignee selector and submits the current user as owner', async () => {
    routeMock = { params: {}, query: {} }
    localStorage.setItem('userInfo', JSON.stringify({ userId: 9, username: 'zhangsan' }))

    const wrapper = mount(Create, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
          Input: InputStub,
          Textarea: TextareaStub,
          Select: SelectStub,
          Accordion: AccordionStub,
        },
      },
    })

    await flushPromises()

    expect(loadAllOptions).toHaveBeenCalledWith({ includeUsers: false })
    expect(getCurrentUser).not.toHaveBeenCalled()
    expect(wrapper.text()).not.toContain('负责人')
    expect(wrapper.text()).not.toContain('请选择负责人')

    wrapper.vm.form.title = '华智酒店年度合作'
    await wrapper
      .findAll('button')
      .find(button => button.text().includes('保存线索'))
      .trigger('click')
    await flushPromises()

    expect(createLead).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '华智酒店年度合作',
        userId: 9,
      })
    )
    expect(writeOnboardingFlowContext).toHaveBeenCalled()
    expect(routerPush).toHaveBeenCalledWith('/leads')
  })

  it('creates person with normalized payload before saving lead', async () => {
    routeMock = { params: {}, query: {} }
    localStorage.setItem('userInfo', JSON.stringify({ userId: 9, username: 'zhangsan' }))
    createPerson.mockResolvedValue({ id: 23 })

    const wrapper = mount(Create, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
          Input: InputStub,
          Textarea: TextareaStub,
          Select: SelectStub,
          Accordion: AccordionStub,
        },
      },
    })

    await flushPromises()

    wrapper.vm.form.title = '华智酒店年度合作'
    wrapper.vm.form.person.name = ' 李四 '
    wrapper.vm.form.person.email = ' lisi@example.com '
    wrapper.vm.form.person.phone = ' 13800138000 '

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('保存线索'))
      .trigger('click')
    await flushPromises()

    expect(createPerson).toHaveBeenCalledWith({
      name: '李四',
      emails: ['lisi@example.com'],
      contactNumbers: ['13800138000'],
    })
    expect(createLead).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '华智酒店年度合作',
        personId: 23,
      })
    )
  })

  it('stops saving lead when person creation fails', async () => {
    routeMock = { params: {}, query: {} }
    localStorage.setItem('userInfo', JSON.stringify({ userId: 9, username: 'zhangsan' }))
    createPerson.mockRejectedValue({ response: { data: { message: '请求格式错误' } } })

    const wrapper = mount(Create, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
          Input: InputStub,
          Textarea: TextareaStub,
          Select: SelectStub,
          Accordion: AccordionStub,
        },
      },
    })

    await flushPromises()

    wrapper.vm.form.title = '华智酒店年度合作'
    wrapper.vm.form.person.name = '李四'

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('保存线索'))
      .trigger('click')
    await flushPromises()

    expect(createLead).not.toHaveBeenCalled()
    expect(window.$toast.error).toHaveBeenCalled()
  })

  it('hides the assignee selector on edit and overwrites owner with current user', async () => {
    routeMock = { params: { id: '88' }, query: {} }
    localStorage.setItem('userInfo', JSON.stringify({ userId: 15, username: 'lisi' }))
    getLead.mockResolvedValue({
      id: 88,
      title: '华智酒店年度合作',
      description: '原始描述',
      leadValue: 120000,
      expectedCloseDate: '2026-04-11',
      leadSourceId: 1,
      leadTypeId: 2,
      leadPipelineId: 3,
      leadStageId: 4,
      userId: 99,
      personId: 6,
      products: [],
    })

    const wrapper = mount(Edit, {
      global: {
        stubs: {
          RouterLink: RouterLinkStub,
          Input: InputStub,
          Textarea: TextareaStub,
          Select: SelectStub,
          Accordion: AccordionStub,
          LoadingSpinner: true,
        },
      },
    })

    await flushPromises()
    await flushPromises()

    expect(loadAllOptions).toHaveBeenCalledWith({ includeUsers: false })
    expect(wrapper.text()).not.toContain('负责人')
    expect(wrapper.text()).not.toContain('请选择负责人')
    expect(wrapper.vm.form.userId).toBe('15')

    await wrapper
      .findAll('button')
      .find(button => button.text().includes('保存线索'))
      .trigger('click')
    await flushPromises()

    expect(updateLead).toHaveBeenCalledWith(
      '88',
      expect.objectContaining({
        title: '华智酒店年度合作',
        userId: 15,
      })
    )
    expect(routerPush).toHaveBeenCalledWith('/leads')
  })
})
