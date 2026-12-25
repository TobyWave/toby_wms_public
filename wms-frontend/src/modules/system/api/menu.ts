import request from '@/utils/request'
import type {
  Menu,
  ColumnConfig,
  MenuConfig
} from '../types/menuConfig'
import type {
  DocumentChange,
  MenuQueryParams,
  MenuCreateParams,
  MenuUpdateParams,
  MenuArchive,
  MenuRollbackParams,
  MenuExportData,
  MenuImportRequest,
  MenuImportResponse,
  DataExportRequest,
  DataExportResponse,
  LargeDataExportRequest,
  PageResult,
  DynamicQueryParams,
  TreeDataRequest,
  TreeDataResponse,
  DataSourceItem
} from '../types/menuRequests'

export type * from '../types/menuConfig'
export type * from '../types/menuRequests'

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
   * 菜单管理按需获取完整编辑数据。传入 revision 时由服务端校验版本。
   */
  getManagementEditor: (id: string, cachedRevision?: string) => {
    return request.post<Menu, Menu>('/sys/menu/editor', { menuId: id, cachedRevision })
  },

  /**
   * 根据ID获取菜单配置
   */
  getMenuConfig: (id: string) => {
    return request.post<MenuConfig, MenuConfig>('/sys/menu/config', { menuId: id })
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
   * 拖拽调整菜单树父级与同级排序
   */
  reorderMenuTree: (data: { menuId: string; targetParentId: string; orderedSiblingIds: string[] }) => {
    return request.post('/sys/menu/reorder', data)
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
  saveDocument: (menuId: string, header: DocumentChange, changes: DocumentChange[]) =>
    request.post<string, string>('/sys/menu/document/save', { menuId, header, changes }),

  updateDetailBatch: (rows: DynamicQueryParams[]) =>
    request.post<number, number>('/sys/menu/detail/batch-update', rows),

  reportButton(menuId: string | undefined, buttonCode: string, detailTableIndex?: number, parentButtonCode?: string) {
    if (!menuId || !buttonCode) return
    void request.post('/sys/menu/button-event', { menuId, buttonCode, detailTableIndex, parentButtonCode })
      .catch(error => console.warn('按钮事件记录失败', error))
  },

  queryDynamicData: (data: DynamicQueryParams) => {
    type Page = PageResult<Record<string, any>>
    return request.post<Page, Page>('/sys/menu/query', data)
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
  saveI18nConfig: (menuId: string, i18nConfig: Record<string, any>, revision?: string) => {
    return request.post<string, string>('/sys/menu/i18n', { menuId, i18nConfig, revision })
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
    return request.post<Blob, Blob>('/sys/menu/export-large-data', data, {
      timeout: 180000,
      responseType: 'blob'
    })
  },

  /**
   * 运行时按列配置读取 SQL 数据源（兼容 SQL: 前缀与原始 SELECT）
   */
  queryDataSource: (data: {
    menuId: string
    columnField: string
    buttonCode?: string
    detailTableIndex?: number
    parentButtonCode?: string
    parentData?: Record<string, any>
  }) => {
    return request.post<DataSourceItem[]>('/sys/menu/data-source/query', data)
  },

  /**
   * 通用 Excel 导入：下载模板
   */
  downloadImportTemplate: (data: {
    menuId: string
    buttonCode: string
    parentButtonCode?: string
    detailTableIndex?: number
    parentData?: Record<string, any>
  }) => {
    return request.post<Blob, Blob>('/sys/menu/data-import/template', data, { responseType: 'blob' })
  },

  /**
   * 通用 Excel 导入：预校验
   */
  previewDataImport: (data: {
    menuId: string
    buttonCode: string
    parentButtonCode?: string
    detailTableIndex?: number
    parentData?: Record<string, any>
    file: File
  }) => {
    const form = new FormData()
    form.append('menuId', data.menuId)
    form.append('buttonCode', data.buttonCode)
    if (data.parentButtonCode) form.append('parentButtonCode', data.parentButtonCode)
    if (data.detailTableIndex != null) form.append('detailTableIndex', String(data.detailTableIndex))
    if (data.parentData) form.append('parentData', JSON.stringify(data.parentData))
    form.append('file', data.file)
    return request.post<any, any>('/sys/menu/data-import/preview', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  /**
   * 通用 Excel 导入：执行落库
   */
  executeDataImport: (data: {
    menuId: string
    buttonCode: string
    parentButtonCode?: string
    detailTableIndex?: number
    parentData?: Record<string, any>
    skipInvalid?: boolean
    file: File
  }) => {
    const form = new FormData()
    form.append('menuId', data.menuId)
    form.append('buttonCode', data.buttonCode)
    if (data.parentButtonCode) form.append('parentButtonCode', data.parentButtonCode)
    if (data.detailTableIndex != null) form.append('detailTableIndex', String(data.detailTableIndex))
    if (data.parentData) form.append('parentData', JSON.stringify(data.parentData))
    form.append('skipInvalid', String(Boolean(data.skipInvalid)))
    form.append('file', data.file)
    return request.post<any, any>('/sys/menu/data-import/execute', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  /**
   * 设计预览。当前配置台不调用。
   */
  previewDataSource: (sql: string) => {
    return request.post<DataSourceItem[]>('/sys/menu/data-source/query', { sql, preview: true })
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
 * 菜单位置映射
 */
export const MENU_POSITION_MAP = {
  MenuPosition_Top: '顶部菜单',
  MenuPosition_Sidebar: '侧边栏菜单'
}
