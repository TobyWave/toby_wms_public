export interface ExportField {
  field: string
  columnName?: string
  isHidden?: boolean
}

export interface ExportRow {
  column: ExportField
  enabled: boolean
  missing?: boolean
}

// 已配置报表只追加候选列，避免 SELECT m.*, r.* 把筛选辅助字段带入 Excel。
export function mergeExportFields(fields: ExportField[], rows: ExportRow[], page: ExportField[]) {
  const available = new Set(fields.map(c => c.field))
  const names = new Map(page.map(c => [c.field, c.columnName]))
  const known = new Set(rows.map(r => r.column.field))
  const includesPage = page.length > 0 && fields.length > page.length && page.every(c => available.has(c.field))
  const result: ExportRow[] = rows.map(r => ({ ...r, missing: !available.has(r.column.field) }))
  for (const col of fields) {
    if (known.has(col.field)) continue
    const columnName = names.get(col.field) || col.columnName || col.field
    result.push({
      column: { field: col.field, columnName },
      enabled: !rows.length && !col.isHidden && !(includesPage && names.has(col.field))
        && !['t_id', 'className'].includes(col.field)
    })
  }
  return result
}

export function duplicateField(fields: string[]) {
  const seen = new Set<string>()
  return fields.find(field => {
    const key = field.toLowerCase()
    if (seen.has(key)) return true
    seen.add(key)
    return false
  })
}
