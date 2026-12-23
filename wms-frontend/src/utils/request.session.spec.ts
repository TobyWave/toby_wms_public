import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { CanceledError, AxiosError, type AxiosAdapter, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'

const harness = vi.hoisted(() => {
  const redirects: string[] = []
  const memory = new Map<string, string>()
  const storage = {
    getItem: (key: string) => memory.get(key) ?? null,
    setItem: (key: string, value: string) => {
      memory.set(key, value)
    },
    removeItem: (key: string) => {
      memory.delete(key)
    },
    clear: () => memory.clear()
  }
  ;(globalThis as { localStorage?: typeof storage }).localStorage = storage
  let href = 'http://localhost/#/page/location?zone=A'
  const location: { href: string } = { href }
  Object.defineProperty(location, 'href', {
    configurable: true,
    get: () => href,
    set: (value: string) => {
      href = value
      redirects.push(value)
    }
  })
  ;(globalThis as { window?: { location: { href: string } } }).window = { location }
  return { redirects, memory }
})

vi.mock('element-plus', () => ({
  ElMessage: { error: vi.fn(), success: () => undefined, warning: () => undefined }
}))

import { ElMessage } from 'element-plus'
import { inlineFailure, showFailure } from './requestError'
import service, { resetAuthRedirectForTests } from './request'
import { useUserStore } from '@/store/modules/user'

const originalAdapter = service.defaults.adapter

function rejectUnauthorized(config: InternalAxiosRequestConfig): Promise<AxiosResponse> {
  return Promise.reject(new AxiosError(
    'unauthorized',
    AxiosError.ERR_BAD_REQUEST,
    config,
    null,
    {
      status: 401,
      statusText: 'Unauthorized',
      headers: {},
      config,
      data: {}
    }
  ))
}

describe('request 401 session generation', () => {
  beforeEach(() => {
    harness.memory.clear()
    window.location.href = 'http://localhost/#/page/location?zone=A'
    harness.redirects.length = 0
    setActivePinia(createPinia())
    resetAuthRedirectForTests()
    service.defaults.adapter = originalAdapter
  })

  it('ignores a late 401 from session A after session B is logged in', async () => {
    let release: (() => void) | null = null
    let started: (() => void) | null = null
    const adapterEntered = new Promise<void>((resolve) => {
      started = resolve
    })
    const adapter: AxiosAdapter = (config) => new Promise<AxiosResponse>((_resolve, reject) => {
      release = () => {
        rejectUnauthorized(config).catch(reject)
      }
      started!()
    })
    const store = useUserStore()
    store.token = 'token-a'
    localStorage.setItem('userInfo', JSON.stringify({ username: 'alice', roleCodes: ['ROLE_USER'] }))
    const pending = service.get('/auth/userinfo', { adapter })
    await adapterEntered
    store.token = 'token-b'
    store.userInfo = { id: '2', username: 'bob', nickname: 'Bob', roleCodes: ['ROLE_USER'] }
    localStorage.setItem('userInfo', JSON.stringify(store.userInfo))
    release!()
    await expect(pending).rejects.toBeTruthy()
    expect(store.token).toBe('token-b')
    expect(store.userInfo?.username).toBe('bob')
    expect(localStorage.getItem('token')).toBe('token-b')
    expect(localStorage.getItem('userInfo') || '').toContain('bob')
    expect(harness.redirects).toHaveLength(0)
  })

  it('旧后端拒绝助手探测但用户信息有效时保留登录态', async () => {
    const store = useUserStore()
    store.token = 'valid'
    const urls: string[] = []
    service.defaults.adapter = async config => {
      urls.push(config.url!)
      if (config.url !== '/auth/userinfo') return rejectUnauthorized(config)
      return { config, status: 200, statusText: 'OK', headers: {}, data: { code: 200, data: {} } }
    }
    await expect(service.get('/agent/capabilities')).rejects.toBeTruthy()
    expect(urls).toEqual(['/agent/capabilities', '/auth/userinfo'])
    expect(store.token).toBe('valid')
    expect(harness.redirects).toHaveLength(0)
  })

  it('助手探测和用户信息都返回 401 时只退出一次', async () => {
    const store = useUserStore()
    store.token = 'expired'
    service.defaults.adapter = rejectUnauthorized
    await expect(service.get('/agent/capabilities')).rejects.toBeTruthy()
    await vi.waitFor(() => expect(store.token).toBe(''))
    expect(harness.redirects).toHaveLength(1)
  })

  it('clears the current session and redirects when its own request returns 401', async () => {
    const adapter: AxiosAdapter = (config) => rejectUnauthorized(config)
    const store = useUserStore()
    store.token = 'token-a'
    store.userInfo = { id: '1', username: 'alice', nickname: 'Alice', roleCodes: ['ROLE_USER'] }
    localStorage.setItem('userInfo', JSON.stringify(store.userInfo))
    await expect(service.get('/auth/userinfo', { adapter })).rejects.toBeTruthy()
    expect(store.token).toBe('')
    expect(store.userInfo).toBeNull()
    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('userInfo')).toBeNull()
    expect(harness.redirects).toEqual(['#/login?redirect=%2Fpage%2Flocation%3Fzone%3DA'])
  })
})

