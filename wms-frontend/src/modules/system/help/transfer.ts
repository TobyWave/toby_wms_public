import { HELP_ANSWER_MAX, HELP_FAQ_MAX, HELP_QUESTION_MAX } from './articleFaq'
import {
  HELP_CAPTION_MAX,
  HELP_IMAGE_MAX,
  isSafeHelpImageUrl
} from './articleImages'
import type { HelpDoc } from './helpTypes'

export const HELP_LOCALES = ['zh-CN', 'en-US', 'th-TH'] as const
export type HelpLocale = (typeof HELP_LOCALES)[number]

export const HELP_PACK_MAX_ITEMS = 500
export const HELP_PACK_MAX_BYTES = 48 * 1024 * 1024
export const HELP_INTRO_MAX = 1000
export const HELP_STEPS_MAX = 8000
export const HELP_CAUTIONS_MAX = 3000

export interface HelpCatalogRow {
  menuId: string
  menuCode: string
  name: string
  locale: string
  version: number
  exists: boolean
}

export interface HelpPackFaq {
  question: string
  answer: string
  exception: boolean
}

export interface HelpPackImage {
  caption: string
  dataUrl: string
}

export interface HelpPackDoc {
  intro: string
  steps: string
  cautions: string
  auto: boolean
  faq: HelpPackFaq[]
  images: HelpPackImage[]
}

export interface HelpPackItem {
  menuCode: string
  name: string
  locale: HelpLocale
  doc: HelpPackDoc
}

export interface HelpPack {
  items: HelpPackItem[]
}

export type HelpFetchedDoc = HelpDoc & { version?: number }

export type HelpMatchStatus = 'new' | 'conflict' | 'missing'

export interface HelpMatchRow {
  key: string
  menuCode: string
  name: string
  locale: HelpLocale
  doc: HelpPackDoc
  status: HelpMatchStatus
  targetName: string
  menuId: string
  version: number
  exists: boolean
  selected: boolean
}

export interface HelpImportPayload {
  menuId: string
  menuCode: string
  locale: string
  version: number
  overwrite: boolean
  intro: string
  steps: string
  cautions: string
  auto: boolean
  faq: HelpPackFaq[]
  images: HelpPackImage[]
}

export type HelpPackIssueCode =
  | 'json'
  | 'structure'
  | 'empty'
  | 'count'
  | 'duplicate'
  | 'locale'
  | 'field'
  | 'faq'
  | 'image'
  | 'length'
  | 'size'

export interface HelpPackIssue {
  code: HelpPackIssueCode
  menuCode?: string
  locale?: string
  field?: string
  limit?: number
}

export interface HelpTransferFailure {
  menuCode: string
  locale: string
  reason: string
}

export function isHelpLocale(value: string): value is HelpLocale {
  return (HELP_LOCALES as readonly string[]).includes(value)
}

export function helpMatchKey(menuCode: string, locale: string) {
  return `${menuCode}\0${locale}`
}

export function normalizeCatalog(rows: unknown): HelpCatalogRow[] {
  if (!Array.isArray(rows)) return []
  const result: HelpCatalogRow[] = []
  for (const row of rows) {
    if (!row || typeof row !== 'object') continue
    const item = row as Record<string, unknown>
    const menuId = stringifyId(item.menuId)
    const menuCode = typeof item.menuCode === 'string' ? item.menuCode.trim() : ''
    const locale = typeof item.locale === 'string' ? item.locale : ''
    if (!menuId || !menuCode || !isHelpLocale(locale)) continue
    result.push({
      menuId,
      menuCode,
      name: typeof item.name === 'string' ? item.name : '',
      locale,
      version: typeof item.version === 'number' && Number.isFinite(item.version) ? item.version : 0,
      exists: item.exists === true
    })
  }
  return result
}

export function exportableCatalog(rows: HelpCatalogRow[]): HelpCatalogRow[] {
  return rows.filter(row => row.exists)
}

export function sanitizeHelpDoc(source: unknown): HelpPackDoc | null {
  if (!source || typeof source !== 'object') return null
  const doc = source as Record<string, unknown>
  if (typeof doc.intro !== 'string' || typeof doc.steps !== 'string' || typeof doc.cautions !== 'string') {
    return null
  }
  if (typeof doc.auto !== 'boolean') return null
  const faq = sanitizeFaq(doc.faq)
  const images = sanitizeImages(doc.images)
  if (!faq || !images) return null
  return {
    intro: doc.intro,
    steps: doc.steps,
    cautions: doc.cautions,
    auto: doc.auto,
    faq,
    images
  }
}

