import request from '@/utils/request'
import type { HelpDoc } from './helpTypes'

export function notifyHelpChanged() {
  window.dispatchEvent(new Event('wms-help-changed'))
}

export const loadHelp = (menuId: string, locale = 'zh-CN') =>
  request.post<HelpDoc, HelpDoc>('/sys/help/get', { menuId, locale })

export type HelpEntry = { menuId: string; faq: NonNullable<HelpDoc['faq']>[number] }
export const loadFaq = (locale: string) =>
  request.get<HelpEntry[], HelpEntry[]>('/sys/help/faq', { params: { locale } })
export const saveHelp = (menuId: string, doc: HelpDoc) => request.post('/sys/help/save', { ...doc, menuId })
