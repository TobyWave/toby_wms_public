import { markRaw } from 'vue'
import type { PageLayout } from '@/modules/system/api/menu'
import { DEFAULT_PAGE_SIZE } from '@/modules/system/composables/pageSize'
import {
  buttonKey,
  cleanObject,
  cloneJson,
  columnKey,
  mergeList,
  mergeRecord,
  normalizeButton,
  normalizeColumn,
  normalizeDetailTable
} from './menuEditorNormalize'

export interface EditorVisitState {
  masterColumns: boolean
  masterButtons: boolean
  details: Record<number, { info: boolean; sql: boolean; columns: boolean; buttons: boolean }>
  nested: Record<string, { columns: boolean; buttons: boolean; details: Record<number, { columns: boolean; buttons: boolean }> }>
}

export interface MenuEditorSnapshot {
  rawConfigJson: string
  rawConfig: Record<string, any>
  parseError: boolean
  visited: EditorVisitState
}

export interface HeaderParseResult {
  layout: Partial<PageLayout>
  flowConfig: Record<string, string>
  treeConfig?: Record<string, any>
  treeMode: 'parent' | 'group'
  tableSettings?: Record<string, any>
  detailCount: number
}

function emptyVisited(): EditorVisitState {
  return { masterColumns: false, masterButtons: false, details: {}, nested: {} }
}

export function createSnapshot(configJson?: string): MenuEditorSnapshot {
  if (!configJson) {
    return { rawConfigJson: '', rawConfig: {}, parseError: false, visited: emptyVisited() }
  }
  try {
    const rawConfig = JSON.parse(configJson)
    if (!rawConfig || typeof rawConfig !== 'object' || Array.isArray(rawConfig)
        || ['columnList', 'buttonList', 'detailTables'].some(key => rawConfig[key] != null && !Array.isArray(rawConfig[key]))) {
      throw new Error('无效的菜单配置')
    }
    return {
      rawConfigJson: configJson,
      rawConfig: markRaw(rawConfig),
      parseError: false,
      visited: emptyVisited()
    }
  } catch {
    return { rawConfigJson: configJson, rawConfig: {}, parseError: true, visited: emptyVisited() }
  }
}

export function parseHeader(snapshot: MenuEditorSnapshot, defaultLayout: PageLayout): HeaderParseResult {
  const config = snapshot.rawConfig || {}
  const treeConfig = cloneJson(config.treeConfig)
  return {
    layout: { ...defaultLayout, ...cloneJson(config.layout || {}) },
    flowConfig: { ...(config.flowConfig || {}) },
    treeConfig,
    treeMode: treeConfig?.groupField ? 'group' : 'parent',
    tableSettings: (config.enableCheckbox !== undefined || config.enablePagination !== undefined || config.sortField || config.defaultPageSize)
      ? {
          enableCheckbox: config.enableCheckbox ?? 0,
          enablePagination: config.enablePagination ?? 1,
          defaultPageSize: config.defaultPageSize || DEFAULT_PAGE_SIZE,
          sortField: config.sortField || '',
          sortOrder: config.sortOrder || 'ASC'
        }
      : undefined,
    detailCount: Array.isArray(config.detailTables) ? config.detailTables.length : 0
  }
}

export function detailPlaceholders(snapshot: MenuEditorSnapshot) {
  const tables = Array.isArray(snapshot.rawConfig.detailTables) ? snapshot.rawConfig.detailTables : []
  return tables.map((table: any) => normalizeDetailTable(table, false))
}

export function convertMasterColumns(snapshot: MenuEditorSnapshot) {
  snapshot.visited.masterColumns = true
  return (snapshot.rawConfig.columnList || []).map(normalizeColumn)
}

export function convertMasterButtons(snapshot: MenuEditorSnapshot) {
  snapshot.visited.masterButtons = true
  return (snapshot.rawConfig.buttonList || []).map(normalizeButton)
}

