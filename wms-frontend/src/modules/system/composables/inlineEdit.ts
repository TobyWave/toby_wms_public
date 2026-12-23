import type { ButtonConfig, ColumnConfig, DataMapping } from '../api/menu'
import { parseFormFields } from './useDetailTable'
import { buttonFormRules } from './buttonFormRules'

const supported = new Set(['ControlType_String', 'ControlType_TextBox', 'ControlType_Number',
  'ControlType_Date', 'ControlType_DateTime', 'ControlType_Boolean', 'ControlType_Select',
  'ControlType_MultiSelect', 'ControlType_TreeSelect', 'ControlType_MultiTreeSelect', 'ControlType_Color'])

interface InlineDetail {
  detailTableIndex: number
  dataMapping: DataMapping[]
}

export interface InlineAddEntry {
  id: number
  row: Record<string, any>
  draft: Record<string, any>
  original: Record<string, any>
  initial: Record<string, string>
}

export type InlineEditState = {
  adding: boolean
  row: Record<string, any>
  button: ButtonConfig
  menuId: string
  detail?: InlineDetail
  draft: Record<string, any>
  editable: Set<string>
  rules: Record<string, any>
  original: Record<string, any>
  initial: Record<string, string>
  remarks: Record<string, string | undefined>
  entries?: InlineAddEntry[]
  addColumns?: ColumnConfig[]
  addParent?: Record<string, any>
  partialSaved?: boolean
}

type InlineEditLike = {
  adding?: boolean
  id?: number
  row?: Record<string, any>
  draft?: Record<string, any>
  original?: Record<string, any>
  initial?: Record<string, string>
  editable?: Iterable<string>
  rules?: Record<string, any>
  entries?: InlineAddEntry[]
  addColumns?: ColumnConfig[]
  addParent?: Record<string, any>
  detail?: InlineDetail
  partialSaved?: boolean
}

export type InlineCellEntry = {
  id?: number
  row: Record<string, any>
  draft: Record<string, any>
  original?: Record<string, any>
  initial?: Record<string, string>
}

let inlineAddSeq = 0

function nextInlineAddId() {
  return ++inlineAddSeq
}

function markInlineKey(row: Record<string, any>, id: number) {
  Object.defineProperty(row, '__inlineKey', { value: `__inline_${id}`, enumerable: false })
}

function newRow(columns: ColumnConfig[], key: string, detail?: InlineDetail, parent?: Record<string, any>) {
  const row: Record<string, any> = {}
  for (const col of columns) {
    switch (col.controlTypeCode) {
      case 'ControlType_Boolean': row[col.field] = 0; break
      case 'ControlType_Number':
      case 'ControlType_Date':
      case 'ControlType_DateTime': row[col.field] = null; break
      default: row[col.field] = ''
    }
    if (col.inlineDefault != null) {
      row[col.field] = ['ControlType_Number', 'ControlType_Boolean'].includes(col.controlTypeCode)
        ? Number(col.inlineDefault) : col.inlineDefault
    }
  }
  // 空主键由新增按钮的后端执行器生成。
  row[key] = ''
  if (detail && !parent) throw new Error('请先选择主表记录或左侧树节点')
  for (const { sourceField, targetField } of detail?.dataMapping || []) {
    const value = parent?.[sourceField] ?? parent?.data?.[sourceField]
    if (value == null || String(value).trim() === '') throw new Error('请选择包含关联字段的主表记录或树节点')
    const target = columns.find(col => col.field.toLowerCase() === targetField.toLowerCase())?.field || targetField
    row[target] = value
  }
  return row
}

function copyOriginal(columns: ColumnConfig[], row: Record<string, any>, adding: boolean, key: string) {
  const original: Record<string, any> = adding ? { ...row } : { [key]: row[key] }
  for (const col of columns) {
    if (Object.prototype.hasOwnProperty.call(row, col.field)) {
      original[col.field] = col.controlTypeCode === 'ControlType_Password' ? '' : row[col.field]
    }
  }
  return original
}

function applyEditableDraft(columns: ColumnConfig[], row: Record<string, any>, draft: Record<string, any>, names: Iterable<string>) {
  const editable = names instanceof Set ? names : new Set(names)
  for (const col of columns) {
    const name = col.field
    if (!editable.has(name)) continue
    const value = row[name]
    if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
      draft[name] = value ? String(value).split(',').map(v => v.trim()) : []
    } else if ((col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && value != null) {
      draft[name] = String(value)
    } else if (col.controlTypeCode === 'ControlType_Number' && value != null && value !== '') {
      draft[name] = Number(value)
    } else if (col.controlTypeCode === 'ControlType_Boolean') {
      draft[name] = Number(value) === 1 ? 1 : 0
    }
  }
}

