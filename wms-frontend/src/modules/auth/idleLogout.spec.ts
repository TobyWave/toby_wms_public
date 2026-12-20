import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { idleMinutes, LAST_ACTIVITY, monitorIdle } from './idleLogout'

const minute = 60_000
const start = Date.UTC(2026, 11, 16)
const handlers = new Map<string, (event: unknown) => void>()
const expire = vi.fn()
const reload = vi.fn()

function fire(type: string, key?: string) {
  const stopImmediatePropagation = vi.fn()
  handlers.get(type)?.({ type, key, isTrusted: true, stopImmediatePropagation })
  return stopImmediatePropagation
}

beforeEach(() => {
  vi.useFakeTimers()
  vi.setSystemTime(start)
  const storage = new Map([['token', 'a']])
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => storage.get(key) ?? null,
    setItem: (key: string, value: string) => storage.set(key, value),
    removeItem: (key: string) => storage.delete(key)
  })
  const target = {
    addEventListener: (type: string, listener: (event: unknown) => void) => handlers.set(type, listener),
    removeEventListener: (type: string) => handlers.delete(type)
  }
  vi.stubGlobal('window', { ...target, location: { reload } })
  vi.stubGlobal('document', target)
})

afterEach(() => {
  handlers.clear()
  vi.clearAllMocks()
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

it('未配置或无效时默认 10 分钟', () => {
  expect([undefined, '', '0', '-1', '1.2', '1441', 'abc'].map(idleMinutes)).toEqual(Array(7).fill(10))
  expect(['1', '30', '1440'].map(idleMinutes)).toEqual([1, 30, 1440])
})

it('移动鼠标、恢复焦点和后台消息均不续时，到期只退出一次', () => {
  monitorIdle('a', 10, expire)
  vi.advanceTimersByTime(10 * minute - 1)
  for (const type of ['pointermove', 'focus', 'visibilitychange', 'message']) fire(type)
  expect(expire).not.toHaveBeenCalled()
  vi.advanceTimersByTime(1)
  expect(expire).toHaveBeenCalledTimes(1)
  expect(handlers.size).toBe(0)
  expect(vi.getTimerCount()).toBe(0)
})

it.each(['pointerdown', 'click', 'keydown', 'input', 'wheel'])('%s 重新计算退出时间，刷新不重置', type => {
  const stop = monitorIdle('a', 10, expire)
  vi.advanceTimersByTime(9 * minute)
  fire(type)
  vi.advanceTimersByTime(2 * minute)
  stop()
  monitorIdle('a', 10, expire)
  vi.advanceTimersByTime(8 * minute - 1)
  expect(expire).not.toHaveBeenCalled()
  vi.advanceTimersByTime(1)
  expect(expire).toHaveBeenCalledOnce()
})

it('休眠后首次操作先判断过期，拦截业务事件', () => {
  monitorIdle('a', 10, expire)
  vi.setSystemTime(start + 11 * minute)
  expect(fire('keydown')).toHaveBeenCalledOnce()
  expect(expire).toHaveBeenCalledOnce()
  expect(localStorage.getItem(LAST_ACTIVITY)).toBe(String(start))
})

it('其他标签页操作后延长会话，退出后同步清理', () => {
  monitorIdle('a', 10, expire)
  vi.advanceTimersByTime(7 * minute)
  localStorage.setItem(LAST_ACTIVITY, String(Date.now()))
  fire('storage', LAST_ACTIVITY)
  vi.advanceTimersByTime(4 * minute)
  expect(expire).not.toHaveBeenCalled()
  localStorage.removeItem('token')
  fire('storage', 'token')
  expect(expire).toHaveBeenCalledOnce()
})

it('旧标签页不会清除其他标签页的新登录', () => {
  monitorIdle('a', 10, expire)
  localStorage.setItem('token', 'b')
  fire('storage', 'token')
  expect(reload).toHaveBeenCalledOnce()
  expect(expire).not.toHaveBeenCalled()
})

it('重新打开已超时的页面时立即退出', () => {
  localStorage.setItem(LAST_ACTIVITY, String(start - minute))
  monitorIdle('a', 1, expire)
  expect(expire).toHaveBeenCalledOnce()
})