export function convertDetailSection(
  snapshot: MenuEditorSnapshot,
  index: number,
  section: 'info' | 'sql' | 'columns' | 'buttons' | 'all'
) {
  const tables = Array.isArray(snapshot.rawConfig.detailTables) ? snapshot.rawConfig.detailTables : []
  const source = tables[index] || {}
  const visit = snapshot.visited.details[index] || { info: false, sql: false, columns: false, buttons: false }
  if (section === 'all' || section === 'info') visit.info = true
  if (section === 'all' || section === 'sql') visit.sql = true
  if (section === 'all' || section === 'columns') visit.columns = true
  if (section === 'all' || section === 'buttons') visit.buttons = true
  snapshot.visited.details[index] = visit
  const detail = normalizeDetailTable(source, false)
  if (!visit.columns) detail.columnList = []
  if (!visit.buttons) detail.buttonList = []
  if (visit.columns) detail.columnList = (source.columnList || []).map(normalizeColumn)
  if (visit.buttons) detail.buttonList = (source.buttonList || []).map(normalizeButton)
  return detail
}

export function markDetailAdded(snapshot: MenuEditorSnapshot, index: number) {
  snapshot.visited.details[index] = { info: true, sql: true, columns: true, buttons: true }
}

export function markDetailRemoved(snapshot: MenuEditorSnapshot, index: number) {
  const next: EditorVisitState['details'] = {}
  Object.entries(snapshot.visited.details).forEach(([key, value]) => {
    const current = Number(key)
    if (current < index) next[current] = value
    if (current > index) next[current - 1] = value
  })
  snapshot.visited.details = next
  if (Array.isArray(snapshot.rawConfig.detailTables)) {
    snapshot.rawConfig.detailTables = snapshot.rawConfig.detailTables.filter((_: any, i: number) => i !== index)
  }
}

function serializeJsonField(value: unknown) {
  if (!value) return undefined
  if (typeof value !== 'string') return JSON.stringify(value)
  try {
    return JSON.stringify(JSON.parse(value))
  } catch {
    return value
  }
}

function serializeButton(btn: any, index: number) {
  const button: any = {
    inlineEdit: ['ButtonType_AddButton', 'ButtonType_EditButton'].includes(btn.typeCode) && btn.inlineEdit ? true : undefined,
    id: btn.id || undefined,
    buttonCode: btn.buttonCode || '',
    buttonName: btn.buttonName || '',
    icon: btn.icon || '',
    typeCode: btn.typeCode || '',
    menuPositionCode: btn.menuPositionCode || undefined,
    sortNumber: index + 1,
    pageType: btn.pageType || '',
    pageValue: btn.pageValue || '',
    sqlText: btn.sqlText || '',
    apiUrl: btn.apiUrl || '',
    apiMethod: btn.apiMethod || '',
    apiParams: btn.apiParams || '',
    buttonConfigType: btn.buttonConfigType || 'sql',
    procedureName: btn.procedureName || undefined,
    procedureParams: serializeJsonField(btn.procedureParams),
    procedureBatchField: btn.procedureBatchField,
    procedureReturnType: btn.procedureReturnType || undefined,
    formFields: serializeJsonField(btn.formFields),
    showForm: btn.showForm !== undefined ? btn.showForm : undefined,
    selectionMode: btn.selectionMode !== undefined ? btn.selectionMode : undefined,
    formDialogTitle: btn.formDialogTitle || undefined,
    formSubmitText: btn.formSubmitText || undefined,
    colorType: btn.colorType || ''
  }
  button.pageConfig = undefined
  if (btn.pageConfig) {
    button.pageConfig = cloneJson(btn.pageConfig)
    delete button.pageConfig._configType
    if (button.pageConfig.columnList && Array.isArray(button.pageConfig.columnList)) {
      button.pageConfig.columnList = button.pageConfig.columnList.map(cleanObject)
    }
    if (button.pageConfig.detailTables && Array.isArray(button.pageConfig.detailTables)) {
      button.pageConfig.detailTables = button.pageConfig.detailTables.map((dt: any) => {
        if (dt.columnList && Array.isArray(dt.columnList)) dt.columnList = dt.columnList.map(cleanObject)
        return dt
      })
    }
    if (btn.pageConfig.dataMapping && String(btn.pageConfig.dataMapping).trim()) {
      try {
        const mappings = typeof btn.pageConfig.dataMapping === 'string'
          ? JSON.parse(btn.pageConfig.dataMapping) : btn.pageConfig.dataMapping
        const validMappings = mappings.filter((m: any) =>
          (m.sourceField && m.sourceField.trim()) || (m.targetField && m.targetField.trim())
        )
        button.pageConfig.dataMapping = validMappings.length > 0 ? JSON.stringify(validMappings) : undefined
      } catch {
        button.pageConfig.dataMapping = btn.pageConfig.dataMapping
      }
    } else {
      button.pageConfig.dataMapping = undefined
    }
  }
  return button
}

