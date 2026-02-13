import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { Notification, NotificationType } from '@/types/notification'
import * as notificationApi from '@/modules/notification/api/notification'
import { wsClient } from '@/utils/websocket'
import { useExportStore } from './export'

type FilterType = NotificationType | 'all' | 'unread' | 'urgent'

export const useNotificationStore = defineStore('notification', () => {
  // 状态
  const notifications = ref<Notification[]>([])
  const unreadCount = ref(0)
  const loading = ref(false)
  const wsConnected = ref(false)
  const soundEnabled = ref(true)
  const filterType = ref<FilterType>('all')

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
        notifications.value = response.records.map((item: any) => {
          // 安全地解析JSON字段
          const safeParse = (jsonStr: string | null | undefined) => {
            if (!jsonStr) return undefined
            try {
              return JSON.parse(jsonStr)
            } catch (e) {
              console.warn('Failed to parse JSON:', jsonStr, e)
              return undefined
            }
          }

          try {
            return {
              id: String(item.id || Date.now()),
              type: item.type || 'info',
              title: item.title || '通知',
              titleParams: safeParse(item.titleParams),
              content: item.content || '',
              contentParams: safeParse(item.contentParams),
              link: item.link,
              linkText: item.linkText,
              linkType: item.linkType,
              linkTarget: item.linkTarget,
              menuId: item.menuId,
              isRead: Boolean(item.isRead),
              priority: item.priority || 'normal',
              category: item.category || 'informational',
              data: safeParse(item.data),
              createdAt: item.createdTime || item.createdAt || new Date().toISOString()
            }
          } catch (parseError) {
            console.error('Failed to parse notification item:', item, parseError)
            // 返回一个安全的默认通知对象
            return {
              id: String(item.id || Date.now()),
              type: 'info',
              title: '通知',
              content: '内容解析失败',
              isRead: false,
              priority: 'normal',
              category: 'informational',
              createdAt: new Date().toISOString()
            }
          }
        })
      } else {
        // 如果响应格式不正确，使用模拟数据
        console.warn('Invalid response format, using mock data')
        notifications.value = [...notificationApi.mockNotifications]
      }

      // 获取未读数量
      await fetchUnreadCount()
    } catch (error) {
      console.error('Failed to fetch notifications:', error)
      // 如果后端调用失败，使用模拟数据作为降级方案
      notifications.value = [...notificationApi.mockNotifications]
      unreadCount.value = notificationApi.mockNotifications.filter(n => !n.isRead).length
    } finally {
      loading.value = false
    }
  }

  const fetchUnreadCount = async () => {
    try {
      const count = await notificationApi.getUnreadCount() as number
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
      if (notification && !notification.isRead) {
        notification.isRead = true
        unreadCount.value = Math.max(0, unreadCount.value - 1)
      }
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
      unreadCount.value = 0
    } catch (error) {
      console.error('Failed to mark all as read:', error)
      throw error
    }
  }

  const deleteNotification = async (id: string) => {
    try {
      await notificationApi.deleteNotification(id)

      // 更新本地状态
      const index = notifications.value.findIndex(n => n.id === id)
      if (index > -1) {
        const notification = notifications.value[index]
        if (!notification.isRead) {
          unreadCount.value = Math.max(0, unreadCount.value - 1)
        }
        notifications.value.splice(index, 1)
      }
    } catch (error) {
      console.error('Failed to delete notification:', error)
      throw error
    }
  }

  const batchDeleteNotifications = async (ids: string[]) => {
    try {
      await notificationApi.batchDeleteNotifications(ids)

      // 更新本地状态
      ids.forEach(id => {
        const index = notifications.value.findIndex(n => n.id === id)
        if (index > -1) {
          const notification = notifications.value[index]
          if (!notification.isRead) {
            unreadCount.value = Math.max(0, unreadCount.value - 1)
          }
          notifications.value.splice(index, 1)
        }
      })
    } catch (error) {
      console.error('Failed to batch delete notifications:', error)
      throw error
    }
  }

  const addNotification = (notification: Notification) => {
    notifications.value.unshift(notification)
    if (!notification.isRead) {
      unreadCount.value++
      playNotificationSound()
    }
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

    const wsUrl = `${import.meta.env.VITE_API_URL || 'http://localhost:8080'}/ws/notifications`
    console.log('[Notification Store] Connecting to WebSocket:', wsUrl, 'with userId:', userId)

    wsClient.connect({
      url: wsUrl,
      token: token || undefined,
      onConnect: () => {
        console.log('[Notification Store] WebSocket connected')
        wsConnected.value = true

        // 订阅个人通知队列 - 使用 userId
        try {
          wsClient.subscribe(`/user/${userId}/queue/notifications`, (message) => {
            console.log('[Notification Store] Received notification:', message)
            try {
              addNotification(message as Notification)
            } catch (e) {
              console.error('[Notification Store] Failed to add notification:', e)
            }
          })

          // 订阅未读数量更新 - 使用 userId
          wsClient.subscribe(`/user/${userId}/queue/unread-count`, (message) => {
            console.log('[Notification Store] Received unread count:', message)
            if (typeof message === 'object' && 'count' in message) {
              unreadCount.value = (message as { count: number }).count
            }
          })

          // 连接成功后获取一次未读数量
          fetchUnreadCount()

          // 订阅导出任务更新
          try {
            console.log('[Notification Store] Calling exportStore.subscribeExportTasks()')
            const exportStore = useExportStore()
            exportStore.subscribeExportTasks()
          } catch (e) {
            console.error('[Notification Store] Failed to subscribe to export tasks:', e)
          }
        } catch (e) {
          console.error('[Notification Store] Failed to subscribe to WebSocket topics:', e)
        }
      },
      onDisconnect: () => {
        console.log('[Notification Store] WebSocket disconnected')
        wsConnected.value = false
        // 断开导出任务订阅
        try {
          const exportStore = useExportStore()
          exportStore.unsubscribeExportTasks()
        } catch (e) {
          console.error('[Notification Store] Failed to unsubscribe export tasks:', e)
        }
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
    wsClient.disconnect()
    wsConnected.value = false
  }

  // 播放通知声音
  const playNotificationSound = (notification?: Notification) => {
    if (!soundEnabled.value) return

    // 尝试播放音频文件
    const audio = new Audio('/sounds/notification.wav')
    audio.volume = 0.3
    audio.play().catch(() => {
      // 忽略音频播放错误，使用浏览器通知作为备选
      showBrowserNotification(notification)
    })

    // 同时显示浏览器通知
    showBrowserNotification(notification)
  }

  // 显示浏览器通知
  const showBrowserNotification = (notification?: Notification) => {
    if (!('Notification' in window) || Notification.permission !== 'granted') {
      return
    }

    // 简化版本，直接使用通知的标题和内容
    const title = notification?.title || '通知'
    const body = notification?.content || '暂无内容'

    new Notification(title, {
      body,
      icon: '/favicon.ico',
      tag: notification?.id || 'notification',
      requireInteraction: notification?.priority === 'urgent'
    })
  }

  const toggleSound = () => {
    soundEnabled.value = !soundEnabled.value
  }

  const setFilterType = (type: FilterType) => {
    filterType.value = type
  }

  return {
    // 状态
    notifications,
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
    connectWebSocket,
    disconnectWebSocket,
    toggleSound,
    setFilterType
  }
})