export function toExportItem(row: HelpCatalogRow, fetched: HelpFetchedDoc): HelpPackItem | null {
  if (!isHelpLocale(row.locale)) return null
  if (fetched.locale && fetched.locale !== row.locale) return null
  if (fetched.version != null && fetched.version !== row.version) return null
  const doc = sanitizeHelpDoc({
    intro: fetched.intro ?? '',
    steps: fetched.steps ?? '',
    cautions: fetched.cautions ?? '',
    auto: fetched.auto !== false,
    faq: fetched.faq ?? [],
    images: fetched.images ?? []
  })
  if (!doc) return null
  const item = {
    menuCode: row.menuCode,
    name: row.name,
    locale: row.locale,
    doc
  }
  const checked = parseHelpPack({ items: [item] })
  return checked.ok ? checked.pack.items[0] : null
}

export function buildHelpPack(items: HelpPackItem[]): HelpPack {
  return {
    items: items.map(item => ({
      menuCode: item.menuCode,
      name: item.name,
      locale: item.locale,
      doc: {
        intro: item.doc.intro,
        steps: item.doc.steps,
        cautions: item.doc.cautions,
        auto: item.doc.auto,
        faq: item.doc.faq.map(faq => ({
          question: faq.question,
          answer: faq.answer,
          exception: faq.exception
        })),
        images: item.doc.images.map(image => ({
          caption: image.caption,
          dataUrl: image.dataUrl
        }))
      }
    }))
  }
}

export function serializeHelpPack(pack: HelpPack): string {
  return JSON.stringify(buildHelpPack(pack.items), null, 2)
}

export function helpPackHasForbiddenFields(value: unknown): boolean {
  const text = JSON.stringify(value)
  return /"menuId"|"version"|"userId"|"username"|"createBy"|"updateBy"|"createdBy"|"updatedBy"/.test(text)
}

export function parseHelpPackText(raw: string, byteLength = raw.length):
  { ok: true; pack: HelpPack } | { ok: false; issues: HelpPackIssue[] } {
  if (byteLength > HELP_PACK_MAX_BYTES) return { ok: false, issues: [{ code: 'size' }] }
  let parsed: unknown
  try {
    parsed = JSON.parse(raw)
  } catch {
    return { ok: false, issues: [{ code: 'json' }] }
  }
  return parseHelpPack(parsed)
}

export function parseHelpPack(value: unknown):
  { ok: true; pack: HelpPack } | { ok: false; issues: HelpPackIssue[] } {
  if (!value || typeof value !== 'object' || Array.isArray(value)) {
    return { ok: false, issues: [{ code: 'structure' }] }
  }
  const items = (value as { items?: unknown }).items
  if (!Array.isArray(items)) return { ok: false, issues: [{ code: 'structure' }] }
  if (!items.length) return { ok: false, issues: [{ code: 'empty' }] }
  if (items.length > HELP_PACK_MAX_ITEMS) {
    return { ok: false, issues: [{ code: 'count', limit: HELP_PACK_MAX_ITEMS }] }
  }

  const issues: HelpPackIssue[] = []
  const seen = new Set<string>()
  const packItems: HelpPackItem[] = []

  items.forEach((entry, index) => {
    const parsed = parsePackItem(entry, index, issues, seen)
    if (parsed) packItems.push(parsed)
  })

  if (issues.length) return { ok: false, issues }
  return { ok: true, pack: buildHelpPack(packItems) }
}

export function matchHelpPack(pack: HelpPack, catalog: HelpCatalogRow[]): HelpMatchRow[] {
  const byKey = new Map(catalog.map(row => [helpMatchKey(row.menuCode, row.locale), row]))
  return pack.items.map(item => {
    const target = byKey.get(helpMatchKey(item.menuCode, item.locale))
    if (!target) {
      return {
        key: helpMatchKey(item.menuCode, item.locale),
        menuCode: item.menuCode,
        name: item.name,
        locale: item.locale,
        doc: item.doc,
        status: 'missing',
        targetName: '',
        menuId: '',
        version: 0,
        exists: false,
        selected: false
      }
    }
    const status: HelpMatchStatus = target.exists ? 'conflict' : 'new'
    return {
      key: helpMatchKey(item.menuCode, item.locale),
      menuCode: item.menuCode,
      name: item.name,
      locale: item.locale,
      doc: item.doc,
      status,
      targetName: target.name,
      menuId: target.menuId,
      version: target.version,
      exists: target.exists,
      selected: status === 'new'
    }
  })
}

