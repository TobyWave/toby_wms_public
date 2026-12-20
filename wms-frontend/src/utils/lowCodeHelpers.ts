export interface PrimaryKeyColumnLike {
  field?: string
  isPrimaryKey?: boolean
}

/**
 * 判断数据源配置是否为 SQL 查询（兼容 SQL: 前缀与历史原始 SELECT/WITH 语句，排除 DIC: 字典配置）。
 */
export function isSqlDataSource(dataSource?: string | null): boolean {
  if (!dataSource || typeof dataSource !== 'string') {
    return false
  }
  const trimmed = dataSource.trim()
  if (!trimmed || /^DIC:/i.test(trimmed)) {
    return false
  }
  return /^SQL:/i.test(trimmed) || /^SELECT\s+/i.test(trimmed) || /^WITH\s+/i.test(trimmed)
}

/**
 * 构建按钮表单数据源缓存键，按菜单 + 父弹窗按钮 + 从表索引 + 当前按钮编码 + 字段名隔离。
 */
export function buildButtonDataSourceCacheKey(params: {
  menuId?: string | number | null
  parentButtonCode?: string | null
  detailTableIndex?: number | null
  buttonCode?: string | null
  field: string
}): string {
  const menuPart = params.menuId === undefined || params.menuId === null ? '' : String(params.menuId)
  const parentPart = params.parentButtonCode || ''
  const detailPart = params.detailTableIndex === undefined || params.detailTableIndex === null
    ? ''
    : String(params.detailTableIndex)
  const buttonPart = params.buttonCode || ''
  return `${menuPart}::${parentPart}::${detailPart}::${buttonPart}::${params.field}`
}

/**
 * 按当前作用域列配置优先解析主键字段，未配置时再按行数据中的 id / *ID 字段回退。
 */
export function resolvePrimaryKeyField(
  columns?: PrimaryKeyColumnLike[] | null,
  sampleRow?: Record<string, any> | null
): string | undefined {
  if (Array.isArray(columns)) {
    const configured = columns.find(col => col?.isPrimaryKey && col?.field)
    if (configured?.field) {
      return configured.field
    }
  }
  if (sampleRow && typeof sampleRow === 'object' && !Array.isArray(sampleRow)) {
    if ('id' in sampleRow) {
      return 'id'
    }
    return Object.keys(sampleRow).find(key => key.toUpperCase().endsWith('ID') || key.toLowerCase() === 'id')
  }
  return undefined
}

function getRowPrimaryKeyValue(row: Record<string, any>, primaryKeyField: string): any {
  if (primaryKeyField in row) {
    return row[primaryKeyField]
  }
  const targetLower = primaryKeyField.toLowerCase()
  const matchedKey = Object.keys(row).find(key => key.toLowerCase() === targetLower)
  return matchedKey ? row[matchedKey] : undefined
}

function filterValidIds(values: any[]): any[] {
  return values.filter(id => id !== undefined && id !== null && id !== '')
}

/**
 * 收集按钮执行所需的主键 ids 数组：
 * - 按当前作用域配置的 isPrimaryKey 字段优先提取；
 * - 兼容单行对象（转为单元素数组）与多行数组；
 * - 空选择保持空数组 []，由服务端执行器按 SQL 是否使用 ${ids} 校验拦截。
 */
export function collectButtonActionIds(
  data: any,
  params?: Record<string, any> | null,
  columns?: PrimaryKeyColumnLike[] | null
): any[] {
  if (Array.isArray(data)) {
    if (data.length === 0) {
      return []
    }
    const firstRow = data.find(item => item && typeof item === 'object' && !Array.isArray(item))
    if (!firstRow) {
      return []
    }
    const primaryKeyField = resolvePrimaryKeyField(columns, firstRow)
    if (!primaryKeyField) {
      return []
    }
    return filterValidIds(
      data
        .filter(row => row && typeof row === 'object')
        .map(row => getRowPrimaryKeyValue(row, primaryKeyField))
    )
  }

  if (data && typeof data === 'object') {
    if (data._batch) {
      if (Array.isArray(data.ids)) {
        return filterValidIds(data.ids)
      }
      const pkField = resolvePrimaryKeyField(columns, null)
      if (pkField && Array.isArray(data[pkField])) {
        return filterValidIds(data[pkField])
      }
      const arrayKey = Object.keys(data).find(key => key !== '_batch' && Array.isArray(data[key]))
      if (arrayKey) {
        return filterValidIds(data[arrayKey])
      }
      return []
    }

    if (Array.isArray(data.ids)) {
      return filterValidIds(data.ids)
    }

    if (Array.isArray(data.selectedData)) {
      return collectButtonActionIds(data.selectedData, null, columns)
    }

    if (Array.isArray(data.selectedIds)) {
      return filterValidIds(data.selectedIds)
    }

    const primaryKeyField = resolvePrimaryKeyField(columns, data)
    if (primaryKeyField) {
      const singleId = getRowPrimaryKeyValue(data, primaryKeyField)
      if (singleId !== undefined && singleId !== null && singleId !== '') {
        return [singleId]
      }
    }
  }

  if (params && Array.isArray(params.ids)) {
    return filterValidIds(params.ids)
  }

  return []
}
