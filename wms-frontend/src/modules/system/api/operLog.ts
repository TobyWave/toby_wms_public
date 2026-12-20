import request from '@/utils/request'

/**
 * 操作日志接口
 */

export interface OperLog {
  id?: number
  module?: string
  operationName?: string
  operationTarget?: string
  beforeData?: string
  afterData?: string
  businessType?: string
  method?: string
  requestMethod?: string
  operUrl?: string
  operIp?: string
  operLocation?: string
  operParam?: string
  jsonResult?: string
  status?: number
  errorMsg?: string
  costTime?: number
  operTime?: string
  operUserId?: number
  operUsername?: string
}

export const operLogApi = {
  /**
   * 分页查询操作日志
   */
  getLogPage: (params: any) => {
    return request.get('/api/system/oper-log/page', { params })
  },

  /**
   * 获取日志详情
   */
  getLogById: (id: number) => {
    return request.get(`/api/system/oper-log/${id}`)
  },

  /**
   * 删除日志
   */
  deleteLog: (id: number) => {
    return request.delete(`/api/system/oper-log/${id}`)
  },

  /**
   * 批量删除
   */
  deleteBatch: (ids: number[]) => {
    return request.delete('/api/system/oper-log/batch', { data: ids })
  },

  /**
   * 清理过期日志
   */
  cleanExpiredLogs: (monthsAgo: number) => {
    return request.delete(`/api/system/oper-log/clean/${monthsAgo}`)
  }
}
