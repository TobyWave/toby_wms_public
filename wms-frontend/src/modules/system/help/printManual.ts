import type { HelpDoc, HelpSection } from './helpTypes'

type PrintChapter = { title: string; doc: HelpDoc; sections: HelpSection[] }
type LocaleKey = 'zh-CN' | 'en-US' | 'th-TH'

const SAFE_IMAGE = /^data:image\/(?:png|jpeg|jpg);base64,[A-Za-z0-9+/]+={0,2}$/i

const DICT: Record<LocaleKey, Record<string, string>> = {
  'zh-CN': {
    manual: '操作手册',
    toc: '目录',
    intro: '介绍',
    steps: '操作步骤',
    cautions: '注意事项',
    auto: '自动说明',
    autoNote: '以下内容根据当前页面配置生成。',
    faq: '常见问题',
    exception: '异常',
    figures: '图示',
    empty: '没有可打印的帮助章节',
    noDom: '当前环境无法打印',
    noFrame: '无法创建打印文档',
    imageFailed: '帮助图片加载失败',
    printFailed: '打印失败'
  },
  'en-US': {
    manual: 'Operation Manual',
    toc: 'Contents',
    intro: 'Introduction',
    steps: 'Steps',
    cautions: 'Notes',
    auto: 'Auto notes',
    autoNote: 'Generated from the current page configuration.',
    faq: 'FAQ',
    exception: 'Exception',
    figures: 'Figures',
    empty: 'No help chapters to print',
    noDom: 'Printing is unavailable in this environment',
    noFrame: 'Unable to create the print document',
    imageFailed: 'Failed to load a help image',
    printFailed: 'Print failed'
  },
  'th-TH': {
    manual: 'คู่มือการใช้งาน',
    toc: 'สารบัญ',
    intro: 'บทนำ',
    steps: 'ขั้นตอนการทำงาน',
    cautions: 'ข้อควรทราบ',
    auto: 'คำอธิบายอัตโนมัติ',
    autoNote: 'เนื้อหานี้สร้างจากการตั้งค่าหน้าปัจจุบัน',
    faq: 'คำถามที่พบบ่อย',
    exception: 'ข้อผิดปกติ',
    figures: 'ภาพประกอบ',
    empty: 'ไม่มีบทช่วยเหลือสำหรับพิมพ์',
    noDom: 'สภาพแวดล้อมนี้ไม่สามารถพิมพ์ได้',
    noFrame: 'ไม่สามารถสร้างเอกสารสำหรับพิมพ์',
    imageFailed: 'โหลดรูปภาพช่วยเหลือไม่สำเร็จ',
    printFailed: 'พิมพ์ไม่สำเร็จ'
  }
}

const PRINT_CSS = `
@page { size: A4; margin: 16mm 14mm; }
html, body { margin: 0; padding: 0; }
body {
  color: #222;
  font-family: "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif;
  font-size: 12pt;
  line-height: 1.65;
}
h1, h2, h3, h4, p, ul, figure { margin: 0; }
h1 { font-size: 22pt; margin-bottom: 12px; }
h2 { font-size: 14pt; margin: 16px 0 8px; }
h3 { font-size: 12.5pt; margin: 0 0 6px; }
h4 { font-size: 12pt; margin: 0 0 4px; }
.pre { white-space: pre-wrap; overflow-wrap: anywhere; }
.cover, .toc { break-after: page; page-break-after: always; }
.chapter { break-before: page; page-break-before: always; }
.chapter:first-of-type { break-before: auto; page-break-before: auto; }
.cover + .toc + .chapter, .toc + .chapter { break-before: page; page-break-before: always; }
.block + .block { margin-top: 14px; padding-top: 12px; border-top: 1px solid #ddd; }
.note { color: #555; font-size: 10.5pt; margin-bottom: 8px; }
.section { margin-top: 8px; padding: 8px 10px; background: #f6f6f6; break-inside: avoid; page-break-inside: avoid; }
ul { padding-left: 1.2em; }
li + li { margin-top: 3px; }
figure { margin: 10px 0 0; break-inside: avoid; page-break-inside: avoid; }
img { display: block; max-width: 100%; height: auto; }
figcaption { margin-top: 4px; color: #555; font-size: 10.5pt; }
.faq-item { margin-top: 10px; break-inside: avoid; page-break-inside: avoid; }
.faq-exception { padding: 8px 10px; border: 1px solid #c45656; background: #fff5f5; }
.exception { display: inline-block; margin-left: 8px; color: #c45656; font-size: 10pt; }
.toc ol { padding-left: 1.4em; }
.toc li + li { margin-top: 6px; }
`

