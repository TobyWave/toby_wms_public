import { describe, expect, it } from 'vitest'
import { cellColorStyle } from './cellColor'
import type { CellColorRule } from './api/menu'

function styleFor(colorRules: CellColorRule[]) {
  const style = cellColorStyle([{ field: 'severity', controlTypeCode: 'ControlType_String', colorRules }])!
  return (row: Record<string, unknown>, property = 'severity') => style({ row, column: { property } })
}

describe('单元格条件颜色', () => {
  it('整行规则应用到其他列及选择、操作列，行数据变化时重新匹配', () => {
    const rule: CellColorRule = {
      field: 'aging', operator: 'gt', valueType: 'field', value: 'max', color: '#C62828', scope: 'row'
    }
    const style = cellColorStyle([{ field: 'aging', isHidden: true, controlTypeCode: 'ControlType_TextBox', colorRules: [rule] }])!
    const row = { aging: 101, max: 100 }
    expect(style({ row, column: { property: 'barcode' } }).color).toBe(rule.color)
    expect(style({ row, column: {} }).color).toBe(rule.color)
    row.aging = 99
    expect(style({ row, column: {} })).toEqual({})
  })

  it('同列只取首条有效规则，跨列时单列优先，整行按列顺序匹配', () => {
    const rule: CellColorRule = {
      field: 'state', operator: 'eq', valueType: 'literal', value: '异常', color: '#C62828', scope: 'row'
    }
    const col = { field: 'a', controlTypeCode: 'ControlType_TextBox' }
    const style = cellColorStyle([
      { ...col, colorRules: [{ ...rule, color: 'invalid' }, { ...rule, scope: 'column', color: '#2259B0' }, rule] },
      { ...col, field: 'b', colorRules: [{ ...rule, color: '#167446' }] },
      { ...col, field: 'c', colorRules: [rule] }
    ])!
    const row = { state: '异常' }
    expect(style({ row, column: { property: 'a' } }).color).toBe('#2259B0')
    expect(style({ row, column: { property: 'c' } }).color).toBe('#167446')
    expect(style({ row, column: { property: 'other' } }).color).toBe('#167446')
  })

  it('仅对指定列的预警等级着色', () => {
    const style = styleFor([
      { field: 'severity', operator: 'eq', valueType: 'literal', value: '超过上限', color: '#C62828' },
      { field: 'severity', operator: 'eq', valueType: 'literal', value: '将超上限', color: '#AC5100' }
    ])
    expect(style({ severity: '超过上限' }).color).toBe('#C62828')
    expect(style({ severity: '将超上限' }).color).toBe('#AC5100')
    expect(style({ severity: '正常' })).toEqual({})
    expect(style({ severity: '超过上限' }, 'barcode')).toEqual({})
  })

  it('按数字比较两列，优先使用第一条匹配规则，跳过无效数据', () => {
    const style = styleFor([
      { field: 'aging', operator: 'gt', valueType: 'field', value: 'max', color: '#C62828' },
      { field: 'aging', operator: 'ge', valueType: 'field', value: 'max', color: '#AC5100' }
    ])
    expect(style({ aging: '100', max: '99' }).color).toBe('#C62828')
    expect(style({ aging: 0, max: 0 }).color).toBe('#AC5100')
    for (const max of [101, null, undefined, '', ' ', '无']) expect(style({ aging: 100, max })).toEqual({})
  })
})
