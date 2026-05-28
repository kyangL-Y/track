import { mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import DataGrid from '../index.vue'
import request from '@/utils/request'

let routerPush

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerPush }),
}))

vi.mock('@/utils/request', () => ({
  default: {
    get: vi.fn(),
  },
}))

async function flushPromises() {
  await Promise.resolve()
  await Promise.resolve()
  await Promise.resolve()
}

describe('DataGrid context helpers', () => {
  beforeEach(() => {
    vi.useRealTimers()
    vi.clearAllMocks()
    routerPush = vi.fn()
    window.history.pushState({}, '', '/projects')
    window.emitter = { emit: vi.fn() }
    localStorage.clear()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('merges request params, filters records locally and preserves custom detail/edit routes', async () => {
    request.get.mockResolvedValue({
      records: [
        {
          id: 88,
          name: '华住年度合作',
          status: '进行中',
          clientId: 7,
          clientName: '华住集团',
        },
        {
          id: 90,
          name: '其他客户项目',
          status: '已完成',
          clientId: 9,
          clientName: '其他客户',
        },
      ],
      total: 2,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
        requestParams: {
          clientId: '7',
          clientName: '华住集团',
        },
        recordFilter: record => String(record.clientId) === '7',
        detailRouteBuilder: id => ({
          path: `/projects/${id}`,
          query: {
            from: 'client-insights',
            returnTo: '/clients/7/insights',
            clientId: '7',
            clientName: '华住集团',
          },
        }),
        editRouteBuilder: id => ({
          path: `/projects/${id}/edit`,
          query: {
            from: 'client-insights',
            returnTo: '/clients/7/insights',
            clientId: '7',
            clientName: '华住集团',
          },
        }),
      },
    })

    await flushPromises()

    expect(request.get).toHaveBeenCalledWith('/projects', {
      params: {
        page: 1,
        size: 10,
        clientId: '7',
        clientName: '华住集团',
      },
    })
    expect(wrapper.text()).toContain('华住年度合作')
    expect(wrapper.text()).not.toContain('其他客户项目')
    expect(wrapper.text()).toContain('重置本地视图')

    const viewButton = wrapper
      .findAll('button')
      .find(button => button.attributes('aria-label') === '查看 华住年度合作')
    await viewButton.trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toEqual({
      path: '/projects/88',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })

    const editButton = wrapper
      .findAll('button')
      .find(button => button.attributes('aria-label') === '编辑 华住年度合作')
    await editButton.trigger('click')
    expect(routerPush.mock.calls.at(-1)[0]).toEqual({
      path: '/projects/88/edit',
      query: {
        from: 'client-insights',
        returnTo: '/clients/7/insights',
        clientId: '7',
        clientName: '华住集团',
      },
    })
  })

  it('ignores invalid local cache payloads and still restores current view state after success', async () => {
    const warnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {})
    localStorage.setItem('datagrids', '{invalid json')

    request.get.mockResolvedValue({
      records: [
        {
          id: 101,
          name: '缓存恢复验证项目',
          status: '进行中',
        },
      ],
      total: 1,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
      },
    })

    await flushPromises()

    expect(warnSpy).toHaveBeenCalled()
    expect(wrapper.text()).toContain('缓存恢复验证项目')
    expect(wrapper.text()).toContain('重置本地视图')
    warnSpy.mockRestore()
  })

  it('provides default search and pagination controls', async () => {
    request.get.mockResolvedValue({
      records: [
        {
          id: 111,
          name: '搜索项目',
          status: '进行中',
        },
      ],
      total: 1,
      pages: 1,
      current: 1,
      size: 10,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
      },
    })

    await flushPromises()
    const searchInput = wrapper.get('[data-test="datagrid-search-input"]')
    await searchInput.setValue('搜索')
    await wrapper.get('[data-test="datagrid-search-btn"]').trigger('click')
    await flushPromises()

    expect(request.get).toHaveBeenCalledTimes(2)
    const searchCall = request.get.mock.calls[1][1]
    expect(searchCall.params.keyword).toBe('搜索')
  })

  it('defaults to classic datagrid chrome and can opt back into workspace chrome', async () => {
    request.get.mockResolvedValue({
      records: [{ id: 1, name: '经典列表项目', status: '进行中' }],
      total: 1,
      pages: 1,
      current: 1,
      size: 10,
    })

    const classicWrapper = mount(DataGrid, {
      props: {
        src: '/projects',
      },
    })

    await flushPromises()

    expect(classicWrapper.text()).not.toContain('Grid Workspace')
    expect(classicWrapper.text()).not.toContain('Workspace Grid')

    const workspaceWrapper = mount(DataGrid, {
      props: {
        src: '/projects',
        workspaceStyle: true,
      },
    })

    await flushPromises()

    expect(workspaceWrapper.text()).toContain('Grid Workspace')
    expect(workspaceWrapper.text()).toContain('Workspace Grid')
  })

  it('updates per-page selection through defaults', async () => {
    request.get.mockResolvedValue({
      records: [{ id: 223, name: '分页项目' }],
      total: 1,
      pages: 1,
      current: 1,
      size: 10,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
      },
    })

    await flushPromises()
    await wrapper.get('[data-test="datagrid-page-size"]').setValue('50')
    await flushPromises()

    const lastCall = request.get.mock.calls.at(-1)[1]
    expect(lastCall.params.size).toBe(50)
  })

  it('honors explicit columns schema while keeping request flow intact', async () => {
    request.get.mockResolvedValue({
      records: [
        {
          id: 321,
          clientId: 'C-321',
          name: '自定义列项目',
          budget: 120000,
        },
      ],
      total: 1,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
        columns: [
          {
            key: 'clientId',
            label: '客户编号',
            sortable: true,
            width: '120px',
            align: 'center',
          },
          {
            key: 'name',
            label: '项目名称',
            sortable: true,
            width: '200px',
            align: 'left',
          },
          {
            index: 'budget',
            label: '预算',
            sortable: true,
            align: 'right',
          },
        ],
      },
    })

    await flushPromises()

    expect(wrapper.vm.available.columns.map(col => col.label)).toEqual([
      '客户编号',
      '项目名称',
      '预算',
    ])
    expect(wrapper.vm.available.columns[0].width).toBe('120px')
    expect(wrapper.vm.available.columns[0].align).toBe('center')
    expect(wrapper.vm.visibleColumns.map(col => col.index)).toEqual(['clientId', 'name', 'budget'])
    expect(wrapper.vm.visibleColumns[2].align).toBe('right')
    expect(request.get).toHaveBeenCalledWith('/projects', {
      params: expect.objectContaining({ page: 1, size: 10 }),
    })

    const sortButton = wrapper
      .findAll('button')
      .find(button => button.attributes('aria-label') === '按预算排序')
    await sortButton.trigger('click')
    await flushPromises()

    expect(request.get.mock.calls.at(-1)[1].params.sortBy).toBe('budget')
  })

  it('renders configured headers even when the api returns no records', async () => {
    request.get.mockResolvedValue({
      records: [],
      total: 0,
      pages: 1,
      current: 1,
      size: 10,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
        columns: [
          { key: 'name', label: '项目名称' },
          { key: 'status', label: '状态' },
        ],
      },
    })

    await flushPromises()

    const headers = wrapper.findAll('.dg-header-cell').map(cell => cell.text())
    expect(headers).toEqual(expect.arrayContaining(['项目名称', '状态', '操作']))
    expect(wrapper.text()).toContain('暂无数据')
  })

  it('renders sticky selection column and first visible column classes', async () => {
    request.get.mockResolvedValue({
      records: [{ id: 8, name: '固定列项目', status: '进行中' }],
      total: 1,
      pages: 1,
      current: 1,
      size: 10,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
        columns: [
          { key: 'name', label: '名称' },
          { key: 'status', label: '状态' },
        ],
      },
    })

    await flushPromises()

    const stickyHeaderCheck = wrapper.get('[data-test="datagrid-sticky-check-header"]')
    expect(stickyHeaderCheck.classes()).toContain('dg-sticky-check')

    const stickyFirstHeader = wrapper.get('[data-test="datagrid-sticky-first-header"]')
    expect(stickyFirstHeader.classes()).toContain('dg-sticky-first-col')
    expect(stickyFirstHeader.attributes('style')).toContain('left: 40px')

    const stickyBodyCheck = wrapper.get('[data-test="datagrid-sticky-check-cell"]')
    expect(stickyBodyCheck.classes()).toContain('dg-sticky-check')

    const stickyFirstCell = wrapper.get('[data-test="datagrid-sticky-first-cell"]')
    expect(stickyFirstCell.classes()).toContain('dg-sticky-first-col')
    expect(stickyFirstCell.attributes('style')).toContain('left: 40px')
  })

  it('toggles columns from menu and keeps at least one visible column', async () => {
    request.get.mockResolvedValue({
      records: [{ id: 1, name: '菜单列项目', status: '进行中' }],
      total: 1,
      pages: 1,
      current: 1,
      size: 10,
    })

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
        columns: [
          { key: 'name', label: '名称' },
          { key: 'status', label: '状态' },
        ],
      },
    })

    await flushPromises()

    await wrapper.get('[data-test="datagrid-column-menu-trigger"]').trigger('click')
    expect(wrapper.get('[data-test="datagrid-column-menu"]').exists()).toBe(true)

    await wrapper.get('[data-test="datagrid-column-toggle-status"]').setValue(false)
    await flushPromises()

    expect(wrapper.vm.visibleColumns.map(col => col.index)).toEqual(['name'])

    const headerLabels = wrapper.findAll('.dg-header-cell').map(cell => cell.text())
    expect(headerLabels).toContain('名称')
    expect(headerLabels).not.toContain('状态')

    const nameToggle = wrapper.get('[data-test="datagrid-column-toggle-name"]')
    expect(nameToggle.attributes('disabled')).toBeDefined()
    expect(wrapper.vm.visibleColumns.map(col => col.index)).toEqual(['name'])
  })

  it('persists column order and width to local cache and restores them after remount', async () => {
    request.get.mockResolvedValue({
      records: [{ id: 11, name: '列配置项目', status: '进行中', budget: 3000 }],
      total: 1,
      pages: 1,
      current: 1,
      size: 10,
    })

    const props = {
      src: '/projects',
      columns: [
        { key: 'name', label: '名称' },
        { key: 'status', label: '状态' },
        { key: 'budget', label: '预算' },
      ],
    }

    const firstMount = mount(DataGrid, { props })
    await flushPromises()

    await firstMount.get('[data-test="datagrid-column-menu-trigger"]').trigger('click')
    await firstMount.get('[data-test="datagrid-column-move-down-name"]').trigger('click')
    await firstMount.get('[data-test="datagrid-column-width-status"]').setValue('210')
    await firstMount.get('[data-test="datagrid-column-width-status"]').trigger('change')
    await flushPromises()

    expect(firstMount.vm.available.columns.map(col => col.index)).toEqual([
      'status',
      'name',
      'budget',
    ])
    expect(firstMount.vm.available.columns.find(col => col.index === 'status').width).toBe('210px')

    const storedAfterConfig = JSON.parse(localStorage.getItem('datagrids'))
    const currentEntry = storedAfterConfig.find(entry => entry.src === '/projects')
    expect(currentEntry.available.columns.map(col => col.index)).toEqual([
      'status',
      'name',
      'budget',
    ])
    expect(currentEntry.available.columns.find(col => col.index === 'status').width).toBe('210px')

    firstMount.unmount()

    const secondMount = mount(DataGrid, { props })
    await flushPromises()

    expect(secondMount.vm.available.columns.map(col => col.index)).toEqual([
      'status',
      'name',
      'budget',
    ])
    expect(secondMount.vm.available.columns.find(col => col.index === 'status').width).toBe('210px')
  })

  it('prunes expired local cache entries before persisting the current context', async () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-03-20T12:00:00.000Z'))

    localStorage.setItem(
      'datagrids',
      JSON.stringify([
        {
          src: '/projects',
          cacheKey: '{"src":"/projects","query":[],"requestParams":[]}',
          touchedAt: '2026-03-01T09:00:00.000Z',
          requestCount: 2,
          available: { columns: [], records: [], actions: [], massActions: [], meta: {} },
          applied: {
            massActions: { meta: { mode: 'none', action: null }, indices: [], value: null },
            pagination: { page: 1, perPage: 10 },
            sort: { column: null, order: null },
            filters: { columns: [{ index: 'all', value: [] }] },
            savedFilterId: null,
          },
          lastSuccessful: {
            updatedAt: '2026-03-01T09:00:00.000Z',
            available: { columns: [], records: [] },
            applied: {},
          },
        },
        {
          src: '/projects',
          cacheKey: '{"src":"/projects","query":[],"requestParams":[["clientId","9"]]}',
          touchedAt: '2026-03-20T10:00:00.000Z',
          requestCount: 1,
          available: {
            columns: [],
            records: [{ id: 9, name: '保留缓存' }],
            actions: [],
            massActions: [],
            meta: {},
          },
          applied: {
            massActions: { meta: { mode: 'none', action: null }, indices: [], value: null },
            pagination: { page: 1, perPage: 10 },
            sort: { column: null, order: null },
            filters: { columns: [{ index: 'all', value: [] }] },
            savedFilterId: null,
          },
          lastSuccessful: {
            updatedAt: '2026-03-20T10:00:00.000Z',
            available: { columns: [], records: [{ id: 9, name: '保留缓存' }] },
            applied: {},
          },
        },
      ])
    )

    request.get.mockResolvedValue({
      records: [
        {
          id: 202,
          name: '部署前缓存清理验证',
          status: '进行中',
        },
      ],
      total: 1,
    })

    mount(DataGrid, {
      props: {
        src: '/projects',
        requestParams: {
          clientId: '7',
        },
      },
    })

    await flushPromises()

    const stored = JSON.parse(localStorage.getItem('datagrids'))
    expect(stored).toHaveLength(2)
    expect(stored.some(entry => entry.touchedAt === '2026-03-01T09:00:00.000Z')).toBe(false)
    expect(stored.some(entry => entry.cacheKey.includes('"clientId","9"'))).toBe(true)
    expect(stored.some(entry => entry.cacheKey.includes('"clientId","7"'))).toBe(true)
  })

  it('isolates local cache by context and falls back to the last successful snapshot on fetch failure', async () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-03-16T20:40:00.000Z'))

    localStorage.setItem(
      'datagrids',
      JSON.stringify([
        {
          src: '/projects',
          cacheKey:
            '{"src":"/projects","query":[],"requestParams":[["clientId","7"],["clientName","华住集团"]]}',
          requestCount: 1,
          available: {
            columns: [{ index: 'name', label: '名称', sortable: true }],
            records: [{ id: 88, name: '华住年度合作' }],
            actions: [],
            massActions: [],
            meta: { primary_column: 'id', total: 1, per_page: 10, current_page: 1, last_page: 1 },
          },
          applied: {
            massActions: { meta: { mode: 'none', action: null }, indices: [], value: null },
            pagination: { page: 1, perPage: 10 },
            sort: { column: 'name', order: 'asc' },
            filters: { columns: [{ index: 'all', value: [] }] },
            savedFilterId: null,
          },
          lastSuccessful: {
            updatedAt: '2026-03-16T12:40:00.000Z',
            available: {
              columns: [{ index: 'name', label: '名称', sortable: true }],
              records: [{ id: 88, name: '华住年度合作' }],
              actions: [],
              massActions: [],
              meta: { primary_column: 'id', total: 1, per_page: 10, current_page: 1, last_page: 1 },
            },
            applied: {
              massActions: { meta: { mode: 'none', action: null }, indices: [], value: null },
              pagination: { page: 1, perPage: 10 },
              sort: { column: 'name', order: 'asc' },
              filters: { columns: [{ index: 'all', value: [] }] },
              savedFilterId: null,
            },
          },
        },
        {
          src: '/projects',
          cacheKey:
            '{"src":"/projects","query":[],"requestParams":[["clientId","9"],["clientName","其他客户"]]}',
          requestCount: 1,
          available: {
            columns: [{ index: 'name', label: '名称', sortable: true }],
            records: [{ id: 90, name: '其他客户项目' }],
            actions: [],
            massActions: [],
            meta: { primary_column: 'id', total: 1, per_page: 10, current_page: 1, last_page: 1 },
          },
          applied: {
            massActions: { meta: { mode: 'none', action: null }, indices: [], value: null },
            pagination: { page: 1, perPage: 10 },
            sort: { column: 'id', order: 'desc' },
            filters: { columns: [{ index: 'all', value: [] }] },
            savedFilterId: null,
          },
          lastSuccessful: {
            updatedAt: '2026-03-16T12:41:00.000Z',
            available: {
              columns: [{ index: 'name', label: '名称', sortable: true }],
              records: [{ id: 90, name: '其他客户项目' }],
              actions: [],
              massActions: [],
              meta: { primary_column: 'id', total: 1, per_page: 10, current_page: 1, last_page: 1 },
            },
            applied: {
              massActions: { meta: { mode: 'none', action: null }, indices: [], value: null },
              pagination: { page: 1, perPage: 10 },
              sort: { column: 'id', order: 'desc' },
              filters: { columns: [{ index: 'all', value: [] }] },
              savedFilterId: null,
            },
          },
        },
      ])
    )

    request.get.mockRejectedValue(new Error('network down'))

    const wrapper = mount(DataGrid, {
      props: {
        src: '/projects',
        requestParams: {
          clientId: '7',
          clientName: '华住集团',
        },
      },
    })

    await flushPromises()

    expect(request.get).toHaveBeenCalledWith('/projects', {
      params: {
        page: 1,
        size: 10,
        sortBy: 'name',
        sortOrder: 'asc',
        clientId: '7',
        clientName: '华住集团',
      },
    })
    expect(wrapper.text()).toContain('最新请求失败')
    expect(wrapper.text()).toContain('本地快照')
    expect(wrapper.text()).toContain('快照较旧')
    expect(wrapper.text()).toContain('最近成功同步：')
    expect(wrapper.text()).toContain('数据时效：约 8 小时前')
    expect(wrapper.text()).toContain('华住年度合作')
    expect(wrapper.text()).not.toContain('其他客户项目')

    await wrapper
      .findAll('button')
      .find(button => button.text() === '重置本地视图')
      .trigger('click')
    await flushPromises()

    const stored = JSON.parse(localStorage.getItem('datagrids'))
    expect(stored).toHaveLength(1)
    expect(stored[0].cacheKey).toContain('"clientId","9"')
  })
})
