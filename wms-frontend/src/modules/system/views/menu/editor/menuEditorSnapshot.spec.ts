import { expect, it } from 'vitest'
import {
  buildConfigToSave,
  convertDetailSection,
  markDetailRemoved,
  convertMasterButtons,
  convertMasterColumns,
  createSnapshot,
  detailPlaceholders,
  parseHeader
} from './menuEditorSnapshot'

const raw = {
  customFlag: true,
  layout: { columns: 3 },
  columnList: [{ field: 'sku', columnName: 'SKU', extraHint: 'keep-col', controlTypeCode: 'ControlType_String' }],
  buttonList: [{
    buttonCode: 'btn_save',
    buttonName: '保存',
    typeCode: 'ButtonType_OperationButton',
    undocumented: 'keep-btn',
    pageConfig: { pageTitle: '弹窗', mystery: 1, columnList: [{ field: 'id', extra: true }] }
  }],
  detailTables: [{
    tableLabel: '明细',
    hiddenRule: 'keep-detail',
    columnList: [{ field: 'qty', extraDetail: 2 }],
    buttonList: [{ buttonCode: 'btn_d', undocumentedDetail: true }]
  }]
}

it('未访问的列、按钮、从表和未知字段可以无损往返', () => {
  const snapshot = createSnapshot(JSON.stringify(raw))
  const header = parseHeader(snapshot, { columns: 2 })
  expect(header.layout.columns).toBe(3)
  expect(detailPlaceholders(snapshot)[0].columnList).toEqual([])
  const saved = JSON.parse(buildConfigToSave(snapshot, {
    pageType: 'master_detail',
    layout: { columns: 3 },
    flowConfig: {},
    treeConfig: {},
    treeMode: 'parent',
    isTreeMenu: false,
    tableSettings: { enableCheckbox: 0, enablePagination: 1, defaultPageSize: 10, sortField: '', sortOrder: 'ASC' },
    columnList: [],
    buttonList: [],
    detailTables: detailPlaceholders(snapshot)
  }))
  expect(saved.customFlag).toBe(true)
  expect(saved.columnList[0].extraHint).toBe('keep-col')
  expect(saved.buttonList[0].undocumented).toBe('keep-btn')
  expect(saved.buttonList[0].pageConfig.mystery).toBe(1)
  expect(saved.detailTables[0].hiddenRule).toBe('keep-detail')
  expect(saved.detailTables[0].columnList[0].extraDetail).toBe(2)
})

it('访问后显式删除列或按钮会写回删除结果，并保留仍存在项的未知字段', () => {
  const snapshot = createSnapshot(JSON.stringify(raw))
  const columns = convertMasterColumns(snapshot)
  convertMasterButtons(snapshot)
  columns[0].columnName = '条目'
  const saved = JSON.parse(buildConfigToSave(snapshot, {
    pageType: 'simple',
    layout: {},
    flowConfig: {},
    treeConfig: {},
    treeMode: 'parent',
    isTreeMenu: false,
    tableSettings: { enableCheckbox: 0, enablePagination: 1, defaultPageSize: 10, sortField: '', sortOrder: 'ASC' },
    columnList: columns,
    buttonList: [],
    detailTables: detailPlaceholders(snapshot)
  }))
  expect(saved.columnList[0].columnName).toBe('条目')
  expect(saved.columnList[0].extraHint).toBe('keep-col')
  expect(saved.buttonList).toBeUndefined()
  expect(saved.detailTables[0].hiddenRule).toBe('keep-detail')
})

it('复杂菜单仅编辑 SQL 时保持所有未打开区块，删除中间从表后仍对应正确数据', () => {
  const cols = (n: number) => Array.from({ length: n }, (_, i) => ({ field: 'f' + i, custom: [i] }))
  const config = {
    columnList: cols(60),
    buttonList: Array.from({ length: 30 }, (_, i) => ({
      buttonCode: 'btn' + i, ...(i < 10 ? { pageConfig: { columnList: cols(20), extra: i } } : {})
    })),
    detailTables: Array.from({ length: 5 }, (_, i) => ({
      detailKey: 'd' + i, columnList: cols(40), buttonList: [{ buttonCode: 'b' + i, extra: i }]
    }))
  }
  const snapshot = createSnapshot(JSON.stringify(config))
  const state = {
    pageType: 'master_detail', layout: {}, flowConfig: {}, treeConfig: {}, treeMode: 'parent',
    isTreeMenu: false, tableSettings: {}, columnList: [], buttonList: [], detailTables: detailPlaceholders(snapshot)
  }
  expect(JSON.parse(buildConfigToSave(snapshot, state))).toMatchObject(config)
  state.detailTables.splice(1, 1)
  markDetailRemoved(snapshot, 1)
  state.detailTables[1].columnList = convertDetailSection(snapshot, 1, 'columns').columnList
  state.detailTables[1].columnList.splice(20, 1)
  const result = JSON.parse(buildConfigToSave(snapshot, state))
  expect(result.detailTables.map((d: any) => d.detailKey)).toEqual(['d0', 'd2', 'd3', 'd4'])
  expect(result.detailTables[1].columnList[20].field).toBe('f21')
  expect(result.detailTables[1].buttonList).toEqual(config.detailTables[2].buttonList)
})

it('无效配置不能当空表单保存', () => {
  for (const value of ['{', 'null', '[]', '{"columnList":{}}']) {
    const snapshot = createSnapshot(value)
    expect(snapshot.parseError).toBe(true)
    expect(() => buildConfigToSave(snapshot, {} as any)).toThrow()
  }
})
