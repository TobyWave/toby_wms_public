import request from '@/utils/request'
import type { HelpDoc } from './helpTypes'

export type HelpHistoryAction = 'BASELINE' | 'SAVE' | 'IMPORT' | 'RESTORE'

export interface HelpHistoryEntry {
  version: number
  author: string
  createdAt: string
  action: string
}

export const loadHelpHistory = (menuId: string, locale: string) =>
  request.post<HelpHistoryEntry[], HelpHistoryEntry[]>('/sys/help/history', { menuId, locale })

export const loadHelpSnapshot = (menuId: string, locale: string, version: number) =>
  request.post<HelpDoc, HelpDoc>('/sys/help/snapshot', { menuId, locale, version })

export const restoreHelpVersion = (menuId: string, locale: string, version: number, targetVersion: number) =>
  request.post('/sys/help/restore', { menuId, locale, version, targetVersion })
