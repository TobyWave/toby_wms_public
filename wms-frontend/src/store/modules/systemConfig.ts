import { defineStore } from 'pinia'
import { ref } from 'vue'
import { configApi } from '@/modules/system/api/config'

export const useSystemConfigStore = defineStore('systemConfig', () => {
  // 系统配置数据
  const configs = ref<Record<string, string>>({})

  // 系统Logo URL
  const logoUrl = ref<string>('')

  // 系统名称
  const systemName = ref<string>('')

  // 系统简称
  const systemShortName = ref<string>('')

  /**
   * 加载公开配置
   */
  const loadPublicConfigs = async () => {
    try {
      const response = await configApi.getPublicConfigs() as any
      const data = response.data || response
      configs.value = data

      // 提取常用配置
      logoUrl.value = data['system.logo'] || ''
      systemName.value = data['system.name'] || ''
      systemShortName.value = data['system.short_name'] || ''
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

  return {
    configs,
    logoUrl,
    systemName,
    systemShortName,
    loadPublicConfigs,
    getConfig
  }
})
