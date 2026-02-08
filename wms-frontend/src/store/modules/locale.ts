import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import i18n from '@/locales'
import request from '@/utils/request'

export type Locale = string

export interface Language {
  code: string
  name: string
  nativeName: string
  icon?: string
  isDefault?: boolean
}

export const useLocaleStore = defineStore('locale', () => {
  // 从 localStorage 读取，或使用空值（稍后从后端加载默认语言）
  const locale = ref<Locale>((localStorage.getItem('locale') as Locale) || '')

  // 可用语言列表（从后端获取）
  const availableLanguages = ref<Language[]>([])

  // 当前语言信息
  const currentLanguage = computed(() => {
    return availableLanguages.value.find(lang => lang.code === locale.value) || availableLanguages.value[0]
  })

  /**
   * 设置语言
   */
  const setLocale = (newLocale: Locale) => {
    // 验证语言是否可用
    const isValid = availableLanguages.value.some(lang => lang.code === newLocale)
    if (!isValid) {
      return
    }

    locale.value = newLocale
    localStorage.setItem('locale', newLocale)

    // 更新 vue-i18n
    if (i18n.global.locale) {
      i18n.global.locale.value = newLocale as any
    }

    // 动态加载语言包（如果需要）
    loadLocaleMessages(newLocale)
  }

  /**
   * 动态加载语言包
   */
  const loadLocaleMessages = async (lang: Locale) => {
    try {
      // 如果语言包不存在，可以动态加载
      const messages = await import(`@/locales/${lang}.ts`)
      i18n.global.setLocaleMessage(lang, messages.default)
    } catch (error) {
      // Ignore locale message load errors
    }
  }

  /**
   * 从后端加载可用语言列表和默认语言
   */
  const loadAvailableLanguages = async () => {
    try {
      const response = await request.get('/sys/language/list') as any

      if (response && Array.isArray(response) && response.length > 0) {
        // 有后端数据，使用后端数据
        availableLanguages.value = response.map((item: any) => ({
          code: item.code,
          name: item.name,
          nativeName: item.nativeName,
          icon: item.icon,
          isDefault: item.isDefault
        }))

        // 如果当前语言为空，或者当前语言不在可用列表中，使用默认语言
        const defaultLang = availableLanguages.value.find(lang => lang.isDefault)
        const currentLangExists = availableLanguages.value.find(lang => lang.code === locale.value)

        if (!locale.value || !currentLangExists) {
          if (defaultLang) {
            setLocale(defaultLang.code)
          } else if (availableLanguages.value.length > 0) {
            // 如果没有设置默认语言，使用第一个可用语言
            setLocale(availableLanguages.value[0].code)
          }
        }
      } else {
        // 后端没有数据，使用默认中文
        availableLanguages.value = [
          {
            code: 'zh-CN',
            name: '简体中文',
            nativeName: '简体中文',
            icon: '🇨🇳',
            isDefault: true
          }
        ]
        if (!locale.value) {
          setLocale('zh-CN')
        }
      }
    } catch (error) {
      // 失败时使用默认的中文
      availableLanguages.value = [
        {
          code: 'zh-CN',
          name: '简体中文',
          nativeName: '简体中文',
          icon: '🇨🇳',
          isDefault: true
        }
      ]
      if (!locale.value) {
        setLocale('zh-CN')
      }
    }
  }

  /**
   * 获取多语言文本（支持动态 i18n_json）
   * 支持多种格式：
   * - i18nConfig[locale]
   * - i18nConfig.label[locale]
   * - i18nConfig.placeholder[locale]
   */
  const getI18nText = (i18nConfig: any, fallback?: string): string => {
    if (!i18nConfig) return fallback || ''

    // 支持 i18nConfig[locale] 格式（直接的多语言文本）
    if (i18nConfig[locale.value]) {
      return i18nConfig[locale.value]
    }

    // 支持 i18nConfig.label[locale] 格式（带label的多语言对象）
    if (i18nConfig.label && i18nConfig.label[locale.value]) {
      return i18nConfig.label[locale.value]
    }

    // Fallback: 依次尝试中文、英文
    if (i18nConfig['zh-CN']) return i18nConfig['zh-CN']
    if (i18nConfig['en-US']) return i18nConfig['en-US']
    if (i18nConfig.label?.['zh-CN']) return i18nConfig.label['zh-CN']
    if (i18nConfig.label?.['en-US']) return i18nConfig.label['en-US']

    return fallback || ''
  }

  return {
    locale,
    availableLanguages,
    currentLanguage,
    setLocale,
    loadAvailableLanguages,
    getI18nText,
    loadLocaleMessages
  }
})
