import { effectScope, nextTick, reactive, ref } from 'vue'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import request from '@/utils/request'
import { inlineFailure } from '@/utils/requestError'
import { helpReadKey } from './updates'
import { HELP_UPDATES_INTERVAL_MS, useHelpUpdates } from './useHelpUpdates'

vi.mock('@/utils/request', () => ({ default: { get: vi.fn() } }))
vi.mock('@/utils/requestError', () => ({ inlineFailure: vi.fn((error: Error) => error.message) }))

const locale = ref('zh-CN')
vi.mock('vue-i18n', () => ({ useI18n: () => ({ locale }) }))

const user = reactive({
  username: 'alice',
  token: 'session',
  menusList: [{ id: '101' }, { id: '102', children: [{ id: '201' }] }],
})
vi.mock('@/store/modules/user', () => ({ useUserStore: () => user }))

const handlers = new Map<string, Set<(event: unknown) => void>>()
const storage = new Map<string, string>()

function listen(type: string, listener: (event: unknown) => void) {
  const set = handlers.get(type) ?? new Set()
  set.add(listener)
  handlers.set(type, set)
}

function unlisten(type: string, listener: (event: unknown) => void) {
  handlers.get(type)?.delete(listener)
}

function fire(type: string, event: unknown = { type }) {
  for (const listener of handlers.get(type) ?? []) listener(event)
}

function setup() {
  const scope = effectScope()
  const api = scope.run(() => useHelpUpdates())!
  return { api, scope }
}

beforeEach(() => {
  vi.useFakeTimers()
  locale.value = 'zh-CN'
  user.username = 'alice'
  user.token = 'session'
  user.menusList = [{ id: '101' }, { id: '102', children: [{ id: '201' }] }]
  storage.clear()
  handlers.clear()
  vi.mocked(request.get).mockReset()
  vi.mocked(inlineFailure).mockClear()
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => storage.get(key) ?? null,
    setItem: (key: string, value: string) => { storage.set(key, value) },
    removeItem: (key: string) => { storage.delete(key) },
  })
  const target = { addEventListener: listen, removeEventListener: unlisten }
  vi.stubGlobal('window', { ...target, dispatchEvent: vi.fn() })
  vi.stubGlobal('document', { ...target, hidden: false, visibilityState: 'visible' })
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

it('登录后按当前语言拉取已授权非零版本，未读菜单进入集合', async () => {
  vi.mocked(request.get).mockResolvedValue([
    { menuId: '101', locale: 'zh-CN', version: 2 },
    { menuId: '999', locale: 'zh-CN', version: 4 },
  ])
  const { api, scope } = setup()
  await api.refresh()
  expect(request.get).toHaveBeenCalledWith('/sys/help/updates', { params: { locale: 'zh-CN' } })
  expect([...api.unread.value]).toEqual(['101'])
  scope.stop()
})

it('并发刷新合并为一次请求，旧响应不能覆盖新语言', async () => {
  let resolveOld!: (value: unknown) => void
  vi.mocked(request.get)
    .mockImplementationOnce(() => new Promise(resolve => { resolveOld = resolve }))
    .mockResolvedValueOnce([{ menuId: '102', locale: 'en-US', version: 1 }])
  const { api, scope } = setup()
  const first = api.refresh()
  const same = api.refresh()
  expect(request.get).toHaveBeenCalledTimes(1)
  locale.value = 'en-US'
  await nextTick()
  resolveOld([{ menuId: '101', locale: 'zh-CN', version: 9 }])
  await first
  await same
  await vi.waitFor(() => expect([...api.unread.value]).toEqual(['102']))
  expect(request.get).toHaveBeenLastCalledWith('/sys/help/updates', { params: { locale: 'en-US' } })
  scope.stop()
})

it('标记已读按实际文档语言写入，并同步未读集合', async () => {
  vi.mocked(request.get).mockResolvedValue([{ menuId: '101', locale: 'zh-CN', version: 3 }])
  const { api, scope } = setup()
  await api.refresh()
  api.markRead('101', 'zh-CN', 3)
  expect(storage.get(helpReadKey('alice', 'zh-CN', '101'))).toBe('3')
  expect(api.unread.value.has('101')).toBe(false)
  scope.stop()
})

it('其他标签页写入已读版本后同步未读', async () => {
  vi.mocked(request.get).mockResolvedValue([{ menuId: '101', locale: 'zh-CN', version: 2 }])
  const { api, scope } = setup()
  await api.refresh()
  expect(api.unread.value.has('101')).toBe(true)
  storage.set(helpReadKey('alice', 'zh-CN', '101'), '2')
  fire('storage', { key: helpReadKey('alice', 'zh-CN', '101') })
  expect(api.unread.value.has('101')).toBe(false)
  scope.stop()
})

it('语言变化、恢复可见和帮助变更事件会刷新，后台定时跳过', async () => {
  vi.mocked(request.get).mockResolvedValue([])
  const { api, scope } = setup()
  await api.refresh()
  vi.mocked(request.get).mockClear()
  locale.value = 'th-TH'
  await nextTick()
  await vi.waitFor(() => expect(request.get).toHaveBeenCalledWith('/sys/help/updates', { params: { locale: 'th-TH' } }))
  vi.mocked(request.get).mockClear()
  ;(document as { hidden: boolean }).hidden = true
  await vi.advanceTimersByTimeAsync(HELP_UPDATES_INTERVAL_MS)
  expect(request.get).not.toHaveBeenCalled()
  ;(document as { hidden: boolean }).hidden = false
  fire('visibilitychange')
  await vi.waitFor(() => expect(request.get).toHaveBeenCalledTimes(1))
  vi.mocked(request.get).mockClear()
  fire('wms-help-changed')
  await vi.waitFor(() => expect(request.get).toHaveBeenCalledTimes(1))
  vi.mocked(request.get).mockClear()
  await vi.advanceTimersByTimeAsync(HELP_UPDATES_INTERVAL_MS)
  expect(request.get).toHaveBeenCalledTimes(1)
  scope.stop()
})

it('失败时保留上次未读且不向外抛出，退出后清空并停止刷新', async () => {
  vi.mocked(request.get).mockResolvedValueOnce([{ menuId: '101', locale: 'zh-CN', version: 1 }])
  const { api, scope } = setup()
  await api.refresh()
  const failure = new Error('offline')
  vi.mocked(request.get).mockRejectedValueOnce(failure)
  await expect(api.refresh()).resolves.toBeUndefined()
  expect(inlineFailure).toHaveBeenCalledWith(failure)
  expect([...api.unread.value]).toEqual(['101'])
  user.token = ''
  user.username = ''
  await nextTick()
  expect(api.unread.value.size).toBe(0)
  vi.mocked(request.get).mockClear()
  await api.refresh()
  fire('wms-help-changed')
  await vi.advanceTimersByTimeAsync(HELP_UPDATES_INTERVAL_MS)
  expect(request.get).not.toHaveBeenCalled()
  scope.stop()
})

it('卸载后忽略进行中的响应并移除监听', async () => {
  let resolvePending!: (value: unknown) => void
  vi.mocked(request.get).mockImplementation(() => new Promise(resolve => { resolvePending = resolve }))
  const { api, scope } = setup()
  const pending = api.refresh()
  scope.stop()
  resolvePending([{ menuId: '101', locale: 'zh-CN', version: 5 }])
  await pending
  expect(api.unread.value.size).toBe(0)
  expect(handlers.get('storage')?.size ?? 0).toBe(0)
  expect(handlers.get('wms-help-changed')?.size ?? 0).toBe(0)
})
