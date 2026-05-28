import { mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it } from 'vitest'
import BaseHubRecordCommentPanel from '../components/BaseHubRecordCommentPanel.vue'

const fields = [
  {
    id: 11,
    name: '标题',
    fieldKey: 'title',
    fieldType: 'text',
    isPrimaryField: 1,
  },
  {
    id: 12,
    name: '状态',
    fieldKey: 'status',
    fieldType: 'select',
    configJson: JSON.stringify({
      select: {
        options: [
          { label: '待处理', value: 'todo' },
          { label: '进行中', value: 'doing' },
        ],
      },
    }),
  },
  {
    id: 13,
    name: '完成',
    fieldKey: 'done',
    fieldType: 'checkbox',
  },
  {
    id: 14,
    name: '关联记录',
    fieldKey: 'relatedRecords',
    fieldType: 'relation',
  },
  {
    id: 16,
    name: '标签',
    fieldKey: 'tags',
    fieldType: 'multi_select',
    configJson: JSON.stringify({
      select: {
        options: [
          { label: '红色', value: 'red' },
          { label: '蓝色', value: 'blue' },
          { label: '绿色', value: 'green' },
        ],
      },
    }),
  },
  {
    id: 15,
    name: '创建时间',
    fieldKey: 'createdAtMeta',
    fieldType: 'created_at',
  },
]

const activeRow = {
  id: 1001,
  displayValue: '记录 A',
  values: {
    11: '原始标题',
    12: '待处理',
    13: '已勾选',
    14: '关联A',
    16: '红色, 蓝色',
    15: '2026-03-24 10:00:00',
  },
  raw: {
    id: 1001,
    cells: [
      { fieldId: 11, valueText: '原始标题' },
      { fieldId: 12, valueText: 'todo' },
      { fieldId: 13, valueText: 'true' },
      { fieldId: 14, valueJson: JSON.stringify([{ recordId: 201, label: '关联A' }]) },
      {
        fieldId: 16,
        valueJson: JSON.stringify([
          { value: 'red', label: '红色' },
          { value: 'blue', label: '蓝色' },
        ]),
      },
    ],
  },
}

function buildWrapper(extraProps = {}) {
  return mount(BaseHubRecordCommentPanel, {
    props: {
      activeRow,
      comments: [],
      fields,
      relationOptionsMap: {
        14: [
          { recordId: 201, label: '关联A' },
          { recordId: 202, label: '关联B' },
        ],
      },
      canComment: true,
      canEdit: true,
      members: [],
      ...extraProps,
    },
    global: {
      stubs: {
        FileUpload: {
          name: 'FileUpload',
          props: ['modelValue'],
          template:
            '<div class="file-upload-stub">{{ Array.isArray(modelValue) ? modelValue.length : 0 }}</div>',
        },
      },
    },
  })
}

describe('BaseHubRecordCommentPanel', () => {
  beforeEach(() => {
    localStorage.setItem('user', JSON.stringify({ id: 1 }))
  })

  it('shows selected record details and keeps system fields readonly', () => {
    const wrapper = buildWrapper({ canEdit: false })

    expect(wrapper.text()).toContain('当前记录：记录 A')
    expect(wrapper.findAll('.detail-field')).toHaveLength(5)
    expect(wrapper.findAll('.detail-readonly-value')).toHaveLength(5)
    expect(wrapper.text()).toContain('创建时间')
    expect(wrapper.text()).toContain('2026-03-24 10:00:00')
    expect(wrapper.find('button.comment-primary.inline').exists()).toBe(false)
    expect(wrapper.find('textarea.detail-textarea').exists()).toBe(false)
    expect(wrapper.find('select[multiple]').exists()).toBe(false)
  })

  it('emits update-record payload after editing detail fields', async () => {
    const wrapper = buildWrapper()

    await wrapper.get('textarea.detail-textarea').setValue('更新后的标题')
    const selectInputs = wrapper.findAll('select.detail-input:not([multiple])')
    await selectInputs[0].setValue('doing')
    await wrapper.get('input[type="checkbox"]').setValue(false)
    const multiSelects = wrapper.findAll('select[multiple]')
    await multiSelects[0].setValue(['202'])
    await multiSelects[1].setValue(['blue', 'green'])
    await wrapper.get('button.comment-primary.inline').trigger('click')

    expect(wrapper.emitted('update-record')).toEqual([
      [
        {
          recordId: 1001,
          values: {
            title: '更新后的标题',
            status: 'doing',
            done: false,
            tags: [
              { value: 'blue', label: '蓝色' },
              { value: 'green', label: '绿色' },
            ],
            relatedRecords: [{ recordId: 202, label: '关联B' }],
          },
        },
      ],
    ])
  })
})
