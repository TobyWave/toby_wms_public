import type { ColumnConfig } from '../types/menuConfig'

export type TableDensity = 'compact' | 'default' | 'loose'

export interface TablePreference {
  hiddenFields: string[]
  fixedLeftFields: string[]
  columnWidths: Record<string, number>
  density: TableDensity
}

export type PreferredColumn = ColumnConfig & { fixed?: 'left' }

export function defaultTablePreference(): TablePreference {
  return { hiddenFields: [], fixedLeftFields: [], columnWidths: {}, density: 'default' }
}

export function tablePreferenceKey(username: string | undefined, menuId: string, scope: string) {
  return `wms:table-pref:v1:${username || 'guest'}:${menuId}:${scope}`
}

export function loadTablePreference(username: string | undefined, menuId: string, scope: string): TablePreference {
  try {
    const raw = globalThis.localStorage?.getItem(tablePreferenceKey(username, menuId, scope))
    if (!raw) return defaultTablePreference()
    return normalizePreference(JSON.parse(raw))
  } catch {
    return defaultTablePreference()
  }
}

export function saveTablePreference(
  username: string | undefined,
  menuId: string,
  scope: string,
  pref: TablePreference
) {
  try {
    globalThis.localStorage?.setItem(tablePreferenceKey(username, menuId, scope), JSON.stringify(normalizePreference(pref)))
  } catch {
    // 无 localStorage 或写入失败时忽略，页面仍可继续使用。
  }
}

export function applyTablePreference(columns: ColumnConfig[], pref: TablePreference): PreferredColumn[] {
  const known = new Set(columns.map(col => col.field))
  const hidden = new Set(pref.hiddenFields.filter(field => known.has(field)))
  const fixed = new Set(pref.fixedLeftFields.filter(field => known.has(field)))
  let visible = columns.filter(col => !hidden.has(col.field))
  if (!visible.length && columns.length) visible = [columns[0]]
  const decorated = visible.map(col => {
    const width = pref.columnWidths[col.field]
    return {
      ...col,
      ...(width ? { width: String(width) } : {}),
      ...(fixed.has(col.field) ? { fixed: 'left' as const } : {})
    }
  })
  return [
    ...decorated.filter(col => col.fixed === 'left'),
    ...decorated.filter(col => col.fixed !== 'left')
  ]
}

function normalizePreference(value: unknown): TablePreference {
  const source = value && typeof value === 'object' ? value as Partial<TablePreference> : {}
  const density = source.density === 'compact' || source.density === 'loose' ? source.density : 'default'
  const columnWidths: Record<string, number> = {}
  if (source.columnWidths && typeof source.columnWidths === 'object') {
    for (const [field, width] of Object.entries(source.columnWidths)) {
      const numeric = Number(width)
      if (field && Number.isFinite(numeric) && numeric > 0) columnWidths[field] = numeric
    }
  }
  return {
    hiddenFields: Array.isArray(source.hiddenFields) ? source.hiddenFields.filter(item => typeof item === 'string') : [],
    fixedLeftFields: Array.isArray(source.fixedLeftFields) ? source.fixedLeftFields.filter(item => typeof item === 'string') : [],
    columnWidths,
    density
  }
}
