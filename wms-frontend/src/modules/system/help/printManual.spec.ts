import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { HelpDoc, HelpSection } from './helpTypes'
import { printManual } from './printManual'

const PNG = 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=='
const JPEG = 'data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAP//////////////////////////////////////////////////////////////////////////////////////wgALCAABAAEBAREA/8QAFBABAAAAAAAAAAAAAAAAAAAAAP/aAAgBAQABPxA='

type Listener = (event?: unknown) => void

class FakeNode {
  tagName: string
  childNodes: FakeNode[] = []
  parentNode: FakeNode | null = null
  attributes = new Map<string, string>()
  style: Record<string, string> & { cssText: string } = { cssText: '' }
  className = ''
  private text = ''
  private listeners = new Map<string, Listener[]>()

  constructor(tagName: string) {
    this.tagName = tagName.toUpperCase()
  }

  get children() {
    return this.childNodes
  }

  get textContent(): string {
    return this.text + this.childNodes.map(node => node.textContent).join('')
  }

  set textContent(value: string) {
    this.childNodes = []
    this.text = value
  }

  appendChild<T extends FakeNode>(node: T): T {
    node.parentNode = this
    this.childNodes.push(node)
    return node
  }

  removeChild<T extends FakeNode>(node: T): T {
    this.childNodes = this.childNodes.filter(child => child !== node)
    node.parentNode = null
    return node
  }

  remove() {
    this.parentNode?.removeChild(this)
  }

  setAttribute(name: string, value: string) {
    this.attributes.set(name, value)
    if (name === 'class') this.className = value
  }

  getAttribute(name: string) {
    return this.attributes.get(name) ?? null
  }

  addEventListener(type: string, listener: Listener) {
    const list = this.listeners.get(type) ?? []
    list.push(listener)
    this.listeners.set(type, list)
  }

  dispatch(type: string) {
    for (const listener of this.listeners.get(type) ?? []) listener()
  }

  querySelectorAll(selector: string): FakeNode[] {
    const found: FakeNode[] = []
    const visit = (node: FakeNode) => {
      if (matches(node, selector)) found.push(node)
      node.childNodes.forEach(visit)
    }
    this.childNodes.forEach(visit)
    return found
  }

  querySelector(selector: string) {
    return this.querySelectorAll(selector)[0] ?? null
  }
}

class FakeImage extends FakeNode {
  complete = false
  naturalWidth = 0
  alt = ''
  private source = ''
  onload: Listener | null = null
  onerror: Listener | null = null

  constructor() {
    super('img')
  }

  get src() {
    return this.source
  }

  set src(value: string) {
    this.source = value
    this.setAttribute('src', value)
    if (holdImages) {
      pendingImages.push(this)
      return
    }
    queueMicrotask(() => this.finish(!failImages))
  }

  finish(ok: boolean) {
    this.complete = ok
    this.naturalWidth = ok ? 1 : 0
    const type = ok ? 'load' : 'error'
    this.dispatch(type)
    if (ok) this.onload?.()
    else this.onerror?.()
  }
}

class FakeIFrame extends FakeNode {
  contentDocument: FakeDocument
  contentWindow: {
    document: FakeDocument
    focus: () => void
    print: () => void
    addEventListener: (type: string, listener: Listener) => void
    dispatch: (type: string) => void
  }

  constructor(doc: FakeDocument) {
    super('iframe')
    this.contentDocument = createDocument()
    const listeners = new Map<string, Listener[]>()
    this.contentWindow = {
      document: this.contentDocument,
      focus: vi.fn(),
      print: vi.fn(() => {
        printed.push(snapshot(this.contentDocument))
        if (printError) throw printError
        for (const listener of listeners.get('afterprint') ?? []) listener()
      }),
      addEventListener: (type, listener) => {
        const list = listeners.get(type) ?? []
        list.push(listener)
        listeners.set(type, list)
      },
      dispatch: type => {
        for (const listener of listeners.get(type) ?? []) listener()
      }
    }
    void doc
  }
}

class FakeDocument extends FakeNode {
  documentElement: FakeNode
  head: FakeNode
  body: FakeNode
  defaultView: unknown

  constructor() {
    super('#document')
    this.documentElement = new FakeNode('html')
    this.head = new FakeNode('head')
    this.body = new FakeNode('body')
    this.documentElement.appendChild(this.head)
    this.documentElement.appendChild(this.body)
    this.appendChild(this.documentElement)
  }

