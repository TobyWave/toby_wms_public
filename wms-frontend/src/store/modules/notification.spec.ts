import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, expect, it, vi } from 'vitest'
import { useNotificationStore } from './notification'
import { NOTIFICATION_POPUP_KEY, useSystemConfigStore } from './systemConfig'
import * as api from '@/modules/notification/api/notification'
import type { Notification } from '@/types/notification'

const popupHandle = { close: vi.fn() }
const elNotification = vi.hoisted(() => vi.fn(() => popupHandle))
const topics = new Map<string, (data: unknown) => void>()
vi.mock('element-plus', () => ({ ElNotification: elNotification }))
vi.mock('@/utils/websocket', () => ({
  wsClient: {
    connect: async (options: { onConnect: () => void }) => options.onConnect(),
    subscribe: (topic: string, callback: (data: unknown) => void) => topics.set(topic, callback)
  }
}))
vi.mock('@/modules/notification/api/notification', () => ({
  getUnreadCount: vi.fn(), markAsRead: vi.fn(), batchDeleteNotifications: vi.fn()
}))

beforeEach(() => {
  setActivePinia(createPinia())
  vi.resetAllMocks()
  elNotification.mockReturnValue(popupHandle)
  vi.stubGlobal('window', {})
  vi.stubGlobal('Audio', class {
    volume = 0
    play = () => Promise.resolve()
  })
})

it('已读响应前已收到服务端计数时不再扣减', async () => {
  const store = useNotificationStore()
  store.notifications = [{ id: '1', isRead: false } as Notification]
  store.unreadCount = 5
  vi.mocked(api.getUnreadCount).mockResolvedValue(4)
  const pending = store.markAsRead('1')
  store.unreadCount = 4
  await pending
  expect(store.unreadCount).toBe(4)
  expect(store.notifications[0].isRead).toBe(true)
})

it('连接时的慢查询不能覆盖后到的计数推送', async () => {
  vi.stubGlobal('localStorage', { getItem: () => '{"id":"1"}' })
  try {
    const store = useNotificationStore()
    vi.mocked(api.getUnreadCount).mockResolvedValue(5)
    store.connectWebSocket()
    topics.get('/user/queue/unread-count')!({ count: 4 })
    await Promise.resolve()
    expect(store.unreadCount).toBe(4)
  } finally {
    vi.unstubAllGlobals()
  }
})

it('批量删除后使用服务端总数，包括不在当前页的记录', async () => {
  const store = useNotificationStore()
  store.unreadCount = 5
  vi.mocked(api.getUnreadCount).mockResolvedValue(3)
  await store.batchDeleteNotifications(['1', '2'])
  expect(store.unreadCount).toBe(3)
})

it('关闭或未配置右下角弹窗时不弹出通知提示', () => {
  try {
    const store = useNotificationStore()
    const config = useSystemConfigStore()
    store.addNotification({
      id: '10', type: 'info', title: '测试标题', content: '测试内容',
      isRead: false, priority: 'normal', createdAt: new Date().toISOString()
    })
    expect(elNotification).not.toHaveBeenCalled()

    config.configs[NOTIFICATION_POPUP_KEY] = '0'
    store.addNotification({
      id: '11', type: 'warning', title: '测试标题', content: '测试内容',
      isRead: false, priority: 'high', createdAt: new Date().toISOString()
    })
    expect(elNotification).not.toHaveBeenCalled()
  } finally {
    vi.unstubAllGlobals()
  }
})

