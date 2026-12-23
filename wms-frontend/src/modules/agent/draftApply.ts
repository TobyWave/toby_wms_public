import type { ColumnConfig } from '../system/types/menuConfig'

export function applySqlDraft(sql: string, columns: ColumnConfig[]) {
  return { sql, columns }
}

export function canApplyPlan(state: {
  previewed: boolean
  dropMissing: boolean
  removedCount: number
  confirmedDrop?: boolean
}) {
  if (!state.previewed) return false
  if (state.dropMissing && state.removedCount > 0 && !state.confirmedDrop) return false
  return true
}
