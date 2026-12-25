import { compactQuery, pinyinInitials } from './pinyinInitials'

export type CommandId =
  | 'fullscreen'
  | 'focus'
  | 'refresh'
  | 'home'
  | 'map'
  | 'help'
  | 'exports'
  | 'theme'
  | 'language'
  | 'shortcuts'
export type CommandResult = 'ok' | 'denied' | 'cancelled' | 'missing'

export interface PaletteCommand {
  id: CommandId
  name: string
  hint: string
  icon: string
  keys: string
}

export interface FieldLike {
  disabled?: boolean
  readOnly?: boolean
  type?: string
  value?: string
  defaultValue?: string
  checked?: boolean
  defaultChecked?: boolean
  tagName?: string
}

export interface CommandHost {
  confirm(message: string): boolean
  hasUnsaved(): boolean
  clickPageRefresh(): boolean
  clickTabReload(): boolean
  toggleFullscreen(): Promise<CommandResult>
  toggleFocus(): boolean
  openHome(): boolean
  openMap(): boolean
  openHelp(): boolean
  openExports?: () => boolean
  cycleTheme?: () => boolean
  cycleLanguage?: () => boolean
  openShortcuts?: () => boolean
}

type LocaleText = { zh: string; en: string; th: string }

const COMMANDS: Array<{
  id: CommandId
  icon: string
  name: LocaleText
  hint: LocaleText
  aliases: string
}> = [
  {
    id: 'fullscreen',
    icon: 'FullScreen',
    name: { zh: '切换全屏', en: 'Toggle full screen', th: 'สลับโหมดเต็มหน้าจอ' },
    hint: { zh: '浏览器全屏', en: 'Browser fullscreen', th: 'เต็มจอของเบราว์เซอร์' },
    aliases: 'fullscreen 全屏 qp'
  },
  {
    id: 'focus',
    icon: 'FullScreen',
    name: { zh: '工作区全屏', en: 'Workspace full screen', th: 'เต็มพื้นที่ทำงาน' },
    hint: { zh: '专注模式，不关闭页签', en: 'Focus mode, tabs stay open', th: 'โหมดโฟกัส ไม่ปิดแท็บ' },
    aliases: 'focus 专注 工作区 zz'
  },
  {
    id: 'refresh',
    icon: 'Refresh',
    name: { zh: '刷新当前页签', en: 'Refresh current tab', th: 'รีเฟรชแท็บปัจจุบัน' },
    hint: { zh: '优先刷新数据，避免重载表单', en: 'Reload data first to keep forms', th: 'รีเฟรชข้อมูลก่อน เพื่อคงแบบฟอร์ม' },
    aliases: 'refresh reload 刷新当前页 sx'
  },
  {
    id: 'home',
    icon: 'HomeFilled',
    name: { zh: '返回首页', en: 'Go home', th: 'กลับหน้าแรก' },
    hint: { zh: '打开首页页签', en: 'Open the home tab', th: 'เปิดแท็บหน้าแรก' },
    aliases: 'home 首页 sy'
  },
  {
    id: 'map',
    icon: 'Grid',
    name: { zh: '全部菜单', en: 'All menus', th: 'เมนูทั้งหมด' },
    hint: { zh: '打开菜单目录', en: 'Open the menu map', th: 'เปิดสารบัญเมนู' },
    aliases: 'map 菜单目录 cdml'
  },
  {
    id: 'help',
    icon: 'QuestionFilled',
    name: { zh: '帮助中心', en: 'Help center', th: 'ศูนย์ช่วยเหลือ' },
    hint: { zh: '打开帮助中心', en: 'Open help center', th: 'เปิดศูนย์ช่วยเหลือ' },
    aliases: 'help 帮助 bz'
  },
  {
    id: 'exports',
    icon: 'Download',
    name: { zh: '导出任务', en: 'Export tasks', th: 'งานส่งออก' },
    hint: { zh: '查看异步导出进度与下载', en: 'View export tasks and downloads', th: 'ดูความคืบหน้าการส่งออก' },
    aliases: 'export download 导出 任务 dcrw'
  },
  {
    id: 'theme',
    icon: 'Brush',
    name: { zh: '切换主题', en: 'Switch theme', th: 'สลับธีม' },
    hint: { zh: '循环切换界面配色主题', en: 'Cycle color themes', th: 'สลับธีมสีหน้าจอ' },
    aliases: 'theme color 主题 皮肤 qhzt'
  },
  {
    id: 'language',
    icon: 'Switch',
    name: { zh: '切换语言', en: 'Switch language', th: 'สลับภาษา' },
    hint: { zh: '循环切换界面语言', en: 'Cycle interface language', th: 'สลับภาษาของระบบ' },
    aliases: 'language locale i18n 语言 英文 中文 qhyy'
  },
  {
    id: 'shortcuts',
    icon: 'Key',
    name: { zh: '快捷键速查', en: 'Keyboard shortcuts', th: 'ทางลัดแป้นพิมพ์' },
    hint: { zh: '查看全部键盘快捷键 (Shift + ?)', en: 'Show keyboard shortcuts (Shift + ?)', th: 'ดูทางลัดทั้งหมด (Shift + ?)' },
    aliases: 'shortcut hotkey key 快捷键 kjj'
  }
]

