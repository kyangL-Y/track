import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import BaseHubFormPanel from '../components/BaseHubFormPanel.vue'

describe('BaseHubFormPanel', () => {
  it('emits create payload from configured form fields', async () => {
    const wrapper = mount(BaseHubFormPanel, {
      props: {
        canEdit: true,
        currentBase: { id: 1, name: 'Base A' },
        currentTable: { id: 9, name: '需求表' },
        viewConfig: {
          formFieldIds: [11, 12, 13, 14],
          formTitle: '需求收集',
          formDescription: '填写字段后提交',
          formSubmitLabel: '提交记录',
        },
        fields: [
          {
            id: 11,
            name: '标题',
            fieldKey: 'title',
            fieldType: 'text',
            isPrimaryField: 1,
          },
          {
            id: 12,
            name: '完成',
            fieldKey: 'done',
            fieldType: 'checkbox',
            configJson: JSON.stringify({
              checkbox: {
                checkedLabel: '已勾选',
                uncheckedLabel: '未勾选',
              },
            }),
          },
          {
            id: 13,
            name: '创建时间',
            fieldKey: 'createdAtMeta',
            fieldType: 'created_at',
          },
          {
            id: 14,
            name: '标签',
            fieldKey: 'tags',
            fieldType: 'multi_select',
            configJson: JSON.stringify({
              select: {
                options: [
                  { label: '高优先级', value: 'high' },
                  { label: '后端', value: 'backend' },
                ],
              },
            }),
          },
        ],
      },
    })

    await wrapper.get('textarea.basehub-textarea').setValue('新需求')
    await wrapper.get('.form-checkbox input[type="checkbox"]').setValue(true)
    await wrapper.get('select[multiple]').setValue(['high', 'backend'])
    await wrapper.get('form').trigger('submit.prevent')

    expect(wrapper.emitted('create-record')).toEqual([
      [
        {
          title: '新需求',
          done: true,
          tags: [
            { value: 'high', label: '高优先级' },
            { value: 'backend', label: '后端' },
          ],
        },
      ],
    ])
    expect(wrapper.get('textarea.basehub-textarea').element.value).toBe('')
    expect(wrapper.text()).not.toContain('创建时间')
  })
})
