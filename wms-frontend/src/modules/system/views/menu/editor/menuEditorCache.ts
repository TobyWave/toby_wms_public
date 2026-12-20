import type { Menu } from '@/modules/system/api/menu'

export interface MenuEditorCacheOptions {
  maxEntries?: number
  maxBytes?: number
}

interface CacheEntry {
  id: string
  revision?: string
  payload: Menu
  bytes: number
}

function estimateBytes(payload: Menu) {
  try {
    return JSON.stringify(payload).length * 2
  } catch {
    return 1024
  }
}

function cloneMenu(payload: Menu): Menu {
  return structuredClone(payload)
}

/** 菜单管理编辑数据的独立有界内存缓存，按条目数和估算体积淘汰。 */
export function createMenuEditorCache(options: MenuEditorCacheOptions = {}) {
  const maxEntries = options.maxEntries ?? 16
  const maxBytes = options.maxBytes ?? 8 * 1024 * 1024
  const entries = new Map<string, CacheEntry>()
  let totalBytes = 0

  function remove(id: string) {
    const current = entries.get(id)
    if (!current) return
    entries.delete(id)
    totalBytes -= current.bytes
  }

  function evictIfNeeded() {
    while (entries.size > maxEntries || (totalBytes > maxBytes && entries.size > 1)) {
      const oldest = entries.keys().next().value
      if (oldest == null) break
      remove(oldest)
    }
  }

  function get(id: string, revision?: string) {
    const key = String(id)
    const entry = entries.get(key)
    if (!entry) return null
    if (revision && entry.revision && entry.revision !== revision) {
      remove(key)
      return null
    }
    entries.delete(key)
    entries.set(key, entry)
    return cloneMenu(entry.payload)
  }

  function set(payload: Menu) {
    if (payload.id == null) return
    const key = String(payload.id)
    remove(key)
    const stored = cloneMenu(payload)
    const bytes = estimateBytes(stored)
    if (bytes > maxBytes) return
    entries.set(key, { id: key, revision: stored.revision, payload: stored, bytes })
    totalBytes += bytes
    evictIfNeeded()
  }

  function invalidate(id?: string) {
    if (id == null) {
      entries.clear()
      totalBytes = 0
      return
    }
    remove(String(id))
  }

  function size() {
    return { entries: entries.size, bytes: totalBytes }
  }

  return { get, set, invalidate, size }
}

export const menuEditorCache = createMenuEditorCache()
