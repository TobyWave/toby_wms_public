<template>
  <router-view />
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { configApi } from '@/modules/system/api/config'
import { setBrowserConfig } from '@/utils/browserConfig'

/**
 * 初始化浏览器配置
 * 从服务器加载浏览器图标和标题配置并应用
 */
const initBrowserConfig = async () => {
  try {
    // 获取公开配置（不需要登录）
    const response = await configApi.getPublicConfigs() as any
    const configs = response.data || response

    const favicon = configs['system.favicon']
    const browserTitle = configs['system.browser_title']

    // 应用浏览器配置
    setBrowserConfig(favicon, browserTitle)
  } catch (error) {
    console.error('[App] 初始化浏览器配置失败:', error)
    // 使用默认配置
    setBrowserConfig(undefined, '智能仓储管理系统')
  }
}

onMounted(() => {
  initBrowserConfig()
})
</script>

<style scoped>
</style>