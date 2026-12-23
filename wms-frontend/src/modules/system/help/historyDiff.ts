import type { HelpDoc } from './helpTypes'
import { helpFaqList, type HelpFaqItem } from './articleFaq'
import { helpImageList, type HelpImageItem } from './articleImages'

export type HelpDiffStatus = 'same' | 'changed' | 'added' | 'removed'

export interface HelpTextDiff {
  current: string
  history: string
  changed: boolean
}

export interface HelpImageDiff {
  status: HelpDiffStatus
  currentCaption: string
  historyCaption: string
  currentUrl: string
  historyUrl: string
  imageChanged: boolean
  captionChanged: boolean
}

export interface HelpFaqDiff {
  status: HelpDiffStatus
  current?: HelpFaqItem
  history?: HelpFaqItem
}

export interface HelpDocDiff {
  intro: HelpTextDiff
  steps: HelpTextDiff
  cautions: HelpTextDiff
  auto: { current: boolean; history: boolean; changed: boolean }
  images: HelpImageDiff[]
  faq: HelpFaqDiff[]
  changed: boolean
}

function textDiff(current: string, history: string): HelpTextDiff {
  return { current, history, changed: current !== history }
}

function imageAt(list: HelpImageItem[], index: number): HelpImageItem | undefined {
  return index < list.length ? list[index] : undefined
}

function faqAt(list: HelpFaqItem[], index: number): HelpFaqItem | undefined {
  return index < list.length ? list[index] : undefined
}

function sameFaq(left: HelpFaqItem, right: HelpFaqItem) {
  return left.question === right.question && left.answer === right.answer && left.exception === right.exception
}

export function diffHelpDoc(current: HelpDoc, history: HelpDoc): HelpDocDiff {
  const intro = textDiff(current.intro, history.intro)
  const steps = textDiff(current.steps, history.steps)
  const cautions = textDiff(current.cautions, history.cautions)
  const auto = { current: current.auto, history: history.auto, changed: current.auto !== history.auto }
  const currentImages = helpImageList(current)
  const historyImages = helpImageList(history)
  const imageCount = Math.max(currentImages.length, historyImages.length)
  const images: HelpImageDiff[] = []
  for (let index = 0; index < imageCount; index++) {
    const now = imageAt(currentImages, index)
    const then = imageAt(historyImages, index)
    if (now && then) {
      const imageChanged = now.dataUrl !== then.dataUrl
      const captionChanged = now.caption !== then.caption
      images.push({
        status: imageChanged || captionChanged ? 'changed' : 'same',
        currentCaption: now.caption,
        historyCaption: then.caption,
        currentUrl: now.dataUrl,
        historyUrl: then.dataUrl,
        imageChanged,
        captionChanged
      })
    } else if (then) {
      images.push({
        status: 'added',
        currentCaption: '',
        historyCaption: then.caption,
        currentUrl: '',
        historyUrl: then.dataUrl,
        imageChanged: true,
        captionChanged: true
      })
    } else if (now) {
      images.push({
        status: 'removed',
        currentCaption: now.caption,
        historyCaption: '',
        currentUrl: now.dataUrl,
        historyUrl: '',
        imageChanged: true,
        captionChanged: true
      })
    }
  }
  const currentFaq = helpFaqList(current)
  const historyFaq = helpFaqList(history)
  const faqCount = Math.max(currentFaq.length, historyFaq.length)
  const faq: HelpFaqDiff[] = []
  for (let index = 0; index < faqCount; index++) {
    const now = faqAt(currentFaq, index)
    const then = faqAt(historyFaq, index)
    if (now && then) faq.push({ status: sameFaq(now, then) ? 'same' : 'changed', current: now, history: then })
    else if (then) faq.push({ status: 'added', history: then })
    else if (now) faq.push({ status: 'removed', current: now })
  }
  const changed = intro.changed || steps.changed || cautions.changed || auto.changed
    || images.some(item => item.status !== 'same')
    || faq.some(item => item.status !== 'same')
  return { intro, steps, cautions, auto, images, faq, changed }
}
