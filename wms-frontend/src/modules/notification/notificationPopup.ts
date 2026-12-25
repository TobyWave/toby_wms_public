import { ElNotification } from 'element-plus'
import i18n from '@/locales'
import { noticePriority } from './notificationGroups'
import type { Notification } from '@/types/notification'

type TranslateFn = (key: string, params?: Record<string, unknown>) => string
type PopupType = 'success' | 'warning' | 'info' | 'error'
type RawNotification = Record<string, any>

export function safeParseJson<T = Record<string, any>>(value: unknown): T | undefined {
  if (value === null || value === undefined || value === '') return undefined
  if (typeof value === 'object') return value as T
  if (typeof value !== 'string') return undefined
  try {
    return JSON.parse(value) as T
  } catch (e) {
    console.warn('Failed to parse JSON:', value, e)
    return undefined
  }
}

export function normalizeNotification(item: RawNotification): Notification {
  try {
    return {
      id: String(item.id || Date.now()),
      type: item.type || 'info',
      title: item.title || '通知',
      titleParams: safeParseJson(item.titleParams),
      content: item.content || '',
      contentParams: safeParseJson(item.contentParams),
      link: item.link,
      linkText: item.linkText,
      linkType: item.linkType,
      linkTarget: item.linkTarget,
      menuId: item.menuId,
      isRead: Boolean(item.isRead),
      priority: item.priority || 'normal',
      category: item.category || 'informational',
      data: safeParseJson(item.data),
      createdAt: item.createdTime || item.createdAt || new Date().toISOString()
    }
  } catch (parseError) {
    console.error('Failed to parse notification item:', item, parseError)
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
}

export function popupTypeFor(notification: Notification): PopupType {
  const priority = noticePriority(notification)
  if (priority === 'urgent' || notification.type === 'error') return 'error'
  if (priority === 'high' || notification.type === 'warning' || notification.type === 'task') return 'warning'
  if (notification.type === 'success') return 'success'
  return 'info'
}

export const POPUP_DURATION_MS = 3000

export function popupDurationFor(_notification: Notification): number {
  return POPUP_DURATION_MS
}

export function formatNotificationPopup(notification: Notification, t: TranslateFn = (key, params) => i18n.global.t(key, params || {})) {
  const priority = noticePriority(notification)
  const rawTitle = t(notification.title || 'notification.title', notification.titleParams || {})
  const title = priority === 'urgent' || priority === 'high'
    ? `${t('notification.priority.' + priority)} · ${rawTitle}`
    : rawTitle
  const message = notification.content
    ? t(notification.content, notification.contentParams || {})
    : ''
  return { title, message }
}

export function showNotificationPopup(
  notification: Notification,
  onClick?: (notification: Notification) => void,
  t?: TranslateFn
) {
  const { title, message } = formatNotificationPopup(notification, t)
  const handle = ElNotification({
    title,
    message,
    type: popupTypeFor(notification),
    position: 'bottom-right',
    duration: popupDurationFor(notification),
    onClick: () => {
      handle.close()
      onClick?.(notification)
    }
  })
  return handle
}
