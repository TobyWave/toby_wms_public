/**
 * 首页配置 API 服务
 */
import request from '@/utils/request'
import type {
  DashboardConfig,
  DashboardConfigQuery,
  DashboardConfigPageResponse,
  WmsStatsData
} from '../types/dashboard-config'

/**
 * 首页配置 API
 */
export const dashboardConfigApi = {
  /**
   * 获取默认首页配置
   */
  getDefaultConfig: () => {
    return request<DashboardConfig>({
      url: '/dashboard/config/default',
      method: 'get'
    })
  },

  /**
   * 获取首页配置列表（分页）
   */
  getList: (query: DashboardConfigQuery) => {
    return request<DashboardConfigPageResponse>({
      url: '/dashboard/config',
      method: 'get',
      params: query
    })
  },

  /**
   * 获取指定配置详情
   */
  getById: (id: number) => {
    return request<DashboardConfig>({
      url: `/dashboard/config/${id}`,
      method: 'get'
    })
  },

  /**
   * 创建新配置
   */
  create: (data: DashboardConfig) => {
    return request<DashboardConfig>({
      url: '/dashboard/config',
      method: 'post',
      data
    })
  },

  /**
   * 更新配置
   */
  update: (id: number, data: Partial<DashboardConfig>) => {
    return request<DashboardConfig>({
      url: `/dashboard/config/${id}`,
      method: 'put',
      data
    })
  },

  /**
   * 删除配置
   */
  delete: (id: number) => {
    return request<void>({
      url: `/dashboard/config/${id}`,
      method: 'delete'
    })
  },

  /**
   * 设为默认配置
   */
  setDefault: (id: number) => {
    return request<void>({
      url: `/dashboard/config/${id}/set-default`,
      method: 'post'
    })
  }
}

/**
 * WMS统计数据 API
 */
export const wmsStatsApi = {
  /**
   * 获取首页概览数据
   */
  getOverview: () => {
    return request<WmsStatsData['overview']>({
      url: '/dashboard/stats/overview',
      method: 'get'
    })
  },

  /**
   * 获取库存统计数据
   */
  getInventory: (params?: { startDate?: string; endDate?: string }) => {
    return request<WmsStatsData['inventory']>({
      url: '/dashboard/stats/inventory',
      method: 'get',
      params
    })
  },

  /**
   * 获取入库统计数据
   */
  getInbound: (params?: { startDate?: string; endDate?: string }) => {
    return request<WmsStatsData['inbound']>({
      url: '/dashboard/stats/inbound',
      method: 'get',
      params
    })
  },

  /**
   * 获取出库统计数据
   */
  getOutbound: (params?: { startDate?: string; endDate?: string }) => {
    return request<WmsStatsData['outbound']>({
      url: '/dashboard/stats/outbound',
      method: 'get',
      params
    })
  },

  /**
   * 获取库位利用率
   */
  getLocationUsage: () => {
    return request<Array<{ location: string; usage: number }>>({
      url: '/dashboard/stats/location-usage',
      method: 'get'
    })
  },

  /**
   * 获取订单完成率
   */
  getOrderCompletion: (params?: { startDate?: string; endDate?: string }) => {
    return request<{
      totalOrders: number
      completedOrders: number
      completionRate: number
    }>({
      url: '/dashboard/stats/order-completion',
      method: 'get',
      params
    })
  },

  /**
   * 获取作业效率统计
   */
  getOperationEfficiency: (params?: { startDate?: string; endDate?: string }) => {
    return request<{
      avgInboundTime: number
      avgOutboundTime: number
      totalOperations: number
      efficiency: number
    }>({
      url: '/dashboard/stats/operation-efficiency',
      method: 'get',
      params
    })
  }
}

/**
 * 文件上传 API
 */
export const uploadApi = {
  /**
   * 上传背景图片
   */
  uploadBackground: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return request<{ url: string }>({
      url: '/file/upload',
      method: 'post',
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  }
}
