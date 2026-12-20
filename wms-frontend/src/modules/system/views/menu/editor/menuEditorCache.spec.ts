import { expect, it } from 'vitest'
import { createMenuEditorCache } from './menuEditorCache'
import type { Menu } from '@/modules/system/api/menu'

const menu = (id: string, revision: string, sqlText = 'select 1'): Menu => ({
  id, revision, pageName: id, typeCode: 'MenuType_Menu', sqlText, configJson: '{"columnList":[]}'
})

it('按 revision 命中缓存，版本变化后丢弃旧数据', () => {
  const cache = createMenuEditorCache({ maxEntries: 2, maxBytes: 1024 * 1024 })
  cache.set(menu('1', 'aaa'))
  expect(cache.get('1', 'aaa')?.sqlText).toBe('select 1')
  expect(cache.get('1', 'bbb')).toBeNull()
})

it('超出条目上限时淘汰最久未使用项，失效后全部清空', () => {
  const cache = createMenuEditorCache({ maxEntries: 2, maxBytes: 1024 * 1024 })
  cache.set(menu('1', 'a'))
  cache.set(menu('2', 'b'))
  cache.get('1', 'a')
  cache.set(menu('3', 'c'))
  expect(cache.get('2', 'b')).toBeNull()
  expect(cache.get('1', 'a')?.id).toBe('1')
  cache.invalidate()
  expect(cache.size().entries).toBe(0)
})

it('单项超过容量时不缓存', () => {
  const cache = createMenuEditorCache({ maxBytes: 100 })
  cache.set(menu('1', 'a', 'x'.repeat(1024)))
  expect(cache.size()).toEqual({ entries: 0, bytes: 0 })
})
