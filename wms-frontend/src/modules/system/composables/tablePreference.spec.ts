import { afterEach, expect, it, vi } from 'vitest'
import {
  applyTablePreference,
  defaultTablePreference,
  loadTablePreference,
  saveTablePreference,
  tablePreferenceKey
} from './tablePreference'
import type { ColumnConfig } from '../types/menuConfig'

const columns: ColumnConfig[] = [
  { field: 'code', controlTypeCode: 'ControlType_TextBox', width: '80' },
  { field: 'name', controlTypeCode: 'ControlType_TextBox' },
  { field: 'qty', controlTypeCode: 'ControlType_Number' }
]

afterEach(() => {
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

it('按用户、菜单和范围生成持久化键', () => {
  expect(tablePreferenceKey('alice', '12', 'master')).toBe('wms:table-pref:v1:alice:12:master')
  expect(tablePreferenceKey('', '12', 'right')).toBe('wms:table-pref:v1:guest:12:right')
})

it('读写 localStorage，异常或缺失时回退默认值', () => {
  const store = new Map<string, string>()
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => store.get(key) ?? null,
    setItem: (key: string, value: string) => { store.set(key, value) }
  })
  const pref = { ...defaultTablePreference(), hiddenFields: ['name'], density: 'compact' as const }
  saveTablePreference('alice', '12', 'master', pref)
  expect(loadTablePreference('alice', '12', 'master')).toEqual(pref)

  vi.stubGlobal('localStorage', {
    getItem: () => { throw new Error('blocked') },
    setItem: () => { throw new Error('blocked') }
  })
  expect(loadTablePreference('alice', '12', 'master')).toEqual(defaultTablePreference())
  expect(() => saveTablePreference('alice', '12', 'master', pref)).not.toThrow()
})

it('隐藏列、固定列和列宽生效，菜单变更时忽略失效字段并保留至少一列', () => {
  const applied = applyTablePreference(columns, {
    hiddenFields: ['name', 'gone'],
    fixedLeftFields: ['qty', 'missing'],
    columnWidths: { code: 140, gone: 90 },
    density: 'loose'
  })
  expect(applied.map(col => col.field)).toEqual(['qty', 'code'])
  expect(applied[0].fixed).toBe('left')
  expect(applied[1].width).toBe('140')

  const kept = applyTablePreference(columns, {
    hiddenFields: ['code', 'name', 'qty'],
    fixedLeftFields: [],
    columnWidths: {},
    density: 'default'
  })
  expect(kept).toHaveLength(1)
  expect(kept[0].field).toBe('code')
})
