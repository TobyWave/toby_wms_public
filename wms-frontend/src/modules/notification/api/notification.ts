import request from '@/utils/request'
import type { Notification } from '@/types/notification'

// 获取通知列表
export const getNotifications = async (params: {
  pageNum?: number
  pageSize?: number
  unreadOnly?: boolean
  type?: string
  priority?: string
  keyword?: string
}) => {
  // 检查是否有 token，没有则直接返回模拟数据
  const token = localStorage.getItem('token')
  if (!token) {
    console.log('未登录，使用模拟数据')
    return {
      records: mockNotifications.map(n => ({
        ...n,
        createdTime: n.createdAt
      })),
      total: mockNotifications.length,
      current: 1,
      size: params?.pageSize || 20
    }
  }

  try {
    return await request.post<{
      records: Notification[]
      total: number
      current: number
      size: number
    }>('/sys/notifications/page', params)
  } catch (error) {
    console.warn('后端API调用失败，使用模拟数据')
    // 返回模拟数据格式
    return {
      records: mockNotifications.map(n => ({
        ...n,
        // 确保字段名与后端一致
        createdTime: n.createdAt
      })),
      total: mockNotifications.length,
      current: 1,
      size: params?.pageSize || 20
    }
  }
}

// 获取未读数量
export const getUnreadCount = async () => {
  // 检查是否有 token，没有则直接返回模拟数据
  const token = localStorage.getItem('token')
  if (!token) {
    console.log('未登录，使用模拟未读数量')
    return mockNotifications.filter(n => !n.isRead).length
  }

  try {
    return await request.get<number>('/sys/notifications/unread-count')
  } catch (error) {
    console.warn('获取未读数量失败，使用模拟数据')
    return mockNotifications.filter(n => !n.isRead).length
  }
}

// 根据ID获取通知
export const getNotificationById = (id: string | number) => {
  return request.post<Notification>('/sys/notifications/get-by-id', { notificationId: id })
}

// 标记为已读
export const markAsRead = async (id: string | number) => {
  try {
    return await request.post(`/sys/notifications/${id}/read`, {})
  } catch (error) {
    console.warn('标记已读失败，仅更新本地状态')
    return {}
  }
}

// 全部标记为已读
export const markAllAsRead = async () => {
  try {
    return await request.post('/sys/notifications/read-all', {})
  } catch (error) {
    console.warn('全部标记已读失败，仅更新本地状态')
    return {}
  }
}

// 删除通知
export const deleteNotification = async (id: string | number) => {
  console.log('[Notification API] Deleting notification:', id)
  try {
    const result = await request.post('/sys/notifications/delete', { notificationId: id })
    console.log('[Notification API] Delete result:', result)
    return result
  } catch (error) {
    console.error('[Notification API] Delete failed:', error)
    console.warn('删除通知失败，仅更新本地状态')
    return {}
  }
}

// 批量删除通知
export const batchDeleteNotifications = async (ids: (string | number)[]) => {
  try {
    return await request.post('/sys/notifications/batch-delete', { notificationIds: ids })
  } catch (error) {
    console.warn('批量删除失败，仅更新本地状态')
    return {}
  }
}

// 获取统计信息
export const getStatistics = () => {
  return request.get<{
    total: number
    unread: number
    actionable: number
    read: number
  }>('/sys/notifications/statistics')
}

// 删除所有已读通知
export const deleteAllReadNotifications = () => {
  return request.post('/sys/notifications/delete-all-read', {})
}

// 创建通知（管理员/系统调用）
export const createNotification = (data: {
  userId?: number  // 接收通知的用户ID，如果不传则默认为当前登录用户
  type: string
  priority: string
  category: string
  title: string
  content: string
  link?: string
  linkText?: string
  linkType?: string
  linkTarget?: string
  menuId?: number
  titleParams?: Record<string, any>
  contentParams?: Record<string, any>
  data?: Record<string, any>
}) => {
  // 如果没有提供 userId，尝试从 localStorage 获取
  let userId = data.userId
  if (!userId) {
    const userInfoStr = localStorage.getItem('userInfo')
    if (userInfoStr) {
      try {
        const userInfo = JSON.parse(userInfoStr)
        userId = userInfo.id
      } catch (e) {
        console.warn('Failed to parse userInfo from localStorage')
      }
    }
    // 如果还是找不到，默认使用 1（管理员）
    if (!userId) {
      userId = 1
    }
  }

  return request.post<{ id: number }>('/sys/notifications/internal/create', {
    ...data,
    userId
  })
}

