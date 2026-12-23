export const HELP_TOUR_STORAGE_PREFIX = 'wms.helpTour.seen:'

export type TourLocale = 'zh-CN' | 'en-US' | 'th-TH'

export type TourPlacement =
  | 'top' | 'bottom' | 'left' | 'right'
  | 'top-start' | 'top-end' | 'bottom-start' | 'bottom-end'
  | 'left-start' | 'left-end' | 'right-start' | 'right-end'

export interface HelpTourStep {
  id: keyof TourStepCopy
  selector: string
  placement: TourPlacement
}

export interface TourStepText {
  title: string
  description: string
}

export interface TourStepCopy {
  brand: TourStepText
  modules: TourStepText
  side: TourStepText
  search: TourStepText
  help: TourStepText
  pageHelp: TourStepText
  tabs: TourStepText
}

export interface TourCopy {
  skip: string
  prev: string
  next: string
  finish: string
  steps: TourStepCopy
}

export interface TourStorage {
  getItem(key: string): string | null
  setItem(key: string, value: string): void
}

export interface StyleSnapshot {
  display: string
  visibility: string
  opacity: string
}

export type StyleReader<T = Element> = (el: T) => StyleSnapshot

export interface QueryRoot<T = Element> {
  querySelector(selector: string): T | null
}

export interface QueryAllRoot<T = Element> {
  querySelectorAll(selector: string): ArrayLike<T>
}

interface VisibleNode {
  parentElement?: VisibleNode | null
  hidden?: boolean
  getAttribute?(name: string): string | null
  hasAttribute?(name: string): boolean
  getBoundingClientRect?(): { width: number; height: number }
}

export const HELP_TOUR_STEPS: HelpTourStep[] = [
  { id: 'brand', selector: '.layout-container .topbar .brand', placement: 'bottom' },
  { id: 'modules', selector: '.layout-container .module-nav', placement: 'bottom' },
  { id: 'side', selector: '.layout-container .side-nav', placement: 'right' },
  { id: 'search', selector: '.layout-container .tools .tool-btn', placement: 'bottom' },
  { id: 'help', selector: '.layout-container .tool-btn[data-help-center]', placement: 'bottom' },
  { id: 'pageHelp', selector: '.main-view .tab-tools button[data-page-help]', placement: 'bottom' },
  { id: 'tabs', selector: '.main-view .tabs > .el-tabs__header', placement: 'bottom' },
]

const BLOCKING_SELECTOR = [
  '.el-overlay',
  '.el-message-box',
  '.el-drawer',
  '.search-layer',
  '.map-layer',
  '[role="dialog"]',
  '[aria-modal="true"]',
].join(',')

const COPY: Record<TourLocale, TourCopy> = {
  'zh-CN': {
    skip: '跳过',
    prev: '上一步',
    next: '下一步',
    finish: '结束',
    steps: {
      brand: { title: '返回首页', description: '点击左上角 Logo 或系统名称，回到工作台首页。' },
      modules: { title: '切换业务模块', description: '顶部模块栏用于切换业务分组，再从左侧打开具体菜单。' },
      side: { title: '打开业务菜单', description: '左侧菜单列出当前模块下已授权的页面，点击即可打开页签。' },
      search: { title: '搜索菜单', description: '点击搜索按钮，或按 Ctrl + K，按名称快速打开业务菜单。' },
      help: { title: '帮助中心', description: '点击问号打开帮助目录，可按菜单名称、编码或拼音首字母查找说明。' },
      pageHelp: { title: '当前页说明', description: '点击页签右侧的书本图标，查看当前页面的操作说明。' },
      tabs: { title: '页签工作区', description: '已打开的页面以页签保留，可切换、刷新，或进入专注模式。' },
    },
  },
  'en-US': {
    skip: 'Skip',
    prev: 'Back',
    next: 'Next',
    finish: 'Done',
    steps: {
      brand: { title: 'Back to home', description: 'Click the logo or system name in the top-left corner to return to the workbench.' },
      modules: { title: 'Switch modules', description: 'Use the module bar to change module groups, then open a page from the side menu.' },
      side: { title: 'Open a menu', description: 'The side menu lists authorized pages in the current module. Click one to open a tab.' },
      search: { title: 'Search menus', description: 'Click Search, or press Ctrl + K, to open a menu by name.' },
      help: { title: 'Help center', description: 'Click the question mark to browse help. Search by menu name, code, or pinyin initials.' },
      pageHelp: { title: 'Page guide', description: 'Click the book icon beside the tabs to read the current page instructions.' },
      tabs: { title: 'Tab workspace', description: 'Opened pages stay in tabs. Switch, refresh, or enter focus mode from here.' },
    },
  },
  'th-TH': {
    skip: 'ข้าม',
    prev: 'ก่อนหน้า',
    next: 'ถัดไป',
    finish: 'เสร็จสิ้น',
    steps: {
      brand: { title: 'กลับหน้าหลัก', description: 'คลิกโลโก้หรือชื่อระบบมุมซ้ายบน เพื่อกลับไปที่หน้าทำงาน' },
      modules: { title: 'สลับโมดูล', description: 'ใช้แถบโมดูลด้านบนเพื่อเปลี่ยนกลุ่มงาน แล้วเปิดหน้าจากเมนูด้านซ้าย' },
      side: { title: 'เปิดเมนู', description: 'เมนูด้านซ้ายแสดงหน้าที่ได้รับสิทธิ์ในโมดูลปัจจุบัน คลิกเพื่อเปิดแท็บ' },
      search: { title: 'ค้นหาเมนู', description: 'คลิกปุ่มค้นหา หรือกด Ctrl + K เพื่อเปิดเมนูตามชื่อ' },
      help: { title: 'ศูนย์ช่วยเหลือ', description: 'คลิกเครื่องหมายคำถามเพื่อเปิดสารบัญ แล้วค้นหาด้วยชื่อเมนู รหัส หรืออักษรย่อพินอิน' },
      pageHelp: { title: 'คำแนะนำหน้านี้', description: 'คลิกไอคอนหนังสือด้านขวาของแท็บ เพื่อดูวิธีใช้หน้าปัจจุบัน' },
      tabs: { title: 'พื้นที่แท็บ', description: 'หน้าที่เปิดไว้จะอยู่ในแท็บ สลับ รีเฟรช หรือเข้าโหมดโฟกัสได้จากที่นี่' },
    },
  },
}

