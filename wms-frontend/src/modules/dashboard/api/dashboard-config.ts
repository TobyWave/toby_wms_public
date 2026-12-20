/**
 * 首页配置 API 服务
 */
import { DashboardConfigType } from '../types/dashboard-config'
import service from '@/utils/request'
import type { AxiosRequestConfig } from 'axios'
import type {
  DashboardConfig,
  DashboardConfigQuery,
  DashboardConfigPageResponse,
} from '../types/dashboard-config'

// 响应拦截器已解包业务数据。
const request = <T>(config: AxiosRequestConfig) => service<T, T>(config)

/**
 * 首页配置 API
 */
// 沿用旧库的 blank 枚举，在主题 JSON 内区分工作台和显式空白页。
function parseConfig(value: any) {
  if (typeof value !== 'string') return value
  try { return JSON.parse(value) } catch { return undefined }
}

export function decodeConfig(raw: any): DashboardConfig {
  const themeConfig = parseConfig(raw.themeConfig)
  const workbench = raw.configType === 'blank' && (themeConfig?.homeMode === 'workbench' ||
    (!themeConfig?.homeMode && raw.configName === '默认首页'))
  return {
    ...raw,
    configType: workbench ? DashboardConfigType.WORKBENCH : raw.configType,
    themeConfig,
    layoutConfig: parseConfig(raw.layoutConfig),
    chartConfigs: parseConfig(raw.chartConfig ?? raw.chartConfigs),
    isActive: Boolean(Number(raw.isActive)),
    isDefault: Boolean(Number(raw.isDefault))
  }
}

export function encodeConfig(data: Partial<DashboardConfig>) {
  // 只提交 DashboardConfigRequest 接收的字段，更新时 ID 由 URL 提供。
  return {
    configName: data.configName,
    backgroundImage: data.backgroundImage,
    configType: data.configType === 'workbench' ? 'blank' : data.configType,
    isActive: Number(data.isActive),
    themeConfig: JSON.stringify({ ...data.themeConfig, homeMode: data.configType }),
    layoutConfig: JSON.stringify(data.layoutConfig),
    chartConfig: JSON.stringify(data.chartConfigs)
  }
}

export const dashboardConfigApi = {
  /**
   * 获取默认首页配置
   */
  getDefaultConfig: () => {
    return request<DashboardConfig>({
      url: '/dashboard/config/default',
      method: 'get'
    }).then(raw => raw && decodeConfig(raw))
  },

  /**
   * 获取首页配置列表（分页）
   */
  getList: (query: DashboardConfigQuery) => {
    return request<DashboardConfigPageResponse>({
      url: '/dashboard/config',
      method: 'get',
      params: query
    }).then(page => ({ ...page, list: page.list.map(decodeConfig) }))
  },

  /**
   * 获取指定配置详情
   */
  getById: (id: number) => {
    return request<DashboardConfig>({
      url: `/dashboard/config/${id}`,
      method: 'get'
    }).then(decodeConfig)
  },

  /**
   * 创建新配置
   */
  create: (data: DashboardConfig) => {
    return request<DashboardConfig>({
      url: '/dashboard/config',
      method: 'post',
      data: encodeConfig(data)
    }).then(decodeConfig)
  },

  /**
   * 更新配置
   */
  update: (id: number, data: Partial<DashboardConfig>) => {
    return request<DashboardConfig>({
      url: `/dashboard/config/${id}`,
      method: 'put',
      data: encodeConfig(data)
    }).then(decodeConfig)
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
