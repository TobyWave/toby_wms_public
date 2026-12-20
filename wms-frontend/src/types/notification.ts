// 通知类型
export type NotificationType = 'system' | 'task' | 'warning' | 'error' | 'success' | 'info'

// 优先级
export type NotificationPriority = 'low' | 'normal' | 'high' | 'urgent'

// 链接类型
export type NotificationLinkType = 'menu' | 'custom'

// 打开方式
export type NotificationLinkTarget = 'current' | 'new'

// 通知对象接口
export interface Notification {
  id: string;                    // 通知ID
  type: NotificationType;        // 通知类型
  title: string;                 // 标题（支持i18n key）
  titleParams?: Record<string, any>; // 标题参数
  content: string;               // 内容（支持i18n key）
  contentParams?: Record<string, any>; // 内容参数
  link?: string;                 // 跳转链接/路由
  linkText?: string;             // 链接文本
  linkType?: NotificationLinkType; // 链接类型
  linkTarget?: NotificationLinkTarget; // 打开方式
  menuId?: number;               // 菜单ID（当linkType=menu时使用）
  isRead: boolean;               // 是否已读
  priority: NotificationPriority; // 优先级
  createdAt: string;             // 创建时间 ISO格式
  data?: Record<string, any>;    // 额外数据
  category?: string;             // 分类（可操作/信息性）
}

// 通知列表响应
export interface NotificationListResponse {
  list: Notification[];
  total: number;
  unreadCount: number;
}

// WebSocket 通知消息
export interface WSNotificationMessage {
  type: 'notification' | 'unread_count';
  data: Notification | { count: number };
}
