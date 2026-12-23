import request from '@/utils/request'
import { uploadGeneralFile } from '@/api/upload'

/**
 * 系统配置接口
 */
export interface SysConfig {
  id: number
  configKey: string
  configValue: string
  configType: string
  configName: string
  configGroup: string
  description?: string
  isPublic: number
  sortNumber: number
  status: number
}

/**
 * 系统配置更新请求
 */
export interface SysConfigUpdateRequest {
  id: number
  configValue: string
}

/**
 * 系统配置API
 */
export const configApi = {
  /**
   * 获取所有配置
   */
  getAllConfigs: () =>
    request.get<SysConfig[]>('/sys/config/all'),

  /**
   * 获取公开配置（不需要权限）
   */
  getPublicConfigs: () =>
    request.get<Record<string, string>>('/sys/config/public'),

  /**
   * 根据配置键获取配置
   */
  getConfigByKey: (configKey: string) =>
    request.get<SysConfig>(`/sys/config/key/${configKey}`),

  /**
   * 更新配置
   */
  updateConfig: (data: SysConfigUpdateRequest) =>
    request.put<SysConfig>('/sys/config/update', data),

  /**
   * 同一事务批量更新配置
   */
  updateConfigs: (data: { items: SysConfigUpdateRequest[] }) =>
    request.put<SysConfig[]>('/sys/config/update-batch', data),

  /**
   * 上传系统Logo
   */
  uploadLogo: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return request.post<{
      url: string
      filename: string
      size: number
    }>('/file/system-logo', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
  },

  /**
   * 上传浏览器图标（favicon）- 使用通用文件上传接口，支持 ICO 格式
   */
  uploadFavicon: (file: File) => {
    return uploadGeneralFile(file, 'favicon')
  }
}
