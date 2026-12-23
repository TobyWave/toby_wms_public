import type { CSSProperties } from 'vue'
import type { CellColorRule, ColumnConfig } from './api/menu'

type Row = Record<string, unknown>

export function matches(row: Row, rule: CellColorRule) {
  const left = row[rule.field]
  const right = rule.valueType === 'field' ? row[rule.value] : rule.value
  if (left == null || right == null || !String(left).trim() || !String(right).trim()) return false
  if (rule.operator === 'eq') return String(left) === String(right)
  if (rule.operator === 'ne') return String(left) !== String(right)
  const a = Number(left)
  const b = Number(right)
  if (!Number.isFinite(a) || !Number.isFinite(b)) return false
  switch (rule.operator) {
    case 'gt': return a > b
    case 'ge': return a >= b
    case 'lt': return a < b
    case 'le': return a <= b
    default: return false
  }
}

export function cellColorStyle(columns: ColumnConfig[] = []) {
  const rules = new Map<string, CellColorRule[]>()
  const rowRules: CellColorRule[][] = []
  for (const col of columns) {
    if (!Array.isArray(col.colorRules)) continue
    const valid = col.colorRules.filter(r => /^#[0-9a-f]{6}$/i.test(r.color))
    if (!valid.length) continue
    rules.set(col.field, valid)
    // 保留同列的全部规则，避免越过先命中的单列规则。隐藏列也可决定整行颜色。
    if (valid.some(r => r.scope === 'row')) rowRules.push(valid)
  }
  if (!rules.size) return undefined
  return ({ row, column }: { row: Row, column: { property?: string } }): CSSProperties => {
    const own = rules.get(column.property ?? '')?.find(r => matches(row, r))
    if (own && own.scope !== 'row') return colorStyle(own.color)
    for (const group of rowRules) {
      const rule = group.find(r => matches(row, r))
      if (rule?.scope === 'row') return colorStyle(rule.color)
    }
    return {}
  }
}

function colorStyle(color: string) {
  // 在底色上叠加浅色，保留表格的悬停、选中和固定列背景。
  return { color, backgroundImage: `linear-gradient(${color}14, ${color}14)`, fontWeight: 600 }
}
