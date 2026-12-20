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
  type Page = { records: Notification[]; total: number; current: number; size: number }
  return request.post<Page, Page>('/sys/notifications/page', params)
}

// 获取未读数量
export const getUnreadCount = () => request.get<number, number>('/sys/notifications/unread-count')

// 根据ID获取通知
export const getNotificationById = (id: string | number) => {
  return request.post<Notification>('/sys/notifications/get-by-id', { notificationId: id })
}

// 写入失败时由调用方保留原有列表及未读数。
export const markAsRead = (id: string | number) =>
  request.post(`/sys/notifications/${id}/read`, {})

export const markAllAsRead = () => request.post('/sys/notifications/read-all', {})

export const deleteNotification = (id: string | number) =>
  request.post('/sys/notifications/delete', { notificationId: id })

export const batchDeleteNotifications = (ids: (string | number)[]) =>
  request.post('/sys/notifications/batch-delete', { notificationIds: ids })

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