it('开启右下角弹窗后仅对新的未读通知弹窗，点击关闭并执行回调', async () => {
  try {
    const store = useNotificationStore()
    const config = useSystemConfigStore()
    config.configs[NOTIFICATION_POPUP_KEY] = '1'
    const clicked = vi.fn()
    store.setPopupClickHandler(clicked)

    store.addNotification({
      id: '20', type: 'info', title: '已读通知', content: '不应弹出',
      isRead: true, priority: 'normal', createdAt: new Date().toISOString()
    })
    expect(elNotification).not.toHaveBeenCalled()

    const notice: Notification = {
      id: '21', type: 'warning', title: '系统告警', content: '任务执行超时',
      isRead: false, priority: 'urgent', createdAt: new Date().toISOString()
    }
    store.addNotification(notice)
    store.addNotification(notice)
    expect(elNotification).toHaveBeenCalledTimes(1)
    expect(elNotification).toHaveBeenCalledWith(expect.objectContaining({
      title: '紧急 · 系统告警',
      message: '任务执行超时',
      type: 'error',
      position: 'bottom-right',
      duration: 3000
    }))

    const options = (elNotification.mock.calls[0] as unknown as [{ onClick: () => void }])[0]
    options.onClick()
    expect(popupHandle.close).toHaveBeenCalledTimes(1)
    expect(clicked).toHaveBeenCalledWith(notice)
  } finally {
    vi.unstubAllGlobals()
  }
})

it('普通通知弹窗自动关闭，WebSocket JSON 字符串参数可正确解析', async () => {
  vi.stubGlobal('localStorage', { getItem: () => '{"id":"1"}' })
  try {
    const store = useNotificationStore()
    useSystemConfigStore().configs[NOTIFICATION_POPUP_KEY] = '1'
    vi.mocked(api.getUnreadCount).mockResolvedValue(1)
    store.connectWebSocket()
    topics.get('/user/queue/notifications')!({
      id: 30,
      type: 'task',
      title: 'notification.pendingApproval.title',
      titleParams: '{"orderNo":"PO-001"}',
      content: 'notification.pendingApproval.content',
      isRead: false,
      priority: 'normal',
      createdTime: '2026-12-24T12:00:00Z'
    })
    await Promise.resolve()
    expect(store.notifications[0].titleParams).toEqual({ orderNo: 'PO-001' })
    expect(elNotification).toHaveBeenCalledWith(expect.objectContaining({
      type: 'warning',
      position: 'bottom-right',
      duration: 3000
    }))
  } finally {
    vi.unstubAllGlobals()
  }
})

it('音频播放失败时不重复触发浏览器通知，并传递真实通知内容', async () => {
  const playMock = vi.fn(() => Promise.reject(new Error('autoplay blocked')))
  const browserNotice = vi.fn()
  vi.stubGlobal('Audio', class {
    volume = 0
    play = playMock
  })
  const MockNotification = Object.assign(browserNotice, { permission: 'granted' })
  vi.stubGlobal('Notification', MockNotification)
  vi.stubGlobal('window', { Notification: MockNotification })
  try {
    const store = useNotificationStore()
    store.addNotification({
      id: '40', type: 'warning', title: '系统运行预警', content: '严重 1 项',
      isRead: false, priority: 'urgent', createdAt: new Date().toISOString()
    })
    await Promise.resolve()
    expect(playMock).toHaveBeenCalledTimes(1)
    expect(browserNotice).toHaveBeenCalledTimes(1)
    expect(browserNotice).toHaveBeenCalledWith('紧急 · 系统运行预警', expect.objectContaining({
      body: '严重 1 项',
      tag: '40',
      requireInteraction: true
    }))
  } finally {
    vi.unstubAllGlobals()
  }
})

it('通知声音开关持久化到 localStorage 且关闭时不播放', () => {
  const storage = new Map<string, string>()
  const playMock = vi.fn(() => Promise.resolve())
  vi.stubGlobal('localStorage', {
    getItem: (key: string) => storage.get(key) ?? null,
    setItem: (key: string, value: string) => storage.set(key, value)
  })
  vi.stubGlobal('Audio', class {
    volume = 0
    play = playMock
  })
  try {
    const store = useNotificationStore()
    expect(store.soundEnabled).toBe(true)
    store.toggleSound()
    expect(store.soundEnabled).toBe(false)
    expect(storage.get('notification.soundEnabled')).toBe('0')

    setActivePinia(createPinia())
    const reloaded = useNotificationStore()
    expect(reloaded.soundEnabled).toBe(false)
    reloaded.addNotification({
      id: '50', type: 'info', title: '静音测试', content: '不应播放',
      isRead: false, priority: 'normal', createdAt: new Date().toISOString()
    })
    expect(playMock).not.toHaveBeenCalled()
  } finally {
    vi.unstubAllGlobals()
  }
})
