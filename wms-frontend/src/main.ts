import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import th from 'element-plus/es/locale/lang/th'
import en from 'element-plus/es/locale/lang/en'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import router from './router'
import App from './App.vue'
import './assets/styles/main.scss'
import './router/permission'
import i18n from './locales'

// Element Plus 语言包映射
const elementLocales: Record<string, any> = {
  'zh-CN': zhCn,
  'th-TH': th,
  'en-US': en
}

// 获取当前语言或默认中文
const currentLocale = localStorage.getItem('locale') || 'zh-CN'

const app = createApp(App)

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, {
  locale: elementLocales[currentLocale] || en
})

app.use(i18n)

app.mount('#app')