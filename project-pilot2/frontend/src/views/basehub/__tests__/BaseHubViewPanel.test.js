import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import BaseHubViewPanel from '../components/BaseHubViewPanel.vue'

function buildWrapper(overrides = {}) {
  const defaultProps = {
    canEdit: true,
    saving: false,
    fields: [
      { id: 11, name: '名称', fieldType: 'text', fieldKey: 'name' },
      {
        id: 12,
        name: '状态',
        fieldType: 'checkbox',
        fieldKey: 'status',
        configJson: JSON.stringify({
          checkbox: {
            checkedLabel: '启用',
            uncheckedLabel: '停用',
          },
        }),
      },
      {
        id: 13,
        name: '标签',
        fieldType: 'select',
        fieldKey: 'tag',
        configJson: JSON.stringify({
          select: {
            options: [
              { value: 'p0', label: 'P0' },
              { value: 'p1', label: 'P1' },
            ],
          },
        }),
      },
      {
        id: 14,
        name: '关联需求',
        fieldType: 'relation',
        fieldKey: 'relatedRecordIds',
        configJson: JSON.stringify({
          relation: { targetTableId: 99 },
        }),
      },
    ],
    relationOptionsMap: {
      14: [
        { recordId: 1001, label: '需求 A' },
        { recordId: 1002, label: '需求 B' },
      ],
    },
    views: [
      {
        id: 1,
        name: 'Grid',
        viewType: 'grid',
        configJson: JSON.stringify({
          layout: 'comfortable',
          visibleFieldIds: [11, 12, 13],
          frozenFieldId: 11,
          filters: [{ fieldId: 12, operator: 'equals', value: 'true' }],
          sorts: [],
        }),
      },
    ],
    activeView: {
      id: 1,
      name: 'Grid',
      viewType: 'grid',
      configJson: JSON.stringify({
        layout: 'comfortable',
        visibleFieldIds: [11, 12, 13],
        frozenFieldId: 11,
        filters: [{ fieldId: 12, operator: 'equals', value: 'true' }],
        sorts: [],
      }),
    },
  }

  return mount(BaseHubViewPanel, {
    props: {
      ...defaultProps,
      ...overrides,
    },
  })
}

describe('BaseHubViewPanel', () => {
  it('renders checkbox filter with status options', () => {
    const wrapper = buildWrapper()
    const selects = wrapper.findAll('.rule-row select')
    const valueSelect = selects[2]
    const optionsText = valueSelect.findAll('option').map(option => option.text())

    expect(optionsText).toContain('启用')
    expect(optionsText).toContain('停用')
  })

  it('switches to select options when filter field is select type', async () => {
    const wrapper = buildWrapper()
    const fieldSelect = wrapper.findAll('.rule-row select')[0]
    await fieldSelect.setValue('13')

    const valueSelect = wrapper.findAll('.rule-row select')[2]
    const optionsText = valueSelect.findAll('option').map(option => option.text())

    expect(optionsText).toContain('P0')
    expect(optionsText).toContain('P1')
  })

  it('hides value input when operator is empty', async () => {
    const wrapper = buildWrapper()
    const operatorSelect = wrapper.findAll('.rule-row select')[1]
    await operatorSelect.setValue('empty')

    const row = wrapper.find('.rule-row')
    expect(row.find('input').exists()).toBe(false)
    expect(row.findAll('select').length).toBe(2)
  })

  it('shows relation options when filter field is relation type', async () => {
    const wrapper = buildWrapper()
    const fieldSelect = wrapper.findAll('.rule-row select')[0]
    await fieldSelect.setValue('14')

    const valueSelect = wrapper.findAll('.rule-row select')[2]
    const optionsText = valueSelect.findAll('option').map(option => option.text())

    expect(optionsText).toContain('需求 A')
    expect(optionsText).toContain('需求 B')
  })

  it('resets relation filter operator to equals when switching field type', async () => {
    const wrapper = buildWrapper()
    const operatorSelect = wrapper.findAll('.rule-row select')[1]
    await operatorSelect.setValue('contains')

    const fieldSelect = wrapper.findAll('.rule-row select')[0]
    await fieldSelect.setValue('14')

    expect(wrapper.findAll('.rule-row select')[1].element.value).toBe('equals')
  })

  it('shows relation empty hint option when no relation records are available', async () => {
    const wrapper = buildWrapper({
      relationOptionsMap: { 14: [] },
    })
    const fieldSelect = wrapper.findAll('.rule-row select')[0]
    await fieldSelect.setValue('14')

    const valueOptionsText = wrapper
      .findAll('.rule-row select')[2]
      .findAll('option')
      .map(option => option.text())

    expect(valueOptionsText).toContain('暂无可选关联记录，请先在目标表创建记录')
  })
})
