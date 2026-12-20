import type { Ref } from 'vue'
import type { ButtonConfig, ButtonFormFieldConfig, ColumnConfig, DetailTableConfig } from '../api/menu'

export function parseFormFields(source?: string): ButtonFormFieldConfig[] {
  if (!source?.trim()) return []
  try {
    const fields = JSON.parse(source)
    return Array.isArray(fields) ? fields : []
  } catch (error) {
    console.error('解析按钮表单字段失败:', error)
    return []
  }
}

export function buttonsAt(
  buttons: ButtonConfig[] | undefined,
  position: 'ButtonBar' | 'Row' | 'ContextMenu',
  canUse: (id: string) => boolean,
  inlineContext = false
) {
  return (buttons ?? []).filter(button => {
    if (button.typeCode === 'ButtonType_ViewButton') return false
    const location = button.menuPositionCode?.replace(/^MenuPosition_/, '')
    const inline = inlineContext && position === 'Row' && location === 'ContextMenu'
    return (location === position || inline) && (!button.id || canUse(String(button.id)))
  })
}

interface DetailOptions {
  tables: Ref<DetailTableConfig[]>
  rows: Ref<Record<number, any[]>>
  autoColumns?: Ref<Record<number, ColumnConfig[]>>
  canUse: (id: string) => boolean
  inlineContext?: boolean
}

export function useDetailTable(options: DetailOptions) {
  const indexOf = (table: DetailTableConfig) => options.tables.value.indexOf(table)
  const getDetailTableData = (table: DetailTableConfig) => options.rows.value[indexOf(table)] ?? []

  function getDetailTableDisplayColumns(table: DetailTableConfig) {
    if (!table.columnList?.length) return options.autoColumns?.value[indexOf(table)] ?? []
    return table.columnList.filter(column => !column.isHidden)
  }

  function buttons(table: DetailTableConfig, position: 'ButtonBar' | 'Row' | 'ContextMenu') {
    return buttonsAt(table.buttonList, position, options.canUse, options.inlineContext)
  }

  return {
    getDetailTableData,
    getDetailTableDisplayColumns,
    getDetailTableButtonBarButtons: (table: DetailTableConfig) => buttons(table, 'ButtonBar'),
    getDetailTableRowButtons: (table: DetailTableConfig) => buttons(table, 'Row'),
    getDetailTableContextMenuButtons: (table: DetailTableConfig) => buttons(table, 'ContextMenu')
  }
}
