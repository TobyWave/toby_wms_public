import type { MenuConfig } from '../types/menuConfig'
import { buttonsAt } from '../composables/useDetailTable'
import type { HelpSection } from './helpTypes'

import { helpText } from './helpText'

type Labels = Record<string, { label?: Record<string, string> }>
type Translation = { columns?: Labels; buttons?: Labels; detailTables?: Record<string, Translation> }

export function helpSections(config: MenuConfig & { i18nJson?: string }, canUse: (id: string) => boolean, locale = 'zh-CN') {
  const { headers } = helpText(locale)
  let translation: Translation = {}
  try { translation = JSON.parse(config.i18nJson || '{}') || {} } catch { /* 兼容旧菜单 */ }
  const sections: HelpSection[] = []
  function describe(table: MenuConfig, prefix = '', labels: Translation = {}) {
    function add(title: string, labels: (string | undefined)[]) {
      const items = [...new Set(labels.filter((name): name is string => !!name?.trim()))]
      if (items.length) sections.push({ title: prefix + title, items })
    }
    const columns = (table.columnList ?? []).filter(c => !c.isHidden)
    const name = (c: typeof columns[number]) => labels.columns?.[c.field]?.label?.[locale] || c.columnName
    add(headers[0], columns.filter(c => c.isSearchable && !c.isAdvancedSearch).map(name))
    add(headers[1], columns.filter(c => c.isAdvancedSearch).map(name))
    add(headers[2], columns.map(name))
    for (const [position, label] of [['ButtonBar', headers[3]], ['Row', headers[4]], ['ContextMenu', headers[5]]] as const) {
      add(label, buttonsAt(table.buttonList, position, canUse).map(b => labels.buttons?.[b.buttonCode || b.typeCode]?.label?.[locale] || b.buttonName))
    }
  }
  describe(config, '', translation)
  config.detailTables?.forEach((table, index) => describe(table, (table.tableLabel || headers[6] + ' ' + (index + 1)) + ' · ', translation.detailTables?.[index]))
  return sections
}
