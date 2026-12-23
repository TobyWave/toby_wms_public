import { createSSRApp, defineComponent, h } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import ModelManagement from './ModelManagement.vue'
import type { AgentAdminState } from './modelAdmin'

vi.mock('@/utils/request', () => ({
  default: { get: vi.fn(), put: vi.fn(), post: vi.fn() }
}))
vi.mock('element-plus', () => ({ ElMessage: { success: vi.fn(), warning: vi.fn(), error: vi.fn(), info: vi.fn() } }))
vi.mock('vue', async original => ({
  ...await original<typeof import('vue')>(),
  onMounted: vi.fn(),
  onBeforeUnmount: vi.fn(),
  useSSRContext: () => ({ modules: new Set() })
}))

const designer: AgentAdminState = {
  enabled: true, kind: 'cloud', url: 'https://model.example/v1/chat/completions', model: 'cloud-model',
  users: ['alice'], roles: ['admin'], hasKey: true, revision: 'r1', source: 'file'
}
const copilot: AgentAdminState = {
  enabled: false, kind: 'local', url: 'http://127.0.0.1:8000/v1/chat/completions', model: 'local-model',
  users: ['bob'], roles: [], hasKey: false, revision: 'c1', source: 'env'
}

beforeEach(() => {
  vi.mocked(request.get).mockReset()
  vi.mocked(request.put).mockReset()
  vi.mocked(request.post).mockReset()
  vi.stubGlobal('location', { protocol: 'https:', hostname: 'demo.example' })
})

afterEach(() => {
  vi.unstubAllGlobals()
})

function openPage() {
  return (ModelManagement as any).setup({}, { expose: vi.fn() })
}

it('渲染配置助手和业务副驾驶两个页签', async () => {
  const app = createSSRApp({ render: () => h(ModelManagement) })
  app.directive('loading', {})
  for (const name of ['ElCard', 'ElTabs', 'ElTabPane', 'ElAlert', 'ElForm', 'ElFormItem', 'ElSwitch',
    'ElRadioGroup', 'ElRadioButton', 'ElInput', 'ElSelect', 'ElOption', 'ElButton', 'ElCheckbox', 'ElTag']) {
    app.component(name, defineComponent({
      setup: (_, { slots }) => () => h('div', [slots.header?.(), slots.default?.(), slots.title?.()])
    }))
  }
  const html = await renderToString(app)
  expect(html).toContain('AI 模型管理')
  expect(html).toContain('配置助手')
  expect(html).toContain('业务副驾驶')
})

it('切换页签保留各自未保存编辑', async () => {
  vi.mocked(request.get).mockImplementation(async (url: string) => url.endsWith('/designer') ? designer : copilot)
  const page = openPage()
  await page.session.loadAll()
  page.session.patch('designer', { editingKey: true, model: 'designer-edit', key: 'secret-a' })
  page.switchMode('copilot')
  page.session.patch('copilot', { model: 'copilot-edit' })
  page.switchMode('designer')
  expect(page.session.tab('designer').model).toBe('designer-edit')
  expect(page.session.tab('designer').key).toBe('secret-a')
  expect(page.session.tab('copilot').model).toBe('copilot-edit')
})

it('未点击更换密钥时，拉取、测试和保存都忽略自动填充', async () => {
  vi.mocked(request.get).mockResolvedValue(designer)
  vi.mocked(request.post).mockResolvedValueOnce(['demo']).mockResolvedValueOnce('OK')
  vi.mocked(request.put).mockResolvedValue(designer)
  const page = openPage()
  await page.session.load('designer')
  const tab = page.session.tab('designer')
  expect(tab.editingKey).toBe(false)
  tab.key = 'autofill'
  await page.session.fetchModels('designer')
  await page.session.test('designer')
  await page.session.save('designer')
  expect(request.post).toHaveBeenCalledTimes(2)
  for (const [, body] of [...vi.mocked(request.post).mock.calls, ...vi.mocked(request.put).mock.calls]) {
    expect(body).toMatchObject({ key: '', clearKey: false })
  }
})

it('加载失败后保存按钮保持不可用', async () => {
  vi.mocked(request.get).mockRejectedValue(new Error('后端不可用'))
  const page = openPage()
  await page.session.load('designer')
  expect(page.session.tab('designer').loadError).toBe('后端不可用')
  expect(page.session.canSave('designer')).toBe(false)
  await page.save()
  expect(ElMessage.error).toHaveBeenCalledWith('加载失败，不能覆盖保存')
  expect(request.put).not.toHaveBeenCalled()
})

it('保存成功后通知助手设置已变更', async () => {
  const dispatchEvent = vi.fn()
  vi.stubGlobal('window', { dispatchEvent })
  vi.mocked(request.get).mockResolvedValue(designer)
  vi.mocked(request.put).mockResolvedValue({ ...designer, revision: 'r2' })
  const page = openPage()
  await page.session.load('designer')
  await page.save()
  expect(request.put).toHaveBeenCalledWith('/agent/admin/designer', expect.objectContaining({
    url: designer.url, model: designer.model, key: '', clearKey: false, revision: 'r1'
  }))
  expect(dispatchEvent).toHaveBeenCalledWith(expect.objectContaining({ type: 'agent-settings-changed' }))
})
