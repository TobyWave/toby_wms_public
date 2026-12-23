import { describe, expect, it } from 'vitest'
import type { ColumnConfig } from '../system/types/menuConfig'
import { describeDraftChanges } from './draftDiff'

const col = (partial: Partial<ColumnConfig> & Pick<ColumnConfig, 'field'>): ColumnConfig => ({
  controlTypeCode: 'ControlType_String', ...partial
})

describe('配置草稿差异', () => {
  it('列出 SQL、新增列、列名和颜色规则变化', () => {
    const changes = describeDraftChanges({
      sql: 'SELECT zone FROM demo_items',
      nextSql: 'SELECT zone, duration FROM demo_items',
      columns: [col({ field: 'zone', columnName: '分组' })],
      nextColumns: [
        col({ field: 'zone', columnName: '所属分组' }),
        col({
          field: 'duration', columnName: '静置时长',
          colorRules: [{ scope: 'row', field: 'duration', operator: 'gt', valueType: 'literal', value: '48', color: '#C62828' }]
        })
      ],
      removed: []
    })
    expect(changes).toEqual([
      'SQL 将更新',
      '列名 zone：分组 → 所属分组',
      '新增列 duration（静置时长）',
      '颜色规则 duration：整行 静置时长 > 48 → #C62828'
    ])
  })

  it('已有列未出现在新 SQL 时提示保留，确认移除后改为将删除', () => {
    const kept = describeDraftChanges({
      sql: 'SELECT zone, remark FROM demo_items',
      nextSql: 'SELECT zone FROM demo_items',
      columns: [col({ field: 'zone', columnName: '分组' }), col({ field: 'remark', columnName: '备注' })],
      nextColumns: [col({ field: 'zone', columnName: '分组' }), col({ field: 'remark', columnName: '备注' })],
      removed: [col({ field: 'remark', columnName: '备注' })]
    })
    expect(kept).toContain('SQL 将更新')
    expect(kept).toContain('列 remark（备注）未出现在新 SQL 中，已保留原配置')

    const dropped = describeDraftChanges({
      sql: 'SELECT zone, remark FROM demo_items',
      nextSql: 'SELECT zone FROM demo_items',
      columns: [col({ field: 'zone', columnName: '分组' }), col({ field: 'remark', columnName: '备注' })],
      nextColumns: [col({ field: 'zone', columnName: '分组' })],
      removed: [col({ field: 'remark', columnName: '备注' })],
      dropMissing: true
    })
    expect(dropped).toContain('将移除列 remark（备注）')
  })

  it('无变化时给出明确说明', () => {
    expect(describeDraftChanges({
      sql: 'SELECT zone FROM demo_items',
      nextSql: 'SELECT zone FROM demo_items',
      columns: [col({ field: 'zone', columnName: '分组' })],
      nextColumns: [col({ field: 'zone', columnName: '分组' })],
      removed: []
    })).toEqual(['SQL 与列配置无变化'])
  })
})