function mergeButtons(original: any[] | undefined, edited: any[] | undefined) {
  return mergeList(original, (edited || []).map(serializeButton), buttonKey).map((btn, index) => {
    const originalBtn = (original || []).find((item, i) => buttonKey(item, i) === buttonKey(edited?.[index], index))
    if (originalBtn?.pageConfig && btn.pageConfig) {
      btn.pageConfig = mergeRecord(originalBtn.pageConfig, btn.pageConfig)
      if (Array.isArray(originalBtn.pageConfig.columnList) && Array.isArray(btn.pageConfig.columnList)) {
        btn.pageConfig.columnList = mergeList(originalBtn.pageConfig.columnList, btn.pageConfig.columnList, columnKey)
      }
      if (Array.isArray(originalBtn.pageConfig.buttonList) && Array.isArray(btn.pageConfig.buttonList)) {
        btn.pageConfig.buttonList = mergeButtons(originalBtn.pageConfig.buttonList, btn.pageConfig.buttonList)
      }
      if (Array.isArray(originalBtn.pageConfig.detailTables) && Array.isArray(btn.pageConfig.detailTables)) {
        btn.pageConfig.detailTables = btn.pageConfig.detailTables.map((detail: any, detailIndex: number) => {
          const originalDetail = originalBtn.pageConfig.detailTables[detailIndex]
          const merged = mergeRecord(originalDetail, detail)
          if (originalDetail?.columnList && detail.columnList) {
            merged.columnList = mergeList(originalDetail.columnList, detail.columnList, columnKey)
          }
          if (originalDetail?.buttonList && detail.buttonList) {
            merged.buttonList = mergeButtons(originalDetail.buttonList, detail.buttonList)
          }
          return merged
        })
      }
    }
    return mergeRecord(originalBtn, btn)
  })
}

export interface SaveEditorState {
  pageType: string
  layout: PageLayout
  flowConfig: Record<string, string>
  treeConfig: Record<string, any>
  treeMode: string
  isTreeMenu: boolean
  tableSettings: Record<string, any>
  columnList: any[]
  buttonList: any[]
  detailTables: any[]
}

