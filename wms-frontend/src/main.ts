import { createApp, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/modules/user'
import { useSystemConfigStore } from '@/store/modules/systemConfig'
import { idleMinutes, IDLE_MINUTES, monitorIdle } from '@/modules/auth/idleLogout'
import { sysText } from '@/locales/systemText'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/base.css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import 'element-plus/es/components/loading/style/css'
import 'element-plus/es/components/notification/style/css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import router from './router'
import App from './App.vue'
import { installFrontendErrors } from './utils/frontendErrors'
import { applyTheme, readStoredTheme } from './store/modules/theme'
import './assets/styles/main.scss'
import './router/permission'
import i18n from './locales'

applyTheme(readStoredTheme())
const app = createApp(App)

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(createPinia())
app.use(i18n)

async function start() {
  const user = useUserStore()
  installFrontendErrors(app, () => user.token, () => router.currentRoute.value.path)
  const config = useSystemConfigStore()
  const loading = config.loadPublicConfigs()
  // 恢复会话前先确认超时时间，避免刷新后短暂显示已过期的业务页面。
  if (user.token) await loading
  window.addEventListener('storage', event => {
    if (event.key === IDLE_MINUTES && event.newValue) config.configs[IDLE_MINUTES] = event.newValue
  })
  watch([() => user.token, () => idleMinutes(config.getConfig(IDLE_MINUTES))], ([token, minutes], _, cleanup) => {
    if (!token) return
    const generation = user.authGeneration
    cleanup(monitorIdle(token, minutes, () => {
      if (!user.discardSessionIfCurrent(generation, token)) return
      ElMessage.warning(sysText('登录已结束，请重新登录'))
      if (router.currentRoute.value.matched.length) void router.replace('/login')
    }))
  }, { immediate: true })
  app.use(router)
  app.mount('#app')
}

void start()
