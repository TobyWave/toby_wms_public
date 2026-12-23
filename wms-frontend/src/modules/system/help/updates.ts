import request from '@/utils/request'
type MenuNode = { id?: string | number; children?: MenuNode[]; linkType?: string; pageType?: string }

export const HELP_READ_PREFIX = 'wms.helpRead:'
export const HELP_UPDATES_EVENT = 'wms-help-changed'
export const HELP_UPDATES_INTERVAL_MS = 5 * 60_000

export interface HelpUpdate {
  menuId: string
  locale: string
  version: number
}

export interface HelpReadStorage {
  getItem(key: string): string | null
  setItem(key: string, value: string): void
}

export function helpReadKey(username: string, locale: string, menuId: string) {
  return HELP_READ_PREFIX + username + ':' + locale + ':' + menuId
}

export function readHelpVersion(username: string, locale: string, menuId: string, storage: HelpReadStorage) {
  const value = Number(storage.getItem(helpReadKey(username, locale, menuId)))
  return Number.isInteger(value) && value > 0 ? value : 0
}

export function markHelpRead(
  username: string,
  locale: string,
  menuId: string,
  version: number,
  storage: HelpReadStorage,
) {
  if (!username.trim() || !locale || !menuId || !Number.isInteger(version) || version <= 0) return
  if (version <= readHelpVersion(username, locale, menuId, storage)) return
  try {
    storage.setItem(helpReadKey(username, locale, menuId), String(version))
  } catch {
    /* 本地存储不可用时仅本次会话生效 */
  }
}

export function collectMenuIds(menus: MenuNode[], into = new Set<string>()) {
  for (const menu of menus) {
    if (menu?.id != null && menu.id !== '' && menu.linkType !== 'external' && menu.pageType !== 'directory') into.add(String(menu.id))
    if (menu?.children?.length) collectMenuIds(menu.children, into)
  }
  return into
}

export function unreadHelpMenus(
  updates: HelpUpdate[],
  username: string,
  storage: HelpReadStorage,
  allowed?: Set<string>,
) {
  const unread = new Set<string>()
  if (!username) return unread
  for (const item of updates) {
    if (!item?.menuId || !item.locale || !Number.isInteger(item.version) || item.version <= 0) continue
    if (allowed && !allowed.has(String(item.menuId))) continue
    if (readHelpVersion(username, item.locale, String(item.menuId), storage) < item.version) {
      unread.add(String(item.menuId))
    }
  }
  return unread
}

export function loadHelpUpdates(locale: string) {
  return request.get<HelpUpdate[], HelpUpdate[]>('/sys/help/updates', { params: { locale } })
}

export function helpReadStorage(): HelpReadStorage {
  try {
    const storage = globalThis.localStorage
    if (storage) return storage
  } catch {
    /* 隐私模式或测试环境可能不可用 */
  }
  return { getItem: () => null, setItem: () => undefined }
}
