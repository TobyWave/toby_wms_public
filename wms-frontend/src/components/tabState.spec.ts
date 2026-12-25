import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  adjacentTabName,
  closeTabsByAction,
  loadTabSnapshots,
  saveTabSnapshots,
  toggleTabPinned,
  type TabLike
} from './tabState'

function memoryStorage() {
  const store = new Map<string, string>()
  return {
    getItem: (key: string) => store.get(key) ?? null,
    setItem: (key: string, value: string) => { store.set(key, value) },
    removeItem: (key: string) => { store.delete(key) }
  }
}

describe('tabState', () => {
  beforeEach(() => {
    vi.stubGlobal('sessionStorage', memoryStorage())
  })
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('按用户持久化页签并跳过首页与重复项', () => {
    const tabs: TabLike[] = [
      { name: 'Home', closable: false },
      { name: '101', closable: false, pinned: true },
      { name: '102', closable: true }
    ]
    saveTabSnapshots('alice', tabs)
    expect(loadTabSnapshots('alice')).toEqual([
      { name: '101', pinned: true },
      { name: '102', pinned: false }
    ])
    expect(loadTabSnapshots('bob')).toEqual([])
  })

  it('固定页签排在首页之后并禁止关闭，取消固定后恢复可关闭', () => {
    const initial: TabLike[] = [
      { name: 'Home', closable: false },
      { name: 'A', closable: true },
      { name: 'B', closable: true }
    ]
    const pinned = toggleTabPinned(initial, 'B')
    expect(pinned.map(t => t.name)).toEqual(['Home', 'B', 'A'])
    expect(pinned[1]).toMatchObject({ name: 'B', pinned: true, closable: false })

    const unpinned = toggleTabPinned(pinned, 'B')
    expect(unpinned.map(t => t.name)).toEqual(['Home', 'B', 'A'])
    expect(unpinned[1]).toMatchObject({ name: 'B', pinned: false, closable: true })
  })

  it('关闭其他/左侧/右侧/全部时均保护首页与固定页签', () => {
    const tabs: TabLike[] = [
      { name: 'Home', closable: false },
      { name: 'PIN', closable: false, pinned: true },
      { name: 'A', closable: true },
      { name: 'B', closable: true },
      { name: 'C', closable: true }
    ]
    expect(closeTabsByAction(tabs, 'B', 'close-other').map(t => t.name)).toEqual(['Home', 'PIN', 'B'])
    expect(closeTabsByAction(tabs, 'B', 'close-left').map(t => t.name)).toEqual(['Home', 'PIN', 'B', 'C'])
    expect(closeTabsByAction(tabs, 'B', 'close-right').map(t => t.name)).toEqual(['Home', 'PIN', 'A', 'B'])
    expect(closeTabsByAction(tabs, 'B', 'close-all').map(t => t.name)).toEqual(['Home', 'PIN'])
  })

  it('支持循环切换相邻页签', () => {
    const tabs: TabLike[] = [
      { name: 'Home', closable: false },
      { name: 'A', closable: true },
      { name: 'B', closable: true }
    ]
    expect(adjacentTabName(tabs, 'Home', -1)).toBe('B')
    expect(adjacentTabName(tabs, 'B', 1)).toBe('Home')
    expect(adjacentTabName(tabs, 'A', 1)).toBe('B')
    expect(adjacentTabName([tabs[0]], 'Home', 1)).toBeNull()
  })
})