export function resolveTourLocale(locale: string | undefined): TourLocale {
  if (locale === 'en-US' || locale === 'th-TH' || locale === 'zh-CN') return locale
  return 'zh-CN'
}

export function tourCopy(locale: string | undefined): TourCopy {
  return COPY[resolveTourLocale(locale)]
}

export function tourStorageKey(username: string): string {
  return HELP_TOUR_STORAGE_PREFIX + username.trim()
}

export function hasSeenTour(username: string, storage: TourStorage): boolean {
  const name = username.trim()
  if (!name) return false
  return storage.getItem(tourStorageKey(name)) === '1'
}

export function markTourSeen(username: string, storage: TourStorage): void {
  const name = username.trim()
  if (!name) return
  storage.setItem(tourStorageKey(name), '1')
}

function defaultStyleOf(el: VisibleNode): StyleSnapshot {
  const view = typeof window === 'undefined' ? undefined : window
  if (view?.getComputedStyle && el instanceof Element) {
    const style = view.getComputedStyle(el)
    return { display: style.display, visibility: style.visibility, opacity: style.opacity }
  }
  return { display: 'block', visibility: 'visible', opacity: '1' }
}

export function isTourTargetVisible<T extends VisibleNode>(
  el: T | null | undefined,
  styleOf: StyleReader<T> = defaultStyleOf as StyleReader<T>,
): boolean {
  let node: VisibleNode | null | undefined = el
  while (node) {
    if (node.hidden || node.hasAttribute?.('hidden')) return false
    if (node.getAttribute?.('aria-hidden') === 'true') return false
    const style = styleOf(node as T)
    if (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0') return false
    node = node.parentElement
  }
  const rect = el?.getBoundingClientRect?.()
  if (rect && (rect.width <= 0 || rect.height <= 0)) return false
  return !!el
}

export function findVisibleTarget<T extends VisibleNode>(
  selector: string,
  root: QueryRoot<T>,
  styleOf?: StyleReader<T>,
): T | null {
  const el = root.querySelector(selector)
  return isTourTargetVisible(el, styleOf) ? el : null
}

export function resolveVisibleSteps<T extends VisibleNode>(
  steps: HelpTourStep[],
  root: QueryRoot<T>,
  styleOf?: StyleReader<T>,
): HelpTourStep[] {
  return steps.filter(step => !!findVisibleTarget(step.selector, root, styleOf))
}

function classTokens(node: VisibleNode): string[] {
  const value = (node as { className?: unknown }).className
  if (typeof value === 'string') return value.split(/\s+/)
  if (value && typeof value === 'object' && 'baseVal' in value) {
    return String((value as { baseVal: string }).baseVal).split(/\s+/)
  }
  return []
}

function nodeInsideTour(el: VisibleNode | null | undefined): boolean {
  let node: VisibleNode | null | undefined = el
  while (node) {
    if (classTokens(node).includes('el-tour')) return true
    node = node.parentElement
  }
  return false
}

export function hasBlockingLayer<T extends VisibleNode>(
  root: QueryAllRoot<T>,
  styleOf?: StyleReader<T>,
): boolean {
  const nodes = Array.from(root.querySelectorAll(BLOCKING_SELECTOR))
  return nodes.some(node => !nodeInsideTour(node) && isTourTargetVisible(node, styleOf))
}

export function isEditableFocus(el: Element | null | undefined): boolean {
  if (!el) return false
  const tag = el.tagName
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') return true
  return !!(el as HTMLElement).isContentEditable
}
