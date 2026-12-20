import { expect, it } from 'vitest'
import { buildParentData, pageFilters } from './pageFilters'

it('主表、树表和弹窗使用相同的日期、多选、模糊条件并保留零值', () => {
  expect(pageFilters({ qty: 0, active: false, empty: [], name: 'X', tags: [0, 1], steps: ['s1', 's2'], date: ['', '2026-01-01'] }, [
    { field: 'date', controlTypeCode: 'ControlType_Date' },
    { field: 'tags', controlTypeCode: 'ControlType_MultiSelect' },
    { field: 'steps', controlTypeCode: 'ControlType_MultiTreeSelect' },
    { field: 'name', controlTypeCode: 'ControlType_TextBox', isFuzzySearchable: true }
  ])).toEqual({ qty: 0, active: false, name: 'Fuzzy:X', tags: 'IN:0,1', steps: 'IN:s1,s2', date_end: '2026-01-01' })
})

it('多字段关联优先读取行字段，缺失时读取树节点数据', () => {
  expect(buildParentData({ id: 0, data: { id: 1, site: 'A' } }, [
    { sourceField: 'id' }, { sourceField: 'site' }
  ])).toEqual({ id: 0, site: 'A' })
  expect(buildParentData({}, [])).toBeUndefined()
})
