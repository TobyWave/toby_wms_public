import { describe, expect, it } from 'vitest'
import type { ColumnConfig } from '../system/types/menuConfig'
import { summarizeRules } from './diagnosis'

const column: ColumnConfig = {
  field: 'hours', columnName: '静置时长', controlTypeCode: 'ControlType_TextBox',
  colorRules: [{ scope: 'row', field: 'hours', operator: 'gt', valueType: 'literal', value: '48', color: '#cc0000' }]
}
const rows = [{ hours: 49, internalCode: 'private' }, { hours: 48 }, { hours: 60 }]

describe('整行诊断摘要', () => {
  it('仅汇总当前范围，不携带行数据', () => {
    expect(summarizeRules([column], rows)).toBe('静置时长 > 48（2 条）')
    expect(summarizeRules([column], rows.slice(1, 2))).toBe('')
  })
  it('忽略隐藏字段，单列规则优先，重复行规则只计算一次', () => {
    expect(summarizeRules([{ ...column, isHidden: true }], rows)).toBe('')
    const rule = column.colorRules![0]
    expect(summarizeRules([{ ...column, colorRules: [{ ...rule, scope: 'column' }, rule] }], rows)).toBe('')
    expect(summarizeRules([column, column], rows)).toBe('静置时长 > 48（2 条）')
  })
})
