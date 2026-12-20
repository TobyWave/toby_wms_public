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

export function createInlineEdit(button: ButtonConfig, columns: ColumnConfig[], row: Record<string, any>, menuId: string,
  detail?: InlineDetail, parent?: Record<string, any>) {
  const adding = button.typeCode === 'ButtonType_AddButton'
  const linked = new Set(detail?.dataMapping.map(mapping => mapping.targetField?.toLowerCase()))
  const key = columns.find(col => col.isPrimaryKey)?.field || 'id'
  if (adding) row = newRow(columns, key, detail, parent)
  if (!adding && (row[key] == null || row[key] === '')) throw new Error('行内编辑需要查询结果包含主键，请检查列配置')
  const fields = parseFormFields(button.formFields)
  const original: Record<string, any> = adding ? { ...row } : { [key]: row[key] }
  for (const col of columns) {
    if (Object.prototype.hasOwnProperty.call(row, col.field)) {
      original[col.field] = col.controlTypeCode === 'ControlType_Password' ? '' : row[col.field]
    }
  }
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
  return { adding, row, button, menuId, detail, draft, editable, rules, original, initial, remarks }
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

export function inlineParams(edit: ReturnType<typeof createInlineEdit>) {
  const params = { ...edit.original }
  for (const name of edit.editable) {
    const value = edit.draft[name]
    if (JSON.stringify(value) === edit.initial[name]) continue
    params[name] = Array.isArray(value) ? value.join(',') : value ?? null
  }
  return params
}
