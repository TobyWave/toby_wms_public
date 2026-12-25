export interface TabSnapshot {
  name: string
  pinned?: boolean
}

export interface TabLike {
  name: string
  closable: boolean
  pinned?: boolean
}

export type TabActionId = 'refresh' | 'toggle-pin' | 'close-other' | 'close-left' | 'close-right' | 'close-all'

const TAB_STORAGE_PREFIX = 'wms:tabs:v1:'
const MAX_SAVED_TABS = 24

function storageKey(username: string | undefined) {
  return TAB_STORAGE_PREFIX + (username || 'guest')
}

export function loadTabSnapshots(username: string | undefined): TabSnapshot[] {
  try {
    if (typeof sessionStorage === 'undefined') return []
    const raw = sessionStorage.getItem(storageKey(username))
    if (!raw) return []
    const parsed: unknown = JSON.parse(raw)
    if (!Array.isArray(parsed)) return []
    const seen = new Set<string>()
    const result: TabSnapshot[] = []
    for (const item of parsed) {
      if (!item || typeof item !== 'object') continue
      const name = typeof (item as TabSnapshot).name === 'string' ? (item as TabSnapshot).name.trim() : ''
      if (!name || name === 'Home' || seen.has(name)) continue
      seen.add(name)
      result.push({ name, pinned: Boolean((item as TabSnapshot).pinned) })
      if (result.length >= MAX_SAVED_TABS) break
    }
    return result
  } catch {
    return []
  }
}

export function saveTabSnapshots(username: string | undefined, tabs: TabLike[]) {
  try {
    if (typeof sessionStorage === 'undefined') return
    const list: TabSnapshot[] = []
    for (const tab of tabs) {
      if (!tab.name || tab.name === 'Home') continue
      list.push({ name: tab.name, pinned: Boolean(tab.pinned) })
      if (list.length >= MAX_SAVED_TABS) break
    }
    sessionStorage.setItem(storageKey(username), JSON.stringify(list))
  } catch {
    // 无 sessionStorage 或配额受限时静默忽略
  }
}

export function sortPinnedTabs<T extends TabLike>(tabs: T[]): T[] {
  const home = tabs.filter(tab => tab.name === 'Home')
  const pinned = tabs.filter(tab => tab.name !== 'Home' && tab.pinned)
  const normal = tabs.filter(tab => tab.name !== 'Home' && !tab.pinned)
  return [...home, ...pinned, ...normal]
}

export function isTabProtected(tab: TabLike): boolean {
  return tab.name === 'Home' || !tab.closable || Boolean(tab.pinned)
}

export function toggleTabPinned<T extends TabLike>(tabs: T[], id: string): T[] {
  if (id === 'Home') return tabs
  const updated = tabs.map(tab => {
    if (tab.name !== id) return tab
    const nextPinned = !tab.pinned
    return { ...tab, pinned: nextPinned, closable: !nextPinned }
  })
  return sortPinnedTabs(updated)
}

export function closeTabsByAction<T extends TabLike>(
  tabs: T[],
  id: string,
  action: Exclude<TabActionId, 'refresh' | 'toggle-pin'>
): T[] {
  const index = tabs.findIndex(tab => tab.name === id)
  if (index < 0 && action !== 'close-all') return tabs
  if (action === 'close-all') {
    return tabs.filter(tab => isTabProtected(tab))
  }
  return tabs.filter((tab, i) => {
    if (isTabProtected(tab)) return true
    if (i === index) return true
    if (action === 'close-left') return i > index
    if (action === 'close-right') return i < index
    return false
  })
}

export function adjacentTabName(tabs: TabLike[], activeName: string, delta: -1 | 1): string | null {
  if (tabs.length <= 1) return null
  const index = tabs.findIndex(tab => tab.name === activeName)
  if (index < 0) return tabs[0]?.name ?? null
  return tabs[(index + delta + tabs.length) % tabs.length]?.name ?? null
}
