import { ref } from 'vue'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useDetailRows } from './useDetailRows'
import { usePageOptions } from './usePageOptions'

const { query, source } = vi.hoisted(() => ({ query: vi.fn(), source: vi.fn() }))
vi.mock('./pageData', () => ({ queryPage: query }))
vi.mock('../api/menu', () => ({ menuApi: { queryDataSource: source } }))
vi.mock('@/utils/dictionaryLoader', () => ({ createDictionaryLoader: () => vi.fn() }))
vi.mock('element-plus', () => ({ ElMessage: { error: vi.fn(), warning: vi.fn() } }))

const column = { field: 'status', controlTypeCode: 'ControlType_Select', dataSource: 'SQL:SELECT status' }
const table = {
  tableName: 'items', tableLabel: '明细', sqlText: 'SELECT status FROM items',
  dataMapping: [{ sourceField: 'id', targetField: 'orderId' }]
}
const page = (id: number) => ({
  records: [{ id, status: true, deleted: false }], current: 1, size: 10, total: 1, pages: 1
})

beforeEach(() => { vi.resetAllMocks() })

describe('主从表加载', () => {
  it('从表排序独立，翻页保留，取消恢复默认值', async () => {
    query.mockResolvedValue(page(1))
    const data = useDetailRows({
      tables: ref([{ ...table, sortField: 'id', sortOrder: 'ASC' as const }, table]),
      parent: () => ({ id: 1 }), menuId: () => '8'
    })
    await data.changeSort(0, { prop: 'status', order: 'descending' })
    await data.changePage(0, 2)
    await data.changeSort(1, { prop: 'name', order: 'ascending' })
    await data.load(0)
    await data.changeSort(0, { prop: 'status', order: null })
    expect(query.mock.calls.map(([q]) => [q.detailTableIndex, q.pageNum, q.sortField, q.sortOrder])).toEqual([
      [0, 1, 'status', 'DESC'], [0, 2, 'status', 'DESC'], [1, 1, 'name', 'ASC'],
      [0, 1, 'status', 'DESC'], [0, 1, 'id', 'ASC']
    ])
  })

  it('切换主行后清空选择，旧请求最后返回也不能覆盖新行', async () => {
    let finish!: (value: ReturnType<typeof page>) => void
    query.mockReturnValueOnce(new Promise(resolve => { finish = resolve })).mockResolvedValueOnce(page(2))
    let id = 1
    const data = useDetailRows({ tables: ref([table]), parent: () => ({ id }), menuId: () => '8' })
    const first = data.changePage(0, 3)
    data.selection.value[0] = [{ id }]
    id = 2
    data.reset()
    expect(data.selection.value).toEqual({})
    await data.loadAll()
    finish(page(1))
    await first
    expect(query).toHaveBeenLastCalledWith(expect.objectContaining({ parentData: { id: 2 }, pageNum: 1 }))
    expect(data.rows.value[0][0]).toMatchObject({ id: 2, status: 1 })
    expect(data.autoColumns.value[0].map(col => col.field)).toEqual(['id', 'status'])
  })

  it('过期请求失败时不提前结束新请求的加载状态', async () => {
    let fail!: () => void
    let finish!: (value: ReturnType<typeof page>) => void
    query.mockReturnValueOnce(new Promise((_, reject) => { fail = () => reject(new Error('过期')) }))
      .mockReturnValueOnce(new Promise(resolve => { finish = resolve }))
    const data = useDetailRows({ tables: ref([table]), parent: () => ({ id: 1 }), menuId: () => '8' })
    const old = data.load(0)
    const latest = data.changePage(0, 2)
    fail()
    await old
    expect(data.loading.value[0]).toBe(true)
    finish(page(2))
    await latest
    expect(data.loading.value[0]).toBe(false)
  })

  it('树表跳过右侧主列表，翻页只查询对应从表', async () => {
    query.mockResolvedValue(page(1))
    const data = useDetailRows({
      tables: ref([table, table, table]), treeDetails: ref(true),
      parent: () => ({ id: 0, extra: 1 }), menuId: () => '8'
    })
    await data.loadAll()
    await data.changePage(2, 4)
    expect(query.mock.calls.map(([p]) => p.detailTableIndex)).toEqual([1, 2, 2])
    expect(query.mock.lastCall?.[0]).toMatchObject({ pageNum: 4, parentData: { id: 0 } })
  })

  it('弹窗传递按钮与父行数据，只显示配置列', async () => {
    query.mockResolvedValue(page(1))
    const data = useDetailRows({
      tables: ref([{ ...table, columnList: [column] }]), menuId: () => '8',
      parent: () => ({ data: { id: 1 } }), dialog: () => ({ parentButtonCode: 'show', locale: 'zh-CN' })
    })
    await data.changeSize(0, 500)
    expect(query.mock.lastCall?.[0]).toMatchObject({ parentButtonCode: 'show', parentData: { id: 1 }, pageSize: 500 })
    expect(data.rows.value[0]).toEqual([{ status: true }])
  })
})

describe('下拉选项', () => {
  it('工序路径弹窗的列表与行编辑共用路径类型，保存使用编码', async () => {
    const type = { ...column, field: 'type', dataSource: 'SQL:SELECT CODE AS value, DESCRIPTION AS label FROM type' }
    source.mockResolvedValueOnce([{ value: 'Normal', label: '正常' }, { value: 'Excep', label: '异常' },
      { value: 'Pick', label: '挑选' }])
    const data = usePageOptions(() => ({ menuId: '8', parentButtonCode: 'btn_detail_open_process_routes',
      dialog: true, main: [type], details: [] }))
    await data.preload()
    expect(data.options('type')).toEqual([{ id: 'Normal', text: '正常' }, { id: 'Excep', text: '异常' },
      { id: 'Pick', text: '挑选' }])
    expect(data.format({ type: 'Normal' }, type)).toBe('正常')
    expect(data.format({ act_status: '0' }, { field: 'act_status', controlTypeCode: 'ControlType_Boolean',
      useEnabledLabels: true })).toBe('禁用')
  })

  it('主表直接加载静态查询选项，保留零值与实际显示字符串', async () => {
    const dataSource = JSON.stringify([{ value: 0, label: '否' }, { value: '正常提交(Y)', label: '正常提交(Y)' }])
    const data = usePageOptions(() => ({ menuId: '8', main: [{ ...column, dataSource }], details: [] }))
    await data.preload()
    expect(data.options('status')).toEqual([{ id: 0, text: '否' }, { id: '正常提交(Y)', text: '正常提交(Y)' }])
  })

  it('隔离主从表同名字段，重置后忽略上一菜单的响应', async () => {
    let finish!: (items: unknown[]) => void
    source.mockReturnValueOnce(new Promise(resolve => { finish = resolve }))
      .mockResolvedValueOnce([]).mockResolvedValueOnce([{ value: 1, label: '主表' }])
      .mockResolvedValueOnce([{ value: 1, label: '从表' }])
    const data = usePageOptions(() => ({ menuId: '8', main: [column], details: [{ ...table, columnList: [column] }] }))
    const old = data.preload()
    data.reset()
    await data.preload()
    finish([{ value: 1, label: '旧菜单' }])
    await old
    expect(data.label('status', 1)).toBe('主表')
    expect(data.options('status', 0)).toEqual([{ id: 1, text: '从表' }])
    expect(source.mock.lastCall?.[0]).toMatchObject({ detailTableIndex: 0, columnField: 'status' })
  })
})