export function selectedImportRows(rows: HelpMatchRow[]): HelpMatchRow[] {
  return rows.filter(row => row.selected && row.status !== 'missing' && row.menuId)
}

export function toImportPayload(row: HelpMatchRow): HelpImportPayload | null {
  if (row.status === 'missing' || !row.menuId) return null
  return {
    menuId: row.menuId,
    menuCode: row.menuCode,
    locale: row.locale,
    version: row.version,
    overwrite: row.status === 'conflict',
    intro: row.doc.intro,
    steps: row.doc.steps,
    cautions: row.doc.cautions,
    auto: row.doc.auto,
    faq: row.doc.faq.map(item => ({ ...item })),
    images: row.doc.images.map(item => ({ ...item }))
  }
}

export async function collectExportItems(
  rows: HelpCatalogRow[],
  fetchDoc: (menuId: string, locale: string) => Promise<HelpFetchedDoc>,
  onProgress?: (done: number, total: number, row: HelpCatalogRow) => void
): Promise<{ items: HelpPackItem[]; failed: HelpTransferFailure[] }> {
  const items: HelpPackItem[] = []
  const failed: HelpTransferFailure[] = []
  for (let index = 0; index < rows.length; index++) {
    const row = rows[index]
    try {
      const fetched = await fetchDoc(row.menuId, row.locale)
      const item = toExportItem(row, fetched)
      if (!item) failed.push({ menuCode: row.menuCode, locale: row.locale, reason: 'locale' })
      else items.push(item)
    } catch (error) {
      failed.push({
        menuCode: row.menuCode,
        locale: row.locale,
        reason: error instanceof Error ? error.message : 'fetch'
      })
    }
    onProgress?.(index + 1, rows.length, row)
  }
  return { items, failed }
}

export async function runHelpImport(
  rows: HelpMatchRow[],
  post: (payload: HelpImportPayload) => Promise<unknown>,
  onProgress?: (done: number, total: number, row: HelpMatchRow, ok: boolean, reason?: string) => void
): Promise<{ succeeded: number; failed: HelpTransferFailure[] }> {
  const selected = selectedImportRows(rows)
  const failed: HelpTransferFailure[] = []
  let succeeded = 0
  for (let index = 0; index < selected.length; index++) {
    const row = selected[index]
    const payload = toImportPayload(row)
    if (!payload) {
      failed.push({ menuCode: row.menuCode, locale: row.locale, reason: 'missing' })
      onProgress?.(index + 1, selected.length, row, false, 'missing')
      continue
    }
    try {
      await post(payload)
      succeeded += 1
      onProgress?.(index + 1, selected.length, row, true)
    } catch (error) {
      const reason = error instanceof Error ? error.message : 'import'
      failed.push({ menuCode: row.menuCode, locale: row.locale, reason })
      onProgress?.(index + 1, selected.length, row, false, reason)
    }
  }
  return { succeeded, failed }
}

export function shouldEmitHelpChanged(succeeded: number) {
  return succeeded > 0
}

function parsePackItem(
  entry: unknown,
  index: number,
  issues: HelpPackIssue[],
  seen: Set<string>
): HelpPackItem | null {
  if (!entry || typeof entry !== 'object' || Array.isArray(entry)) {
    issues.push({ code: 'field', field: `items[${index}]` })
    return null
  }
  const item = entry as Record<string, unknown>
  const menuCode = typeof item.menuCode === 'string' ? item.menuCode.trim() : ''
  const name = typeof item.name === 'string' ? item.name : ''
  const locale = typeof item.locale === 'string' ? item.locale : ''
  if (!menuCode || typeof item.name !== 'string') {
    issues.push({ code: 'field', menuCode, locale, field: 'menuCode/name' })
    return null
  }
  if (!isHelpLocale(locale)) {
    issues.push({ code: 'locale', menuCode, locale })
    return null
  }
  const key = helpMatchKey(menuCode, locale)
  if (seen.has(key)) {
    issues.push({ code: 'duplicate', menuCode, locale })
    return null
  }
  seen.add(key)

  const doc = item.doc
  if (!doc || typeof doc !== 'object' || Array.isArray(doc)) {
    issues.push({ code: 'field', menuCode, locale, field: 'doc' })
    return null
  }
  const body = doc as Record<string, unknown>
  if (typeof body.intro !== 'string' || typeof body.steps !== 'string' || typeof body.cautions !== 'string') {
    issues.push({ code: 'field', menuCode, locale, field: 'intro/steps/cautions' })
    return null
  }
  if (typeof body.auto !== 'boolean') {
    issues.push({ code: 'field', menuCode, locale, field: 'auto' })
    return null
  }
  if (body.intro.length > HELP_INTRO_MAX) issues.push({ code: 'length', menuCode, locale, field: 'intro' })
  if (body.steps.length > HELP_STEPS_MAX) issues.push({ code: 'length', menuCode, locale, field: 'steps' })
  if (body.cautions.length > HELP_CAUTIONS_MAX) issues.push({ code: 'length', menuCode, locale, field: 'cautions' })

  const faq = readFaq(body.faq, menuCode, locale, issues)
  const images = readImages(body.images, menuCode, locale, issues)
  if (!faq || !images) return null
  if (issues.some(issue => issue.menuCode === menuCode && issue.locale === locale)) return null

  return {
    menuCode,
    name,
    locale,
    doc: {
      intro: body.intro,
      steps: body.steps,
      cautions: body.cautions,
      auto: body.auto,
      faq,
      images
    }
  }
}