function buildAddEntry(columns: ColumnConfig[], key: string, editable: Iterable<string>,
  detail?: InlineDetail, parent?: Record<string, any>): InlineAddEntry {
  const row = newRow(columns, key, detail, parent)
  const original = copyOriginal(columns, row, true, key)
  const draft = { ...original }
  applyEditableDraft(columns, row, draft, editable)
  const initial = Object.fromEntries([...editable].map(name => [name, JSON.stringify(draft[name])]))
  const id = nextInlineAddId()
  markInlineKey(row, id)
  return { id, row, draft, original, initial }
}

function syncInlineAddHead(edit: InlineEditLike) {
  const first = edit.entries?.[0]
  if (!first) return
  edit.row = first.row
  edit.draft = first.draft
  edit.original = first.original
  edit.initial = first.initial
}

export function createInlineAddEntry(columns: ColumnConfig[], key: string, detail?: InlineDetail,
  parent?: Record<string, any>, editable?: Iterable<string>) {
  return buildAddEntry(columns, key, editable ?? columns.map(col => col.field), detail, parent)
}

export function createInlineEdit(button: ButtonConfig, columns: ColumnConfig[], row: Record<string, any>, menuId: string,
  detail?: InlineDetail, parent?: Record<string, any>): InlineEditState {
  const adding = button.typeCode === 'ButtonType_AddButton'
  const linked = new Set(detail?.dataMapping.map(mapping => mapping.targetField?.toLowerCase()))
  const key = columns.find(col => col.isPrimaryKey)?.field || 'id'
  if (adding) row = newRow(columns, key, detail, parent)
  if (!adding && (row[key] == null || row[key] === '')) throw new Error('行内编辑需要查询结果包含主键，请检查列配置')
  const fields = parseFormFields(button.formFields)
  const original = copyOriginal(columns, row, adding, key)
  const draft = { ...original }
  const editable = new Set<string>()
  for (const col of columns) {
    const name = col.field
    const field = fields.find(item => item.field === name)
    if (!field || linked.has(name.toLowerCase()) || field.isHidden || field.isPrimaryKey || field.isReadonly || col.isHidden ||
        col.hiddenInForm || col.isReadonly || name === key || col.isPrimaryKey || !(name in row) ||
        !supported.has(col.controlTypeCode) || (field.controlTypeCode && !supported.has(field.controlTypeCode))) continue
    const value = row[name]
    if (['ControlType_Select', 'ControlType_MultiSelect', 'ControlType_TreeSelect', 'ControlType_MultiTreeSelect'].includes(col.controlTypeCode) && !col.dataSource) continue
    if (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') {
      draft[name] = value ? String(value).split(',').map(v => v.trim()) : []
    } else if ((col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && value != null) {
      draft[name] = String(value)
    } else if (col.controlTypeCode === 'ControlType_Number' && value != null && value !== '') {
      draft[name] = Number(value)
    } else if (col.controlTypeCode === 'ControlType_Boolean') {
      draft[name] = Number(value) === 1 ? 1 : 0
    }
    editable.add(name)
  }
  if (!editable.size) throw new Error('没有可输入的列，请检查按钮的表单字段和列配置')
  const rules = buttonFormRules(fields.filter(field => editable.has(field.field)))
  const remarks = Object.fromEntries(fields.map(field => [field.field, field.remark]))
  const initial = Object.fromEntries([...editable].map(name => [name, JSON.stringify(draft[name])]))
  const edit: InlineEditState = { adding, row, button, menuId, detail, draft, editable, rules, original, initial, remarks }
  if (adding) {
    const id = nextInlineAddId()
    markInlineKey(row, id)
    edit.entries = [{ id, row, draft, original, initial }]
    edit.addColumns = columns
    edit.addParent = parent
    edit.partialSaved = false
  }
  return edit
}

export function appendInlineAddRow(edit: InlineEditLike) {
  if (!edit.adding || !edit.entries || !edit.addColumns) throw new Error('当前不在行内新增模式')
  const key = edit.addColumns.find(col => col.isPrimaryKey)?.field || 'id'
  const entry = buildAddEntry(edit.addColumns, key, edit.editable || [], edit.detail, edit.addParent)
  edit.entries.push(entry)
  return entry
}

export function removeInlineAddEntry(edit: InlineEditLike, row: unknown) {
  if (!edit.entries) return true
  const index = edit.entries.findIndex(entry => entry.row === row)
  if (index >= 0) edit.entries.splice(index, 1)
  if (!edit.entries.length) return true
  syncInlineAddHead(edit)
  return false
}

export function findInlineEntry(edit: InlineEditLike | null | undefined, row: unknown): InlineCellEntry | null {
  if (!edit) return null
  if (edit.adding && edit.entries) return edit.entries.find(entry => entry.row === row) ?? null
  if (edit.row !== row || !edit.row || !edit.draft) return null
  return { id: edit.id, row: edit.row, draft: edit.draft, original: edit.original, initial: edit.initial }
}

export function inlineEditRows(edit: InlineEditLike) {
  return edit.adding && edit.entries ? edit.entries.map(entry => entry.row) : edit.row ? [edit.row] : []
}

function parseInlineInitial(raw: string | undefined) {
  if (raw == null) return undefined
  try {
    return JSON.parse(raw)
  } catch {
    return raw
  }
}

function normalizeInlineValue(value: unknown) {
  if (value === undefined) return JSON.stringify(null)
  if (typeof value === 'string') return JSON.stringify(value.trim())
  if (Array.isArray(value)) return JSON.stringify(value)
  return JSON.stringify(value)
}

export function isInlineEntryFilled(entry: { draft: Record<string, any>; initial: Record<string, string> }, editable: Iterable<string>) {
  for (const name of editable) {
    if (normalizeInlineValue(entry.draft[name]) !== normalizeInlineValue(parseInlineInitial(entry.initial?.[name]))) return true
  }
  return false
}

export function filledInlineEntries(edit: InlineEditLike) {
  const entries = edit.entries ?? [edit as InlineAddEntry]
  return entries.filter(entry => isInlineEntryFilled(entry, edit.editable || []))
}

export function inlineFormModelFor(edit: InlineEditLike | null | undefined) {
  if (!edit) return undefined
  if (!edit.adding || !edit.entries) return edit.draft
  return { rows: Object.fromEntries(edit.entries.map(entry => [String(entry.id), entry.draft])) }
}

export function inlineFormRulesFor(edit: InlineEditLike | null | undefined) {
  if (!edit || (edit.adding && edit.entries)) return undefined
  return edit.rules
}

export function inlineCellProp(edit: InlineEditLike | null | undefined, entry: { id?: number } | null | undefined, field: string) {
  if (edit?.adding && edit.entries && entry?.id != null) return `rows.${entry.id}.${field}`
  return field
}

export function inlineCellRules(edit: InlineEditLike | null | undefined, entry: { draft: Record<string, any>; initial?: Record<string, string> } | null | undefined, field: string) {
  if (!(edit?.adding && edit.entries) || !entry) return undefined
  return isInlineEntryFilled({ draft: entry.draft, initial: entry.initial || {} }, edit.editable || []) ? (edit.rules?.[field] || []) : []
}

export function isInlineRowEdit(button: { typeCode?: string; inlineEdit?: boolean }) {
  return button.typeCode === 'ButtonType_EditButton' && !!button.inlineEdit
}

export function rowActionButtons<T extends { typeCode?: string; inlineEdit?: boolean }>(buttons: T[]) {
  return buttons.filter(button => !isInlineRowEdit(button))
}

export function isDataCellColumn(column?: { type?: string; property?: string } | null) {
  if (!column) return false
  if (column.type && column.type !== 'default') return false
  return !!column.property
}

type InlineDraftState = {
  adding?: boolean
  editable: Iterable<string>
  draft: Record<string, any>
  initial: Record<string, string>
}

export function isInlineDraftChanged(edit: InlineDraftState) {
  for (const name of edit.editable) {
    if (JSON.stringify(edit.draft[name]) !== edit.initial[name]) return true
  }
  return false
}

export function canLeaveInlineEdit(edit: InlineDraftState | null | undefined, saving?: boolean) {
  if (!edit) return true
  if (saving || edit.adding) return false
  return !isInlineDraftChanged(edit)
}

function inlineLeaveBlocked(options: { dirty?: boolean; adding?: boolean; saving?: boolean }) {
  return !!options.saving || !!options.adding || options.dirty !== false
}

export function resolveInlineDblClick<T extends { typeCode?: string; inlineEdit?: boolean; id?: string }>(options: {
  buttons: T[]
  canUse?: (id: string) => boolean
  column?: { type?: string; property?: string } | null
  editing: boolean
  row: unknown
  editingRow?: unknown
  loading?: boolean
  dirty?: boolean
  adding?: boolean
  saving?: boolean
}): { action: 'edit'; button: T } | { action: 'busy' } | { action: 'ignore' } {
  if (options.loading || !isDataCellColumn(options.column)) return { action: 'ignore' }
  const canUse = options.canUse ?? (() => true)
  const button = options.buttons.find(item => isInlineRowEdit(item) && (!item.id || canUse(String(item.id))))
  if (!button) return { action: 'ignore' }
  if (options.editing) {
    if (options.row === options.editingRow) return { action: 'ignore' }
    if (inlineLeaveBlocked(options)) return { action: 'busy' }
  }
  return { action: 'edit', button }
}

export function resolveInlineRowClick(options: {
  editing: boolean
  editingRow?: unknown
  row: unknown
  column?: { type?: string; property?: string } | null
  dirty?: boolean
  adding?: boolean
  saving?: boolean
  edit?: { row?: unknown; adding?: boolean } | null
}): { action: 'continue' | 'cancel' | 'busy' | 'keep' } {
  if (!options.editing) return { action: 'continue' }
  const editingRow = options.editingRow ?? options.edit?.row
  if (options.row === editingRow) return { action: 'keep' }
  if (!isDataCellColumn(options.column)) return { action: 'keep' }
  if (inlineLeaveBlocked({
    dirty: options.dirty,
    adding: options.adding ?? options.edit?.adding,
    saving: options.saving
  })) return { action: 'busy' }
  return { action: 'cancel' }
}

export function createInlineBusyNotice(windowMs = 400) {
  let last = 0
  return () => {
    const now = Date.now()
    if (now - last < windowMs) return false
    last = now
    return true
  }
}

function collectInlineParams(editable: Iterable<string>, original: Record<string, any>, draft: Record<string, any>, initial: Record<string, string>) {
  const params = { ...original }
  for (const name of editable) {
    const value = draft[name]
    if (JSON.stringify(value) === initial[name]) continue
    params[name] = Array.isArray(value) ? value.join(',') : value ?? null
  }
  return params
}

export function inlineParams(edit: ReturnType<typeof createInlineEdit>) {
  return collectInlineParams(edit.editable, edit.original, edit.draft, edit.initial)
}

export function inlineEntryParams(edit: InlineEditLike, entry: InlineAddEntry | InlineEditLike) {
  return collectInlineParams(edit.editable || [], entry.original || {}, entry.draft || {}, entry.initial || {})
}

export type InlineAddSaveResult =
  | { status: 'empty'; saved: 0; skipped: number }
  | { status: 'success'; saved: number; skipped: number }
  | { status: 'stale'; saved: number; skipped: number }
  | { status: 'partial' | 'error'; saved: number; failedRow: number; error: unknown; message: string }

export async function saveInlineAddEntries(options: {
  edit: InlineEditLike
  execute: (params: Record<string, any>) => Promise<any>
  checkZeroTotal?: boolean
  isStillActive: () => boolean
  errorText: (err: any) => string
}): Promise<InlineAddSaveResult> {
  const { edit } = options
  const totalCount = edit.entries?.length ?? 1
  const filled = filledInlineEntries(edit)
  if (!filled.length) return { status: 'empty', saved: 0, skipped: totalCount }
  let saved = 0
  for (const entry of filled) {
    const rows = edit.entries ?? [entry]
    const displayRow = rows.indexOf(entry as InlineAddEntry) + 1
    try {
      const result = await options.execute(inlineEntryParams(edit, entry))
      if (!options.isStillActive()) return { status: 'stale', saved, skipped: totalCount - saved }
      if (options.checkZeroTotal && Number(result?.total) === 0) throw new Error('未新增数据，请检查新增配置')
      removeInlineAddEntry(edit, entry.row)
      edit.partialSaved = true
      saved++
    } catch (error) {
      return {
        status: saved > 0 ? 'partial' : 'error',
        saved,
        failedRow: displayRow || 1,
        error,
        message: options.errorText(error)
      }
    }
  }
  return { status: 'success', saved, skipped: totalCount - saved }
}
