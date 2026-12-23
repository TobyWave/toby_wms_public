import { describe, expect, it } from 'vitest'
import {
  HELP_TOUR_STEPS,
  findVisibleTarget,
  hasBlockingLayer,
  hasSeenTour,
  isEditableFocus,
  markTourSeen,
  resolveTourLocale,
  resolveVisibleSteps,
  tourCopy,
  tourStorageKey,
} from './tour'

type FakeEl = {
  hidden?: boolean
  ariaHidden?: boolean
  display?: string
  visibility?: string
  opacity?: string
  width?: number
  height?: number
  parent?: FakeEl | null
  tagName?: string
  isContentEditable?: boolean
  getAttribute: (name: string) => string | null
  hasAttribute: (name: string) => boolean
  getBoundingClientRect: () => { width: number; height: number; top: number; left: number; right: number; bottom: number }
  parentElement: FakeEl | null
}

function fakeEl(init: Partial<FakeEl> = {}): FakeEl {
  const el: FakeEl = {
    hidden: init.hidden,
    ariaHidden: init.ariaHidden,
    display: init.display ?? 'block',
    visibility: init.visibility ?? 'visible',
    opacity: init.opacity ?? '1',
    width: init.width ?? 40,
    height: init.height ?? 24,
    parent: init.parent ?? null,
    tagName: init.tagName ?? 'DIV',
    isContentEditable: init.isContentEditable,
    getAttribute(name) {
      if (name === 'aria-hidden' && el.ariaHidden) return 'true'
      return null
    },
    hasAttribute(name) {
      return name === 'hidden' && !!el.hidden
    },
    getBoundingClientRect() {
      const width = el.width ?? 0
      const height = el.height ?? 0
      return { width, height, top: 0, left: 0, right: width, bottom: height }
    },
    get parentElement() {
      return el.parent ?? null
    },
  }
  return el
}

function memoryStorage(seed: Record<string, string> = {}) {
  const data = { ...seed }
  return {
    getItem: (key: string) => (key in data ? data[key] : null),
    setItem: (key: string, value: string) => { data[key] = value },
    data,
  }
}

describe('帮助引导记忆', () => {
  it('按登录用户名分别记录首次完成，空用户名不写入', () => {
    const storage = memoryStorage()
    expect(tourStorageKey('alice')).toBe('wms.helpTour.seen:alice')
    expect(hasSeenTour('alice', storage)).toBe(false)
    markTourSeen('alice', storage)
    expect(hasSeenTour('alice', storage)).toBe(true)
    expect(hasSeenTour('bob', storage)).toBe(false)
    markTourSeen('  ', storage)
    expect(storage.data['wms.helpTour.seen:']).toBeUndefined()
  })
})

describe('帮助引导文案', () => {
  it('按 zh-CN、en-US、th-TH 返回本地词典，未知语言回退中文', () => {
    expect(resolveTourLocale('en-US')).toBe('en-US')
    expect(resolveTourLocale('th-TH')).toBe('th-TH')
    expect(resolveTourLocale('ja-JP')).toBe('zh-CN')
    expect(tourCopy('zh-CN').skip).toBe('跳过')
    expect(tourCopy('en-US').skip).toBe('Skip')
    expect(tourCopy('th-TH').skip).toBe('ข้าม')
    expect(tourCopy('zh-CN').steps.brand.title).toContain('首页')
    expect(tourCopy('en-US').steps.help.title.toLowerCase()).toContain('help')
    expect(tourCopy('th-TH').finish).toBe('เสร็จสิ้น')
  })
})

describe('帮助引导目标', () => {
  it('选择器覆盖 layout 与 MainView 的稳定节点', () => {
    expect(HELP_TOUR_STEPS.map(step => step.selector)).toEqual([
      '.layout-container .topbar .brand',
      '.layout-container .module-nav',
      '.layout-container .side-nav',
      '.layout-container .tools .tool-btn',
      '.layout-container .tool-btn[data-help-center]',
      '.main-view .tab-tools button[data-page-help]',
      '.main-view .tabs > .el-tabs__header',
    ])
  })

  it('目标不存在或隐藏时跳过，只保留可见步骤', () => {
    const visible = fakeEl()
    const hidden = fakeEl({ display: 'none' })
    const zero = fakeEl({ width: 0, height: 0 })
    const aria = fakeEl({ ariaHidden: true })
    const parentHidden = fakeEl({ parent: fakeEl({ visibility: 'hidden' }) })
    const root = {
      querySelector(selector: string) {
        return ({
          '.layout-container .topbar .brand': visible,
          '.layout-container .module-nav': hidden,
          '.layout-container .side-nav': zero,
          '.layout-container .tools .tool-btn': aria,
          '.layout-container .tool-btn[data-help-center]': parentHidden,
          '.main-view .tabs > .el-tabs__header': visible,
        } as Record<string, FakeEl>)[selector] ?? null
      },
    }
    const styleOf = (el: FakeEl) => ({
      display: el.display ?? 'block',
      visibility: el.visibility ?? 'visible',
      opacity: el.opacity ?? '1',
    })
    expect(findVisibleTarget('.missing', root, styleOf)).toBeNull()
    expect(findVisibleTarget('.layout-container .module-nav', root, styleOf)).toBeNull()
    expect(resolveVisibleSteps(HELP_TOUR_STEPS, root, styleOf).map(step => step.id)).toEqual(['brand', 'tabs'])
  })
})

describe('帮助引导避让', () => {
  it('已有弹窗、抽屉或搜索层时视为阻挡，引导自身除外', () => {
    const overlay = fakeEl()
    const tour = fakeEl()
    const root = {
      querySelectorAll(selector: string) {
        if (selector.includes('el-tour')) return []
        if (selector.includes('el-overlay')) return [overlay]
        return []
      },
    }
    const styleOf = (el: FakeEl) => ({
      display: el.display ?? 'block',
      visibility: el.visibility ?? 'visible',
      opacity: el.opacity ?? '1',
    })
    expect(hasBlockingLayer(root, styleOf)).toBe(true)
    const idle = {
      querySelectorAll(selector: string) {
        if (selector.includes('.el-tour')) return [tour]
        return []
      },
    }
    expect(hasBlockingLayer(idle, styleOf)).toBe(false)
  })

  it('输入框和可编辑焦点不抢占', () => {
    expect(isEditableFocus(fakeEl({ tagName: 'INPUT' }) as unknown as Element)).toBe(true)
    expect(isEditableFocus(fakeEl({ tagName: 'TEXTAREA' }) as unknown as Element)).toBe(true)
    expect(isEditableFocus(fakeEl({ tagName: 'DIV', isContentEditable: true }) as unknown as Element)).toBe(true)
    expect(isEditableFocus(fakeEl({ tagName: 'BUTTON' }) as unknown as Element)).toBe(false)
    expect(isEditableFocus(null)).toBe(false)
  })
})
