/**
 * 首页配置 Pinia Store
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type {
  DashboardConfig,
  DashboardConfigQuery,
} from '../types/dashboard-config'
import { dashboardConfigApi } from '../api/dashboard-config'

export const useDashboardConfigStore = defineStore('dashboardConfig', () => {
  // 状态
  const currentConfig = ref<DashboardConfig | null>(null)
  const configList = ref<DashboardConfig[]>([])
  const total = ref(0)
  const loading = ref(false)

  // 计算属性
  const configType = computed(() => currentConfig.value?.configType)
  const backgroundImage = computed(() => currentConfig.value?.backgroundImage)
  const layoutConfig = computed(() => currentConfig.value?.layoutConfig || [])
  const chartConfigs = computed(() => currentConfig.value?.chartConfigs || [])
  const themeConfig = computed(() => currentConfig.value?.themeConfig)

  /**
   * 加载默认首页配置
   */
  const loadDefaultConfig = async () => {
    try {
      loading.value = true
      const data = await dashboardConfigApi.getDefaultConfig()
      currentConfig.value = data
      return data
    } catch (error) {
      console.error('加载默认首页配置失败:', error)
      // 返回默认配置
      currentConfig.value = {
        configName: '默认首页',
        configType: 'workbench' as any,
        isDefault: true,
        isActive: true
      }
      return currentConfig.value
    } finally {
      loading.value = false
    }
  }

  /**
   * 加载配置列表
   */
  const loadConfigList = async (query: DashboardConfigQuery = {}) => {
    try {
      loading.value = true
      const data = await dashboardConfigApi.getList(query)
      configList.value = data.list
      total.value = data.total
      return data
    } catch (error) {
      console.error('加载配置列表失败:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  /**
   * 加载指定配置
   */
  const loadConfigById = async (id: number) => {
    try {
      loading.value = true
      const data = await dashboardConfigApi.getById(id)
      currentConfig.value = data
      return data
    } catch (error) {
      console.error('加载配置失败:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  /**
   * 创建新配置
   */
  const createConfig = async (config: DashboardConfig) => {
    try {
      loading.value = true
      const data = await dashboardConfigApi.create(config)
      // 刷新列表
      await loadConfigList()
      return data
    } catch (error) {
      console.error('创建配置失败:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  /**
   * 更新配置
   */
  const updateConfig = async (id: number, config: Partial<DashboardConfig>) => {
    try {
      loading.value = true
      const data = await dashboardConfigApi.update(id, config)
      // 如果更新的是当前配置，同步更新
      if (currentConfig.value?.id === id) {
        currentConfig.value = { ...currentConfig.value, ...data }
      }
      // 刷新列表
      await loadConfigList()
      return data
    } catch (error) {
      console.error('更新配置失败:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  /**
   * 删除配置
   */
  const deleteConfig = async (id: number) => {
    try {
      loading.value = true
      await dashboardConfigApi.delete(id)
      // 如果删除的是当前配置，清空
      if (currentConfig.value?.id === id) {
        currentConfig.value = null
      }
      // 刷新列表
      await loadConfigList()
    } catch (error) {
      console.error('删除配置失败:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  /**
   * 设为默认配置
   */
  const setDefaultConfig = async (id: number) => {
    try {
      loading.value = true
      await dashboardConfigApi.setDefault(id)
      // 刷新列表
      await loadConfigList()
      await loadDefaultConfig()
    } catch (error) {
      console.error('设为默认配置失败:', error)
      throw error
    } finally {
      loading.value = false
    }
  }

  /**
   * 重置状态
   */
  const resetState = () => {
    currentConfig.value = null
    configList.value = []
    total.value = 0
    loading.value = false
  }

  return {
    // 状态
    currentConfig,
    configList,
    total,
    loading,
    // 计算属性
    configType,
    backgroundImage,
    layoutConfig,
    chartConfigs,
    themeConfig,
    // 方法
    loadDefaultConfig,
    loadConfigList,
    loadConfigById,
    createConfig,
    updateConfig,
    deleteConfig,
    setDefaultConfig,
    resetState
  }
})