export function buildConfigToSave(snapshot: MenuEditorSnapshot, state: SaveEditorState) {
  if (snapshot.parseError) throw new Error('无效的菜单配置')
  if (state.pageType === 'directory') return snapshot.rawConfigJson
  const configToSave: Record<string, any> = cloneJson(snapshot.rawConfig || {})

  if (['tree_grid', 'tabs', 'master_detail', 'form', 'document'].includes(state.pageType)) {
    configToSave.layout = state.layout
  } else if (state.pageType === 'simple' && state.layout.assistant) {
    configToSave.layout = { ...configToSave.layout, assistant: state.layout.assistant }
  }

  if (state.isTreeMenu) {
    const treeConfigToSave: any = {
      labelField: state.treeConfig.labelField,
      valueField: state.treeConfig.valueField,
      defaultExpandAll: state.treeConfig.defaultExpandAll
    }
    if (state.treeMode === 'parent') treeConfigToSave.parentField = state.treeConfig.parentField
    else {
      treeConfigToSave.groupField = state.treeConfig.groupField
      treeConfigToSave.groupLabels = state.treeConfig.groupLabels
    }
    const tree = { ...configToSave.treeConfig, ...treeConfigToSave }
    if (state.treeMode === 'parent') {
      delete tree.groupField
      delete tree.groupLabels
    } else delete tree.parentField
    configToSave.treeConfig = tree
    if (state.pageType === 'tree_flow') configToSave.flowConfig = { ...state.flowConfig }
  }

  if (state.tableSettings) {
    configToSave.enableCheckbox = state.tableSettings.enableCheckbox
    configToSave.enablePagination = state.tableSettings.enablePagination
    configToSave.defaultPageSize = state.tableSettings.defaultPageSize
    if (state.tableSettings.sortField) {
      configToSave.sortField = state.tableSettings.sortField
      configToSave.sortOrder = state.tableSettings.sortOrder
    } else {
      delete configToSave.sortField
      delete configToSave.sortOrder
    }
  }

  if (snapshot.visited.masterColumns) {
    if (state.columnList.length > 0) {
      configToSave.columnList = mergeList(snapshot.rawConfig.columnList, state.columnList.map(cleanObject), columnKey)
    } else {
      delete configToSave.columnList
    }
  }

  if (snapshot.visited.masterButtons) {
    if (state.buttonList.length > 0) {
      configToSave.buttonList = mergeButtons(snapshot.rawConfig.buttonList, state.buttonList)
    } else {
      delete configToSave.buttonList
    }
  }

  const rawDetails = Array.isArray(snapshot.rawConfig.detailTables) ? snapshot.rawConfig.detailTables : []
  if (state.detailTables.length > 0 || Object.keys(snapshot.visited.details).length > 0 || rawDetails.length > 0) {
    if (state.detailTables.length === 0 && rawDetails.length > 0 && Object.keys(snapshot.visited.details).length === 0) {
      configToSave.detailTables = cloneJson(rawDetails)
    } else {
      configToSave.detailTables = state.detailTables.map((table, index) => {
        const visit = snapshot.visited.details[index]
        const original = rawDetails[index]
        if (!visit) return original ? cloneJson(original) : serializeDetail(table, original, visit)
        return serializeDetail(table, original, visit)
      })
      if (configToSave.detailTables.length === 0) delete configToSave.detailTables
    }
  }

  return Object.keys(configToSave).length > 0 ? JSON.stringify(configToSave) : ''
}

function serializeDetail(table: any, original: any, visit?: EditorVisitState['details'][number]) {
  const detailTable: any = original ? cloneJson(original) : {}
  detailTable.detailKey = table.detailKey || undefined
  detailTable.tableLabel = table.tableLabel
  detailTable.tableName = table.tableName
  detailTable.masterKey = table.masterKey
  detailTable.foreignKey = table.foreignKey
  detailTable.sqlText = table.sqlText || ''
  detailTable.dataMapping = table.dataMapping && table.dataMapping.length > 0
    ? (Array.isArray(table.dataMapping) ? [...table.dataMapping] : JSON.parse(JSON.stringify(table.dataMapping)))
    : undefined
  detailTable.enableCheckbox = table.enableCheckbox
  detailTable.enablePagination = table.enablePagination
  detailTable.defaultPageSize = table.defaultPageSize
  detailTable.sortField = table.sortField
  detailTable.sortOrder = table.sortOrder
  if (table.treeConfig) detailTable.treeConfig = cloneJson(table.treeConfig)
  detailTable.linkField = table.linkField || undefined

  if (!visit || visit.columns) {
    detailTable.columnList = mergeList(original?.columnList, (table.columnList || []).map(cleanObject), columnKey)
  }
  if (!visit || visit.buttons) {
    detailTable.buttonList = mergeButtons(original?.buttonList, table.buttonList || [])
  }
  delete detailTable.activeTab
  return detailTable
}

export function ensureConvertedForSave(
  snapshot: MenuEditorSnapshot,
  current: { columnList: any[]; buttonList: any[]; detailTables: any[] }
) {
  if (!snapshot.visited.masterColumns && current.columnList.length) snapshot.visited.masterColumns = true
  if (!snapshot.visited.masterButtons && current.buttonList.length) snapshot.visited.masterButtons = true
}
