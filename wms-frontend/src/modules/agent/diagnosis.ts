import type { ColumnConfig } from '../system/types/menuConfig'
import { matches } from '../system/cellColor'

const symbols = { gt: '>', ge: '≥', eq: '=', lt: '<', le: '≤', ne: '≠' }

export function summarizeRules(columns: ColumnConfig[], rows: Record<string, unknown>[]) {
  const labels = new Map(columns.filter(c => !c.isHidden).map(c => [c.field, c.columnName || c.field]))
  const counts = new Map<string, number>()
  const groups = columns.map(column => Array.isArray(column.colorRules)
    ? column.colorRules.filter(rule => /^#[0-9a-f]{6}$/i.test(rule.color)) : [])
    .filter(rules => rules.some(rule => rule.scope === 'row'))
  if (!groups.length) return ''
  for (const row of rows) {
    for (const rules of groups) {
      const rule = rules.find(r => matches(row, r))
      if (rule?.scope !== 'row') continue
      const left = labels.get(rule.field)
      const right = rule.valueType === 'field' ? labels.get(rule.value) : rule.value
      if (!left || !right) break
      const label = [left, symbols[rule.operator], right].join(' ')
      counts.set(label, (counts.get(label) || 0) + 1)
      break
    }
  }
  return [...counts].map(([label, count]) => label + '（' + count + ' 条）').join('、')
}
