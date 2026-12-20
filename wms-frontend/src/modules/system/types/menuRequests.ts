import type {
  MenuPageType
} from './menuConfig'

export interface DocumentChange {
  detailTableIndex?: number
  action: 'add' | 'edit' | 'delete'
  buttonCode: string
  values: Record<string, unknown>
}

/**
 * 菜单查询参数
 */
export interface MenuQueryParams {
  id?: string
  pageName?: string
  typeCode?: string
  parentId?: string
  isEnabled?: number
  pageNum?: number
  pageSize?: number
}

/**
 * 菜单创建参数
 */
export interface MenuCreateParams {
  pageName: string
  icon?: string
  typeCode: string
  menuPositionCode?: string
  sortNumber?: number
  parentId?: string
  menuCode?: string
  url?: string
  sqlText?: string
  configJson?: string
  tableName?: string
  pageType?: MenuPageType
  isEnabled?: number
  remark?: string
}

/**
 * 菜单更新参数
 */
export interface MenuUpdateParams {
  revision?: string
  id: string
  pageName?: string
  icon?: string
  typeCode?: string
  menuPositionCode?: string
  sortNumber?: number
  parentId?: string
  menuCode?: string
  url?: string
  sqlText?: string
  configJson?: string
  tableName?: string
  pageType?: MenuPageType
  isEnabled?: number
  remark?: string
  changeDescription?: string
}

/**
 * 菜单归档记录接口
 */
export interface MenuArchive {
  id: string
  menuId: string
  pageName: string
  configJson?: string
  sqlText?: string
  i18nJson?: string
  tableName?: string
  pageType?: string
  changeDescription?: string
  archiveTime: string
  archiveBy?: string
  updateTime?: string
}

/**
 * 回滚请求参数
 */
export interface MenuRollbackParams {
  revision?: string
  archiveId: string
  changeDescription?: string
}

// ==================== 导入导出相关类型 ====================

/**
 * 菜单导出数据
 */
export interface MenuExportData {
  version: string
  exportTime: string
  exportedBy: string
  menu: MenuConfigExport
}

/**
 * 菜单配置导出
 */
export interface MenuConfigExport {
  pageName: string
  icon?: string
  typeCode: string
  menuPositionCode?: string
  sortNumber?: number
  menuCode?: string
  url?: string
  linkType?: 'internal' | 'external' | 'iframe'
  sqlText?: string
  tableName?: string
  pageType?: MenuPageType
  configJson?: string
  i18nJson?: string
}

/**
 * 菜单导入请求参数
 */
export interface MenuImportRequest {
  previewOnly?: boolean
  revision?: string
  mode: 'create' | 'overwrite'
  menuId?: string
  parentId?: string
  config: MenuExportData
}

/**
 * 菜单导入响应
 */
export interface MenuImportResponse {
  menuId: string
  pageName: string
  warnings?: string[]
  diffs?: ConfigDiff[]
}

/**
 * 数据导出请求参数
 */
export interface DataExportRequest {
  pageNum?: number
  pageSize?: number
  menuId: string
  exportMode: 'current' | 'selected' | 'all'
  selectedIds?: string[]
  includeDetailTables: boolean
  exportSql?: string
  buttonCode?: string
  parentButtonCode?: string
  detailTableIndex?: number
  parentData?: Record<string, any>
  params?: Record<string, any>
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
}

/**
 * 数据导出响应
 */
export interface DataExportResponse {
  masterTableName: string
  masterData: Record<string, any>[]
  masterColumns: Array<{
    field: string
    label: string
    controlTypeCode?: string
    width?: number
  }>
  detailTables?: Array<{
    tableName: string
    displayName: string
    data: Record<string, Record<string, any>[]>
    columns: Array<{
      field: string
      label: string
      controlTypeCode?: string
      width?: number
    }>
  }>
  exportTime: string
}

/**
 * 大数据量同步导出请求
 */
export interface LargeDataExportRequest {
  menuId: string
  exportMode: 'current' | 'selected' | 'all'
  selectedIds?: string[]
  includeDetailTables: boolean
  exportSql?: string
  buttonCode?: string
  parentButtonCode?: string
  detailTableIndex?: number
  parentData?: Record<string, any>
  params?: Record<string, any>
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
}

/**
 * 分页结果
 */
export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
  pages: number
}

/**
 * 配置差异
 */
export interface ConfigDiff {
  field: string
  oldValue?: string
  newValue?: string
}

/**
 * 动态查询请求参数
 */
export interface DynamicQueryParams {
  locateKey?: string
  menuId: string
  /** @deprecated 服务端拒绝非空 sql，调用方不要再传 */
  sql?: string
  buttonCode?: string
  parentButtonCode?: string
  pageNum?: number
  pageSize?: number
  params?: Record<string, any>
  detailTableIndex?: number
  /** @deprecated 使用 parentData 替代，支持多字段关联 */
  masterKeyValue?: string
  /** 父页面数据（用于 dataMapping 多字段关联） */
  parentData?: Record<string, any>
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
  /** 语言代码（用于多语言） */
  locale?: string
  /** 多语言配置 JSON 字符串（用于列名、按钮名等翻译） */
  i18nConfig?: string
}

/**
 * 树数据请求参数
 */
export interface TreeDataRequest {
  menuId: string
  params?: Record<string, any>
}

/**
 * 树数据响应
 */
export interface TreeDataResponse {
  id: string
  label: string
  icon?: string
  children?: TreeDataResponse[]
  data?: Record<string, any>
  disabled?: boolean
  level?: number
}

/**
 * 数据源项接口
 */
export interface DataSourceItem {
  value: string | number
  label: string
  parentValue?: string | number | null
  disabled?: boolean
}