describe('请求失败提示', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    window.location.href = 'http://localhost/#/page/location?zone=A'
    harness.redirects.length = 0
    vi.clearAllMocks()
    vi.useFakeTimers()
    resetAuthRedirectForTests()
  })

  afterEach(() => { vi.useRealTimers() })

  const failed: AxiosAdapter = async config => {
    throw new AxiosError('Internal Server Error', 'ERR_BAD_RESPONSE', config, {}, {
      config, status: 500, statusText: '', headers: {}, data: { message: '系统内部错误，请联系管理员' }
    })
  }

  it('多层处理同一个错误只显示一次，包含操作、原因和状态码', async () => {
    const error = await service.get('/query', { adapter: failed }).catch(e => e)
    showFailure(error, '「状态管理」加载数据失败')
    showFailure(error, '加载失败')
    vi.runAllTimers()
    expect(ElMessage.error).toHaveBeenCalledTimes(1)
    expect(ElMessage.error).toHaveBeenCalledWith(expect.objectContaining({
      message: expect.stringMatching(/状态管理.*加载数据失败.*服务器内部错误.*HTTP 500/)
    }))
  })

  it('独立请求各自兜底，页面内已展示的错误不弹窗', async () => {
    for (let i = 0; i < 2; i++) await expect(service.get('/query', { adapter: failed })).rejects.toThrow()
    await service.get('/query', { adapter: failed }).catch(inlineFailure)
    vi.runAllTimers()
    expect(ElMessage.error).toHaveBeenCalledTimes(2)
  })

  it('从响应头提取服务端异常追踪号', async () => {
    const id = '0123456789abcdef0123456789abcdef'
    const adapter: AxiosAdapter = async config => ({
      config, status: 200, headers: { 'x-trace-id': id }, statusText: '',
      data: { code: 500, message: '查询失败' }
    })
    await expect(service.get('/query', { adapter })).rejects.toThrow('查询失败（追踪号 ' + id + '）')
  })

  it('保留业务校验字段', async () => {
    const adapter: AxiosAdapter = async config => ({
      config, status: 200, headers: {}, statusText: '',
      data: { code: 400, message: '参数校验失败', data: { name: '不能为空' } }
    })
    await expect(service.get('/save', { adapter })).rejects.toThrow('参数校验失败（name：不能为空）')
  })

  it('超时给出重试建议，取消不提示，401 只提示登录', async () => {
    for (const error of [new AxiosError('timeout', 'ECONNABORTED'), new CanceledError()]) {
      await service.get('/query', { adapter: async () => { throw error } }).catch(e => showFailure(e, '查询失败'))
    }
    await service.get('/query', { adapter: rejectUnauthorized }).catch(e => showFailure(e, '查询失败'))
    vi.runAllTimers()
    expect(ElMessage.error).toHaveBeenCalledTimes(2)
    expect(ElMessage.error).toHaveBeenCalledWith(expect.objectContaining({ message: expect.stringMatching(/超时.*重试/) }))
    expect(ElMessage.error).toHaveBeenCalledWith('未授权，请重新登录')
  })
})
