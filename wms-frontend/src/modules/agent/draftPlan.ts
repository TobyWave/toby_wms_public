import type { CellColorRule } from '../system/types/menuConfig'
import type { MenuPlan } from './agent'

const operators = new Set(['eq', 'ne', 'gt', 'ge', 'lt', 'le'])
const valueTypes = new Set(['literal', 'field'])

export function normalizePlan(plan: MenuPlan): MenuPlan {
  const sql = (plan.sql || '').trim()
  if (!sql) throw new Error('草稿缺少有效 SQL')
  const columns = (plan.columns || []).map(column => {
    const field = (column.field || '').trim()
    if (!field) throw new Error('草稿列缺少字段名')
    const next: MenuPlan['columns'][number] = { field }
    const columnName = column.columnName?.trim()
    if (columnName) next.columnName = columnName
    const colorRules = (column.colorRules || []).filter(isColorRule)
    if (colorRules.length) next.colorRules = colorRules
    return next
  })
  return { sql, columns }
}

function isColorRule(rule: CellColorRule) {
  return !!rule?.field?.trim() && operators.has(rule.operator) && valueTypes.has(rule.valueType)
    && !!String(rule.value ?? '').trim() && /^#[0-9a-f]{6}$/i.test(rule.color)
}
