import type { ButtonConfig } from '../api/menu'
import { buildParentData } from './pageFilters'

type Row = Record<string, any>
export interface ExportScope {
  menuId?: string
  pageName: string
  parentButtonCode?: string
  detailTableIndex?: number
  parentData?: Row
  detailCount?: number
  current: number
  size: number
  primaryKey?: string
  rows: Row[]
  selected: Row[]
  params: Row
  sortField?: string
  sortOrder?: string
  byKey?: boolean
}

export function exportKey(columns?: { field: string; isPrimaryKey?: boolean }[]) {
  return columns?.find(c => c.isPrimaryKey)?.field || columns?.find(c => c.field === 'id')?.field
}

export function detailScope(table: {
  tableLabel?: string; columnList?: { field: string; isPrimaryKey?: boolean }[]
  dataMapping?: { sourceField: string; targetField: string }[]
  sortField?: string; sortOrder?: string
}, index: number, parent: Row | undefined | null, scope: Partial<ExportScope>): ExportScope | undefined {
  if (!parent || !table?.dataMapping?.length) return
  const parentData = buildParentData(parent, table.dataMapping)
  if (!parentData || table.dataMapping.some(m => !m.targetField || parentData[m.sourceField] == null ||
    parentData[m.sourceField] === '')) return
  return {
    current: 1, size: 20, selected: [], rows: [], params: {}, pageName: table.tableLabel || '明细',
    ...scope, parentData, detailTableIndex: index, detailCount: 0,
    primaryKey: exportKey(table.columnList),
    sortField: scope.sortField || table.sortField, sortOrder: scope.sortOrder || table.sortOrder || 'ASC'
  }
}

export function rowKeys(rows: Row[], key?: string) {
  if (!key || !rows.length || rows.some(row => row[key] == null || row[key] === '')) return
  return [...new Set(rows.map(row => String(row[key])))]
}

export function exportRequest(scope: ExportScope, button: ButtonConfig, include: boolean) {
  const order = scope.sortOrder?.toUpperCase()
  return {
    menuId: scope.menuId || '', buttonCode: button.buttonCode,
    parentButtonCode: scope.parentButtonCode, detailTableIndex: scope.detailTableIndex,
    parentData: scope.parentData, params: scope.params, sortField: scope.sortField,
    sortOrder: order === 'ASC' || order === 'DESC' ? order as 'ASC' | 'DESC' : undefined,
    includeDetailTables: include && scope.detailTableIndex == null && !!scope.detailCount
  }
}