// ==================== 多目标通知API ====================

// 创建通知（支持多种目标类型）
export const createNotificationTarget = (data: {
  targetType: 'USER' | 'ROLE' | 'ALL'
  targetId?: string | number  // 当targetType=USER时为用户ID，当targetType=ROLE时为角色ID
  type: string
  title: string
  content: string
  titleParams?: string
  contentParams?: string
  link?: string
  linkText?: string
  linkType?: string
  linkTarget?: string
  menuId?: number
  priority?: string
  category?: string
  data?: string
}) => {
  return request.post<{
    targetType: string
    targetId: string | null
    batchId: number
    totalCount: number
    successCount: number
    failedCount: number
    failedUserIds?: number[]
    errorMessage?: string
  }>('/sys/notifications/create', data)
}

// 按角色发送通知
export const sendToRole = (roleId: string, data: {
  type: string
  title: string
  content: string
  priority?: string
  category?: string
  link?: string
  linkText?: string
}) => {
  return request.post<{
    targetType: string
    targetId: number | null
    batchId: number
    totalCount: number
    successCount: number
    failedCount: number
  }>(`/sys/notifications/send-to-role?roleId=${roleId}`, data)
}

// 全员广播
export const broadcast = (data: {
  type: string
  title: string
  content: string
  priority?: string
  category?: string
  link?: string
  linkText?: string
}) => {
  return request.post<{
    targetType: string
    targetId: null
    batchId: number
    totalCount: number
    successCount: number
    failedCount: number
  }>('/sys/notifications/broadcast', data)
}

// 查询任务状态
export const getTaskStatus = (batchId: number) => {
  return request.get<{
    batchId: number
    status: 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED'
    totalCount: number
    processedCount: number
    successCount: number
    failedCount: number
    progress: number
    errorMessage?: string
    createdTime: number
    completedTime?: number
  }>(`/sys/notifications/task/${batchId}`)
}

// 模拟数据（开发演示用）
export const mockNotifications: Notification[] = [
  {
    id: '1',
    type: 'warning',
    title: 'notification.inventoryWarning.title',
    titleParams: { warehouse: 'A仓库' },
    content: 'notification.inventoryWarning.content',
    contentParams: { capacity: 90 },
    link: '/inventory',
    linkText: 'notification.viewDetails',
    isRead: false,
    priority: 'urgent',
    createdAt: new Date(Date.now() - 2 * 60 * 1000).toISOString(),
    category: 'actionable'
  },
  {
    id: '2',
    type: 'task',
    title: 'notification.pendingApproval.title',
    titleParams: { orderNo: '2024001' },
    content: 'notification.pendingApproval.content',
    link: '/approvals',
    linkText: 'notification.handleNow',
    isRead: false,
    priority: 'high',
    createdAt: new Date(Date.now() - 15 * 60 * 1000).toISOString(),
    category: 'actionable'
  },
  {
    id: '3',
    type: 'info',
    title: 'notification.maintenance.title',
    content: 'notification.maintenance.content',
    link: '/announcements',
    linkText: 'notification.viewDetails',
    isRead: false,
    priority: 'normal',
    createdAt: new Date(Date.now() - 60 * 60 * 1000).toISOString(),
    category: 'informational'
  },
  {
    id: '4',
    type: 'success',
    title: 'notification.passwordChanged.title',
    content: 'notification.passwordChanged.content',
    isRead: true,
    priority: 'low',
    createdAt: new Date(Date.now() - 2 * 60 * 60 * 1000).toISOString(),
    category: 'informational'
  }
]