function resolveLocale(locale: string): LocaleKey {
  const value = locale.trim().toLowerCase()
  if (value.startsWith('en')) return 'en-US'
  if (value.startsWith('th')) return 'th-TH'
  return 'zh-CN'
}

function textNode(doc: Document, tag: string, value: string, className?: string) {
  const node = doc.createElement(tag)
  if (className) node.className = className
  node.textContent = value
  return node
}

function addBlock(parent: HTMLElement, doc: Document, title: string, body: string) {
  const section = doc.createElement('section')
  section.className = 'block'
  section.appendChild(textNode(doc, 'h2', title))
  section.appendChild(textNode(doc, 'p', body, 'pre'))
  parent.appendChild(section)
}

function visibleSections(sections: HelpSection[]) {
  return sections
    .map(section => ({
      title: section.title.trim(),
      items: section.items.map(item => item.trim()).filter(Boolean)
    }))
    .filter(section => section.title || section.items.length)
}

function safeImage(dataUrl: string) {
  return SAFE_IMAGE.test(dataUrl.replace(/\s+/g, ''))
}

function renderChapter(doc: Document, chapter: PrintChapter, labels: Record<string, string>, volume: boolean) {
  const article = doc.createElement('article')
  article.className = volume ? 'chapter' : 'chapter single'
  article.appendChild(textNode(doc, 'h1', chapter.title))

  const printable = chapter.doc
  const intro = printable.intro.trim()
  const steps = printable.steps.trim()
  const cautions = printable.cautions.trim()
  if (intro) addBlock(article, doc, labels.intro, intro)
  if (steps) addBlock(article, doc, labels.steps, steps)

  const images = (printable.images ?? []).filter(image => safeImage(image.dataUrl))
  if (images.length) {
    const section = doc.createElement('section')
    section.className = 'block'
    section.appendChild(textNode(doc, 'h2', labels.figures))
    for (const image of images) {
      const figure = doc.createElement('figure')
      const img = doc.createElement('img')
      img.alt = image.caption
      img.src = image.dataUrl.replace(/\s+/g, '')
      figure.appendChild(img)
      if (image.caption.trim()) figure.appendChild(textNode(doc, 'figcaption', image.caption))
      section.appendChild(figure)
    }
    article.appendChild(section)
  }

  if (cautions) addBlock(article, doc, labels.cautions, cautions)

  const faq = (printable.faq ?? []).filter(item => item.question.trim() || item.answer.trim())
  if (faq.length) {
    const section = doc.createElement('section')
    section.className = 'block'
    section.appendChild(textNode(doc, 'h2', labels.faq))
    for (const item of faq) {
      const entry = doc.createElement('article')
      entry.className = item.exception ? 'faq-item faq-exception' : 'faq-item'
      const heading = textNode(doc, 'h3', item.question)
      if (item.exception) heading.appendChild(textNode(doc, 'span', labels.exception, 'exception'))
      entry.appendChild(heading)
      if (item.answer.trim()) entry.appendChild(textNode(doc, 'p', item.answer, 'pre'))
      section.appendChild(entry)
    }
    article.appendChild(section)
  }

  const sections = printable.auto ? visibleSections(chapter.sections) : []
  if (sections.length) {
    const section = doc.createElement('section')
    section.className = 'block'
    section.appendChild(textNode(doc, 'h2', labels.auto))
    section.appendChild(textNode(doc, 'p', labels.autoNote, 'note'))
    for (const item of sections) {
      const block = doc.createElement('section')
      block.className = 'section'
      if (item.title) block.appendChild(textNode(doc, 'h4', item.title))
      if (item.items.length) {
        const list = doc.createElement('ul')
        for (const line of item.items) list.appendChild(textNode(doc, 'li', line))
        block.appendChild(list)
      }
      section.appendChild(block)
    }
    article.appendChild(section)
  }

  return article
}

