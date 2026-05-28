import { mount } from '@vue/test-utils'
import { afterEach, describe, expect, it, vi } from 'vitest'
import BaseHubSidebar from '../components/BaseHubSidebar.vue'

describe('BaseHubSidebar', () => {
  afterEach(() => {
    delete window.$toast
  })

  it('shows explicit feedback when name is empty', async () => {
    const warning = vi.fn()
    window.$toast = { warning }

    const wrapper = mount(BaseHubSidebar, {
      props: {
        saving: false,
        loading: false,
        bases: [],
      },
    })

    await wrapper.get('form').trigger('submit.prevent')

    expect(warning).toHaveBeenCalledWith('请输入 Base 名称后再创建。')
    expect(wrapper.text()).toContain('请输入 Base 名称后再创建。')
    expect(wrapper.emitted('create-base')).toBeUndefined()
  })

  it('emits create-base payload and clears form on valid submit', async () => {
    const wrapper = mount(BaseHubSidebar, {
      props: {
        saving: false,
        loading: false,
        bases: [],
      },
    })

    expect(wrapper.get('button.basehub-primary').attributes('disabled')).toBeDefined()

    await wrapper.get('input.basehub-input').setValue(' 销售运营台账 ')
    await wrapper.get('textarea.basehub-textarea').setValue(' 团队共享数据 ')
    await wrapper.get('form').trigger('submit.prevent')

    expect(wrapper.emitted('create-base')).toEqual([
      [
        {
          name: '销售运营台账',
          description: '团队共享数据',
        },
      ],
    ])
    expect(wrapper.get('input.basehub-input').element.value).toBe('')
    expect(wrapper.get('textarea.basehub-textarea').element.value).toBe('')
  })
})
