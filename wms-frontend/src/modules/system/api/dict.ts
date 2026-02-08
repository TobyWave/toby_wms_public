import request from '@/utils/request'

/**
 * 分页结果
 */
export interface IPage<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

/**
 * 数据字典类型响应
 */
export interface DictType {
  id: string
  dictCode: string
  dictName: string
  description?: string
  status: number
  sortNumber: number
  createTime: string
  updateTime?: string
  items?: DictItem[]
}

/**
 * 数据字典项响应
 */
export interface DictItem {
  id: string
  dictTypeId: string
  itemCode: string
  itemName: string
  itemValue: string
  description?: string
  status: number
  sortNumber: number
  createTime: string
  updateTime?: string
}

/**
 * 创建字典类型请求
 */
export interface DictTypeCreateRequest {
  dictCode: string
  dictName: string
  description?: string
  status?: number
  sortNumber?: number
}

/**
 * 更新字典类型请求
 */
export interface DictTypeUpdateRequest {
  id: string
  dictCode?: string
  dictName?: string
  description?: string
  status?: number
  sortNumber?: number
}

/**
 * 创建字典项请求
 */
export interface DictItemCreateRequest {
  dictTypeId: string
  itemCode: string
  itemName: string
  itemValue: string
  description?: string
  status?: number
  sortNumber?: number
}

/**
 * 更新字典项请求
 */
export interface DictItemUpdateRequest {
  id: string
  itemCode?: string
  itemName?: string
  itemValue?: string
  description?: string
  status?: number
  sortNumber?: number
}

/**
 * 数据字典API
 */
export const dictApi = {
  // ==================== 字典类型管理 ====================

  /**
   * 分页查询字典类型
   */
  getDictTypePage: (params: {
    pageNum: number
    pageSize: number
    dictCode?: string
    dictName?: string
  }) =>
    request.get<IPage<DictType>>('/sys/dict/type/page', { params }),

  /**
   * 获取所有字典类型
   */
  getAllDictTypes: () =>
    request.get<DictType[]>('/sys/dict/type/all'),

  /**
   * 根据ID获取字典类型
   */
  getDictTypeById: (id: string) =>
    request.post<DictType>('/sys/dict/type/get-by-id', { dictId: id }),

  /**
   * 根据编码获取字典类型
   */
  getDictTypeByCode: (dictCode: string) =>
    request.get<DictType>(`/sys/dict/type/code/${dictCode}`),

  /**
   * 创建字典类型
   */
  createDictType: (data: DictTypeCreateRequest) =>
    request.post<DictType>('/sys/dict/type', data),

  /**
   * 更新字典类型
   */
  updateDictType: (data: DictTypeUpdateRequest) =>
    request.put<DictType>('/sys/dict/type', data),

  /**
   * 删除字典类型
   */
  deleteDictType: (id: string) =>
    request.post<void>('/sys/dict/type/delete', { dictId: id }),

  // ==================== 字典项管理 ====================

  /**
   * 分页查询字典项
   */
  getDictItemPage: (params: {
    pageNum: number
    pageSize: number
    dictTypeId?: string
    itemCode?: string
    itemName?: string
  }) =>
    request.post<IPage<DictItem>>('/sys/dict/item/page', params),

  /**
   * 根据字典类型ID获取字典项列表
   */
  getDictItemsByTypeId: (dictTypeId: string) =>
    request.post<DictItem[]>('/sys/dict/item/type', { dictId: dictTypeId }),

  /**
   * 根据字典类型编码获取字典项列表
   */
  getDictItemsByTypeCode: (dictCode: string) =>
    request.get<DictItem[]>(`/sys/dict/item/code/${encodeURIComponent(dictCode)}`),

  /**
   * 获取字典项的键值对映射
   */
  getDictItemMap: (dictCode: string) =>
    request.get<Record<string, string>>(`/sys/dict/item/map/${encodeURIComponent(dictCode)}`),

  /**
   * 创建字典项
   */
  createDictItem: (data: DictItemCreateRequest) =>
    request.post<DictItem>('/sys/dict/item', data),

  /**
   * 更新字典项
   */
  updateDictItem: (data: DictItemUpdateRequest) =>
    request.put<DictItem>('/sys/dict/item', data),

  /**
   * 删除字典项
   */
  deleteDictItem: (id: string) =>
    request.post<void>('/sys/dict/item/delete', { dictId: id })
}
