import { describe, expect, it } from 'vitest'
import type { ColumnConfig } from '../system/types/menuConfig'
import { mergeDraftColumns } from './draftMerge'

const col = (partial: Partial<ColumnConfig> & Pick<ColumnConfig, 'field'>): ColumnConfig => ({
  controlTypeCode: 'ControlType_String', ...partial
})

describe('结构化草稿列合并', () => {
  it('按字段保留已有配置，并用草稿覆盖列名和颜色规则', () => {
    const existing = [
      col({ field: 'zone', columnName: '分组', width: '120', isSearchable: true }),
      col({ field: 'duration', columnName: '静置时长', colorRules: [
        { field: 'duration', operator: 'gt', valueType: 'literal', value: '24', color: '#AC5100' }
      ] })
    ]
    const generated = [
      col({ field: 'zone', columnName: 'zone' }),
      col({ field: 'duration', columnName: 'duration' }),
      col({ field: 'qty', columnName: 'qty' })
    ]
    const result = mergeDraftColumns(existing, generated, [
      { field: 'zone', columnName: '所属分组' },
      { field: 'duration', colorRules: [
        { scope: 'row', field: 'duration', operator: 'gt', valueType: 'literal', value: '48', color: '#C62828' }
      ] },
      { field: 'qty', columnName: '数量' }
    ])
    expect(result.columns.map(c => c.field)).toEqual(['zone', 'duration', 'qty'])
    expect(result.columns[0]).toMatchObject({ columnName: '所属分组', width: '120', isSearchable: true })
    expect(result.columns[1].colorRules?.[0]).toMatchObject({ value: '48', color: '#C62828', scope: 'row' })
    expect(result.columns[2]).toMatchObject({ field: 'qty', columnName: '数量' })
    expect(result.removed).toEqual([])
  })

  it('SQL 未返回的已有列默认保留，并单独列出待确认移除项', () => {
    const existing = [
      col({ field: 'zone', columnName: '分组' }),
      col({ field: 'remark', columnName: '备注', isHidden: true })
    ]
    const generated = [col({ field: 'zone', columnName: 'zone' })]
    const result = mergeDraftColumns(existing, generated, [])
    expect(result.columns.map(c => c.field)).toEqual(['zone', 'remark'])
    expect(result.columns[1]).toMatchObject({ columnName: '备注', isHidden: true })
    expect(result.removed.map(c => c.field)).toEqual(['remark'])
  })

  it('确认移除后才丢掉 SQL 中不存在的列', () => {
    const existing = [
      col({ field: 'zone', columnName: '分组' }),
      col({ field: 'remark', columnName: '备注' })
    ]
    const result = mergeDraftColumns(existing, [col({ field: 'zone' })], [], { dropMissing: true })
    expect(result.columns.map(c => c.field)).toEqual(['zone'])
    expect(result.removed.map(c => c.field)).toEqual(['remark'])
  })

  it('忽略草稿中 SQL 未返回的字段，避免凭空加列', () => {
    const result = mergeDraftColumns(
      [col({ field: 'zone' })],
      [col({ field: 'zone', columnName: 'zone' })],
      [{ field: 'ghost', columnName: '幽灵列' }]
    )
    expect(result.columns.map(c => c.field)).toEqual(['zone'])
    expect(result.unknownPlanFields).toEqual(['ghost'])
  })
})
