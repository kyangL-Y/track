import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import SmartTableToolbar from '../components/SmartTableToolbar.vue'

describe('SmartTableToolbar', () => {
  it('emits field visibility updates from the unified more workspace panel', async () => {
    Object.defineProperty(window, 'innerWidth', {
      configurable: true,
      writable: true,
      value: 1280,
    })

    const wrapper = mount(SmartTableToolbar, {
      props: {
        canManage: true,
        allFields: [
          { fieldKey: 'name', name: '名称' },
          { fieldKey: 'status', name: '状态' },
        ],
        hiddenFields: ['status'],
      },
      global: {
        stubs: {
          Teleport: true,
          SmartTableViewSettingsPanel: true,
        },
      },
    })

    window.dispatchEvent(new Event('resize'))
    await wrapper.get('.st-toolbar-dropdown-wrap .st-toolbar-btn').trigger('click')
    await nextTick()

    expect(wrapper.text()).toContain('整理当前视图')
    expect(wrapper.text()).toContain('字段可见性')

    await wrapper.get('.st-more-panel-toggle').trigger('click')
    await nextTick()

    const toggles = wrapper.findAll('.st-field-visibility-item')
    expect(toggles).toHaveLength(2)
    expect(toggles[0].text()).toContain('显示中')
    expect(toggles[1].text()).toContain('已隐藏')

    await toggles[1].trigger('click')

    expect(wrapper.emitted('toggle-field-visibility')).toEqual([['status']])
  })
})
