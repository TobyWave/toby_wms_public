import { describe, expect, it } from 'vitest'
import {
  HELP_READ_PREFIX,
  collectMenuIds,
  helpReadKey,
  markHelpRead,
  readHelpVersion,
  unreadHelpMenus,
  type HelpUpdate,
} from './updates'

function memoryStorage(seed: Record<string, string> = {}) {
  const data = { ...seed }
  return {
    getItem: (key: string) => (key in data ? data[key] : null),
    setItem: (key: string, value: string) => { data[key] = value },
    data,
  }
}

describe('帮助已读版本存储', () => {
  it('按用户名、实际文档语言和菜单隔离，空用户名不写入', () => {
    const storage = memoryStorage()
    expect(helpReadKey('alice', 'zh-CN', '101')).toBe(HELP_READ_PREFIX + 'alice:zh-CN:101')
    markHelpRead('alice', 'zh-CN', '101', 3, storage)
    expect(readHelpVersion('alice', 'zh-CN', '101', storage)).toBe(3)
    expect(readHelpVersion('bob', 'zh-CN', '101', storage)).toBe(0)
    expect(readHelpVersion('alice', 'en-US', '101', storage)).toBe(0)
    expect(readHelpVersion('alice', 'zh-CN', '102', storage)).toBe(0)
    markHelpRead('  ', 'zh-CN', '101', 9, storage)
    expect(storage.data[HELP_READ_PREFIX + ':zh-CN:101']).toBeUndefined()
  })

  it('只提升已读版本，损坏值视为未读', () => {
    const storage = memoryStorage({ [helpReadKey('alice', 'zh-CN', '101')]: 'nope' })
    expect(readHelpVersion('alice', 'zh-CN', '101', storage)).toBe(0)
    markHelpRead('alice', 'zh-CN', '101', 2, storage)
    markHelpRead('alice', 'zh-CN', '101', 1, storage)
    expect(readHelpVersion('alice', 'zh-CN', '101', storage)).toBe(2)
  })
})

describe('帮助更新未读计算', () => {
  const updates: HelpUpdate[] = [
    { menuId: '101', locale: 'zh-CN', version: 2 },
    { menuId: '102', locale: 'en-US', version: 1 },
    { menuId: '103', locale: 'zh-CN', version: 0 },
  ]

  it('未读按实际文档语言比较已读版本，零版本不提醒', () => {
    const storage = memoryStorage()
    markHelpRead('alice', 'zh-CN', '101', 1, storage)
    expect([...unreadHelpMenus(updates, 'alice', storage)]).toEqual(['101', '102'])
    markHelpRead('alice', 'zh-CN', '101', 2, storage)
    expect([...unreadHelpMenus(updates, 'alice', storage)]).toEqual(['102'])
  })

  it('只保留当前菜单树中的授权菜单', () => {
    const storage = memoryStorage()
    const allowed = collectMenuIds([
      { id: '101', children: [{ id: '201' }] },
      { id: 102 },
    ])
    expect([...allowed].sort()).toEqual(['101', '102', '201'])
    expect([...unreadHelpMenus(updates, 'alice', storage, allowed)]).toEqual(['101', '102'])
    expect([...unreadHelpMenus(updates, 'alice', storage, new Set(['201']))]).toEqual([])
  })
})