function pick(locale: string, text: LocaleText) {
  if (locale === 'en-US') return text.en
  if (locale === 'th-TH') return text.th
  return text.zh
}

export function paletteText(locale: string) {
  const t = (zh: string, en: string, th: string) => pick(locale, { zh, en, th })
  return {
    command: t('指令', 'Command', 'คำสั่ง'),
    run: t('执行', 'Run', 'ทำ'),
    ask: t('询问副驾驶', 'Ask copilot', 'ถามผู้ช่วย'),
    askHint: t('把当前输入交给业务副驾驶', 'Send this text to the copilot', 'ส่งข้อความนี้ให้ผู้ช่วย'),
    unsaved: t('当前页可能有未保存内容，继续刷新可能丢失。是否继续？', 'This page may have unsaved edits. Refresh anyway?', 'หน้านี้อาจมีข้อมูลที่ยังไม่บันทึก ต้องการรีเฟรชต่อหรือไม่'),
    keys: t('↑ ↓ 选择　Enter 打开或执行', '↑ ↓ select  Enter open or run', '↑ ↓ เลือก  Enter เปิดหรือทำ'),
    hint: t('可输入全屏、刷新、首页等指令', 'Try fullscreen, refresh, or home', 'พิมพ์เต็มจอ รีเฟรช หรือหน้าแรก')
  }
}

export function listCommands(locale: string): PaletteCommand[] {
  return COMMANDS.map(item => ({
    id: item.id,
    icon: item.icon,
    name: pick(locale, item.name),
    hint: pick(locale, item.hint),
    keys: compactQuery([item.name.zh, item.name.en, item.name.th, item.aliases, pinyinInitials(item.name.zh)].join(' '))
  }))
}

export function matchCommands(query: string, locale: string): PaletteCommand[] {
  const commands = listCommands(locale)
  const q = compactQuery(query)
  if (!q) return commands
  return commands.filter(item => item.keys.includes(q) || compactQuery(item.name).includes(q))
}

export function fieldEdited(field: FieldLike) {
  if (field.disabled || field.readOnly) return false
  const type = (field.type || '').toLowerCase()
  if (['hidden', 'button', 'submit', 'reset', 'file', 'image'].includes(type)) return false
  if (type === 'checkbox' || type === 'radio') return !!field.checked !== !!field.defaultChecked
  return String(field.value ?? '') !== String(field.defaultValue ?? '')
}

function visible(el: HTMLElement) {
  if (el.style.display === 'none') return false
  return el.getClientRects().length > 0
}

function currentTabRoot(doc: Document) {
  const nodes = [...doc.querySelectorAll<HTMLElement>('.main-view .tab-content')]
  return nodes.find(visible)
}

