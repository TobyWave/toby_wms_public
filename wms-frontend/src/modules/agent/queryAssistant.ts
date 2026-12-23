import type { InjectionKey } from 'vue'
import type { ColumnConfig } from '../system/types/menuConfig'

export interface MenuAssistantConfig {
  enabled: boolean
  description: string
  fields: string[]
  examples: string[]
}
export interface QueryTarget {
  query?(prompt: string): Promise<{ lines: string[]; total: number; apply(): Promise<void> } | null>
  examples: string[]
  fields: string[]
  propose(prompt: string): Promise<{ lines: string[]; apply(): Promise<void> }>
}
export const queryTargetsKey: InjectionKey<Map<string, QueryTarget>> = Symbol('queryTargets')

export interface FilterResponse {
  filters: { field: string; operator: string; value: string; end?: string }[]
}

const labels = { eq: '等于', contains: '包含', number: '等于', date: '日期范围', datetime: '时间范围' }

function options(column: ColumnConfig): Map<string, string> | undefined {
  if (column.controlTypeCode !== 'ControlType_Select' || column.isFuzzySearchable || !column.dataSource) return
  try {
    const items = JSON.parse(column.dataSource)
    if (!Array.isArray(items) || !items.length || items.length > 50) return
    const result = new Map<string, string>()
    for (const item of items) {
      if (![item?.value, item?.label].every(v => typeof v === 'string' && v.trim() && v.length <= 200
        && !/^(?:IN|Fuzzy):|[\x00-\x1f\x7f]/i.test(v)) || result.has(item.value)) return
      result.set(item.value, item.label)
    }
    return result
  } catch { return }
}

function operator(column: ColumnConfig) {
  switch (column.controlTypeCode) {
    case 'ControlType_Select': return options(column) ? 'eq' : undefined
    case 'ControlType_TextBox':
    case 'ControlType_String': return column.isFuzzySearchable ? 'contains' : 'eq'
    case 'ControlType_Number': return column.isFuzzySearchable ? undefined : 'number'
    case 'ControlType_Date': return 'date'
    case 'ControlType_DateTime': return 'datetime'
  }
}

export function eligibleColumns(columns: ColumnConfig[]) {
  return columns.filter(c => c.isSearchable === true && !c.isHidden && operator(c)
    && /^[a-zA-Z_][a-zA-Z0-9_]{0,63}$/.test(c.field)
    && !/password|fingerprint|secret|token|card_no|_(start|end)$|^(__proto__|constructor|prototype)$/i.test(c.field))
}

export function createQueryTarget(
  settings: MenuAssistantConfig | undefined, columns: ColumnConfig[], form: Record<string, unknown>,
  request: (prompt: string) => Promise<FilterResponse>, apply: (patch: Record<string, unknown>, replace?: boolean) => Promise<void>,
  count?: (patch: Record<string, unknown>) => Promise<number>
): QueryTarget | undefined {
  if (settings?.enabled !== true || !Array.isArray(settings.fields)) return
  const allowed = eligibleColumns(columns).filter(c => settings.fields.includes(c.field))
  if (!allowed.length) return
  async function prepare(prompt: string, replace: boolean) {
    const before = JSON.stringify(form)
    const { filters } = await request(prompt)
    if (!filters?.length) throw new Error('未生成有效条件')
    const patch: Record<string, unknown> = {}
    const lines = filters.map(({ field, operator: op, value, end }) => {
      const col = allowed.find(c => c.field === field)
      const expected = col && operator(col)
      if (!col || !expected || expected !== op || field in patch || !value) {
        throw new Error('菜单字段或匹配方式已变化，请刷新后重试')
      }
      const range = op === 'date' || op === 'datetime'
      const choices = options(col)
      if (choices && !choices.has(value)) throw new Error('筛选值不在当前下拉选项中')
      if (range && !end) throw new Error('日期范围不完整')
      patch[field] = range ? [value, end] : op === 'number' ? Number(value) : value
      if (op === 'number' && !Number.isFinite(patch[field])) throw new Error('数字格式不正确')
      if (op === 'number' && Number(value).toString() !== value.replace(/(\.\d*?)0+$/, '$1').replace(/\.$/, '')) {
        throw new Error('数字精度超出输入框支持范围')
      }
      return (col.columnName || field) + ' ' + labels[expected] + ' ' + (choices?.get(value) ?? value) + (range ? ' 至 ' + end : '')
    })
    return { lines, patch, async apply() {
      if (JSON.stringify(form) !== before) throw new Error('当前筛选已经变化，请重新生成预览')
      if (replace) await apply(patch, true)
      else await apply(patch)
    } }
  }
  return {
    examples: Array.isArray(settings.examples) ? settings.examples.slice(0, 5) : [],
    fields: allowed.map(c => (c.columnName || c.field) + '（' + labels[operator(c)!] + '）'),
    propose: prompt => prepare(prompt, false),
    async query(prompt) {
      if (!count) return null
      if (!/查询|查出|查一下|筛选|统计|多少|几个|几条|有哪些|列出|明细|总数/.test(prompt)) return null
      if (/删除|修改|清空|禁用|执行|下发|保存|更新|创建/.test(prompt)) return null
      if (/排名|最多|最少|最长|最短|分组|分别|各个|导出|前\d+|本页|选中/.test(prompt)) {
        throw new Error('当前支持按条件统计全量记录和查看明细，请在列表中进行排序或导出。')
      }
      const { lines, patch, apply } = await prepare(prompt, true)
      const total = await count(patch)
      if (!Number.isSafeInteger(total) || total < 0) throw new Error('无法确认查询总数')
      return { lines, total, apply }
    }
  }
}
