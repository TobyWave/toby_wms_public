/**
 * 菜单接口
 */
export type MenuPageType = 'simple' | 'master_detail' | 'directory' | 'tree_table' | 'tree_flow' | 'tree_grid' | 'tabs' | 'form' | 'document'

export interface PageLayout {
  assistant?: import('../../agent/queryAssistant').MenuAssistantConfig
  direction?: 'vertical' | 'horizontal'
  splitRatio?: number
  idField?: string
  parentField?: string
  expandAll?: boolean
  tabCodes?: string[]
  columns?: number
}

export interface Menu {
  revision?: string
  id?: string
  pageName: string
  icon?: string
  typeCode: string
  menuPositionCode?: string
  sortNumber?: number
  parentId?: string
  menuCode?: string
  url?: string
  linkType?: 'internal' | 'external' | 'iframe'
  sqlText?: string
  configJson?: string
  tableName?: string
  pageType?: MenuPageType
  enableCheckbox?: number
  status?: number
  isEnabled?: number
  createBy?: string
  remark?: string
  children?: Menu[]
  createTime?: string
  updateTime?: string
}

export interface CellColorRule {
  scope?: 'column' | 'row'
  field: string
  operator: 'eq' | 'ne' | 'gt' | 'ge' | 'lt' | 'le'
  valueType: 'literal' | 'field'
  value: string
  color: string
}

/**
 * 列配置接口
 */
export interface ColumnConfig {
  field: string
  inlineDefault?: string
  columnName?: string
  remark?: string
  width?: string
  useEnabledLabels?: boolean
  isReadonly?: boolean
  isPrimaryKey?: boolean
  isHidden?: boolean
  isSearchable?: boolean
  isFuzzySearchable?: boolean
  allowSearchInput?: boolean
  isAdvancedSearch?: boolean
  controlTypeCode: string
  dataSource?: string
  treeCheckStrictly?: boolean
  treeDefaultExpandAll?: boolean
  rules?: ColumnRule[]
  validationRules?: ColumnRule[] | Record<string, unknown>
  colorRules?: CellColorRule[]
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
  prefillFromSelection?: boolean
  switchFlagField?: string
  submitAsCsv?: boolean
  isPrimaryKey?: boolean
  /** 字段名（对应实体属性名） */
  field: string
  /** 数据库列名 */
  columnName?: string
  remark?: string
  /** 控件类型编码 */
  controlTypeCode?: string
  /** 数据源（SQL或JSON） */
  dataSource?: string
  /** 树形下拉是否允许选择父节点（默认仅可选叶子节点） */
  treeCheckStrictly?: boolean
  /** 树形下拉是否默认展开全部节点（默认折叠） */
  treeDefaultExpandAll?: boolean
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
  inlineEdit?: boolean
  colorType?: string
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
  procedureBatchField?: string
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
  /** 弹窗打开前置条件字段（从父页面选中行读取） */
  openConditionField?: string
  /** 弹窗打开前置条件允许值（多个值以英文逗号分隔） */
  openConditionValues?: string
  /** 不满足弹窗打开条件时的提示文案 */
  openConditionMessage?: string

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
export interface FlowConfig {
  idField: string
  labelField: string
  orderField?: string
  nextField?: string
  xField?: string
  yField?: string
  bypassField?: string
  saveButtonCode?: string
}

export interface MenuConfig {
  layout?: PageLayout
  flowConfig?: FlowConfig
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
