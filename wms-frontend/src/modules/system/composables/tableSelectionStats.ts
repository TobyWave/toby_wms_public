import type { ColumnConfig } from '../types/menuConfig'

export interface SelectionMetric {
  field: string
  label: string
  sum: string
  numericCount: number
}

export function computeSelectionStats(
  rows: Record<string, any>[],
  columns: ColumnConfig[],
  label: (col: ColumnConfig) => string
): { count: number; metrics: SelectionMetric[] } {
  const metrics: SelectionMetric[] = []
  for (const col of columns) {
    if (metrics.length >= 4) break
    if (col.controlTypeCode !== 'ControlType_Number' || col.isPrimaryKey || col.isHidden) continue
    let scaled = 0
    let numericCount = 0
    for (const row of rows) {
      const numeric = toNumber(row[col.field])
      if (numeric == null) continue
      scaled += Math.round(numeric * 1e6)
      numericCount++
    }
    if (!numericCount) continue
    metrics.push({
      field: col.field,
      label: label(col),
      sum: formatSum(scaled / 1e6),
      numericCount
    })
  }
  return { count: rows.length, metrics }
}

function toNumber(value: unknown): number | null {
  if (value == null || value === '') return null
  const numeric = typeof value === 'number' ? value : Number(value)
  return Number.isFinite(numeric) ? numeric : null
}

function formatSum(value: number): string {
  const rounded = Number(value.toFixed(6))
  const negative = rounded < 0
  const [integer, fraction] = Math.abs(rounded).toString().split('.')
  const grouped = integer.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return `${negative ? '-' : ''}${grouped}${fraction ? `.${fraction}` : ''}`
}
