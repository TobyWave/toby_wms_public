import { describe, expect, it } from 'vitest'
import type { ColumnConfig } from '../system/types/menuConfig'
import { applySqlDraft, canApplyPlan } from './draftApply'

const columns: ColumnConfig[] = [
  { field: 'zone', columnName: '分组', controlTypeCode: 'ControlType_String' }
]

describe('配置助手应用结果', () => {
  it('SQL 模式应用草稿时原样返回传入列', () => {
    expect(applySqlDraft('SELECT zone FROM demo_items', columns)).toEqual({
      sql: 'SELECT zone FROM demo_items',
      columns
    })
  })

  it('结构化模式必须先完成校验预览才能应用', () => {
    expect(canApplyPlan({ previewed: false, dropMissing: false, removedCount: 0 })).toBe(false)
    expect(canApplyPlan({ previewed: true, dropMissing: false, removedCount: 1 })).toBe(true)
    expect(canApplyPlan({ previewed: true, dropMissing: true, removedCount: 1, confirmedDrop: false })).toBe(false)
    expect(canApplyPlan({ previewed: true, dropMissing: true, removedCount: 1, confirmedDrop: true })).toBe(true)
  })
})
