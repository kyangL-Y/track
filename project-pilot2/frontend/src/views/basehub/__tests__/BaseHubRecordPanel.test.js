import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import { describe, expect, it } from 'vitest'
import BaseHubRecordPanel from '../components/BaseHubRecordPanel.vue'

function buildWrapper() {
  return mount(BaseHubRecordPanel, {
    props: {
      canEdit: true,
      fields: [
        {
          id: 11,
          name: '名称',
          fieldKey: 'name',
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
          configJson: JSON.stringify({
            checkbox: {
              checkedLabel: '已勾选',
              uncheckedLabel: '未勾选',
            },
          }),
        },
        {
          id: 14,
          name: '创建时间',
          fieldKey: 'createdAtMeta',
          fieldType: 'created_at',
        },
        {
          id: 15,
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
        {
          id: 16,
          name: '负责人',
          fieldKey: 'owners',
          fieldType: 'relation',
          configJson: JSON.stringify({
            relation: {
              targetTableId: 99,
            },
          }),
        },
      ],
      relationOptionsMap: {
        16: [
          { recordId: 101, label: '张三' },
          { recordId: 102, label: '李四' },
        ],
      },
      rows: [
        {
          id: 1,
          values: {
            11: '线索A',
            12: 'todo',
            13: '未勾选',
            14: '2026-03-24T10:00:00',
            15: '高优先级',
            16: '张三',
          },
          raw: {
            cells: [
              { fieldId: 11, valueText: '线索A' },
              { fieldId: 12, valueText: 'todo' },
              { fieldId: 13, valueText: 'false' },
              { fieldId: 15, valueJson: JSON.stringify([{ value: 'high', label: '高优先级' }]) },
              { fieldId: 16, valueJson: JSON.stringify([{ recordId: 101, label: '张三' }]) },
            ],
          },
        },
        {
          id: 2,
          values: {
            11: '线索B',
            12: 'doing',
            13: '已勾选',
            14: '2026-03-24T11:00:00',
            15: '后端',
            16: '李四',
          },
          raw: {
            cells: [
              { fieldId: 11, valueText: '线索B' },
              { fieldId: 12, valueText: 'doing' },
              { fieldId: 13, valueText: 'true' },
              { fieldId: 15, valueJson: JSON.stringify([{ value: 'backend', label: '后端' }]) },
              { fieldId: 16, valueJson: JSON.stringify([{ recordId: 102, label: '李四' }]) },
            ],
          },
        },
      ],
      currentBase: { id: 1, name: 'Base A' },
      currentTable: { id: 9, name: '主表' },
    },
    global: {
      stubs: {
        BaseHubRecordCommentPanel: true,
      },
    },
  })
}

describe('BaseHubRecordPanel', () => {
  it('emits batch update payload for selected rows', async () => {
    const wrapper = buildWrapper()

    await wrapper.findAll('.selection-col input[type="checkbox"]')[0].setValue(true)
    await wrapper.get('.batch-field-select').setValue('12')
    await nextTick()
    await wrapper.get('.batch-value-select').setValue('doing')
    await wrapper.get('.batch-apply-btn').trigger('click')

    expect(wrapper.emitted('batch-update-records')).toEqual([
      [{ recordIds: [1], values: { status: 'doing' } }],
    ])
  })

  it('emits batch delete payload for current visible selection', async () => {
    const wrapper = buildWrapper()

    await wrapper.get('.batch-toggle input[type="checkbox"]').setValue(true)
    await wrapper.get('.batch-delete-btn').trigger('click')

    expect(wrapper.emitted('batch-delete-records')).toEqual([[{ recordIds: [1, 2] }]])
  })

  it('emits checkbox batch update as boolean payload', async () => {
    const wrapper = buildWrapper()

    await wrapper.findAll('.selection-col input[type="checkbox"]')[0].setValue(true)
    await wrapper.get('.batch-field-select').setValue('13')
    await nextTick()
    await wrapper.get('.batch-value-select').setValue('true')
    await wrapper.get('.batch-apply-btn').trigger('click')

    expect(wrapper.emitted('batch-update-records')).toEqual([
      [{ recordIds: [1], values: { done: true } }],
    ])
  })

  it('emits create payload for multi select field', async () => {
    const wrapper = buildWrapper()

    await wrapper.get('input[placeholder="填写名称"]').setValue('新线索')
    await wrapper.findAll('select.basehub-select')[1].setValue(['high', 'backend'])
    await wrapper.get('form.basehub-record-form').trigger('submit.prevent')

    expect(wrapper.emitted('create-record')).toEqual([
      [
        {
          done: false,
          name: '新线索',
          tags: [
            { value: 'high', label: '高优先级' },
            { value: 'backend', label: '后端' },
          ],
        },
      ],
    ])
  })

  it('emits inline text edit payload on save', async () => {
    const wrapper = buildWrapper()
    const firstRowCells = wrapper.findAll('tbody tr.basehub-row')[0].findAll('td')

    await firstRowCells[2].trigger('dblclick')
    await wrapper.get('.inline-input').setValue('已更新线索A')
    await wrapper.get('.inline-action.primary').trigger('click')

    expect(wrapper.emitted('update-record')).toEqual([
      [{ recordId: 1, values: { name: '已更新线索A' } }],
    ])
  })

  it('emits inline multi select edit payload on save', async () => {
    const wrapper = buildWrapper()
    const firstRowCells = wrapper.findAll('tbody tr.basehub-row')[0].findAll('td')

    await firstRowCells[6].trigger('dblclick')
    await wrapper.get('select.inline-input[multiple]').setValue(['backend', 'high'])
    await wrapper.get('.inline-action.primary').trigger('click')

    expect(wrapper.emitted('update-record')).toEqual([
      [
        {
          recordId: 1,
          values: {
            tags: [
              { value: 'high', label: '高优先级' },
              { value: 'backend', label: '后端' },
            ],
          },
        },
      ],
    ])
  })

  it('emits inline relation edit payload on save', async () => {
    const wrapper = buildWrapper()
    const firstRowCells = wrapper.findAll('tbody tr.basehub-row')[0].findAll('td')

    await firstRowCells[7].trigger('dblclick')
    await wrapper.get('select.inline-input[multiple]').setValue(['101', '102'])
    await wrapper.get('.inline-action.primary').trigger('click')

    expect(wrapper.emitted('update-record')).toEqual([
      [
        {
          recordId: 1,
          values: {
            owners: [
              { recordId: 101, label: '张三' },
              { recordId: 102, label: '李四' },
            ],
          },
        },
      ],
    ])
  })

  it('saves inline edit with Enter and cancels with Escape or outside click', async () => {
    const wrapper = buildWrapper()
    const firstRowCells = wrapper.findAll('tbody tr.basehub-row')[0].findAll('td')

    await firstRowCells[2].trigger('dblclick')
    await wrapper.get('.inline-input').setValue('键盘提交')
    await wrapper.get('.inline-input').trigger('keydown.enter')

    expect(wrapper.emitted('update-record')).toEqual([
      [{ recordId: 1, values: { name: '键盘提交' } }],
    ])
    expect(wrapper.find('.inline-editor').exists()).toBe(false)

    await firstRowCells[2].trigger('dblclick')
    await wrapper.get('.inline-input').setValue('应被取消')
    await wrapper.get('.inline-input').trigger('keydown.esc')

    expect(wrapper.find('.inline-editor').exists()).toBe(false)
    expect(wrapper.emitted('update-record')).toHaveLength(1)

    await firstRowCells[2].trigger('dblclick')
    document.body.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true }))
    await nextTick()

    expect(wrapper.find('.inline-editor').exists()).toBe(false)
    expect(wrapper.emitted('update-record')).toHaveLength(1)
  })

  it('supports keyboard cell navigation with arrow keys', async () => {
    const wrapper = buildWrapper()
    const firstRowCells = wrapper.findAll('tbody tr.basehub-row')[0].findAll('td')

    await firstRowCells[2].trigger('click')
    expect(firstRowCells[2].classes()).toContain('is-cell-active')

    await firstRowCells[2].trigger('keydown', { key: 'ArrowRight' })
    await nextTick()
    expect(firstRowCells[3].classes()).toContain('is-cell-active')

    await firstRowCells[3].trigger('keydown', { key: 'ArrowDown' })
    await nextTick()
    const secondRowCells = wrapper.findAll('tbody tr.basehub-row')[1].findAll('td')
    expect(secondRowCells[3].classes()).toContain('is-cell-active')
  })

  it('emits update payload when pasting text into editable cell', async () => {
    const wrapper = buildWrapper()
    const firstRowCells = wrapper.findAll('tbody tr.basehub-row')[0].findAll('td')

    await firstRowCells[2].trigger('paste', {
      clipboardData: {
        getData: () => '粘贴线索A',
      },
    })

    expect(wrapper.emitted('update-record')).toEqual([
      [{ recordId: 1, values: { name: '粘贴线索A' } }],
    ])
  })
})
