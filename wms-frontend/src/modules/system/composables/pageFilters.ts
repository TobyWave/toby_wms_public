import type { ColumnConfig } from '../api/menu'
import { rangeEnd } from '@/utils/dateRange'
import { parseBatchTokens } from './batchInput'

type SearchColumn = Pick<ColumnConfig, 'field' | 'controlTypeCode' | 'isFuzzySearchable'>

export function pageFilters(form: Record<string, any>, columns: SearchColumn[]) {
  const result: Record<string, any> = {}
  const fields = new Map(columns.map(column => [column.field, column]))
  for (const [key, value] of Object.entries(form)) {
    if (value == null || value === '' || (Array.isArray(value) && !value.length)) continue
    const col = fields.get(key)
    const type = col?.controlTypeCode
    if ((type === 'ControlType_Date' || type === 'ControlType_DateTime') && Array.isArray(value) && value.length === 2) {
      if (value[0]) result[key + '_start'] = value[0]
      if (value[1]) result[key + '_end'] = rangeEnd(value[1])
    } else if ((type === 'ControlType_MultiSelect' || type === 'ControlType_MultiTreeSelect') && Array.isArray(value)) {
      result[key] = 'IN:' + value.join(',')
    } else if (
      typeof value === 'string' && value.includes('\n') &&
      type !== 'ControlType_Date' && type !== 'ControlType_DateTime'
    ) {
      const { items } = parseBatchTokens(value)
      if (items.length >= 2) result[key] = 'IN:' + items.join(',')
      else if (items.length === 1) result[key] = col?.isFuzzySearchable ? 'Fuzzy:' + items[0] : items[0]
    } else {
      result[key] = col?.isFuzzySearchable ? 'Fuzzy:' + value : value
    }
  }
  return result
}

export function buildParentData(row: Record<string, any>, mappings?: { sourceField: string }[]) {
  if (!mappings?.length) return undefined
  const parent: Record<string, any> = {}
  for (const { sourceField } of mappings) {
    parent[sourceField] = row[sourceField] === undefined ? row.data?.[sourceField] : row[sourceField]
  }
  return parent
}
