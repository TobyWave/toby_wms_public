import { expect, it } from 'vitest'
import { visibleRange } from '@/modules/system/views/menu/editor/menuEditorWindow'
import {
  buildConfigToSave,
  convertMasterColumns,
  createSnapshot,
  detailPlaceholders
} from '@/modules/system/views/menu/editor/menuEditorSnapshot'
import {
  autoScrollDelta,
  destinationIndex,
  insertIndexFromFixedRows,
  insertIndexFromRowRects,
  insertIndexFromVirtualScroller,
  isNoopMove,
  moveListItem,
  pointInRect
} from './listReorder'

it('插入线换算目标下标，原位松开不改顺序', () => {
  expect(destinationIndex(0, 3, 4)).toBe(2)
  expect(destinationIndex(3, 0, 4)).toBe(0)
  expect(destinationIndex(1, 1, 4)).toBe(1)
  expect(destinationIndex(1, 2, 4)).toBe(1)
  expect(isNoopMove(2, 2)).toBe(true)
  expect(isNoopMove(2, 3)).toBe(true)
  const rows = ['a', 'b', 'c', 'd']
  expect(moveListItem(rows, 0, 0)).toBe(false)
  expect(moveListItem(rows, 1, 2)).toBe(false)
  expect(rows).toEqual(['a', 'b', 'c', 'd'])
})

it('拖到列表首尾或跨过多行后保持其余相对顺序', () => {
  const rows = ['a', 'b', 'c', 'd']
  expect(moveListItem(rows, 0, 4)).toBe(true)
  expect(rows).toEqual(['b', 'c', 'd', 'a'])
  expect(moveListItem(rows, 3, 0)).toBe(true)
  expect(rows).toEqual(['a', 'b', 'c', 'd'])
  expect(moveListItem(rows, 1, 3)).toBe(true)
  expect(rows).toEqual(['a', 'c', 'b', 'd'])
})

it('取消或越界插入不改当前列表', () => {
  const rows = ['a', 'b', 'c']
  expect(moveListItem(rows, -1, 0)).toBe(false)
  expect(moveListItem(rows, 3, 0)).toBe(false)
  expect(rows).toEqual(['a', 'b', 'c'])
})

it('固定行高和真实行框都按中线决定插入位置', () => {
  expect(insertIndexFromFixedRows(-8, 72, 5)).toBe(0)
  expect(insertIndexFromFixedRows(20, 72, 5)).toBe(0)
  expect(insertIndexFromFixedRows(40, 72, 5)).toBe(1)
  expect(insertIndexFromFixedRows(72 * 5 + 10, 72, 5)).toBe(5)
  expect(insertIndexFromRowRects(15, [
    { top: 0, height: 40 },
    { top: 40, height: 40 },
    { top: 80, height: 40 }
  ])).toBe(0)
  expect(insertIndexFromRowRects(61, [
    { top: 0, height: 40 },
    { top: 40, height: 40 },
    { top: 80, height: 40 }
  ])).toBe(2)
  expect(insertIndexFromRowRects(200, [
    { top: 0, height: 40 },
    { top: 40, height: 40 }
  ])).toBe(2)
})

it('虚拟滚动按全局下标计算插入线，不受当前窗口起点影响', () => {
  const range = visibleRange(560, 224, 72, 40, 2)
  expect(range.start).toBeGreaterThan(0)
  const insertBefore = insertIndexFromVirtualScroller({
    clientY: 100,
    scrollerTop: 40,
    scrollTop: 560,
    headerHeight: 32,
    rowHeight: 72,
    total: 40
  })
  expect(insertBefore).toBe(insertIndexFromFixedRows(100 - 40 + 560 - 32, 72, 40))
  expect(insertBefore).toBeGreaterThanOrEqual(range.start)
  expect(insertBefore).toBeLessThanOrEqual(range.end)
})

it('靠近边缘时给出滚动步长，列表外落点视为取消', () => {
  expect(autoScrollDelta(10, 0, 200)).toBeLessThan(0)
  expect(autoScrollDelta(190, 0, 200)).toBeGreaterThan(0)
  expect(autoScrollDelta(80, 0, 200)).toBe(0)
  expect(pointInRect(20, 20, { top: 0, left: 0, right: 100, bottom: 100, height: 100 })).toBe(true)
  expect(pointInRect(140, 20, { top: 0, left: 0, right: 100, bottom: 100, height: 100 })).toBe(false)
})

it('列拖放后的保存顺序沿用编辑结果，并保留未知字段', () => {
  const snapshot = createSnapshot(JSON.stringify({
    columnList: [
      { field: 'sku', extraHint: 'keep-sku' },
      { field: 'name', extraHint: 'keep-name' },
      { field: 'qty', extraHint: 'keep-qty' }
    ]
  }))
  const columns = convertMasterColumns(snapshot)
  expect(moveListItem(columns, 2, 0)).toBe(true)
  const saved = JSON.parse(buildConfigToSave(snapshot, {
    pageType: 'simple',
    layout: { columns: 2 } as any,
    flowConfig: {},
    treeConfig: {},
    treeMode: 'parent',
    isTreeMenu: false,
    tableSettings: { enableCheckbox: 0, enablePagination: 1, defaultPageSize: 10, sortField: '', sortOrder: 'ASC' },
    columnList: columns,
    buttonList: [],
    detailTables: detailPlaceholders(snapshot)
  }))
  expect(saved.columnList.map((col: { field: string }) => col.field)).toEqual(['qty', 'sku', 'name'])
  expect(saved.columnList.map((col: { extraHint: string }) => col.extraHint)).toEqual(['keep-qty', 'keep-sku', 'keep-name'])
})

it('表单字段重排后按当前数组顺序写回 JSON', () => {
  const fields = [{ field: 'code' }, { field: 'name' }, { field: 'qty' }]
  expect(moveListItem(fields, 0, 3)).toBe(true)
  expect(JSON.parse(JSON.stringify(fields)).map((item: { field: string }) => item.field)).toEqual(['name', 'qty', 'code'])
})