function inSearchFilter(el: Element) {
  return !!el.closest('.search-form, .search-actions, .page-search')
}

export function pageHasUnsavedForm(doc: Document = document) {
  const overlays = [...doc.querySelectorAll<HTMLElement>('.el-overlay')]
  if (overlays.some(el => visible(el) && el.querySelector('.el-dialog, .el-drawer, .el-message-box'))) return true
  const root = currentTabRoot(doc)
  if (!root) return false
  const fields = root.querySelectorAll<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>('input, textarea, select')
  for (const field of fields) {
    if (inSearchFilter(field)) continue
    if (fieldEdited(field)) return true
  }
  return [...root.querySelectorAll<HTMLElement>('[contenteditable="true"]')].some(el => (el.textContent || '').trim() !== (el.dataset.original || '').trim() && !!(el.textContent || '').trim())
}

function clickSelector(doc: Document, selector: string) {
  const el = doc.querySelector<HTMLElement>(selector)
  if (!el) return false
  el.click()
  return true
}

export function createBrowserHost(doc: Document = document, win: Window = window): CommandHost {
  return {
    confirm: message => win.confirm(message),
    hasUnsaved: () => pageHasUnsavedForm(doc),
    clickPageRefresh() {
      const root = currentTabRoot(doc)
      if (!root) return false
      const button = [...root.querySelectorAll<HTMLButtonElement>('button[data-agent-refresh]')]
        .find(el => visible(el) && !el.disabled)
      if (!button) return false
      button.click()
      return true
    },
    clickTabReload: () => clickSelector(doc, '[aria-label="刷新当前页"]'),
    async toggleFullscreen() {
      try {
        if (doc.fullscreenElement) {
          await doc.exitFullscreen()
          return 'ok'
        }
        if (!doc.documentElement.requestFullscreen) return 'denied'
        await doc.documentElement.requestFullscreen()
        return 'ok'
      } catch {
        return 'denied'
      }
    },
    toggleFocus: () => clickSelector(doc, '[aria-label="切换工作区全屏"]'),
    openHome() {
      return clickSelector(doc, '.topbar .brand')
    },
    openMap() {
      win.dispatchEvent(new Event('open-menu-map'))
      return true
    },
    openHelp: () => clickSelector(doc, '[data-help-center]'),
    openExports() {
      win.dispatchEvent(new Event('open-export-tasks'))
      return true
    },
    cycleTheme() {
      win.dispatchEvent(new Event('cycle-theme'))
      return true
    },
    cycleLanguage() {
      win.dispatchEvent(new Event('cycle-language'))
      return true
    },
    openShortcuts() {
      win.dispatchEvent(new Event('open-shortcut-help'))
      return true
    }
  }
}

export async function runPaletteCommand(id: CommandId, host: CommandHost = createBrowserHost(), locale = 'zh-CN'): Promise<CommandResult> {
  if (id === 'fullscreen') return host.toggleFullscreen()
  if (id === 'focus') return host.toggleFocus() ? 'ok' : 'missing'
  if (id === 'home') return host.openHome() ? 'ok' : 'missing'
  if (id === 'map') return host.openMap() ? 'ok' : 'missing'
  if (id === 'help') return host.openHelp() ? 'ok' : 'missing'
  if (id === 'exports') return host.openExports?.() ? 'ok' : 'missing'
  if (id === 'theme') return host.cycleTheme?.() ? 'ok' : 'missing'
  if (id === 'language') return host.cycleLanguage?.() ? 'ok' : 'missing'
  if (id === 'shortcuts') return host.openShortcuts?.() ? 'ok' : 'missing'
  const dirty = host.hasUnsaved()
  if (dirty && !host.confirm(paletteText(locale).unsaved)) return 'cancelled'
  if (host.clickPageRefresh()) return 'ok'
  if (!dirty && !host.confirm(paletteText(locale).unsaved)) return 'cancelled'
  return host.clickTabReload() ? 'ok' : 'missing'
}
