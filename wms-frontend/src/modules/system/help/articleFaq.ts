import type { HelpDoc } from './helpTypes'

export type HelpFaqItem = NonNullable<HelpDoc['faq']>[number]

export const HELP_FAQ_MAX = 15
export const HELP_QUESTION_MAX = 200
export const HELP_ANSWER_MAX = 2000

export function helpFaqList(doc: HelpDoc): HelpFaqItem[] {
  return Array.isArray(doc.faq) ? doc.faq : []
}

export function clipFaqText(value: string, limit: number): string {
  return value.length > limit ? value.slice(0, limit) : value
}

export function addHelpFaq(list: HelpFaqItem[], exception: boolean): HelpFaqItem[] | null {
  if (list.length >= HELP_FAQ_MAX) return null
  return [...list, { question: '', answer: '', exception }]
}

export function removeHelpFaq(list: HelpFaqItem[], index: number): HelpFaqItem[] {
  if (index < 0 || index >= list.length) return list.slice()
  return list.filter((_, itemIndex) => itemIndex !== index)
}

export function patchHelpFaq(
  list: HelpFaqItem[],
  index: number,
  patch: Partial<HelpFaqItem>
): HelpFaqItem[] {
  if (index < 0 || index >= list.length) return list.slice()
  return list.map((item, itemIndex) => {
    if (itemIndex !== index) return { ...item }
    return {
      question: clipFaqText(patch.question ?? item.question, HELP_QUESTION_MAX),
      answer: clipFaqText(patch.answer ?? item.answer, HELP_ANSWER_MAX),
      exception: patch.exception ?? item.exception
    }
  })
}

export function readableHelpFaq(list: HelpFaqItem[]): { faq: HelpFaqItem[]; exceptions: HelpFaqItem[] } {
  const faq: HelpFaqItem[] = []
  const exceptions: HelpFaqItem[] = []
  for (const item of list) {
    const question = item.question.trim()
    const answer = item.answer.trim()
    if (!question && !answer) continue
    const next = { question, answer, exception: item.exception }
    if (item.exception) exceptions.push(next)
    else faq.push(next)
  }
  return { faq, exceptions }
}
