<template>
  <el-config-provider :locale="elementLocale">
    <router-view />
  </el-config-provider>
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import th from 'element-plus/es/locale/lang/th'
import en from 'element-plus/es/locale/lang/en'
import { applyFaviconLink } from '@/utils/faviconLink'
import { systemImageUrl, useSystemConfigStore } from '@/store/modules/systemConfig'
import { useUserStore } from '@/store/modules/user'

const { locale } = useI18n()
const elementLocale = computed(() => ({ 'zh-CN': zhCn, 'th-TH': th, 'en-US': en }[locale.value] ?? en))
const userStore = useUserStore()
const systemConfigStore = useSystemConfigStore()
let iconVersion = 0

const syncIcon = () => {
  const ticket = ++iconVersion
  void applyFaviconLink(ticket, () => iconVersion, () => ({
    isLogin: userStore.isLogin,
    path: systemImageUrl(systemConfigStore.faviconUrl),
    title: systemConfigStore.browserTitle || 'Toby 低代码平台'
  }))
}

watch(() => [userStore.isLogin, systemConfigStore.faviconUrl, systemConfigStore.browserTitle], syncIcon, { immediate: true })
</script>

<style scoped>
</style>
