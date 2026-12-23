import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import request from '@/utils/request'
import {
  applyAdminState,
  buildAdminWrite,
  canSubmitSecrets,
  createAdminTab,
  createModelAdminSession,
  endpointChanged,
  getAdminSettings,
  hasAllAccounts,
  isLoopbackHost,
  listAdminModels,
  normalizeCodes,
  saveAdminSettings,
  testAdminSettings,
  type AgentAdminState
} from './modelAdmin'

vi.mock('@/utils/request', () => ({
  default: { get: vi.fn(), put: vi.fn(), post: vi.fn() }
}))

const designer: AgentAdminState = {
  enabled: true,
  kind: 'cloud',
  url: 'https://model.example/v1/chat/completions',
  model: 'cloud-model',
  users: ['alice'],
  roles: ['admin'],
  hasKey: true,
  revision: 'r1',
  source: 'file'
}

const copilot: AgentAdminState = {
  enabled: false,
  kind: 'local',
  url: 'http://127.0.0.1:8000/v1/chat/completions',
  model: 'local-model',
  users: ['bob'],
  roles: [],
  hasKey: false,
  revision: 'c1',
  source: 'env'
}

beforeEach(() => {
  vi.mocked(request.get).mockReset()
  vi.mocked(request.put).mockReset()
  vi.mocked(request.post).mockReset()
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('模型管理接口', () => {
  it('按模式读写配置、拉取模型和测试探测', async () => {
    vi.mocked(request.get).mockResolvedValue(designer)
    vi.mocked(request.put).mockResolvedValue({ ...designer, revision: 'r2' })
    vi.mocked(request.post)
      .mockResolvedValueOnce(['cloud-model', 'other'])
      .mockResolvedValueOnce('探测成功')

    await expect(getAdminSettings('designer')).resolves.toEqual(designer)
    expect(request.get).toHaveBeenCalledWith('/agent/admin/designer')

    const body = buildAdminWrite(createLoadedTab(designer), designer)
    await expect(saveAdminSettings('designer', body)).resolves.toMatchObject({ revision: 'r2' })
    expect(request.put).toHaveBeenCalledWith('/agent/admin/designer', body)

    await expect(listAdminModels('copilot', body)).resolves.toEqual(['cloud-model', 'other'])
    expect(request.post).toHaveBeenCalledWith('/agent/admin/copilot/models', body, { timeout: 50000 })

    await expect(testAdminSettings('copilot', body)).resolves.toBe('探测成功')
    expect(request.post).toHaveBeenCalledWith('/agent/admin/copilot/test', body, { timeout: 50000 })
  })
})

describe('密钥与提交规则', () => {
  it('空密钥默认保留，clearKey 清除，且不把密钥写回状态', () => {
    const tab = createLoadedTab(designer)
    expect(buildAdminWrite(tab, designer)).toMatchObject({ key: '', clearKey: false, revision: 'r1' })

    tab.clearKey = true
    expect(buildAdminWrite(tab, designer)).toMatchObject({ key: '', clearKey: true })

    tab.clearKey = false
    tab.editingKey = true
    tab.key = 'new-secret'
    const write = buildAdminWrite(tab, designer)
    expect(write).toMatchObject({ key: 'new-secret', clearKey: false })
    applyAdminState(tab, { ...designer, revision: 'r2' })
    expect(tab.key).toBe('')
    expect(tab).not.toHaveProperty('savedKey')
  })

  it('切换云或本地、改地址后不复用旧密钥', () => {
    const tab = createLoadedTab(designer)
    tab.kind = 'local'
    expect(endpointChanged(tab, designer)).toBe(true)
    expect(buildAdminWrite(tab, designer)).toMatchObject({ key: '', clearKey: true })

    tab.kind = 'cloud'
    tab.url = 'https://other.example/v1/chat/completions'
    expect(buildAdminWrite(tab, designer)).toMatchObject({ clearKey: true })

    tab.editingKey = true
    tab.key = 'fresh'
    expect(buildAdminWrite(tab, designer)).toMatchObject({ key: 'fresh', clearKey: false })

    tab.url = designer.url
    tab.key = ''
    expect(endpointChanged(tab, designer)).toBe(false)
    expect(buildAdminWrite(tab, designer)).toMatchObject({ key: '', clearKey: false })
  })

  it('登录名和角色去空白去重，星号表示全部账号', () => {
    expect(normalizeCodes([' alice ', 'alice', '', 'bob'])).toEqual(['alice', 'bob'])
    expect(hasAllAccounts(['alice', '*'])).toBe(true)
    expect(hasAllAccounts(['alice'])).toBe(false)
  })

  it('敏感提交仅允许 HTTPS 或本机回环', () => {
    expect(isLoopbackHost('localhost')).toBe(true)
    expect(isLoopbackHost('127.0.0.1')).toBe(true)
    expect(isLoopbackHost('[::1]')).toBe(true)
    expect(isLoopbackHost('demo.example')).toBe(false)
    expect(canSubmitSecrets({ protocol: 'https:', hostname: 'demo.example' })).toBe(true)
    expect(canSubmitSecrets({ protocol: 'http:', hostname: 'localhost' })).toBe(true)
    expect(canSubmitSecrets({ protocol: 'http:', hostname: '127.0.0.1' })).toBe(true)
    expect(canSubmitSecrets({ protocol: 'http:', hostname: '192.0.2.8' })).toBe(false)
  })
})

describe('页签会话', () => {
  it('两个页签独立保存编辑，切换不丢输入', async () => {
    vi.mocked(request.get).mockImplementation(async (url: string) =>
      url.endsWith('/designer') ? designer : copilot)
    const session = createModelAdminSession()
    await session.loadAll()
    session.patch('designer', { editingKey: true, model: 'edited-designer', key: 'keep-me' })
    session.active.value = 'copilot'
    session.patch('copilot', { model: 'edited-copilot' })
    session.active.value = 'designer'
    expect(session.tab('designer').model).toBe('edited-designer')
    expect(session.tab('designer').key).toBe('keep-me')
    expect(session.tab('copilot').model).toBe('edited-copilot')
  })

  it('加载失败后禁止覆盖保存', async () => {
    vi.mocked(request.get).mockRejectedValue(new Error('读取失败'))
    const session = createModelAdminSession()
    await session.load('designer')
    expect(session.tab('designer').loadError).toBe('读取失败')
    expect(session.canSave('designer')).toBe(false)
    await expect(session.save('designer')).rejects.toThrow('加载失败，不能覆盖保存')
    expect(request.put).not.toHaveBeenCalled()
  })

  it('延迟加载不得清空已经输入的内容', async () => {
    let finish!: (value: AgentAdminState) => void
    vi.mocked(request.get).mockReturnValue(new Promise(resolve => { finish = resolve }))
    const session = createModelAdminSession()
    const pending = session.load('designer')
    session.patch('designer', { model: 'typed-before-load', url: 'https://typed.example/v1/chat/completions' })
    finish(designer)
    await pending
    expect(session.tab('designer').model).toBe('typed-before-load')
    expect(session.tab('designer').url).toBe('https://typed.example/v1/chat/completions')
    expect(session.tab('designer').revision).toBe('r1')
    expect(session.tab('designer').loaded).toBe(true)
  })

  it('过期加载响应被丢弃', async () => {
    let finishFirst!: (value: AgentAdminState) => void
    vi.mocked(request.get)
      .mockReturnValueOnce(new Promise(resolve => { finishFirst = resolve }))
      .mockResolvedValueOnce({ ...designer, model: 'latest', revision: 'r9' })
    const session = createModelAdminSession()
    const first = session.load('designer')
    await session.load('designer')
    finishFirst({ ...designer, model: 'stale', revision: 'r0' })
    await first
    expect(session.tab('designer').model).toBe('latest')
    expect(session.tab('designer').revision).toBe('r9')
  })

  it('拉取和测试后保留待保存密钥，保存后清空，换地址需重新输入', async () => {
    vi.mocked(request.get).mockResolvedValue(designer)
    vi.mocked(request.post).mockResolvedValueOnce(['demo']).mockResolvedValueOnce('连接成功')
    vi.mocked(request.put).mockResolvedValue(designer)
    const session = createModelAdminSession({ location: { protocol: 'https:', hostname: 'demo.example' } })
    await session.load('designer')
    session.patch('designer', { editingKey: true, key: 'pending' })
    await session.fetchModels('designer')
    await session.test('designer')
    await session.save('designer')
    expect(request.put).toHaveBeenCalledWith('/agent/admin/designer', expect.objectContaining({ key: 'pending' }))
    expect(session.tab('designer').key).toBe('')
    session.patch('designer', { editingKey: true, key: 'pending' })
    session.patch('designer', { url: 'https://changed.example/v1/chat/completions' })
    expect(session.tab('designer').key).toBe('')
  })

  it('拉取模型不改写已手填的模型名，过期结果忽略', async () => {
    vi.mocked(request.get).mockResolvedValue(designer)
    let finish!: (value: string[]) => void
    vi.mocked(request.post).mockReturnValue(new Promise(resolve => { finish = resolve }))
    const session = createModelAdminSession({ location: { protocol: 'https:', hostname: 'demo.example' } })
    await session.load('designer')
    session.patch('designer', { model: 'manual-model' })
    const pending = session.fetchModels('designer')
    session.patch('designer', { model: 'newer-manual' })
    finish(['listed-a', 'listed-b'])
    await pending
    expect(session.tab('designer').model).toBe('newer-manual')
    expect(session.tab('designer').models).toEqual([])
  })

  it('保存成功后立即生效并通知助手设置变更，提交期间的新密钥不被清空', async () => {
    const dispatchEvent = vi.fn()
    vi.stubGlobal('window', { dispatchEvent })
    vi.mocked(request.get).mockResolvedValue(designer)
    let finish!: (value: AgentAdminState) => void
    vi.mocked(request.put).mockReturnValue(new Promise(resolve => { finish = resolve }))
    const session = createModelAdminSession({ location: { protocol: 'http:', hostname: 'localhost' } })
    await session.load('designer')
    session.patch('designer', { editingKey: true, key: 'first-secret', model: 'saved-model' })
    const pending = session.save('designer')
    expect(session.tab('designer').key).toBe('')
    session.patch('designer', { key: 'typed-during-save' })
    finish({ ...designer, model: 'saved-model', revision: 'r2', hasKey: true })
    await pending
    expect(session.tab('designer').revision).toBe('r2')
    expect(session.tab('designer').key).toBe('typed-during-save')
    expect(dispatchEvent).toHaveBeenCalledWith(expect.objectContaining({ type: 'agent-settings-changed' }))
  })

  it('非安全上下文拒绝保存、拉模型和测试', async () => {
    vi.mocked(request.get).mockResolvedValue(designer)
    const session = createModelAdminSession({ location: { protocol: 'http:', hostname: 'demo.example' } })
    await session.load('designer')
    await expect(session.save('designer')).rejects.toThrow('HTTPS')
    await expect(session.fetchModels('designer')).rejects.toThrow('HTTPS')
    await expect(session.test('designer')).rejects.toThrow('HTTPS')
    expect(request.put).not.toHaveBeenCalled()
    expect(request.post).not.toHaveBeenCalled()
  })

  it('测试发送当前草稿，结果在草稿变化后丢弃', async () => {
    vi.mocked(request.get).mockResolvedValue(designer)
    let finish!: (value: string) => void
    vi.mocked(request.post).mockReturnValue(new Promise(resolve => { finish = resolve }))
    const session = createModelAdminSession({ location: { protocol: 'https:', hostname: 'demo.example' } })
    await session.load('designer')
    const pending = session.test('designer')
    session.patch('designer', { url: 'https://changed.example/v1/chat/completions' })
    finish('旧探测')
    await pending
    expect(session.tab('designer').testResult).toBe('')
    expect(request.post).toHaveBeenCalledWith(
      '/agent/admin/designer/test',
      expect.objectContaining({ url: designer.url, revision: 'r1' }),
      { timeout: 50000 }
    )
  })
})

function createLoadedTab(state: AgentAdminState) {
  const tab = createAdminTab()
  applyAdminState(tab, state)
  return tab
}
