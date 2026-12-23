import { describe, expect, it } from 'vitest'
import { normalizePlan } from './draftPlan'

describe('结构化草稿规范化', () => {
  it('保留 SQL、列名和合法颜色规则', () => {
    expect(normalizePlan({
      sql: '  SELECT zone, duration FROM demo_items  ',
      columns: [
        { field: 'zone', columnName: '分组' },
        { field: 'duration', colorRules: [
          { field: 'duration', operator: 'gt', valueType: 'literal', value: '48', color: '#C62828', scope: 'row' },
          { field: 'duration', operator: 'gt', valueType: 'literal', value: '48', color: 'red' }
        ] }
      ]
    })).toEqual({
      sql: 'SELECT zone, duration FROM demo_items',
      columns: [
        { field: 'zone', columnName: '分组' },
        { field: 'duration', colorRules: [
          { field: 'duration', operator: 'gt', valueType: 'literal', value: '48', color: '#C62828', scope: 'row' }
        ] }
      ]
    })
  })

  it('拒绝空 SQL 或缺少字段名的列', () => {
    expect(() => normalizePlan({ sql: '   ', columns: [] })).toThrow('草稿缺少有效 SQL')
    expect(() => normalizePlan({ sql: 'SELECT 1', columns: [{ field: '' }] })).toThrow('草稿列缺少字段名')
  })
})
