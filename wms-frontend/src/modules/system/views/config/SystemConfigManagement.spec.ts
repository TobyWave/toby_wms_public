import { createSSRApp, defineComponent, h } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { beforeEach, expect, it, vi } from 'vitest'

const api = vi.hoisted(() => ({
  getAllConfigs: vi.fn(),
  updateConfig: vi.fn()
}))

const store = vi.hoisted(() => ({
  configs: {} as Record<string, string>,
  logoUrl: '',
  setFavicon: vi.fn(),
  setBrowserTitle: vi.fn()
}))

vi.mock('@/modules/system/api/config', () => ({ configApi: api }))
vi.mock('@/store/modules/systemConfig', () => ({
  LOGO_BACKGROUND_KEY: 'system.logo.white_background',
  NOTIFICATION_POPUP_KEY: 'system.notification.popup_enabled',
  systemImageUrl: (value: string) => value,
  useSystemConfigStore: () => store
}))
vi.mock('@/store/modules/user', () => ({
  useUserStore: () => ({ username: 'admin', nickname: '管理员' })
}))
vi.mock('element-plus', () => ({ ElMessage: { success: vi.fn(), warning: vi.fn(), error: vi.fn() } }))
vi.mock('@/utils/authedMedia', () => ({ useAuthedSrc: (value: unknown) => value }))
vi.mock('@/utils/browserConfig', () => ({ DEFAULT_ICON: '/icon.png', DEFAULT_LOGO: '/logo.png' }))
vi.mock('@/utils/requestError', () => ({ showFailure: vi.fn() }))

import SystemConfigManagement from './SystemConfigManagement.vue'

interface FormSetup {
  notificationPopupEnabled: { value: boolean }
  hasNotificationPopupConfig: { value: boolean }
  watermarkForm: { enabled: boolean; text: string; image: string; useImage: boolean }
  loadConfigs: () => Promise<void>
  handleSave: () => Promise<void>
}

async function createForm(rows: Array<Record<string, unknown>>): Promise<FormSetup> {
  api.getAllConfigs.mockResolvedValue({ data: rows })
  let setupState: FormSetup | undefined
  const host = defineComponent({
    setup() {
      const setup = SystemConfigManagement.setup as (props: Record<string, never>, ctx: Record<string, unknown>) => FormSetup
      setupState = setup({}, { attrs: {}, slots: {}, emit: () => {}, expose: () => {} })
      return () => h('div')
    }
  })
  await renderToString(createSSRApp(host))
  await setupState!.loadConfigs()
  return setupState!
}

beforeEach(() => {
  vi.clearAllMocks()
  store.configs = {}
  store.logoUrl = ''
  const storage = new Map<string, string>()
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => storage.get(key) ?? null,
    setItem: (key: string, value: string) => storage.set(key, value)
  })
})

it('支持加载并保存右下角通知弹窗与水印配置', async () => {
  const form = await createForm([
    { id: 1, configKey: 'system.logo.white_background', configValue: '1' },
    { id: 2, configKey: 'system.watermark.enabled', configValue: '0' },
    { id: 3, configKey: 'system.watermark.text', configValue: 'Toby 低代码平台' },
    { id: 4, configKey: 'system.notification.popup_enabled', configValue: '0' }
  ])
  expect(form.hasNotificationPopupConfig.value).toBe(true)
  expect(form.notificationPopupEnabled.value).toBe(false)

  form.notificationPopupEnabled.value = true
  form.watermarkForm.enabled = true
  form.watermarkForm.text = 'Toby Demo'
  await form.handleSave()

  expect(api.updateConfig).toHaveBeenCalledWith({ id: 4, configValue: '1' })
  expect(api.updateConfig).toHaveBeenCalledWith({ id: 2, configValue: '1' })
  expect(api.updateConfig).toHaveBeenCalledWith({ id: 3, configValue: 'Toby Demo' })
  expect(store.configs['system.notification.popup_enabled']).toBe('1')
  expect(store.configs['system.watermark.enabled']).toBe('1')
  expect(store.configs['system.watermark.text']).toBe('Toby Demo')
})

it('未执行通知弹窗迁移时默认关闭且不提交该配置', async () => {
  const form = await createForm([
    { id: 1, configKey: 'system.logo.white_background', configValue: '1' }
  ])
  expect(form.hasNotificationPopupConfig.value).toBe(false)
  expect(form.notificationPopupEnabled.value).toBe(false)

  await form.handleSave()
  expect(api.updateConfig).toHaveBeenCalledTimes(1)
  expect(api.updateConfig).toHaveBeenCalledWith({ id: 1, configValue: '1' })
})
