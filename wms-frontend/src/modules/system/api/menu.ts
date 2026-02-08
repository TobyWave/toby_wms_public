import request from '@/utils/request'

// ==================== 类型定义 ====================

/**
 * 菜单接口
 */
export interface Menu {
  id?: string
  pageName: string
  icon?: string
  typeCode: string
  menuPositionCode?: string
  sortNumber?: number
  parentId?: string
  url?: string
  linkType?: 'internal' | 'external' | 'iframe'
  sqlText?: string
  configJson?: string
  tableName?: string
  pageType?: 'simple' | 'master_detail' | 'directory'
  enableCheckbox?: number
  status?: number
  isEnabled?: number
  createBy?: string
  remark?: string
  children?: Menu[]
  createTime?: string
  updateTime?: string
}

/**
 * 列配置接口
 */
export interface ColumnConfig {
  field: string
  width?: string
  isReadonly?: boolean
  isPrimaryKey?: boolean
  isHidden?: boolean
  isSearchable?: boolean
  isFuzzySearchable?: boolean
  isAdvancedSearch?: boolean
  controlTypeCode: string
  dataSource?: string
  rules?: ColumnRule[]
  showInAdd?: boolean
  showInEdit?: boolean
  hiddenInForm?: boolean
  isSortable?: boolean
  sortOrder?: 'ASC' | 'DESC'
}

/**
 * 列验证规则接口
 */
export interface ColumnRule {
  type: string
  value?: string
  message?: string
}

/**
 * 按钮配置接口
 */
export interface ButtonConfig {
  id?: string
  buttonCode: string
  buttonName?: string
  icon: string
  typeCode: string
  sortNumber: number
  menuPositionCode?: string
  pageType?: string
  pageValue?: string
  sqlText?: string
  apiUrl?: string
  apiMethod?: string
  apiParams?: string
}

/**
 * 从表配置接口
 */
export interface DetailTableConfig {
  tableName: string
  tableLabel: string
  foreignKey: string
  masterKey: string
  sqlText?: string
  columnList?: ColumnConfig[]
  buttonList?: ButtonConfig[]
  enableCheckbox?: number
  enablePagination?: number
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
  defaultPageSize?: number
}

/**
 * 菜单配置接口
 */
export interface MenuConfig {
  columnList?: ColumnConfig[]
  buttonList?: ButtonConfig[]
  detailTables?: DetailTableConfig[]
  enableCheckbox?: number
  enablePagination?: number
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
  defaultPageSize?: number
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
  url?: string
  sqlText?: string
  configJson?: string
  tableName?: string
  pageType?: 'simple' | 'master_detail' | 'directory'
  isEnabled?: number
  remark?: string
}

/**
 * 菜单更新参数
 */
export interface MenuUpdateParams {
  id: string
  pageName?: string
  icon?: string
  typeCode?: string
  menuPositionCode?: string
  sortNumber?: number
  parentId?: string
  url?: string
  sqlText?: string
  configJson?: string
  tableName?: string
  pageType?: 'simple' | 'master_detail' | 'directory'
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
  url?: string
  linkType?: 'internal' | 'external' | 'iframe'
  sqlText?: string
  tableName?: string
  pageType?: 'simple' | 'master_detail' | 'directory'
  configJson?: string
  i18nJson?: string
}

/**
 * 菜单导入请求参数
 */
