import request from '@/utils/request'

export interface Language {
  id?: number
  code: string
  name: string
  nativeName: string
  icon?: string
  isDefault?: boolean
  sortNumber?: number
  status?: number
  remark?: string
}

export const languageApi = {
  /**
   * 获取所有启用的语言列表
   */
  getEnabledLanguages: () => {
    return request.get<Language[]>('/sys/language/list')
  },

  /**
   * 获取默认语言
   */
  getDefaultLanguage: () => {
    return request.get<Language>('/sys/language/default')
  },

  /**
   * 根据代码获取语言
   */
  getLanguageByCode: (code: string) => {
    return request.get<Language>(`/sys/language/code/${code}`)
  },

  /**
   * 验证语言代码
   */
  validateLanguageCode: (code: string) => {
    return request.get<boolean>(`/sys/language/validate/${code}`)
  }
}
