import request from '@/utils/request'
import type { HelpDoc } from './helpTypes'
import type { HelpCatalogRow, HelpImportPayload } from './transfer'

export type HelpFetchedDoc = HelpDoc & { version?: number }

const HELP_TRANSFER_TIMEOUT = 60_000

export const loadHelpCatalog = () =>
  request.get<HelpCatalogRow[], HelpCatalogRow[]>('/sys/help/catalog')

export const loadHelpForTransfer = (menuId: string, locale: string) =>
  request.post<HelpFetchedDoc, HelpFetchedDoc>(
    '/sys/help/get',
    { menuId, locale },
    { timeout: HELP_TRANSFER_TIMEOUT }
  )

export const importHelpDoc = (payload: HelpImportPayload) =>
  request.post('/sys/help/import', payload, { timeout: HELP_TRANSFER_TIMEOUT })
