import { expect, it } from 'vitest'
import { buildParentData, pageFilters } from './pageFilters'

it('主表、树表和弹窗使用相同的日期、多选、模糊条件并保留零值', () => {
  expect(pageFilters({ qty: 0, active: false, empty: [], name: 'X', tags: [0, 1], steps: ['s1', 's2'], date: ['', '2026-01-01'] }, [
    { field: 'date', controlTypeCode: 'ControlType_Date' },
    { field: 'tags', controlTypeCode: 'ControlType_MultiSelect' },
    { field: 'steps', controlTypeCode: 'ControlType_MultiTreeSelect' },
    { field: 'name', controlTypeCode: 'ControlType_TextBox', isFuzzySearchable: true }
  ])).toEqual({ qty: 0, active: false, name: 'Fuzzy:X', tags: 'IN:0,1', steps: 'IN:s1,s2', date_end: '2026-01-01 23:59:59' })
})

it('结束日期补齐至当天末尾，保留手动指定的时间和零点', () => {
  const columns = [{ field: 'time', controlTypeCode: 'ControlType_DateTime' }]
  for (const end of ['2026-12-22', '2026-12-22 00:00:00', '2026-12-22 15:30:00']) {
    expect(pageFilters({ time: ['2026-12-22 00:00:00', end] }, columns)).toEqual({
      time_start: '2026-12-22 00:00:00',
      time_end: end === '2026-12-22' ? '2026-12-22 23:59:59' : end
    })
  }
})

it('多行粘贴按 IN 协议查询，去重空行后单项回退原规则，单行逗号保持原样', () => {
  const columns = [
    { field: 'barcode', controlTypeCode: 'ControlType_TextBox', isFuzzySearchable: true },
    { field: 'code', controlTypeCode: 'ControlType_TextBox' },
    { field: 'date', controlTypeCode: 'ControlType_Date' },
    { field: 'tags', controlTypeCode: 'ControlType_MultiSelect' }
  ]
  expect(pageFilters({ barcode: 'A001\nA002\nA001\n\nA003' }, columns)).toEqual({ barcode: 'IN:A001,A002,A003' })
  expect(pageFilters({ barcode: 'A001\n\n' }, columns)).toEqual({ barcode: 'Fuzzy:A001' })
  expect(pageFilters({ code: 'A001\nA002' }, columns)).toEqual({ code: 'IN:A001,A002' })
  expect(pageFilters({ code: 'A001,A002' }, columns)).toEqual({ code: 'A001,A002' })
  expect(pageFilters({ date: ['2026-01-01', '2026-01-02'], tags: ['x', 'y'] }, columns)).toEqual({
    date_start: '2026-01-01',
    date_end: '2026-01-02 23:59:59',
    tags: 'IN:x,y'
  })
})

it('多字段关联优先读取行字段，缺失时读取树节点数据', () => {
  expect(buildParentData({ id: 0, data: { id: 1, site: 'A' } }, [
    { sourceField: 'id' }, { sourceField: 'site' }
  ])).toEqual({ id: 0, site: 'A' })
  expect(buildParentData({}, [])).toBeUndefined()
})
