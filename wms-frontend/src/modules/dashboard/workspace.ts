import { computed, ref, type InjectionKey } from 'vue'

export interface Entry {
  id: string
  menuCode?: string
  pageName: string
  icon: string
  path: string
  pageType: string
  linkType: string
  children: Entry[]
}

export function leaves(items: Entry[]): Entry[] {
  return items.flatMap(item => item.children.length ? leaves(item.children)
    : item.pageType === 'directory' || item.linkType === 'external' || item.path === '/dashboard'
      ? [] : [{ ...item, id: String(item.id) }])
}

export const defaultShortcutCodes = [
  'menu', 'user', 'role', 'dict'
]
export const shortcutLimit = 12

export function shortcutKey(item: Entry) {
  return item.menuCode || item.id
}

function readList(key: string) {
  try {
    const saved = JSON.parse(localStorage.getItem(key) || 'null')
    return Array.isArray(saved) ? saved.filter(id => typeof id === 'string') : null
  } catch {
    return null
  }
}

export function createWorkspace(getEntries: () => Entry[], username: string,
  open: (entry: Entry) => void, notices: () => void) {
  const key = 'wms.visits.' + username
  const shortcutStore = 'wms.shortcuts.' + username
  const visits = ref<string[]>([])
  const customShortcuts = ref<string[] | null>(readList(shortcutStore)?.slice(0, shortcutLimit) ?? null)
  try {
    const saved = JSON.parse(localStorage.getItem(key) || '[]')
    if (Array.isArray(saved)) visits.value = saved.filter(id => typeof id === 'string').slice(0, 100)
  } catch { /* 禁用存储时只保留本次访问 */ }
  const entries = computed(() => leaves(getEntries()))
  const recent = computed(() => {
    const available = new Map(entries.value.map(item => [item.id, item]))
    return [...new Set(visits.value)].flatMap(id => available.get(id) || []).slice(0, 5)
  })
  const frequent = computed(() => {
    const available = new Map<string, Entry>()
    for (const item of entries.value) {
      available.set(item.id, item)
      if (item.menuCode) available.set(item.menuCode, item)
    }
    const codes = customShortcuts.value ?? defaultShortcutCodes
    const seen = new Set<string>()
    return codes.flatMap(code => {
      const item = available.get(code)
      if (!item || seen.has(item.id)) return []
      seen.add(item.id)
      return [item]
    }).slice(0, shortcutLimit)
  })
  function persistShortcuts(codes: string[] | null) {
    customShortcuts.value = codes
    try {
      if (codes) localStorage.setItem(shortcutStore, JSON.stringify(codes))
      else localStorage.removeItem(shortcutStore)
    } catch { /* 本地存储不可用 */ }
  }
  function saveShortcuts(codes: string[]) {
    const allowed = new Set(entries.value.flatMap(item => [item.id, item.menuCode].filter((value): value is string => !!value)))
    persistShortcuts([...new Set(codes.filter(code => allowed.has(code)))].slice(0, shortcutLimit))
  }
  function resetShortcuts() {
    persistShortcuts(null)
  }
  function record(id: string) {
    if (!entries.value.some(entry => entry.id === id)) return
    visits.value = [id, ...visits.value.slice(0, 99)]
    try { localStorage.setItem(key, JSON.stringify(visits.value)) } catch { /* 本地存储不可用 */ }
  }
  return { entries, recent, frequent, record, open, notices, saveShortcuts, resetShortcuts }
}

export const workspaceKey: InjectionKey<ReturnType<typeof createWorkspace>> = Symbol('workspace')
