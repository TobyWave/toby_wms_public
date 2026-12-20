export function cloneJson<T>(value: T): T {
  return value == null ? value : JSON.parse(JSON.stringify(value))
}

export function normalizeColumn(col: any) {
  return cloneJson(col || {})
}

export function normalizeButton(btn: any) {
  const source = btn || {}
  return {
    ...source,
    inlineEdit: source.inlineEdit === true,
    id: source.id || undefined,
    buttonCode: source.buttonCode || '',
    buttonName: source.buttonName || '',
    icon: source.icon || '',
    typeCode: source.typeCode || '',
    menuPositionCode: source.menuPositionCode || undefined,
    sortNumber: source.sortNumber || 0,
    pageType: source.pageType || '',
    pageValue: source.pageValue || '',
    sqlText: source.sqlText || '',
    apiUrl: source.apiUrl || '',
    apiMethod: source.apiMethod || '',
    apiParams: source.apiParams || '',
    pageConfig: cloneJson(source.pageConfig) || undefined,
    buttonConfigType: source.buttonConfigType || 'sql',
    procedureName: source.procedureName || '',
    procedureParams: source.procedureParams || '[]',
    procedureBatchField: source.procedureBatchField,
    procedureReturnType: source.procedureReturnType || 'resultSet',
    formFields: source.formFields || '',
    showForm: source.showForm !== undefined ? source.showForm : false,
    selectionMode: source.selectionMode !== undefined ? source.selectionMode : 'none',
    formDialogTitle: source.formDialogTitle || '',
    formSubmitText: source.formSubmitText || '',
    colorType: source.colorType || ''
  }
}

export function defaultDetailTreeConfig() {
  return {
    parentField: 'parent_id',
    labelField: 'name',
    valueField: 'id',
    showIcon: false,
    iconField: 'icon',
    defaultExpandAll: true
  }
}

export function normalizeDetailTable(table: any, convertLists: boolean) {
  const source = table || {}
  const detailTable: any = {
    ...source,
    detailKey: source.detailKey || undefined,
    tableLabel: source.tableLabel || '',
    tableName: source.tableName || '',
    masterKey: source.masterKey || '',
    foreignKey: source.foreignKey || '',
    sqlText: source.sqlText || '',
    activeTab: source.activeTab || 'info',
    dataMapping: cloneJson(source.dataMapping) || [],
    enableCheckbox: source.enableCheckbox,
    enablePagination: source.enablePagination,
    defaultPageSize: source.defaultPageSize,
    sortField: source.sortField,
    sortOrder: source.sortOrder,
    treeConfig: cloneJson(source.treeConfig) || defaultDetailTreeConfig(),
    linkField: source.linkField || '',
    columnList: [],
    buttonList: []
  }
  if (convertLists) {
    detailTable.columnList = (source.columnList || []).map(normalizeColumn)
    detailTable.buttonList = (source.buttonList || []).map(normalizeButton)
  }
  return detailTable
}

const vueInternalKeys = [
  '__ob__', '_proxy', '_computedWatchers', '_watchers',
  'dep', '__v_raw', '__v_skip', '__v_isReadonly',
  '__v_isRef', '__v_isShallow'
]

const deprecatedKeys = ['showInAdd', 'showInEdit', 'hiddenInForm']

export function cleanObject(obj: any): any {
  if (!obj || typeof obj !== 'object') return obj
  const cleaned: any = Array.isArray(obj) ? [] : {}
  Object.keys(obj).forEach(key => {
    if (vueInternalKeys.some(vueKey => key.startsWith(vueKey))) return
    if (deprecatedKeys.includes(key)) return
    if (key === 'activeTab') return
    const value = obj[key]
    if (Array.isArray(value)) cleaned[key] = value.map(item => cleanObject(item))
    else if (value && typeof value === 'object' && !(value instanceof Date)) cleaned[key] = cleanObject(value)
    else cleaned[key] = value
  })
  return cleaned
}

export function mergeRecord(original: any, edited: any) {
  if (!original || typeof original !== 'object') return cleanObject(edited)
  return { ...cloneJson(original), ...cleanObject(edited) }
}

export function mergeList(originalList: any[] | undefined, editedList: any[] | undefined, keyOf: (item: any, index: number) => string) {
  const originals = originalList || []
  const edited = editedList || []
  const unused = originals.map((item, index) => ({ item, key: keyOf(item, index), used: false }))
  return edited.map((item, index) => {
    const key = keyOf(item, index)
    const match = unused.find(entry => !entry.used && entry.key && entry.key === key)
      || unused.find((entry, originalIndex) => !entry.used && originalIndex === index)
    if (match) {
      match.used = true
      return mergeRecord(match.item, item)
    }
    return cleanObject(item)
  })
}

export function columnKey(item: any, index: number) {
  return item?.field ? `field:${item.field}` : `idx:${index}`
}

export function buttonKey(item: any, index: number) {
  if (item?.id) return `id:${item.id}`
  if (item?.buttonCode) return `code:${item.buttonCode}`
  return `idx:${index}`
}