export interface MenuImportRequest {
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
  menuId: string
  exportMode: 'current' | 'selected' | 'all'
  selectedIds?: string[]
  includeDetailTables: boolean
  exportSql?: string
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
 * 创建大数据导出请求
 */
export interface CreateExportTaskRequest {
  taskName: string
  menuId: string
  exportMode: 'current' | 'selected' | 'all'
  selectedIds?: string[]
  includeDetailTables: boolean
  exportSql?: string
  params?: Record<string, any>
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
}

/**
 * 大数据导出响应
 */
export interface ExportTaskResponse {
  id: number
  taskName: string
  menuId: number
  menuName?: string
  exportMode: string
  totalCount: number
  exportedCount: number
  status: string
  statusDesc: string
  filePath?: string
  errorMessage?: string
  createdBy?: string
  createdTime?: string
  startTime?: string
  endTime?: string
  progress: number
  downloadUrl?: string
}

/**
 * 大数据导出查询请求
 */
export interface ExportTaskQueryRequest {
  pageNum?: number
  pageSize?: number
  status?: string
  taskName?: string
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
  menuId: string
  sql?: string
  pageNum?: number
  pageSize?: number
  params?: Record<string, any>
  detailTableIndex?: number
  masterKeyValue?: string
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
}

// ==================== API接口 ====================

/**
 * 菜单API（SQL配置菜单）
 */
export const menuApi = {
  /**
   * 获取用户菜单树
   * @param locale 语言代码（如：zh-CN, en-US）
   */
  getUserMenuTree: (locale?: string) => {
    return request.get<Menu[]>('/sys/menu/user/tree', {
      params: locale ? { locale } : undefined
    })
  },

  /**
   * 获取所有菜单树（菜单管理用）
   */
  getAllMenuTree: () => {
    return request.get<Menu[]>('/sys/menu/tree')
  },

  /**
   * 分页查询菜单列表
   */
  getMenuPage: (params?: MenuQueryParams) => {
    return request.get<PageResult<Menu>>('/sys/menu/page', { params })
  },

  /**
   * 根据ID获取菜单详情
   */
  getMenuById: (id: string) => {
    return request.post<Menu>('/sys/menu/get-by-id', { menuId: id })
  },

  /**
   * 根据ID获取菜单配置
   */
  getMenuConfig: (id: string) => {
    return request.post<MenuConfig>('/sys/menu/config', { menuId: id })
  },

  /**
   * 新增菜单
   */
  createMenu: (data: MenuCreateParams) => {
    return request.post<Menu>('/sys/menu', data)
  },

  /**
   * 修改菜单
   */
  updateMenu: (data: MenuUpdateParams) => {
    return request.put<Menu>('/sys/menu', data)
  },

  /**
   * 删除菜单
   */
  deleteMenu: (id: string) => {
    return request.post('/sys/menu/delete', { menuId: id })
  },

  /**
   * 动态查询数据
   */
  queryDynamicData: (data: DynamicQueryParams) => {
    return request.post<PageResult<Record<string, any>>>('/sys/menu/query', data)
  },

  /**
   * 根据SQL生成列配置
   */
  generateColumnsFromSql: (sql: string) => {
    return request({
      url: '/sys/menu/generate-columns',
      method: 'post',
      data: sql,
      headers: { 'Content-Type': 'text/plain' }
    }) as Promise<ColumnConfig[]>
  },

  /**
   * 保存多语言配置
   */
  saveI18nConfig: (menuId: string, i18nConfig: Record<string, any>) => {
    return request.post('/sys/menu/i18n', { menuId, i18nConfig })
  },

  /**
   * 获取多语言配置
   */
  getI18nConfig: (menuId: string) => {
    return request.post<Record<string, any>>('/sys/menu/get-i18n', { menuId })
  },

  /**
   * 获取所有菜单权限树（包含按钮，用于角色权限配置）
   * @param locale 语言代码（如：zh-CN, en-US）
   */
  getMenuPermissionTree: (locale?: string) => {
    return request.get('/sys/menu/permission-tree', {
      params: locale ? { locale } : undefined
    })
  },

  /**
   * 获取菜单的按钮列表
   */
  getMenuButtons: (menuId: string) => {
    return request.post(`/sys/menu/buttons`, { menuId })
  },

  /**
   * 复制菜单
   */
  copyMenu: (id: string) => {
    return request.post<Menu>('/sys/menu/copy', { menuId: id })
  },

  /**
   * 获取菜单归档列表
   */
  getMenuArchiveList: (menuId: string) => {
    return request.post<MenuArchive[]>('/sys/menu/archive/list', { menuId })
  },

  /**
   * 回滚菜单配置
   */
  rollbackMenuConfig: (data: MenuRollbackParams) => {
    return request.post<Menu>('/sys/menu/rollback', data)
  },

  /**
   * 导出菜单配置
   */
  exportMenuConfig: (menuId: string) => {
    return request.post<MenuExportData>('/sys/menu/export', { menuId })
  },

  /**
   * 导入菜单配置
   */
  importMenuConfig: (data: MenuImportRequest) => {
    return request.post<MenuImportResponse>('/sys/menu/import', data)
  },

  /**
   * 导出页面数据
   */
  exportPageData: (data: DataExportRequest) => {
    return request.post<DataExportResponse>('/sys/menu/export-data', data)
  },

  /**
   * 创建大数据导出
   */
  createExportTask: (data: CreateExportTaskRequest) => {
    return request.post<number>('/sys/export/create', data)
  },

  /**
   * 查询大数据导出详情
   */
  getExportTask: (taskId: number) => {
    return request.post<ExportTaskResponse>('/sys/export/get-by-id', { taskId })
  },

  /**
   * 分页查询大数据导出
   */
  getExportTasks: (data: ExportTaskQueryRequest) => {
    return request.post<PageResult<ExportTaskResponse>>('/sys/export/page', data)
  },

  /**
   * 删除大数据导出
   */
  deleteExportTask: (taskId: number) => {
    return request.post('/sys/export/delete', { taskId })
  },

  /**
   * 下载导出文件
   */
  downloadExportFile: (taskId: number) => {
    return `/api/sys/export/download/${taskId}`
  },

  /**
   * 获取未下载任务数量
   */
  getPendingExportCount: () => {
    return request.get<number>('/sys/export/pending-count')
  }
}

// ==================== 工具函数 ====================

/**
 * 解析菜单配置JSON
 */
export function parseMenuConfig(jsonString: string | undefined): MenuConfig | null {
  if (!jsonString) return null
  try {
    return JSON.parse(jsonString)
  } catch (e) {
    return null
  }
}

/**
 * 序列化菜单配置为JSON
 */
export function stringifyMenuConfig(config: MenuConfig): string {
  return JSON.stringify(config)
}

/**
 * 控件类型映射
 */
export const CONTROL_TYPE_MAP = {
  TextBox: '文本框',
  PasswordBox: '密码框',
  DropDownList: '下拉框',
  DatePicker: '日期选择器',
  DateTimePicker: '日期时间选择器',
  TextArea: '多行文本框',
  CheckBox: '复选框',
  RadioButton: '单选框'
}



/**
 * 菜单位置映射
 */
export const MENU_POSITION_MAP = {
  MenuPosition_Top: '顶部菜单',
  MenuPosition_Sidebar: '侧边栏菜单'
}