function readFaq(
  value: unknown,
  menuCode: string,
  locale: string,
  issues: HelpPackIssue[]
): HelpPackFaq[] | null {
  if (value == null) return []
  if (!Array.isArray(value) || value.length > HELP_FAQ_MAX) {
    issues.push({ code: 'faq', menuCode, locale })
    return null
  }
  const faq: HelpPackFaq[] = []
  for (const entry of value) {
    if (!entry || typeof entry !== 'object') {
      issues.push({ code: 'faq', menuCode, locale })
      return null
    }
    const item = entry as Record<string, unknown>
    if (typeof item.question !== 'string' || typeof item.answer !== 'string' || typeof item.exception !== 'boolean') {
      issues.push({ code: 'faq', menuCode, locale })
      return null
    }
    if (!item.question.trim() || !item.answer.trim() ||
      item.question.length > HELP_QUESTION_MAX || item.answer.length > HELP_ANSWER_MAX) {
      issues.push({ code: 'faq', menuCode, locale })
      return null
    }
    faq.push({
      question: item.question,
      answer: item.answer,
      exception: item.exception
    })
  }
  return faq
}

function readImages(
  value: unknown,
  menuCode: string,
  locale: string,
  issues: HelpPackIssue[]
): HelpPackImage[] | null {
  if (value == null) return []
  if (!Array.isArray(value) || value.length > HELP_IMAGE_MAX) {
    issues.push({ code: 'image', menuCode, locale })
    return null
  }
  const images: HelpPackImage[] = []
  for (const entry of value) {
    if (!entry || typeof entry !== 'object') {
      issues.push({ code: 'image', menuCode, locale })
      return null
    }
    const item = entry as Record<string, unknown>
    if (typeof item.caption !== 'string' || typeof item.dataUrl !== 'string') {
      issues.push({ code: 'image', menuCode, locale })
      return null
    }
    if (item.caption.length > HELP_CAPTION_MAX || !isSafeHelpImageUrl(item.dataUrl)) {
      issues.push({ code: 'image', menuCode, locale })
      return null
    }
    images.push({ caption: item.caption, dataUrl: item.dataUrl })
  }
  return images
}

function sanitizeFaq(value: unknown): HelpPackFaq[] | null {
  if (value == null) return []
  if (!Array.isArray(value)) return null
  const faq: HelpPackFaq[] = []
  for (const entry of value) {
    if (!entry || typeof entry !== 'object') return null
    const item = entry as Record<string, unknown>
    if (typeof item.question !== 'string' || typeof item.answer !== 'string') return null
    faq.push({
      question: item.question,
      answer: item.answer,
      exception: item.exception === true
    })
  }
  return faq
}

function sanitizeImages(value: unknown): HelpPackImage[] | null {
  if (value == null) return []
  if (!Array.isArray(value)) return null
  const images: HelpPackImage[] = []
  for (const entry of value) {
    if (!entry || typeof entry !== 'object') return null
    const item = entry as Record<string, unknown>
    if (typeof item.caption !== 'string' || typeof item.dataUrl !== 'string') return null
    images.push({ caption: item.caption, dataUrl: item.dataUrl })
  }
  return images
}

function stringifyId(value: unknown) {
  if (typeof value === 'string' && value.trim()) return value.trim()
  if (typeof value === 'number' && Number.isFinite(value)) return String(value)
  return ''
}
