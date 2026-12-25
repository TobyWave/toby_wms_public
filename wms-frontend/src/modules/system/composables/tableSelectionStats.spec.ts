import { expect, it } from 'vitest'
import { computeSelectionStats } from './tableSelectionStats'
import type { ColumnConfig } from '../types/menuConfig'

const columns: ColumnConfig[] = [
  { field: 'id', controlTypeCode: 'ControlType_Number', isPrimaryKey: true },
  { field: 'hiddenQty', controlTypeCode: 'ControlType_Number', isHidden: true },
  { field: 'qty', controlTypeCode: 'ControlType_Number', columnName: '数量' },
  { field: 'weight', controlTypeCode: 'ControlType_Number', columnName: '重量' },
  { field: 'name', controlTypeCode: 'ControlType_TextBox' },
  { field: 'a', controlTypeCode: 'ControlType_Number' },
  { field: 'b', controlTypeCode: 'ControlType_Number' },
  { field: 'c', controlTypeCode: 'ControlType_Number' }
]

it('统计选中行数，并对可见数值列求和、消除浮点尾差', () => {
  const stats = computeSelectionStats(
    [
      { id: 1, qty: 0.1, weight: 1.2, name: 'A', hiddenQty: 9 },
      { id: 2, qty: 0.2, weight: '2.3', name: 'B', hiddenQty: 8 }
    ],
    columns,
    col => col.columnName || col.field
  )
  expect(stats.count).toBe(2)
  expect(stats.metrics.map(item => item.field)).toEqual(['qty', 'weight'])
  expect(stats.metrics[0]).toMatchObject({ label: '数量', numericCount: 2 })
  expect(stats.metrics[0].sum).toBe('0.3')
  expect(stats.metrics[1].sum).toBe('3.5')
})

it('最多展示前 4 个有数值的列，空选中返回零统计', () => {
  const rows = [{ qty: 1, weight: 2, a: 3, b: 4, c: 5 }]
  const stats = computeSelectionStats(rows, columns, col => col.field)
  expect(stats.metrics).toHaveLength(4)
  expect(stats.metrics.map(item => item.field)).toEqual(['qty', 'weight', 'a', 'b'])
  expect(computeSelectionStats([], columns, col => col.field)).toEqual({ count: 0, metrics: [] })
})

it('忽略非数值，千分位格式化较大合计', () => {
  const stats = computeSelectionStats(
    [{ qty: 'x', weight: 1200 }, { qty: 3, weight: 300 }],
    columns,
    col => col.field
  )
  expect(stats.metrics.find(item => item.field === 'qty')).toMatchObject({ sum: '3', numericCount: 1 })
  expect(stats.metrics.find(item => item.field === 'weight')?.sum).toBe('1,500')
})