function renderManual(doc: Document, chapters: PrintChapter[], locale: LocaleKey) {
  const labels = DICT[locale]
  doc.documentElement.setAttribute('lang', locale)
  doc.head.textContent = ''
  doc.body.textContent = ''

  const style = doc.createElement('style')
  style.textContent = PRINT_CSS
  doc.head.appendChild(style)
  doc.head.appendChild(textNode(doc, 'title', chapters.length > 1 ? labels.manual : chapters[0].title))

  const volume = chapters.length > 1
  if (volume) {
    const cover = doc.createElement('section')
    cover.className = 'cover'
    cover.appendChild(textNode(doc, 'h1', labels.manual))
    doc.body.appendChild(cover)

    const toc = doc.createElement('nav')
    toc.className = 'toc'
    toc.appendChild(textNode(doc, 'h2', labels.toc))
    const list = doc.createElement('ol')
    for (const chapter of chapters) list.appendChild(textNode(doc, 'li', chapter.title))
    toc.appendChild(list)
    doc.body.appendChild(toc)
  }

  for (const chapter of chapters) doc.body.appendChild(renderChapter(doc, chapter, labels, volume))
}

function waitForImages(doc: Document, failedMessage: string) {
  const images = Array.from(doc.querySelectorAll('img'))
  return Promise.all(images.map(image => {
    if (image.complete) {
      return image.naturalWidth > 0 ? Promise.resolve() : Promise.reject(new Error(failedMessage))
    }
    return new Promise<void>((resolve, reject) => {
      const succeed = () => resolve()
      const fail = () => reject(new Error(failedMessage))
      image.addEventListener('load', succeed, { once: true })
      image.addEventListener('error', fail, { once: true })
      if (image.complete) {
        if (image.naturalWidth > 0) succeed()
        else fail()
      }
    })
  })).then(() => undefined)
}

export async function printManual(chapters: { title: string; doc: HelpDoc; sections: HelpSection[] }[], locale: string, valid = () => true): Promise<void> {
  const lang = resolveLocale(locale)
  const labels = DICT[lang]
  if (!chapters.length) throw new Error(labels.empty)
  if (typeof document === 'undefined' || !document.body) throw new Error(labels.noDom)

  const iframe = document.createElement('iframe')
  iframe.setAttribute('aria-hidden', 'true')
  iframe.setAttribute('title', labels.manual)
  iframe.style.position = 'fixed'
  iframe.style.left = '0'
  iframe.style.top = '0'
  iframe.style.width = '210mm'
  iframe.style.height = '297mm'
  iframe.style.border = '0'
  iframe.style.opacity = '0'
  iframe.style.pointerEvents = 'none'
  document.body.appendChild(iframe)

  try {
    const frameDoc = iframe.contentDocument
    const frameWin = iframe.contentWindow
    if (!frameDoc?.head || !frameDoc.body || !frameWin) throw new Error(labels.noFrame)

    renderManual(frameDoc, chapters, lang)
    await waitForImages(frameDoc, labels.imageFailed)
    if (!valid()) return
    frameWin.focus()
    frameWin.print()
  } catch (error) {
    if (error instanceof Error) throw error
    throw new Error(labels.printFailed)
  } finally {
    iframe.remove()
  }
}
