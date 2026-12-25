import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { Notification, NotificationType } from '@/types/notification'
import * as notificationApi from '@/modules/notification/api/notification'
import { wsClient } from '@/utils/websocket'
import { useSystemConfigStore } from '@/store/modules/systemConfig'
import { formatNotificationPopup, normalizeNotification, showNotificationPopup } from '@/modules/notification/notificationPopup'

const SOUND_ENABLED_KEY = 'notification.soundEnabled'

function readSoundEnabled(): boolean {
  if (typeof localStorage === 'undefined') return true
  return localStorage.getItem(SOUND_ENABLED_KEY) !== '0'
}

type FilterType = NotificationType | 'all' | 'unread' | 'urgent'
type PopupClickHandler = (notification: Notification) => void | Promise<void>

export const useNotificationStore = defineStore('notification', () => {
  // 状态
  const notifications = ref<Notification[]>([])
  const loadFailed = ref(false)
  const unreadCount = ref(0)
  const loading = ref(false)
  const wsConnected = ref(false)
  const soundEnabled = ref(readSoundEnabled())
  const filterType = ref<FilterType>('all')
  let popupClickHandler: PopupClickHandler | null = null

  // 计算属性
  const actionableNotifications = computed(() => {
    return notifications.value.filter(n => n.category === 'actionable')
  })

  const informationalNotifications = computed(() => {
    return notifications.value.filter(n => n.category === 'informational').slice(0, 3)
  })

  const displayNotifications = computed(() => {
    let filtered = notifications.value

    // 按类型筛选
    if (filterType.value === 'unread') {
      filtered = filtered.filter(n => !n.isRead)
    } else if (filterType.value === 'urgent') {
      filtered = filtered.filter(n => n.priority === 'urgent')
    } else if (filterType.value !== 'all') {
      filtered = filtered.filter(n => n.type === filterType.value)
    }

    // 按时间倒序
    return filtered.sort((a, b) => {
      return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    })
  })

  const urgentNotifications = computed(() => {
    return notifications.value.filter(n => n.priority === 'urgent' && !n.isRead)
  })

  // Actions
  const fetchNotifications = async (params?: {
    pageNum?: number
    pageSize?: number
    unreadOnly?: boolean
    type?: string
    priority?: string
    keyword?: string
  }) => {
    loading.value = true
    try {
      const response = await notificationApi.getNotifications({
        pageNum: params?.pageNum || 1,
        pageSize: params?.pageSize || 50,
        unreadOnly: params?.unreadOnly,
        type: params?.type,
        priority: params?.priority,
        keyword: params?.keyword
      }) as { records: any[], total: number, current: number, size: number }

      // 安全地转换后端数据格式到前端
      if (response && response.records && Array.isArray(response.records)) {
        loadFailed.value = false
        notifications.value = response.records.map((item: any) => normalizeNotification(item))
      } else {
        throw new Error('通知响应格式错误')
      }

      // 获取未读数量
      await fetchUnreadCount()
    } catch (error) {
      console.error('Failed to fetch notifications:', error)
      loadFailed.value = true
      notifications.value = []
    } finally {
      loading.value = false
    }
  }

  // WebSocket 推送和 HTTP 返回的都是绝对数量，旧请求不能覆盖后到的推送。
  let countRevision = 0
  const fetchUnreadCount = async () => {
    const revision = ++countRevision
    try {
      const count = await notificationApi.getUnreadCount() as number
      if (revision !== countRevision) return
      unreadCount.value = count
      console.log('[Notification Store] Fetched unread count:', count)
    } catch (error) {
      console.error('Failed to fetch unread count:', error)
    }
  }

  const markAsRead = async (id: string) => {
    try {
      await notificationApi.markAsRead(id)

      // 更新本地状态
      const notification = notifications.value.find(n => n.id === id)
      if (notification) notification.isRead = true
      await fetchUnreadCount()
    } catch (error) {
      console.error('Failed to mark as read:', error)
      throw error
    }
  }

  const markAllAsRead = async () => {
    try {
      await notificationApi.markAllAsRead()

      // 更新本地状态
      notifications.value.forEach(n => n.isRead = true)
      await fetchUnreadCount()
    } catch (error) {
      console.error('Failed to mark all as read:', error)
      throw error
    }
  }

  const deleteNotification = async (id: string) => {
    try {
      console.log('[Notification Store] Deleting notification:', id)
      const result = await notificationApi.deleteNotification(id)
      console.log('[Notification Store] Delete result:', result)

      // 更新本地状态
      notifications.value = notifications.value.filter(n => n.id !== id)
      await fetchUnreadCount()
    } catch (error) {
      console.error('[Notification Store] Failed to delete notification:', error)
      throw error
    }
  }

  const batchDeleteNotifications = async (ids: string[]) => {
    try {
      await notificationApi.batchDeleteNotifications(ids)

      // 更新本地状态
      const removed = new Set(ids)
      notifications.value = notifications.value.filter(n => !removed.has(n.id))
      await fetchUnreadCount()
    } catch (error) {
      console.error('Failed to batch delete notifications:', error)
      throw error
    }
  }

  const addNotification = (notification: Notification) => {
    if (notifications.value.some(item => item.id === notification.id)) return
    notifications.value.unshift(notification)
    if (!notification.isRead) {
      unreadCount.value++
      if (useSystemConfigStore().notificationPopupEnabled) {
        showNotificationPopup(notification, item => {
          void popupClickHandler?.(item)
        })
      }
      playNotificationSound(notification)
    }
  }

  const setPopupClickHandler = (handler: PopupClickHandler | null, expected?: PopupClickHandler) => {
    if (handler === null && expected && popupClickHandler !== expected) return
    popupClickHandler = handler
  }

  // WebSocket 连接
  const connectWebSocket = () => {
    // 检查是否已有活跃连接
    if (wsClient.connected) {
      console.log('[Notification Store] WebSocket already connected')
      wsConnected.value = true
      return
    }

    const token = localStorage.getItem('token')
    if (!token) {
      console.warn('[Notification Store] No token found')
      return
    }

    // 获取 userId（用户ID，后端现在使用userId作为Principal）
    let userId: string | null = null
    const userInfoStr = localStorage.getItem('userInfo')
    if (userInfoStr) {
      try {
        const userInfo = JSON.parse(userInfoStr)
        userId = userInfo.id || null
        console.log('[Notification Store] Using userId:', userId)
      } catch (e) {
        console.error('[Notification Store] Failed to parse userInfo')
        return
      }
    }

    if (!userId) {
      console.error('[Notification Store] No userId available')
      return
    }

    wsClient.connect({
      token: token || undefined,
      onConnect: () => {
        console.log('[Notification Store] WebSocket connected')
        wsConnected.value = true

        // 订阅个人通知队列 - 使用 userId
        try {
          wsClient.subscribe('/user/queue/notifications', (message) => {
            console.log('[Notification Store] Received notification:', message)
            try {
              addNotification(normalizeNotification(message as Record<string, any>))
            } catch (e) {
              console.error('[Notification Store] Failed to add notification:', e)
            }
          })

          // 订阅未读数量更新 - 使用 userId
          wsClient.subscribe('/user/queue/unread-count', (message) => {
            console.log('[Notification Store] Received unread count:', message)
            if (typeof message === 'object' && 'count' in message) {
              countRevision++
              unreadCount.value = (message as { count: number }).count
            }
          })

          // 连接成功后获取一次未读数量
          fetchUnreadCount()
        } catch (e) {
          console.error('[Notification Store] Failed to subscribe to WebSocket topics:', e)
        }
      },
      onDisconnect: () => {
        console.log('[Notification Store] WebSocket disconnected')
        wsConnected.value = false
      },
      onError: (error) => {
        console.error('[Notification Store] WebSocket connection error:', error)
        wsConnected.value = false
      }
    }).catch((error) => {
      console.error('[Notification Store] Failed to connect WebSocket:', error)
      wsConnected.value = false
      // 不抛出错误，允许应用继续运行
    })
  }

  const disconnectWebSocket = () => {
    countRevision++
    wsClient.disconnect()
    wsConnected.value = false
  }

  // 播放通知声音并按权限发送浏览器系统通知
  const playNotificationSound = (notification?: Notification) => {
    if (!soundEnabled.value) return

    // 尝试播放音频文件
    const audio = new Audio('/sounds/notification.wav')
    audio.volume = 0.5
    audio.play().catch(() => {
      // 忽略浏览器自动播放限制等音频错误
    })

    // 显示浏览器系统通知（仅调用一次）
    showBrowserNotification(notification)
  }

  // 显示浏览器通知
  const showBrowserNotification = (notification?: Notification) => {
    if (typeof window === 'undefined' || !('Notification' in window) || Notification.permission !== 'granted') {
      return
    }

    const { title, message } = notification
      ? formatNotificationPopup(notification)
      : { title: '通知', message: '暂无内容' }

    new Notification(title, {
      body: message,
      icon: '/favicon.ico',
      tag: notification?.id || 'notification',
      requireInteraction: notification?.priority === 'urgent'
    })
  }

  const toggleSound = () => {
    soundEnabled.value = !soundEnabled.value
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(SOUND_ENABLED_KEY, soundEnabled.value ? '1' : '0')
    }
  }

  const setFilterType = (type: FilterType) => {
    filterType.value = type
  }

  return {
    // 状态
    notifications,
    loadFailed,
    unreadCount,
    loading,
    wsConnected,
    soundEnabled,
    filterType,

    // 计算属性
    actionableNotifications,
    informationalNotifications,
    displayNotifications,
    urgentNotifications,

    // 方法
    fetchNotifications,
    fetchUnreadCount,
    markAsRead,
    markAllAsRead,
    deleteNotification,
    batchDeleteNotifications,
    addNotification,
    setPopupClickHandler,
    connectWebSocket,
    disconnectWebSocket,
    toggleSound,
    setFilterType
  }
})
