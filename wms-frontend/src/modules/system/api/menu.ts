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
  pageType?: 'simple' | 'master_detail' | 'directory' | 'tree_table'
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
  columnName?: string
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
 * 按钮表单字段配置接口
 * 用于按钮级别的表单字段配置，支持每个按钮独立配置表单字段
 */
export interface ButtonFormFieldConfig {
  /** 字段名（对应实体属性名） */
  field: string
  /** 数据库列名 */
  columnName?: string
  /** 控件类型编码 */
  controlTypeCode?: string
  /** 数据源（SQL或JSON） */
  dataSource?: string
  /** 验证规则列表 */
  validationRules?: ColumnRule[]
  /** 是否在表单中隐藏 */
  isHidden?: boolean
  /** 是否只读 */
  isReadonly?: boolean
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
  pageType?: 'component' | 'url' | 'configPage'
  pageValue?: string
  sqlText?: string
  apiUrl?: string
  apiMethod?: string
  apiParams?: string
  /** 按钮配置类型：sql | api | page | procedure */
  buttonConfigType?: string
  /** 弹窗页面配置 */
  pageConfig?: ButtonPageConfig
  /** 存储过程名称 */
  procedureName?: string
  /** 存储过程参数配置（JSON格式） */
  procedureParams?: string
  /** 存储过程返回类型：resultSet | outParams | both */
  procedureReturnType?: string
  /** 按钮表单字段配置（JSON格式） */
  formFields?: string
  /** 是否显示表单（true=显示表单，false=直接执行） */
  showForm?: boolean
  /** 是否需要选择表格数据（兼容字段，可从 selectionMode 推导） */
  requireSelection?: boolean
  /** 选择模式：single | multiple | none */
  selectionMode?: 'single' | 'multiple' | 'none'
  /** 表单对话框标题（可选） */
  formDialogTitle?: string
  /** 表单提交按钮文本（可选） */
  formSubmitText?: string
}

/**
 * 树表配置接口
 */
export interface TreeTableConfig {
  parentField?: string
  labelField: string
  valueField: string
  defaultExpandAll?: boolean
  highlightCurrent?: boolean
  showCheckbox?: boolean
  checkStrictly?: boolean
  // 分组模式字段
  groupField?: string  // 按字段分组，如 "status"
  groupLabels?: string  // 分组标签映射，JSON格式: {"0": "禁用", "1": "启用"}
}

/**
 * 数据映射规则
 * 定义父页面字段到子页面参数的映射关系
 */
export interface DataMapping {
  /** 父页面字段名 */
  sourceField: string
  /** 子页面目标字段名 */
  targetField: string
  /** 说明 */
  description?: string
}

/**
 * 按钮弹窗页面配置
 * 用于配置按钮点击后打开的弹窗页面
 */
export interface ButtonPageConfig {
  // ========== 页面基本信息 ==========
  /** 页面标题 */
  pageTitle?: string
  /** 宽度: "50%" | "800px" | "large" | "medium" | "small" */
  pageWidth?: string
  /** 高度: "60vh" | "600px" */
  pageHeight?: string
  /** 对话框类型: dialog | drawer */
  dialogType?: 'dialog' | 'drawer'
  /** 抽屉方向: rtl | ltr | ttb | btt (仅drawer) */
  drawerDirection?: 'rtl' | 'ltr' | 'ttb' | 'btt'
  /** 默认打开是否全屏 (仅dialog类型有效) */
  fullscreen?: boolean

  // ========== 数据源配置 ==========
  /** 数据库表名 */
  tableName?: string
  /** SQL查询，支持 #{field} 占位符 */
  sqlText?: string
  /** 过滤字段名 */
  filterField?: string

  // ========== 列配置 ==========
  /** 列配置列表 */
  columnList?: ColumnConfig[]

  // ========== 按钮配置 ==========
  /** 按钮配置列表 */
  buttonList?: ButtonConfig[]

  // ========== 表格配置 ==========
  /** 是否启用复选框 */
  enableCheckbox?: 0 | 1
  /** 是否启用分页 */
  enablePagination?: 0 | 1
  /** 默认排序字段 */
  sortField?: string
  /** 排序方向 */
  sortOrder?: 'asc' | 'desc'
  /** 默认每页条数 */
  defaultPageSize?: number

  // ========== 数据传递配置 ==========
  /** 数据映射规则 */
  dataMapping?: DataMapping[]

  // ========== 主从表/树表关联配置 ==========
  /** 页面类型: simple | master_detail | tree_table */
  pageType?: 'simple' | 'master_detail' | 'tree_table'
  /** 从表配置列表（主从表和树表关联页面使用） */
  detailTables?: DetailTableConfig[]
  /** 树配置（树表关联页面使用） */
  treeConfig?: TreeTableConfig
}

/**
 * 从表配置接口
 *
 * 对于树表关联页面 (tree_table)：
 * - detailTables[0] 是左侧数据树（包含 treeConfig）
 * - detailTables[1] 是右侧数据列表（使用 dataMapping 关联左侧树）
 */
export interface DetailTableConfig {
  tableName: string
  tableLabel: string
  /** 数据映射配置（多字段关联） */
  dataMapping?: DataMapping[]
  sqlText?: string
  columnList?: ColumnConfig[]
  buttonList?: ButtonConfig[]
  enableCheckbox?: number
  enablePagination?: number
  sortField?: string
  sortOrder?: 'ASC' | 'DESC'
  defaultPageSize?: number
  // 树表相关字段
  // 左侧树配置（仅第一个从表需要）
  treeConfig?: TreeTableConfig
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
  // 树表关联页面：主表的树配置
  treeConfig?: TreeTableConfig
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
 * 大数据量同步导出请求
 */
export interface LargeDataExportRequest {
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
   * 获取树形数据
   */
  getTreeData: (data: TreeDataRequest) => {
    return request.post<TreeDataResponse[]>('/sys/menu/tree-data', data)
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
   * 导出页面数据（小数据量）
   */
  exportPageData: (data: DataExportRequest) => {
    return request.post<DataExportResponse>('/sys/menu/export-data', data)
  },

  /**
   * 大数据量同步导出（使用 SXSSFWorkbook）
   */
  exportLargeData: (data: LargeDataExportRequest) => {
    return request.post<Blob>('/sys/menu/export-large-data', data, {
      responseType: 'blob'
    })
  },

  /**
   * 查询列数据源（支持SQL查询）
   * @param sql SQL查询语句
   */
  queryDataSource: (sql: string) => {
    return request.post<DataSourceItem[]>('/sys/menu/data-source/query', { sql })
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

// ==================== 弹窗多语言配置类型 ====================

/**
 * 弹窗多语言配置
 * 用于配置按钮弹窗内的页面标题、列标签、按钮标签等的多语言翻译
 */
export interface I18nDialogConfig {
  /** 弹窗页面标题翻译 */
  pageTitle?: Record<string, string>
  /** 列字段标签翻译，key 为字段名 (field) */
  columns?: Record<string, {
    label?: Record<string, string>
  }>
  /** 弹窗内按钮标签翻译，key 为按钮编码 (buttonCode) */
  buttons?: Record<string, {
    label?: Record<string, string>
  }>
  /** 筛选条件标签翻译（可选），key 为筛选字段名 */
  filters?: Record<string, {
    label?: Record<string, string>
  }>
}

/**
 * 扩展 ButtonConfig 接口，添加 buttonConfigType 字段
 */
export interface ButtonConfigWithDialogType extends ButtonConfig {
  /** 按钮配置类型: 'sql' | 'api' | 'page' */
  buttonConfigType?: 'sql' | 'api' | 'page'
}

