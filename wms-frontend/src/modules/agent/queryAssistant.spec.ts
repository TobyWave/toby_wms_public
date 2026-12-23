import { describe, expect, it, vi } from 'vitest'
import { createQueryTarget, eligibleColumns } from './queryAssistant'
import { pageFilters } from '../system/composables/pageFilters'
import { createSnapshot, parseHeader, buildConfigToSave } from '../system/views/menu/editor/menuEditorSnapshot'

const text = { field: 'zone', columnName: '分组', isSearchable: true, controlTypeCode: 'ControlType_String', isFuzzySearchable: true }
const columns = [text, { field: 'qty', controlTypeCode: 'ControlType_Number', isSearchable: true },
  { field: 'day', controlTypeCode: 'ControlType_Date', isSearchable: true }]
const settings = { enabled: true, fields: ['zone', 'qty', 'day'], description: '项目', examples: ['查 A 区'] }
const filters = [
  { field: 'zone', operator: 'contains', value: 'A' },
  { field: 'qty', operator: 'number', value: '0' },
  { field: 'day', operator: 'date', value: '2026-12-01', end: '2026-12-21' }
]

describe('菜单授权筛选', () => {
  it('只允许显式启用的匹配字段', () => {
    expect(eligibleColumns([text, { ...text, isHidden: true }, { ...text, isSearchable: false },
      { ...text, field: 'password' }, { ...text, field: 'date_start' }, { ...text, controlTypeCode: 'ControlType_Select' }])).toEqual([text])
    expect(createQueryTarget(undefined, columns, {}, vi.fn(), vi.fn())).toBeUndefined()
  })

  it('确认时才回填，保留原条件，复用查询编码', async () => {
    const form = { sku: 'B', zone: 'old' }
    const target = createQueryTarget(settings, columns, form, async () => ({ filters }), async patch => { Object.assign(form, patch) })!
    const preview = await target.propose('A')
    expect(preview.lines).toContain('分组 包含 A')
    expect(form.zone).toBe('old')
    await preview.apply()
    expect(pageFilters(form, columns)).toEqual({ sku: 'B', zone: 'Fuzzy:A', qty: 0, day_start: '2026-12-01', day_end: '2026-12-21 23:59:59' })
  })

  it('拒绝过期和不符合授权的条件', async () => {
    const form = { zone: 'old' }
    const apply = vi.fn()
    const target = createQueryTarget(settings, columns, form, async () => ({ filters }), apply)!
    const preview = await target.propose('A')
    form.zone = 'new'
    await expect(preview.apply()).rejects.toThrow()
    const limited = createQueryTarget({ ...settings, fields: ['zone'] }, columns, form, async () => ({ filters }), apply)!
    await expect(limited.propose('A')).rejects.toThrow()
    expect(apply).not.toHaveBeenCalled()
  })

  it('简单页往返保留旧布局及未编辑的列', () => {
    const snapshot = createSnapshot(JSON.stringify({ layout: { custom: 9 }, columnList: columns }))
    const result = buildConfigToSave(snapshot, {
      pageType: 'simple', layout: { assistant: settings }, flowConfig: {}, treeConfig: {}, treeMode: 'parent', isTreeMenu: false,
      tableSettings: { enableCheckbox: 0, enablePagination: 1, defaultPageSize: 10, sortField: '', sortOrder: 'ASC' },
      columnList: [], buttonList: [], detailTables: []
    })
    expect(parseHeader(createSnapshot(result), {}).layout.assistant).toEqual(settings)
    expect(JSON.parse(result).layout.custom).toBe(9)
    expect(JSON.parse(result).columnList).toEqual(columns)
  })
})
