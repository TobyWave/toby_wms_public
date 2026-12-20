import { collectButtonActionIds } from '@/utils/lowCodeHelpers'
import { menuApi, type ColumnConfig, type DataMapping } from '../api/menu'
import { executeButtonApi, hasButtonApi, hasButtonSql, hasButtonStoredProcedure } from './buttonApi'

type Row = Record<string, any>
interface ActionScope {
  columns?: ColumnConfig[]
  details?: { columnList?: ColumnConfig[] }[]
  buttonFieldMapping?: string | Row[]
  master?: Row | null
  tree?: Row | null
  dialog?: {
    menuId: () => string
    buttonCode?: string
    parent: Row | null
    treeTable: boolean
  }
}

function resolveParent(scope: ActionScope, index?: number) {
  const { dialog, tree, master } = scope
  // 树表的第一个从表关联树节点，后续从表关联右侧选中行。
  if (!dialog) return index ? master : tree || master
  const row = dialog.treeTable ? tree : master
  const inner = row?.data && typeof row.data === 'object' ? { ...row, ...row.data } : row
  return (index != null ? inner || dialog.parent : dialog.parent || inner) || undefined
}

function mappingValue(parent: Row | null | undefined, field: string, nested: boolean) {
  const sources = nested ? [parent, parent?.data] : [parent]
  for (const row of sources) {
    if (row?.[field] !== undefined) return row[field]
  }
  for (const row of sources) {
    if (!row) continue
    const key = Object.keys(row).find(k => k.toLowerCase() === field.toLowerCase())
    if (key && row[key] !== undefined) return row[key]
  }
}

function mappingsFor(config: ActionScope['buttonFieldMapping'], detail?: DataMapping[]): Row[] {
  if (Array.isArray(detail)) return detail.map(m => ({
    valueType: 'field', sourceField: m.sourceField, targetParam: m.targetField
  }))
  if (!config) return []
  try {
    return typeof config === 'string' ? JSON.parse(config) : config
  } catch {
    return []
  }
}

export function buildActionRequest(scope: ActionScope, buttonCode: string, data: any, menuId?: string, action?: any) {
  const detail = action && typeof action === 'object' ? action : undefined
  const index = detail?.detailTableIndex
  const columns = index != null ? scope.details?.[index]?.columnList : scope.columns
  const parent = resolveParent(scope, index)
  const input = Array.isArray(data) ? data[0] : data
  const form = input?.formData && typeof input.formData === 'object' ? input.formData : undefined
  const params: Row = { ...(form || input) }
  if (form && input.selectedIds) params.selectedIds = input.selectedIds
  if (form && input.selectedData) params.selectedData = input.selectedData

  if (!scope.dialog && index != null) {
    const key = columns?.find(col => col.isPrimaryKey === true)?.field
    if (key && params[key] === undefined) params[key] = ''
  }
  for (const mapping of mappingsFor(scope.buttonFieldMapping, detail?.dataMapping)) {
    if (mapping.valueType === 'constant' && mapping.constantValue) {
      params[mapping.targetParam] = mapping.constantValue
    } else if (mapping.valueType === 'field' && mapping.sourceField) {
      const value = mappingValue(parent, mapping.sourceField, !scope.dialog)
      if (value != null) params[mapping.targetParam] = value
    }
  }
  if (scope.dialog && scope.columns?.length) params._pageColumnConfig = JSON.stringify(scope.columns)
  params.ids = collectButtonActionIds(data, params, columns)
  // 弹窗表单的显式输入优先于映射值。
  if (scope.dialog && !Array.isArray(data) && form) Object.assign(params, form)
  return {
    menuId: menuId || scope.dialog?.menuId() || '',
    buttonCode,
    parentButtonCode: scope.dialog?.buttonCode,
    detailTableIndex: index,
    parentData: scope.dialog || detail ? parent : undefined,
    pageNum: 1, pageSize: 1, params
  }
}

export function createButtonAction(getScope: () => ActionScope) {
  return async (btn: any, data: any, menuId?: string, action?: any) => {
    if (hasButtonApi(btn)) {
      const dialog = getScope().dialog
      const id = menuId || dialog?.menuId()
      const context = id && btn.buttonCode ? {
        'X-Wms-Button': encodeURIComponent(JSON.stringify({
          menuId: id, buttonCode: btn.buttonCode,
          parentButtonCode: dialog?.buttonCode, detailTableIndex: action?.detailTableIndex
        }))
      } : undefined
      return executeButtonApi(btn, data, context)
    }
    if (!hasButtonSql(btn) && !hasButtonStoredProcedure(btn)) throw new Error('按钮未配置SQL或API或存储过程')
    return menuApi.queryDynamicData(buildActionRequest(getScope(), btn.buttonCode, data, menuId, action))
  }
}
