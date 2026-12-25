import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { configApi } from '@/modules/system/api/config'
import { isProtectedUploadPath, setUploadUrlPrefix } from '@/utils/authedMedia'

// 迁移后仍指向上传目录的图片缺失或不可读，保留表单原值供下次启动重试。
export function systemImageUrl(value?: string): string {
  return value && !isProtectedUploadPath(value) && !value.startsWith('/uploads/') ? value : ''
}

export const LOGO_BACKGROUND_KEY = 'system.logo.white_background'
export const NOTIFICATION_POPUP_KEY = 'system.notification.popup_enabled'

export const useSystemConfigStore = defineStore('systemConfig', () => {
  // 系统配置数据
  const configs = ref<Record<string, string>>({})

  // 系统Logo URL
  const logoUrl = ref<string>('')

  // 系统名称
  const systemName = ref<string>('')

  // 系统简称
  const systemShortName = ref<string>('')

  const faviconUrl = ref('')
  const browserTitle = ref('Toby 低代码平台')

  /**
   * 加载公开配置
   */
  const loadPublicConfigs = async () => {
    try {
      const response = await configApi.getPublicConfigs() as any
      const data = response.data || response
      configs.value = data
      setUploadUrlPrefix(data.uploadUrlPrefix)

      // 提取常用配置
      logoUrl.value = data['system.logo'] || ''
      systemName.value = data['system.name'] || ''
      systemShortName.value = data['system.short_name'] || ''
      faviconUrl.value = data['system.favicon'] || ''
      browserTitle.value = data['system.browser_title'] || browserTitle.value
    } catch (error) {
      console.error('加载系统配置失败:', error)
    }
  }

  /**
   * 获取配置值
   */
  const getConfig = (key: string): string => {
    return configs.value[key] || ''
  }

  const setFavicon = (value: string) => {
    faviconUrl.value = value || ''
  }

  const setBrowserTitle = (value: string) => {
    browserTitle.value = value || ''
  }

  return {
    configs,
    logoUrl,
    logoWhiteBackground: computed(() => configs.value[LOGO_BACKGROUND_KEY] !== '0'),
    notificationPopupEnabled: computed(() => configs.value[NOTIFICATION_POPUP_KEY] === '1'),
    systemName,
    systemShortName,
    faviconUrl,
    browserTitle,
    loadPublicConfigs,
    getConfig,
    setFavicon,
    setBrowserTitle
  }
})
