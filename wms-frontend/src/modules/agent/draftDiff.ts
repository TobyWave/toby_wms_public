import type { CellColorRule, ColumnConfig } from '../system/types/menuConfig'

const symbols = { gt: '>', ge: '≥', eq: '=', lt: '<', le: '≤', ne: '≠' } as const

export function describeDraftChanges(input: {
  sql: string
  nextSql: string
  columns: ColumnConfig[]
  nextColumns: ColumnConfig[]
  removed: ColumnConfig[]
  dropMissing?: boolean
}) {
  const changes: string[] = []
  if (input.sql.trim() !== input.nextSql.trim()) changes.push('SQL 将更新')
  const current = new Map(input.columns.filter(col => col.field).map(col => [col.field, col]))
  for (const column of input.nextColumns) {
    const previous = current.get(column.field)
    const label = column.columnName || column.field
    if (!previous) {
      changes.push('新增列 ' + column.field + '（' + label + '）')
    } else if ((previous.columnName || previous.field) !== (column.columnName || column.field)) {
      changes.push('列名 ' + column.field + '：' + (previous.columnName || previous.field) + ' → ' + (column.columnName || column.field))
    }
    if (ruleText(previous?.colorRules) !== ruleText(column.colorRules) && column.colorRules?.length) {
      changes.push('颜色规则 ' + column.field + '：' + column.colorRules.map(rule => formatRule(rule, input.nextColumns)).join('；'))
    } else if (previous?.colorRules?.length && !column.colorRules?.length) {
      changes.push('颜色规则 ' + column.field + '：将清除')
    }
  }
  for (const column of input.removed) {
    const label = column.columnName || column.field
    changes.push(input.dropMissing
      ? '将移除列 ' + column.field + '（' + label + '）'
      : '列 ' + column.field + '（' + label + '）未出现在新 SQL 中，已保留原配置')
  }
  return changes.length ? changes : ['SQL 与列配置无变化']
}

function ruleText(rules?: CellColorRule[]) {
  return JSON.stringify(rules || [])
}

function formatRule(rule: CellColorRule, columns: ColumnConfig[]) {
  const labels = new Map(columns.map(col => [col.field, col.columnName || col.field]))
  const left = labels.get(rule.field) || rule.field
  const right = rule.valueType === 'field' ? (labels.get(rule.value) || rule.value) : rule.value
  const scope = rule.scope === 'row' ? '整行' : '当前列'
  return [scope, left, symbols[rule.operator], right, '→', rule.color].join(' ')
}
