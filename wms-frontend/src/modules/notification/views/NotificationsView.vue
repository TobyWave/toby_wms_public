<template>
  <div class="notifications-view">
    <el-card class="stats-card">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="stat-item">
            <div class="stat-icon" style="background: #ecf5ff; color: #409eff;">
              <el-icon :size="24"><Bell /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-label">{{ t('notification.stats.total') }}</div>
              <div class="stat-value">{{ totalNotifications }}</div>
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
    </el-card>

    <el-card class="main-card">
      <template #header>
        <div class="card-header">
          <div class="header-left">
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
              v-model="filterType"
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
          </div>
          <div class="header-right">
            <el-button
              v-if="selectedIds.length > 0"
              type="danger"
              :icon="Delete"
              @click="handleBatchDelete"
            >
              {{ t('notification.batchDelete', { n: selectedIds.length }) }}
            </el-button>
            <el-button :icon="Select" @click="handleMarkAllRead">
              {{ t('notification.markAllRead') }}
            </el-button>
            <el-button :icon="Refresh" @click="handleRefresh">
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
        </div>
      </template>

      <div class="table-container">
        <el-table
          ref="tableRef"
          v-loading="loading"
          :data="paginatedNotifications"
          @selection-change="handleSelectionChange"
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
                  {{ t(row.title, row.titleParams) }}
                </div>
                <div class="notification-desc">
                  {{ t(row.content, row.contentParams) }}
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
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox, type TableInstance } from 'element-plus'
import {
  Bell,
  Warning,
  Clock,
  CircleCheck,
  Search,
  Delete,
  Select,
  Refresh,
  MoreFilled,
  ArrowDown,
  CircleClose,
  InfoFilled
} from '@element-plus/icons-vue'
import { useNotificationStore } from '@/store/modules/notification'
import { storeToRefs } from 'pinia'
import type { Notification, NotificationType } from '@/types/notification'

const { t } = useI18n()
const router = useRouter()
const notificationStore = useNotificationStore()

const {
  notifications,
  unreadCount,
  loading
} = storeToRefs(notificationStore)

const tableRef = ref<TableInstance>()
const searchText = ref('')
const filterType = ref<NotificationType | 'all' | 'unread' | 'urgent'>('all')
const selectedIds = ref<string[]>([])
const currentPage = ref(1)
const pageSize = ref(20)
const browserNotificationEnabled = ref(false)

// 统计数据
const totalNotifications = computed(() => notifications.value.length)
const readCount = computed(() => notifications.value.filter((n: Notification) => n.isRead).length)
const actionableCount = computed(() => notifications.value.filter((n: Notification) => n.category === 'actionable' && !n.isRead).length)

// 过滤后的通知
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
  if (filterType.value === 'unread') {
    filtered = filtered.filter((n: Notification) => !n.isRead)
  } else if (filterType.value === 'urgent') {
    filtered = filtered.filter((n: Notification) => n.priority === 'urgent')
  } else if (filterType.value !== 'all') {
    filtered = filtered.filter((n: Notification) => n.type === filterType.value)
  }

  return filtered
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
const handleSearch = () => {
  currentPage.value = 1
}

const handleFilterChange = () => {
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
  ElMessage.success(t('notification.markAllReadSuccess'))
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

const handleNavigate = (notification: Notification) => {
  if (!notification.isRead) {
    notificationStore.markAsRead(notification.id)
  }
  if (notification.link) {
    router.push(notification.link)
  }
}

const handleRefresh = async () => {
  await notificationStore.fetchNotifications()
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
          ElMessage.success(t('notification.browserNotificationEnabled'))
          // 测试通知
          new Notification(t('notification.title'), {
            body: t('notification.browserNotificationTest'),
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

// 检查浏览器通知权限
onMounted(() => {
  if ('Notification' in window) {
    browserNotificationEnabled.value = Notification.permission === 'granted'
  }
})
</script>

<style scoped lang="scss">
.notifications-view {
  padding: 20px;

  .stats-card {
    margin-bottom: 20px;

    .stat-item {
      display: flex;
      align-items: center;
      padding: 20px;
      background: #f5f7fa;
      border-radius: 8px;
      transition: all 0.3s;

      &:hover {
        background: #ecf5ff;
        transform: translateY(-2px);
      }

      .stat-icon {
        width: 56px;
        height: 56px;
        border-radius: 12px;
        display: flex;
        align-items: center;
        justify-content: center;
        margin-right: 16px;
      }

      .stat-content {
        flex: 1;

        .stat-label {
          font-size: 14px;
          color: #909399;
          margin-bottom: 8px;
        }

        .stat-value {
          font-size: 24px;
          font-weight: 600;
          color: #303133;
        }
      }
    }
  }

  .main-card {
    .card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .header-left {
        display: flex;
        align-items: center;
      }

      .header-right {
        display: flex;
        gap: 8px;
      }
    }

    .table-container {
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
    }
  }
}

.type-warning { color: #e6a23c; }
.type-error { color: #f56c6c; }
.type-success { color: #67c23a; }
.type-info { color: #909399; }
.type-system { color: #409eff; }
.type-task { color: #e6a23c; }
</style>
