import { createI18n } from 'vue-i18n'
import zhCN from './zh-CN'
import enUS from './en-US'
import thTH from './th-TH'

const i18n = createI18n({
  legacy: false,
  locale: globalThis.localStorage?.getItem('locale') || 'zh-CN',
  fallbackLocale: 'en-US',
  messages: {
    'zh-CN': zhCN,
    'en-US': enUS,
    'th-TH': thTH
  }
})

export default i18n

// 导出 useI18n hook 供组件使用
export { useI18n } from 'vue-i18n'