  createElement(tag: string) {
    if (tag.toLowerCase() === 'iframe') return new FakeIFrame(this)
    if (tag.toLowerCase() === 'img') return new FakeImage()
    return new FakeNode(tag)
  }

  createTextNode(value: string) {
    const node = new FakeNode('#text')
    node.textContent = value
    return node
  }

  open() {
    this.head.childNodes = []
    this.body.childNodes = []
    return this
  }

  write(html: string) {
    void html
  }

  close() {}

  get images() {
    return this.body.querySelectorAll('img') as FakeImage[]
  }
}

function matches(node: FakeNode, selector: string) {
  if (selector.startsWith('.')) return node.className.split(/\s+/).includes(selector.slice(1))
  return node.tagName === selector.toUpperCase()
}

function createDocument() {
  return new FakeDocument()
}

function snapshot(doc: FakeDocument) {
  return {
    text: doc.body.textContent,
    htmlClasses: collectClasses(doc.body),
    images: (doc.body.querySelectorAll('img') as FakeImage[]).map(img => ({ src: img.src, alt: img.alt })),
    css: doc.head.textContent + doc.head.childNodes.map(node => node.textContent).join(''),
    scripts: doc.querySelectorAll('script').length + doc.body.querySelectorAll('script').length
  }
}

function collectClasses(node: FakeNode): string[] {
  return [node.className, ...node.childNodes.flatMap(collectClasses)].filter(Boolean)
}

let page: FakeDocument
let printed: ReturnType<typeof snapshot>[]
let holdImages = false
let failImages = false
let pendingImages: FakeImage[] = []
let printError: Error | undefined
const fetchSpy = vi.fn(() => {
  throw new Error('network disabled')
})

function installBrowser() {
  page = createDocument()
  printed = []
  holdImages = false
  failImages = false
  pendingImages = []
  printError = undefined
  vi.stubGlobal('document', page)
  vi.stubGlobal('window', { document: page })
  vi.stubGlobal('fetch', fetchSpy)
  vi.stubGlobal('XMLHttpRequest', class {
    open() { throw new Error('network disabled') }
  })
}

function chapter(title: string, doc: Partial<HelpDoc> & Record<string, unknown> = {}, sections: HelpSection[] = []) {
  return {
    title,
    doc: { intro: '', steps: '', cautions: '', auto: false, ...doc } as HelpDoc,
    sections
  }
}

