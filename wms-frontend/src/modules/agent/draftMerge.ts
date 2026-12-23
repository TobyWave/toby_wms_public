import type { CellColorRule, ColumnConfig } from '../system/types/menuConfig'
import type { MenuPlan } from './agent'

export interface MergeDraftResult {
  columns: ColumnConfig[]
  removed: ColumnConfig[]
  unknownPlanFields: string[]
}

export function mergeDraftColumns(
  existing: ColumnConfig[],
  generated: ColumnConfig[],
  plan: MenuPlan['columns'],
  options: { dropMissing?: boolean } = {}
): MergeDraftResult {
  const existingMap = new Map(existing.filter(col => col.field).map(col => [col.field, col]))
  const planMap = new Map(plan.filter(col => col.field).map(col => [col.field, col]))
  const generatedFields = new Set(generated.map(col => col.field).filter(Boolean))
  const columns = generated.filter(col => col.field).map(col => overlay(existingMap.get(col.field) || col, planMap.get(col.field), !existingMap.has(col.field)))
  const removed = existing.filter(col => col.field && !generatedFields.has(col.field))
  if (!options.dropMissing) columns.push(...removed.map(col => ({ ...col })))
  return {
    columns,
    removed,
    unknownPlanFields: plan.map(col => col.field).filter(field => field && !generatedFields.has(field))
  }
}

function overlay(base: ColumnConfig, plan: MenuPlan['columns'][number] | undefined, isNew: boolean): ColumnConfig {
  const next = { ...base }
  if (plan?.columnName && (isNew || plan.columnName !== base.columnName)) next.columnName = plan.columnName
  if (plan?.colorRules?.length) next.colorRules = plan.colorRules.map(rule => ({ ...rule }))
  return next
}

export function cloneColumns(columns: ColumnConfig[]) {
  return columns.map(col => ({
    ...col,
    colorRules: col.colorRules?.map(rule => ({ ...rule })) as CellColorRule[] | undefined
  }))
}
