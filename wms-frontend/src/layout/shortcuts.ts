export type GlobalShortcutId =
  | 'command-palette'
  | 'close-tab'
  | 'prev-tab'
  | 'next-tab'
  | 'refresh-tab'
  | 'shortcut-help'

export interface ShortcutEventLike {
  key: string
  code?: string
  ctrlKey?: boolean
  metaKey?: boolean
  altKey?: boolean
  shiftKey?: boolean
  isComposing?: boolean
}

export interface ShortcutHelpItem {
  id: GlobalShortcutId
  keys: string[]
  zh: string
  en: string
  th: string
}

export const GLOBAL_SHORTCUTS: ShortcutHelpItem[] = [
  { id: 'command-palette', keys: ['Ctrl', 'K'], zh: '打开命令面板 / 查找菜单', en: 'Open command palette / search menus', th: 'เปิดแถบคำสั่ง / ค้นหาเมนู' },
  { id: 'prev-tab', keys: ['Alt', '['], zh: '切换到左侧页签', en: 'Switch to previous tab', th: 'สลับไปแท็บก่อนหน้า' },
  { id: 'next-tab', keys: ['Alt', ']'], zh: '切换到右侧页签', en: 'Switch to next tab', th: 'สลับไปแท็บถัดไป' },
  { id: 'close-tab', keys: ['Alt', 'W'], zh: '关闭当前可关闭页签', en: 'Close active tab', th: 'ปิดแท็บปัจจุบัน' },
  { id: 'refresh-tab', keys: ['Alt', 'R'], zh: '刷新当前页数据', en: 'Refresh active page', th: 'รีเฟรชหน้าปัจจุบัน' },
  { id: 'shortcut-help', keys: ['Shift', '?'], zh: '查看快捷键速查表', en: 'Show keyboard shortcuts', th: 'ดูทางลัดแป้นพิมพ์' }
]

export function isEditableTarget(target: EventTarget | null | undefined): boolean {
  if (!target || typeof target !== 'object') return false
  const el = target as { tagName?: string; isContentEditable?: boolean; closest?: (selector: string) => unknown }
  const tag = (el.tagName || '').toUpperCase()
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return true
  if (el.isContentEditable) return true
  if (typeof el.closest === 'function' && el.closest('[contenteditable="true"], .cm-editor')) return true
  return false
}

export function matchGlobalShortcut(event: ShortcutEventLike, inEditable: boolean): GlobalShortcutId | null {
  if (event.isComposing) return null
  const key = event.key || ''
  const lower = key.toLowerCase()
  const code = event.code || ''

  if ((event.ctrlKey || event.metaKey) && !event.altKey && lower === 'k') {
    return 'command-palette'
  }
  if (event.altKey && !event.ctrlKey && !event.metaKey) {
    if (lower === 'w' || code === 'KeyW') return 'close-tab'
    if (lower === 'r' || code === 'KeyR') return 'refresh-tab'
    if (key === '[' || code === 'BracketLeft') return 'prev-tab'
    if (key === ']' || code === 'BracketRight') return 'next-tab'
  }
  if (!inEditable && !event.ctrlKey && !event.metaKey && !event.altKey && (key === '?' || (event.shiftKey && key === '/'))) {
    return 'shortcut-help'
  }
  return null
}
