<template>
  <div class="notification-center">
    <el-popover
      :width="380"
      trigger="click"
      placement="bottom"
      :visible="popoverVisible"
      @show="handlePopoverShow"
      @hide="handlePopoverHide"
    >
      <template #reference>
        <div class="notification-trigger" @click="togglePopover">
          <el-badge
            :value="displayBadgeValue"
            :hidden="unreadCount === 0"
            :max="99"
            class="notification-badge"
          >
            <el-icon :size="20" :class="notificationIconClass">
              <Bell v-if="unreadCount === 0" />
              <BellFilled v-else />
            </el-icon>
          </el-badge>
        </div>
      </template>

      <div class="notification-panel">
        <!-- 面板头部 -->
        <div class="panel-header">
          <div class="header-left">
            <span class="title">{{ t('notification.title') }}</span>
            <el-tag v-if="unreadCount > 0" size="small" type="danger">
              {{ unreadCount }} {{ t('notification.unread') }}
            </el-tag>
          </div>
          <div class="header-right">
            <el-tooltip :content="t('notification.markAllRead')" placement="top">
              <el-button
                link
                :disabled="unreadCount === 0"
                @click="handleMarkAllRead"
              >
                <el-icon><Select /></el-icon>
              </el-button>
            </el-tooltip>
            <el-tooltip :content="t('notification.sound')" placement="top">
              <el-button link @click="toggleSound">
                <el-icon>
                  <Bell v-if="!soundEnabled" />
                  <MuteNotification v-else />
                </el-icon>
              </el-button>
            </el-tooltip>
          </div>
        </div>

        <!-- 分类筛选 -->
        <div class="panel-tabs">
          <el-radio-group v-model="filterType" size="small" @change="handleFilterChange">
            <el-radio-button value="all">{{ t('notification.filter.all') }}</el-radio-button>
            <el-radio-button value="unread">{{ t('notification.filter.unread') }}</el-radio-button>
            <el-radio-button value="urgent">{{ t('notification.filter.urgent') }}</el-radio-button>
          </el-radio-group>
        </div>

        <!-- 通知列表 -->
        <el-scrollbar max-height="400px" class="notification-list">
          <div v-if="loading" class="loading-container">
            <el-icon class="is-loading"><Loading /></el-icon>
          </div>

          <div v-else-if="displayNotifications.length === 0" class="empty-container">
            <el-empty :description="t('notification.empty')" :image-size="80">
              <el-button type="primary" link @click="fetchNotifications">
                {{ t('notification.refresh') }}
              </el-button>
            </el-empty>
          </div>

          <template v-else>
            <!-- 可操作通知 -->
            <div v-if="actionableNotifications.length > 0" class="notification-section">
              <div class="section-title">
                <el-icon><Warning /></el-icon>
                {{ t('notification.actionable') }}
              </div>
              <div
                v-for="notification in actionableNotifications"
                :key="notification.id"
                class="notification-item"
                :class="{ 'is-read': notification.isRead, 'is-urgent': notification.priority === 'urgent' }"
                @click="handleNotificationClick(notification)"
              >
                <div class="notification-icon">
                  <el-icon :size="20" :class="`type-${notification.type}`">
                    <component :is="getTypeIcon(notification.type)" />
                  </el-icon>
                </div>
                <div class="notification-content">
                  <div class="notification-title">
                    {{ t(notification.title, notification.titleParams || {}) }}
                  </div>
                  <div class="notification-desc">
                    {{ t(notification.content, notification.contentParams || {}) }}
                  </div>
                  <div class="notification-meta">
                    <span class="time">{{ formatTime(notification.createdAt) }}</span>
                    <span v-if="notification.linkText" class="link-text">
                      {{ t(notification.linkText) }}
                    </span>
                  </div>
                </div>
                <div class="notification-actions">
                  <el-dropdown trigger="click" @command="(cmd: string) => handleActionCommand(cmd, notification.id)">
                    <el-icon class="more-icon"><MoreFilled /></el-icon>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item command="read" v-if="!notification.isRead">
                          {{ t('notification.markRead') }}
                        </el-dropdown-item>
                        <el-dropdown-item command="delete">
                          {{ t('notification.delete') }}
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </div>
              </div>
            </div>

            <!-- 信息性通知 -->
            <div v-if="informationalNotifications.length > 0" class="notification-section">
              <div class="section-title">
                <el-icon><InfoFilled /></el-icon>
                {{ t('notification.informational') }}
              </div>
              <div
                v-for="notification in informationalNotifications"
                :key="notification.id"
                class="notification-item"
                :class="{ 'is-read': notification.isRead }"
                @click="handleNotificationClick(notification)"
              >
                <div class="notification-icon">
                  <el-icon :size="20" :class="`type-${notification.type}`">
                    <component :is="getTypeIcon(notification.type)" />
                  </el-icon>
                </div>
                <div class="notification-content">
                  <div class="notification-title">
                    {{ t(notification.title, notification.titleParams || {}) }}
                  </div>
                  <div class="notification-meta">
                    <span class="time">{{ formatTime(notification.createdAt) }}</span>
                  </div>
                </div>
              </div>
            </div>
          </template>
        </el-scrollbar>

        <!-- 面板底部 -->
        <div class="panel-footer">
          <el-button text @click="openAllNotificationsDialog">
            {{ t('notification.viewAll') }}
          </el-button>
        </div>
      </div>
    </el-popover>

    <!-- 全部通知对话框 -->
    <el-dialog
      v-model="allNotificationsVisible"
      :title="t('notification.title')"
      width="80%"
      :close-on-click-modal="false"
      class="all-notifications-dialog"
    >
      <!-- 统计卡片 -->
      <el-row :gutter="20" class="stats-row">
        <el-col :span="6">
          <div class="stat-item">
            <div class="stat-icon" style="background: #ecf5ff; color: #409eff;">
              <el-icon :size="24"><Bell /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-label">{{ t('notification.stats.total') }}</div>
              <div class="stat-value">{{ notifications.length }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item">
            <div class="stat-icon" style="background: #fef0f0; color: #f56c6c;">
              <el-icon :size="24"><Warning /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-label">{{ t('notification.stats.unread') }}</div>
              <div class="stat-value">{{ unreadCount }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item">
            <div class="stat-icon" style="background: #fff0e6; color: #e6a23c;">
              <el-icon :size="24"><Clock /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-label">{{ t('notification.stats.actionable') }}</div>
              <div class="stat-value">{{ actionableCount }}</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-item">
            <div class="stat-icon" style="background: #f0f9ff; color: #67c23a;">
              <el-icon :size="24"><CircleCheck /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-label">{{ t('notification.stats.read') }}</div>
              <div class="stat-value">{{ readCount }}</div>
            </div>
          </div>
        </el-col>
      </el-row>

      <!-- 搜索和筛选 -->
      <div class="toolbar">
        <el-input
          v-model="searchText"
          :placeholder="t('notification.search.placeholder')"
          style="width: 300px;"
          clearable
          @input="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-select
          v-model="filterTypeDialog"
          :placeholder="t('notification.filter.allTypes')"
          style="width: 150px; margin-left: 12px;"
          @change="handleFilterChange"
        >
          <el-option :label="t('notification.filter.all')" value="all" />
          <el-option :label="t('notification.filter.unread')" value="unread" />
          <el-option :label="t('notification.filter.urgent')" value="urgent" />
          <el-option :label="t('notification.types.system')" value="system" />
          <el-option :label="t('notification.types.task')" value="task" />
          <el-option :label="t('notification.types.warning')" value="warning" />
          <el-option :label="t('notification.types.error')" value="error" />
          <el-option :label="t('notification.types.success')" value="success" />
          <el-option :label="t('notification.types.info')" value="info" />
        </el-select>
        <div style="flex: 1;"></div>
        <el-button v-if="selectedIds.length > 0" type="danger" :icon="Delete" @click="handleBatchDelete">
          {{ t('notification.batchDelete', { n: selectedIds.length }) }}
        </el-button>
        <el-button :icon="Select" @click="handleMarkAllRead">
          {{ t('notification.markAllRead') }}
        </el-button>
        <el-button :icon="Refresh" @click="fetchNotifications">
          {{ t('notification.refresh') }}
        </el-button>
        <el-dropdown @command="handleMoreCommand">
          <el-button :icon="MoreFilled">
            <el-icon class="el-icon--right"><arrow-down /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="deleteAllRead">
                {{ t('notification.deleteAllRead') }}
              </el-dropdown-item>
              <el-dropdown-item command="enableBrowserNotification" :disabled="browserNotificationEnabled">
                {{ browserNotificationEnabled ? t('notification.browserNotificationEnabled') : t('notification.enableBrowserNotification') }}
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>

      <!-- 通知列表表格 -->
      <el-table
        ref="tableRef"
        v-loading="loading"
        :data="paginatedNotifications"
        @selection-change="handleSelectionChange"
        max-height="500"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column :label="t('notification.table.type')" width="80">
          <template #default="{ row }">
            <el-icon :size="20" :class="`type-${row.type}`">
              <component :is="getTypeIcon(row.type)" />
            </el-icon>
          </template>
        </el-table-column>
        <el-table-column :label="t('notification.table.title')" min-width="300">
          <template #default="{ row }">
            <div class="notification-cell" :class="{ 'is-read': row.isRead }">
              <div class="notification-title">
                <el-tag v-if="row.priority === 'urgent'" size="small" type="danger" style="margin-right: 8px;">
                  {{ t('notification.priority.urgent') }}
                </el-tag>
                {{ t(row.title, row.titleParams || {}) }}
              </div>
              <div class="notification-desc">
                {{ t(row.content, row.contentParams || {}) }}
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column :label="t('notification.table.category')" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.category === 'actionable'" type="warning" size="small">
              {{ t('notification.actionable') }}
            </el-tag>
            <el-tag v-else type="info" size="small">
              {{ t('notification.informational') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('notification.table.time')" width="150">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('notification.table.status')" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.isRead" type="success" size="small">
              {{ t('notification.status.read') }}
            </el-tag>
            <el-tag v-else type="danger" size="small">
              {{ t('notification.status.unread') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('notification.table.operation')" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="!row.isRead"
              link
              type="primary"
              @click="handleMarkAsRead(row.id)"
            >
              {{ t('notification.markRead') }}
            </el-button>
            <el-button
              v-if="row.link"
              link
              type="primary"
              @click="handleNavigate(row)"
            >
              {{ t('notification.viewDetails') }}
            </el-button>
            <el-button
              link
              type="danger"
              @click="handleDelete(row.id)"
            >
              {{ t('notification.delete') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="filteredNotifications.length"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 20px; justify-content: flex-end;"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox, type TableInstance } from 'element-plus'
import {
  Bell,
  BellFilled,
  Select,
  MuteNotification,
  Warning,
  InfoFilled,
  MoreFilled,
  Loading,
  CircleCheck,
  CircleClose,
  Clock,
  Delete,
  Refresh,
  Search,
  ArrowDown
} from '@element-plus/icons-vue'
import { useNotificationStore } from '@/store/modules/notification'
import { useUserStore } from '@/store/modules/user'
import { storeToRefs } from 'pinia'
import type { Notification, NotificationType } from '@/types/notification'

const { t } = useI18n()
const router = useRouter()
const notificationStore = useNotificationStore()
const userStore = useUserStore()

const {
  notifications,
  unreadCount,
  loading,
  soundEnabled,
  actionableNotifications,
  informationalNotifications
} = storeToRefs(notificationStore)

const popoverVisible = ref(false)
const allNotificationsVisible = ref(false)
const searchText = ref('')
const filterType = ref<NotificationType | 'all' | 'unread' | 'urgent'>('all')
const filterTypeDialog = ref<NotificationType | 'all' | 'unread' | 'urgent'>('all')
const selectedIds = ref<string[]>([])
const currentPage = ref(1)
const pageSize = ref(20)
const browserNotificationEnabled = ref(false)
const tableRef = ref<TableInstance>()

// 统计数据
const readCount = computed(() => notifications.value.filter((n: Notification) => n.isRead).length)
const actionableCount = computed(() => notifications.value.filter((n: Notification) => n.category === 'actionable' && !n.isRead).length)

// 显示徽章值
const displayBadgeValue = computed(() => {
  if (unreadCount.value === 0) return ''
  if (unreadCount.value > 99) return '99+'
  return unreadCount.value
})

// 通知图标样式
const notificationIconClass = computed(() => {
  if (unreadCount.value === 0) return 'icon-default'
  if (notificationStore.urgentNotifications.length > 0) return 'icon-urgent'
  return 'icon-unread'
})

// 过滤后的通知（下拉面板使用 - 只显示前几条）
const displayNotifications = computed(() => {
  let filtered = notifications.value

  // 按类型筛选
  if (filterType.value === 'unread') {
    filtered = filtered.filter((n: Notification) => !n.isRead)
  } else if (filterType.value === 'urgent') {
    filtered = filtered.filter((n: Notification) => n.priority === 'urgent')
  } else if (filterType.value !== 'all') {
    filtered = filtered.filter((n: Notification) => n.type === filterType.value)
  }

  // 按时间倒序，只取前5条
  return filtered.sort((a: Notification, b: Notification) => {
    return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
  }).slice(0, 5)
})

// 过滤后的通知（对话框使用 - 支持搜索）
const filteredNotifications = computed(() => {
  let filtered = notifications.value

  // 文本搜索
  if (searchText.value) {
    const search = searchText.value.toLowerCase()
    filtered = filtered.filter((n: Notification) => {
      const title = t(n.title, n.titleParams || {}).toLowerCase()
      const content = t(n.content, n.contentParams || {}).toLowerCase()
      return title.includes(search) || content.includes(search)
    })
  }

  // 类型筛选
  if (filterTypeDialog.value === 'unread') {
    filtered = filtered.filter((n: Notification) => !n.isRead)
  } else if (filterTypeDialog.value === 'urgent') {
    filtered = filtered.filter((n: Notification) => n.priority === 'urgent')
  } else if (filterTypeDialog.value !== 'all') {
    filtered = filtered.filter((n: Notification) => n.type === filterTypeDialog.value)
  }

  return filtered.sort((a: Notification, b: Notification) => {
    return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
  })
})

// 分页后的通知
const paginatedNotifications = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return filteredNotifications.value.slice(start, end)
})

// 获取类型图标
const getTypeIcon = (type: NotificationType) => {
  const iconMap: Record<string, any> = {
    system: InfoFilled,
    task: Warning,
    warning: Warning,
    error: CircleClose,
    success: CircleCheck,
    info: InfoFilled
  }
  return iconMap[type] || InfoFilled
}

// 格式化时间
const formatTime = (dateStr: string) => {
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  const seconds = Math.floor(diff / 1000)
  const minutes = Math.floor(seconds / 60)
  const hours = Math.floor(minutes / 60)
  const days = Math.floor(hours / 24)

  if (seconds < 60) return t('notification.time.justNow')
  if (minutes < 60) return t('notification.time.minutesAgo', { n: minutes })
  if (hours < 24) return t('notification.time.hoursAgo', { n: hours })
  if (days < 7) return t('notification.time.daysAgo', { n: days })

  return date.toLocaleDateString()
}

// 事件处理
const togglePopover = () => {
  popoverVisible.value = !popoverVisible.value
}

const handlePopoverShow = () => {
  // 只在用户已登录时获取通知
  if (userStore.isLogin) {
    fetchNotifications()
  }
}

const handlePopoverHide = () => {
  filterType.value = 'all'
}

const openAllNotificationsDialog = () => {
  popoverVisible.value = false
  // 打开全部通知对话框
  allNotificationsVisible.value = true
}

const fetchNotifications = async () => {
  // 只在用户已登录时调用 API
  if (userStore.isLogin) {
    await notificationStore.fetchNotifications()
  } else {
    // 未登录时使用模拟数据
    await notificationStore.fetchNotifications()
  }
}

const handleFilterChange = () => {
  currentPage.value = 1
}

const handleSearch = () => {
  currentPage.value = 1
}

const handleSelectionChange = (selection: Notification[]) => {
  selectedIds.value = selection.map(n => n.id)
}

const handleMarkAsRead = async (id: string) => {
  await notificationStore.markAsRead(id)
}

const handleMarkAllRead = async () => {
  await notificationStore.markAllAsRead()
}

const handleDelete = async (id: string) => {
  await notificationStore.deleteNotification(id)
}

const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm(
      t('notification.batchDeleteConfirm', { n: selectedIds.value.length }),
      t('notification.batchDeleteTitle'),
      {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        type: 'warning'
      }
    )

    for (const id of selectedIds.value) {
      await notificationStore.deleteNotification(id)
    }
    selectedIds.value = []
    tableRef.value?.clearSelection()
    ElMessage.success(t('notification.batchDeleteSuccess'))
  } catch {
    // 用户取消
  }
}

const handleNotificationClick = async (notification: Notification) => {
  // 标记为已读
  if (!notification.isRead) {
    await notificationStore.markAsRead(notification.id)
  }

  // 根据链接类型决定是否跳转
  const linkType = notification.linkType || 'custom'

  // 菜单类型或有链接的通知都需要跳转
  if (linkType === 'menu' || notification.link) {
    handleNavigation(notification)
    popoverVisible.value = false
  }
}

const handleActionCommand = async (command: string, id: string) => {
  if (command === 'read') {
    await notificationStore.markAsRead(id)
  } else if (command === 'delete') {
    await notificationStore.deleteNotification(id)
  }
}

const handleNavigate = (notification: Notification) => {
  if (!notification.isRead) {
    notificationStore.markAsRead(notification.id)
  }
  if (notification.link) {
    handleNavigation(notification)
  }
}

// 处理导航跳转
const handleNavigation = (notification: Notification) => {
  const link = notification.link
  const linkType = notification.linkType || 'custom'
  const linkTarget = notification.linkTarget || 'current'

  if (linkType === 'menu') {
    // 菜单类型 - 通过事件通知 MainView 打开标签页
    const menuId = notification.menuId
    if (menuId) {
      // 发送自定义事件，让 MainView 处理
      window.dispatchEvent(new CustomEvent('open-menu-tab', {
        detail: { menuId, link }
      }))
    }
  } else {
    // 自定义链接类型
    if (!link) {
      return
    }
    if (linkTarget === 'new') {
      // 新标签页打开
      const url = link.startsWith('http') ? link : `${window.location.origin}${window.location.pathname}#${link}`
      window.open(url, '_blank')
    } else {
      // 当前标签页打开
      router.push(link)
    }
  }
}

const handleMoreCommand = async (command: string) => {
  switch (command) {
    case 'deleteAllRead':
      try {
        await ElMessageBox.confirm(
          t('notification.deleteAllReadConfirm'),
          t('notification.deleteAllReadTitle'),
          {
            confirmButtonText: t('common.confirm'),
            cancelButtonText: t('common.cancel'),
            type: 'warning'
          }
        )
        const readNotifications = notifications.value.filter((n: Notification) => n.isRead)
        for (const n of readNotifications) {
          await notificationStore.deleteNotification(n.id)
        }
        ElMessage.success(t('notification.deleteAllReadSuccess'))
      } catch {
        // 用户取消
      }
      break
    case 'enableBrowserNotification':
      if ('Notification' in window) {
        const permission = await Notification.requestPermission()
        if (permission === 'granted') {
          browserNotificationEnabled.value = true
          ElMessage.success(t('notification.browserNotificationTest'))
          // 测试通知
          new Notification(t('notification.title'), {
            body: t('notification.empty'),
            icon: '/favicon.ico'
          })
        }
      } else {
        ElMessage.warning(t('notification.browserNotificationNotSupported'))
      }
      break
  }
}

const handleSizeChange = () => {
  currentPage.value = 1
}

const handleCurrentChange = () => {
  // 页码变化
}

const toggleSound = () => {
  notificationStore.toggleSound()
}

// 组件挂载时初始化
onMounted(async () => {
  // 初始化通知数据
  if (userStore.isLogin) {
    await fetchNotifications()
    // 连接 WebSocket 实时接收通知
    notificationStore.connectWebSocket()
  }
})

// 组件卸载时断开 WebSocket
onUnmounted(() => {
  // 不在这里断开，因为 NotificationCenter 是全局组件
  // notificationStore.disconnectWebSocket()
})
</script>

<style scoped lang="scss">
.notification-center {
  display: inline-block;
}

.notification-trigger {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.3s;

  &:hover {
    background: rgba(64, 158, 255, 0.1);

    .el-icon {
      color: #409eff;
    }
  }
}

.notification-badge {
  :deep(.el-badge__content) {
    transform: translateY(-50%) translateX(50%);
  }
}

.icon-default {
  color: #909399;
}

.icon-unread {
  color: #409eff;
  animation: ring 2s ease-in-out infinite;
}

.icon-urgent {
  color: #f56c6c;
  animation: ring 0.5s ease-in-out infinite;
}

@keyframes ring {
  0%, 100% { transform: rotate(0deg); }
  10%, 30% { transform: rotate(-10deg); }
  20%, 40% { transform: rotate(10deg); }
}

.notification-panel {
  .panel-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    border-bottom: 1px solid #ebeef5;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;

      .title {
        font-size: 16px;
        font-weight: 500;
      }
    }

    .header-right {
      display: flex;
      gap: 4px;
    }
  }

  .panel-tabs {
    padding: 8px 16px;
    border-bottom: 1px solid #ebeef5;

    :deep(.el-radio-group) {
      width: 100%;

      .el-radio-button {
        flex: 1;

        .el-radio-button__inner {
          width: 100%;
        }
      }
    }
  }

  .notification-list {
    .loading-container {
      display: flex;
      justify-content: center;
      padding: 40px 0;

      .el-icon {
        font-size: 32px;
        color: #409eff;
      }
    }

    .empty-container {
      padding: 20px 0;
    }
  }

  .notification-section {
    .section-title {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 8px 16px 4px;
      font-size: 12px;
      color: #909399;
    }
  }

  .notification-item {
    display: flex;
    gap: 12px;
    padding: 12px 16px;
    cursor: pointer;
    transition: all 0.2s;
    border-left: 3px solid transparent;

    &:hover {
      background: #f5f7fa;
    }

    &.is-urgent {
      border-left-color: #f56c6c;
      background: #fef0f0;
    }

    &.is-read {
      opacity: 0.6;
    }

    .notification-icon {
      flex-shrink: 0;

      .type-warning { color: #e6a23c; }
      .type-error { color: #f56c6c; }
      .type-success { color: #67c23a; }
      .type-info { color: #909399; }
      .type-system { color: #409eff; }
      .type-task { color: #e6a23c; }
    }

    .notification-content {
      flex: 1;
      min-width: 0;

      .notification-title {
        font-size: 14px;
        font-weight: 500;
        color: #303133;
        margin-bottom: 4px;
      }

      .notification-desc {
        font-size: 12px;
        color: #606266;
        margin-bottom: 4px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .notification-meta {
        display: flex;
        gap: 8px;
        font-size: 12px;
        color: #909399;

        .link-text {
          color: #409eff;
        }
      }
    }

    .notification-actions {
      flex-shrink: 0;

      .more-icon {
        color: #909399;
        transition: all 0.2s;

        &:hover {
          color: #409eff;
        }
      }
    }
  }

  .panel-footer {
    padding: 8px 16px;
    border-top: 1px solid #ebeef5;
    text-align: center;
  }
}

.all-notifications-dialog {
  .stats-row {
    margin-bottom: 20px;

    .stat-item {
      display: flex;
      align-items: center;
      padding: 16px;
      background: #f5f7fa;
      border-radius: 8px;
      transition: all 0.3s;

      &:hover {
        background: #ecf5ff;
        transform: translateY(-2px);
      }

      .stat-icon {
        width: 48px;
        height: 48px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        margin-right: 12px;
      }

      .stat-content {
        flex: 1;

        .stat-label {
          font-size: 12px;
          color: #909399;
          margin-bottom: 4px;
        }

        .stat-value {
          font-size: 20px;
          font-weight: 600;
          color: #303133;
        }
      }
    }
  }

  .toolbar {
    display: flex;
    align-items: center;
    margin-bottom: 16px;
    gap: 12px;

    .el-input {
      flex-shrink: 0;
    }
  }

  .notification-cell {
    &.is-read {
      opacity: 0.6;
    }

    .notification-title {
      font-weight: 500;
      color: #303133;
      margin-bottom: 4px;
    }

    .notification-desc {
      font-size: 12px;
      color: #606266;
    }
  }

  .type-warning { color: #e6a23c; }
  .type-error { color: #f56c6c; }
  .type-success { color: #67c23a; }
  .type-info { color: #909399; }
  .type-system { color: #409eff; }
  .type-task { color: #e6a23c; }
}
</style>