beforeEach(() => {
  fetchSpy.mockClear()
  installBrowser()
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('printManual', () => {
  it('单篇打印正文、注意事项并保留换行，不生成整册封面目录', async () => {
    await printManual([
      chapter('部门查询', {
        intro: '按部门编码查询。',
        steps: '第一步\n第二步',
        cautions: '核对组织\n再确认部门'
      })
    ], 'zh-CN')

    expect(printed).toHaveLength(1)
    expect(printed[0].text).toContain('部门查询')
    expect(printed[0].text).toContain('介绍')
    expect(printed[0].text).toContain('按部门编码查询。')
    expect(printed[0].text).toContain('操作步骤')
    expect(printed[0].text).toContain('第一步\n第二步')
    expect(printed[0].text).toContain('注意事项')
    expect(printed[0].text).toContain('核对组织\n再确认部门')
    expect(printed[0].text).not.toContain('目录')
    expect(printed[0].css).toMatch(/A4/)
    expect(printed[0].css).toMatch(/pre-wrap/)
    expect(page.body.childNodes).toHaveLength(0)
    expect(fetchSpy).not.toHaveBeenCalled()
  })

  it('整册生成封面、目录和分页，并按章节输出', async () => {
    await printManual([
      chapter('部门查询', { intro: '查部门' }),
      chapter('项目查询', { intro: '查项目' })
    ], 'zh-CN')

    expect(printed[0].text).toContain('操作手册')
    expect(printed[0].text).toContain('目录')
    expect(printed[0].text).toContain('部门查询')
    expect(printed[0].text).toContain('项目查询')
    expect(printed[0].htmlClasses.some(name => name.includes('cover'))).toBe(true)
    expect(printed[0].htmlClasses.some(name => name.includes('toc'))).toBe(true)
    expect(printed[0].css).toMatch(/page-break|break-before/)
  })

  it('auto 为真时输出 sections，为假时不输出', async () => {
    const sections = [{ title: '查询条件', items: ['部门编码'] }]
    await printManual([chapter('部门查询', { auto: true, intro: '说明' }, sections)], 'zh-CN')
    expect(printed[0].text).toContain('自动说明')
    expect(printed[0].text).toContain('查询条件')
    expect(printed[0].text).toContain('部门编码')

    printed = []
    await printManual([chapter('部门查询', { auto: false, intro: '说明' }, sections)], 'zh-CN')
    expect(printed[0].text).not.toContain('自动说明')
    expect(printed[0].text).not.toContain('部门编码')
  })

  it('输出 FAQ 并把异常项单独标记', async () => {
    await printManual([
      chapter('部门查询', {
        intro: '说明',
        faq: [
          { question: '查不到怎么办', answer: '重置条件后重试', exception: false },
          { question: '结果不一致', answer: '联系值班人员', exception: true }
        ]
      })
    ], 'zh-CN')

    expect(printed[0].text).toContain('常见问题')
    expect(printed[0].text).toContain('查不到怎么办')
    expect(printed[0].text).toContain('重置条件后重试')
    expect(printed[0].text).toContain('结果不一致')
    expect(printed[0].text).toContain('异常')
    expect(printed[0].htmlClasses.some(name => name.includes('exception'))).toBe(true)
  })

  it('只嵌入 base64 PNG/JPEG，并等待图片加载后再打印', async () => {
    holdImages = true
    const pending = printManual([
      chapter('部门查询', {
        intro: '说明',
        images: [
          { caption: '界面截图', dataUrl: PNG },
          { caption: '照片', dataUrl: JPEG },
          { caption: '远程图', dataUrl: 'https://example.com/a.png' },
          { caption: '脚本图', dataUrl: 'data:image/svg+xml;base64,PHN2Zz4=' }
        ]
      })
    ], 'zh-CN')

    await Promise.resolve()
    expect(printed).toHaveLength(0)
    expect(pendingImages).toHaveLength(2)
    pendingImages.forEach(img => img.finish(true))
    await pending

    expect(printed[0].images).toEqual([
      { src: PNG, alt: '界面截图' },
      { src: JPEG, alt: '照片' }
    ])
    expect(printed[0].text).toContain('界面截图')
    expect(printed[0].text).not.toContain('https://example.com/a.png')
  })

  it('用户内容按纯文本写入，不生成脚本节点', async () => {
    await printManual([
      chapter('<script>alert(1)</script>', {
        intro: '<img src=x onerror=alert(1)>',
        steps: '正常步骤'
      })
    ], 'zh-CN')

    expect(printed[0].scripts).toBe(0)
    expect(printed[0].text).toContain('<script>alert(1)</script>')
    expect(printed[0].text).toContain('<img src=x onerror=alert(1)>')
    expect(printed[0].images).toHaveLength(0)
  })

  it('按 locale 使用中英泰词典', async () => {
    await printManual([chapter('Location', { intro: 'Find a location', cautions: 'Check bin' })], 'en-US')
    expect(printed[0].text).toContain('Introduction')
    expect(printed[0].text).toContain('Notes')
    expect(printed[0].text).not.toContain('介绍')

    printed = []
    await printManual([
      chapter('ตำแหน่ง', { intro: 'ค้นหาตำแหน่ง' }),
      chapter('สต็อก', { intro: 'ค้นหาสต็อก' })
    ], 'th-TH')
    expect(printed[0].text).toContain('คู่มือการใช้งาน')
    expect(printed[0].text).toContain('สารบัญ')
  })

  it('图片加载失败或打印失败时抛错并清理 iframe', async () => {
    failImages = true
    await expect(printManual([
      chapter('部门查询', { images: [{ caption: '坏图', dataUrl: PNG }] })
    ], 'zh-CN')).rejects.toThrow()
    expect(page.body.childNodes).toHaveLength(0)

    failImages = false
    printError = new Error('print failed')
    await expect(printManual([chapter('部门查询', { intro: '说明' })], 'zh-CN')).rejects.toThrow('print failed')
    expect(page.body.childNodes).toHaveLength(0)
  })

  it('没有章节时抛错', async () => {
    await expect(printManual([], 'zh-CN')).rejects.toThrow()
    expect(printed).toHaveLength(0)
  })
})
