import request from '@/utils/request'

/**
 * 接口日志接口
 */

export interface ApiLog {
  id?: number
  apiName?: string
  apiPath?: string
  requestMethod?: string
  requestIp?: string
  requestBrowser?: string
  requestOs?: string
  requestParam?: string
  responseResult?: string
  status?: number
  httpCode?: number
  costTime?: number
  userId?: number
  username?: string
  requestTime?: string
}

export const apiLogApi = {
  /**
   * 分页查询接口日志
   */
  getLogPage: (params: any) => {
    return request.get('/api/system/api-log/page', { params })
  },

  /**
   * 获取日志详情
   */
  getLogById: (id: number) => {
    return request.get(`/api/system/api-log/${id}`)
  },

  /**
   * 删除日志
   */
  deleteLog: (id: number) => {
    return request.delete(`/api/system/api-log/${id}`)
  },

  /**
   * 批量删除
   */
  deleteBatch: (ids: number[]) => {
    return request.delete('/api/system/api-log/batch', { data: ids })
  },

  /**
   * 清理过期日志
   */
  cleanExpiredLogs: (monthsAgo: number) => {
    return request.delete(`/api/system/api-log/clean/${monthsAgo}`)
  }
}
