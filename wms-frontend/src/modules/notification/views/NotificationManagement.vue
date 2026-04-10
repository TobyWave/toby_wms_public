<template>
  <div class="notification-management">
    <el-row :gutter="20">
      <!-- 左侧：发送通知表单 -->
      <el-col :span="10">
        <el-card class="send-card">
          <template #header>
            <div class="card-header">
              <el-icon><Promotion /></el-icon>
              <span>{{ t('notification.send.pageTitle') }}</span>
            </div>
          </template>

          <el-form :model="sendForm" :rules="rules" ref="formRef" label-width="100px">
            <el-form-item :label="t('notification.send.targetType')" prop="targetType">
              <el-radio-group v-model="sendForm.targetType">
                <el-radio-button label="USER">{{ t('notification.send.targetTypeUser') }}</el-radio-button>
                <el-radio-button label="ROLE">{{ t('notification.send.targetTypeRole') }}</el-radio-button>
                <el-radio-button label="ALL">{{ t('notification.send.targetTypeAll') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>

            <el-form-item v-if="sendForm.targetType === 'USER'" :label="t('notification.send.selectUser')" prop="targetId">
              <el-select
                v-model="sendForm.targetId"
                filterable
                remote
                reserve-keyword
                :placeholder="t('notification.send.searchUserPlaceholder')"
                :remote-method="searchUsers"
                :loading="userSearchLoading"
                style="width: 100%"
                clearable
              >
                <el-option
                  v-for="user in userOptions"
                  :key="user.id"
                  :label="`${user.nickname || user.username} (${user.username})`"
                  :value="user.id"
                />
              </el-select>
            </el-form-item>

            <el-form-item v-if="sendForm.targetType === 'ROLE'" :label="t('notification.send.selectRole')" prop="targetId">
              <el-select
                v-model="sendForm.targetId"
                :placeholder="t('notification.send.selectRolePlaceholder')"
                style="width: 100%"
                :loading="roleLoading"
                clearable
                @visible-change="handleRoleSelectOpen"
              >
                <el-option
                  v-for="role in roleOptions"
                  :key="role.id"
                  :label="`${role.name} (${role.code})`"
                  :value="role.id"
                />
              </el-select>
            </el-form-item>

            <el-form-item v-if="sendForm.targetType === 'ALL'">
              <el-alert type="warning" :closable="false">
                {{ t('notification.send.broadcastWarning') }}
              </el-alert>
            </el-form-item>

            <el-form-item :label="t('notification.send.type')" prop="type">
              <el-select v-model="sendForm.type" :placeholder="t('notification.send.typePlaceholder')">
                <el-option :label="t('notification.types.system')" value="system" />
                <el-option :label="t('notification.types.task')" value="task" />
                <el-option :label="t('notification.types.warning')" value="warning" />
                <el-option :label="t('notification.types.error')" value="error" />
                <el-option :label="t('notification.types.success')" value="success" />
                <el-option :label="t('notification.types.info')" value="info" />
              </el-select>
            </el-form-item>

            <el-form-item :label="t('notification.send.priority')" prop="priority">
              <el-radio-group v-model="sendForm.priority">
                <el-radio-button label="low">{{ t('notification.priority.low') }}</el-radio-button>
                <el-radio-button label="normal">{{ t('notification.priority.normal') }}</el-radio-button>
                <el-radio-button label="high">{{ t('notification.priority.high') }}</el-radio-button>
                <el-radio-button label="urgent">{{ t('notification.priority.urgent') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>

            <el-form-item :label="t('notification.send.category')" prop="category">
              <el-radio-group v-model="sendForm.category">
                <el-radio-button label="actionable">{{ t('notification.actionable') }}</el-radio-button>
                <el-radio-button label="informational">{{ t('notification.informational') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>

            <el-form-item :label="t('notification.send.title')" prop="title">
              <el-input v-model="sendForm.title" :placeholder="t('notification.send.titlePlaceholder')" />
            </el-form-item>

            <el-form-item :label="t('notification.send.content')" prop="content">
              <el-input
                v-model="sendForm.content"
                type="textarea"
                :rows="4"
                :placeholder="t('notification.send.contentPlaceholder')"
              />
            </el-form-item>

            <el-form-item :label="t('notification.send.link')" prop="link">
              <el-input v-model="sendForm.link" :placeholder="t('notification.send.linkPlaceholder')">
                <template #prepend>
                  <el-select v-model="sendForm.linkType" style="width: 120px" @change="handleLinkTypeChange">
                    <el-option :label="t('notification.send.customLink')" value="custom" />
                    <el-option :label="t('notification.send.selectMenu')" value="menu" />
                  </el-select>
                </template>
              </el-input>
            </el-form-item>

            <!-- 选择菜单时显示菜单选择器（树形选择器） -->
            <el-form-item v-if="sendForm.linkType === 'menu'" :label="t('notification.send.selectMenu')" prop="menuId">
              <el-tree-select
                v-model="sendForm.menuId"
                :data="menuOptions"
                :props="treeSelectProps"
                filterable
                check-strictly
                :render-after-expand="false"
                :placeholder="t('notification.send.selectMenuPlaceholder')"
                style="width: 100%"
              >
                <template #default="{ data: node }">
                  <span class="tree-node-label">
                    <el-icon v-if="node.children && node.children.length > 0" style="margin-right: 4px;">
                      <Folder />
                    </el-icon>
                    <el-icon v-else style="margin-right: 4px;">
                      <Document />
                    </el-icon>
                    <span>{{ node.pageName }}</span>
                    <span v-if="node.url" class="tree-node-url">{{ node.url }}</span>
                  </span>
                </template>
              </el-tree-select>
            </el-form-item>

            <!-- 自定义链接时显示打开方式选择 -->
            <el-form-item v-if="sendForm.linkType === 'custom'" :label="t('notification.send.linkTarget')" prop="linkTarget">
              <el-radio-group v-model="sendForm.linkTarget">
                <el-radio-button label="current">{{ t('notification.send.openInCurrent') }}</el-radio-button>
                <el-radio-button label="new">{{ t('notification.send.openInNew') }}</el-radio-button>
              </el-radio-group>
            </el-form-item>

            <el-form-item :label="t('notification.send.linkText')" prop="linkText">
              <el-input v-model="sendForm.linkText" :placeholder="t('notification.send.linkTextPlaceholder')" />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" :loading="sending" @click="handleSend">
                <el-icon><Promotion /></el-icon>
                {{ t('notification.send.send') }}
              </el-button>
              <el-button @click="handleReset">{{ t('common.reset') }}</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 快捷模板 -->
        <el-card class="template-card" style="margin-top: 20px;">
          <template #header>
            <div class="card-header">
              <el-icon><DocumentCopy /></el-icon>
              <span>{{ t('notification.send.templates') }}</span>
            </div>
          </template>

          <el-space wrap>
            <el-button size="small" @click="useTemplate('inventory')">
              {{ t('notification.send.template.inventory') }}
            </el-button>
            <el-button size="small" @click="useTemplate('approval')">
              {{ t('notification.send.template.approval') }}
            </el-button>
            <el-button size="small" @click="useTemplate('maintenance')">
              {{ t('notification.send.template.maintenance') }}
            </el-button>
            <el-button size="small" @click="useTemplate('success')">
              {{ t('notification.send.template.success') }}
            </el-button>
          </el-space>
        </el-card>
      </el-col>

      <!-- 右侧：接收到的通知 -->
      <el-col :span="14">
        <el-card class="preview-card">
          <template #header>
            <div class="card-header">
              <el-icon><Bell /></el-icon>
              <span>{{ t('notification.send.receivedNotifications') }}</span>
              <el-tag type="info" size="small">{{ receivedNotifications.length }}</el-tag>
            </div>
          </template>

          <el-scrollbar max-height="600px">
            <el-empty v-if="receivedNotifications.length === 0" :description="t('notification.send.noNotifications')" />

            <div v-else class="notification-list">
              <div
                v-for="notification in receivedNotifications"
                :key="notification.id"
                class="notification-item"
                :class="{ 'is-urgent': notification.priority === 'urgent' }"
              >
                <div class="notification-icon">
                  <el-icon :size="24" :class="`type-${notification.type}`">
                    <component :is="getTypeIcon(notification.type)" />
                  </el-icon>
                </div>
                <div class="notification-content">
                  <div class="notification-header">
                    <span class="notification-title">{{ notification.title }}</span>
                    <el-tag v-if="notification.priority === 'urgent'" size="small" type="danger">
                      {{ t('notification.priority.urgent') }}
                    </el-tag>
                  </div>
                  <div class="notification-text">{{ notification.content }}</div>
                  <div class="notification-meta">
                    <span class="notification-time">{{ formatTime(notification.createdAt) }}</span>
                    <el-tag size="small" :type="notification.isRead ? 'success' : 'danger'">
                      {{ notification.isRead ? t('notification.status.read') : t('notification.status.unread') }}
                    </el-tag>
                  </div>
                </div>
                <div class="notification-actions">
                  <el-button
                    v-if="!notification.isRead"
                    link
                    type="primary"
                    size="small"
                    @click="markAsRead(notification.id)"
                  >
                    {{ t('notification.markRead') }}
                  </el-button>
                  <el-button
                    link
                    type="danger"
                    size="small"
                    @click="deleteNotification(notification.id)"
                  >
                    {{ t('notification.delete') }}
                  </el-button>
                </div>
              </div>
            </div>
          </el-scrollbar>
        </el-card>
      </el-col>
    </el-row>

    <!-- WebSocket 状态 -->
    <el-card class="ws-status-card" style="margin-top: 20px;">
      <template #header>
        <div class="card-header">
          <el-icon><Connection /></el-icon>
          <span>{{ t('notification.send.wsStatus') }}</span>
        </div>
      </template>

      <el-descriptions :column="4" border>
        <el-descriptions-item :label="t('notification.send.wsConnected')">
          <el-tag :type="wsConnected ? 'success' : 'danger'">
            {{ wsConnected ? t('notification.send.connected') : t('notification.send.disconnected') }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item :label="t('notification.send.wsUrl')">
          <code>{{ wsUrl }}</code>
        </el-descriptions-item>
        <el-descriptions-item :label="t('notification.send.userId')">
          <code>{{ userId }}</code>
        </el-descriptions-item>
        <el-descriptions-item :label="t('notification.send.soundEnabled')">
          <el-tag :type="soundEnabled ? 'success' : 'info'">
            {{ soundEnabled ? t('notification.send.enabled') : t('notification.send.disabled') }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <div style="margin-top: 16px;">
        <el-button @click="connectWebSocket">
          <el-icon><Connection /></el-icon>
          {{ t('notification.send.reconnect') }}
        </el-button>
        <el-button @click="disconnectWebSocket">
          <el-icon><SwitchButton /></el-icon>
          {{ t('notification.send.disconnect') }}
        </el-button>
        <el-button @click="toggleSound">
          <el-icon><MuteNotification v-if="soundEnabled" /><Bell v-else /></el-icon>
          {{ soundEnabled ? t('notification.send.mute') : t('notification.send.unmute') }}
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  Bell,
  Promotion,
  DocumentCopy,
  Connection,
  SwitchButton,
  MuteNotification,
  CircleCheck,
  CircleClose,
  Warning,
  InfoFilled,
  Folder,
  Document
} from '@element-plus/icons-vue'
import { useNotificationStore } from '@/store/modules/notification'
import { storeToRefs } from 'pinia'
import type { NotificationType, NotificationLinkType, NotificationLinkTarget } from '@/types/notification'
import * as notificationApi from '@/modules/notification/api/notification'
import { menuApi } from '@/modules/system/api/menu'
import type { Menu } from '@/modules/system/api/menu'
import { userApi, type User } from '@/modules/system/api/user'
import { roleApi, type Role } from '@/modules/system/api/role'

const { t } = useI18n()
const notificationStore = useNotificationStore()

const {
  notifications: receivedNotifications,
  wsConnected,
  soundEnabled
} = storeToRefs(notificationStore)

const formRef = ref<FormInstance>()
const sending = ref(false)
const userId = ref('1')
const wsUrl = ref('')
const menuOptions = ref<Menu[]>([])

// 用户和角色选择
const userOptions = ref<User[]>([])
const roleOptions = ref<Role[]>([])
const userSearchLoading = ref(false)
const roleLoading = ref(false)

// 发送表单
const sendForm = ref({
  targetType: 'USER' as 'USER' | 'ROLE' | 'ALL',
  targetId: undefined as string | undefined,
  type: 'info' as NotificationType,
  priority: 'normal' as 'low' | 'normal' | 'high' | 'urgent',
  category: 'informational' as 'actionable' | 'informational',
  title: '',
  content: '',
  link: '',
  linkType: 'menu' as NotificationLinkType,
  linkTarget: 'current' as NotificationLinkTarget,
  menuId: undefined as number | undefined,
  linkText: ''
})

// 树形选择器配置
const treeSelectProps = {
  label: 'pageName',
  value: 'id',
  children: 'children'
}

// 链接类型变化处理
const handleLinkTypeChange = (linkType: NotificationLinkType) => {
  if (linkType === 'menu') {
    sendForm.value.link = ''
    // 加载菜单列表
    loadMenus()
  }
}

// 加载菜单列表
const loadMenus = async () => {
  try {
    const response = await menuApi.getUserMenuTree() as unknown as Menu[]
    // 不需要扁平化，直接使用树形结构
    menuOptions.value = response || []
  } catch (error) {
    console.error('Failed to load menus:', error)
  }
}

// 表单验证规则
const rules: FormRules = {
  type: [{ required: true, message: t('notification.send.typeRequired'), trigger: 'change' }],
  priority: [{ required: true, message: t('notification.send.priorityRequired'), trigger: 'change' }],
  category: [{ required: true, message: t('notification.send.categoryRequired'), trigger: 'change' }],
  title: [{ required: true, message: t('notification.send.titleRequired'), trigger: 'blur' }],
  content: [{ required: true, message: t('notification.send.contentRequired'), trigger: 'blur' }]
}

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
  return date.toLocaleString()
}

// 发送通知到后端
const handleSend = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    sending.value = true
    try {
      let result: any

      if (sendForm.value.targetType === 'USER') {
        // 发送给单个用户
        result = await notificationApi.createNotificationTarget({
          targetType: 'USER',
          targetId: sendForm.value.targetId,
          type: sendForm.value.type,
          title: sendForm.value.title,
          content: sendForm.value.content,
          priority: sendForm.value.priority,
          category: sendForm.value.category,
          link: sendForm.value.link || undefined,
          linkText: sendForm.value.linkText || undefined,
          linkType: sendForm.value.linkType,
          linkTarget: sendForm.value.linkTarget,
          menuId: sendForm.value.menuId
        })
      } else if (sendForm.value.targetType === 'ROLE') {
        // 按角色群发
        result = await notificationApi.sendToRole(sendForm.value.targetId!, {
          type: sendForm.value.type,
          title: sendForm.value.title,
          content: sendForm.value.content,
          priority: sendForm.value.priority,
          category: sendForm.value.category,
          link: sendForm.value.link,
          linkText: sendForm.value.linkText
        })
      } else {
        // 全员广播
        result = await notificationApi.broadcast({
          type: sendForm.value.type,
          title: sendForm.value.title,
          content: sendForm.value.content,
          priority: sendForm.value.priority,
          category: sendForm.value.category,
          link: sendForm.value.link,
          linkText: sendForm.value.linkText
        })
      }

      if (result.failedCount === 0) {
        ElMessage.success(`发送成功！共 ${result.totalCount} 条通知`)
      } else {
        ElMessage.warning(`发送完成！成功: ${result.successCount}, 失败: ${result.failedCount}`)
      }

      handleReset()
      // 刷新通知列表
      await notificationStore.fetchNotifications()
    } catch (error: any) {
      console.error('Send notification error:', error)
      ElMessage.error(t('notification.send.sendFailed') + ': ' + (error.message || 'Unknown error'))
    } finally {
      sending.value = false
    }
  })
}

// 搜索用户（远程搜索）
const searchUsers = async (query: string) => {
  if (!query || query.trim().length === 0) {
    userOptions.value = []
    return
  }

  userSearchLoading.value = true
  try {
    // 分别按用户名、昵称、手机号搜索，然后合并结果去重
    const [usernameResult, nicknameResult, phoneResult] = await Promise.allSettled([
      userApi.getUserList({ username: query, pageSize: 50 }),
      userApi.getUserList({ nickname: query, pageSize: 50 }),
      userApi.getUserList({ phone: query, pageSize: 50 })
    ])

    // 合并结果并按 ID 去重
    const allUsers = [
      ...(usernameResult.status === 'fulfilled' ? ((usernameResult.value as any).data?.records || (usernameResult.value as any).records || []) : []),
      ...(nicknameResult.status === 'fulfilled' ? ((nicknameResult.value as any).data?.records || (nicknameResult.value as any).records || []) : []),
      ...(phoneResult.status === 'fulfilled' ? ((phoneResult.value as any).data?.records || (phoneResult.value as any).records || []) : [])
    ]

    // 按 ID 去重，保留第一次出现的（优先级：用户名 > 昵称 > 手机号）
    const uniqueUsers = Array.from(
      new Map(allUsers.map(user => [user.id, user])).values()
    )

    console.log('[SearchUsers] Query:', query)
    console.log('[SearchUsers] Username result:', usernameResult.status === 'fulfilled' ? ((usernameResult.value as any).data?.records?.length || (usernameResult.value as any).records?.length || 0) : 0)
    console.log('[SearchUsers] Nickname result:', nicknameResult.status === 'fulfilled' ? ((nicknameResult.value as any).data?.records?.length || (nicknameResult.value as any).records?.length || 0) : 0)
    console.log('[SearchUsers] Phone result:', phoneResult.status === 'fulfilled' ? ((phoneResult.value as any).data?.records?.length || (phoneResult.value as any).records?.length || 0) : 0)
    console.log('[SearchUsers] Total unique users:', uniqueUsers.length)

    userOptions.value = uniqueUsers
  } catch (error) {
    console.error('Search users error:', error)
    userOptions.value = []
  } finally {
    userSearchLoading.value = false
  }
}

// 处理角色下拉框打开事件
const handleRoleSelectOpen = async (visible: boolean) => {
  if (visible && roleOptions.value.length === 0) {
    roleLoading.value = true
    try {
      const response = await roleApi.getRoleList({
        pageNum: 1,
        pageSize: 100
      }) as any
      console.log('[RoleSelect] Response:', response)
      // request.ts拦截器已经返回了data部分，所以response就是 {records: [...]}
      roleOptions.value = response.data?.records || response.records || []
      console.log('[RoleSelect] Role options set:', roleOptions.value)
    } catch (error) {
      console.error('Load roles error:', error)
      roleOptions.value = []
    } finally {
      roleLoading.value = false
    }
  }
}

// 使用模板
const useTemplate = (type: string) => {
  switch (type) {
    case 'inventory':
      sendForm.value.type = 'warning'
      sendForm.value.priority = 'urgent'
      sendForm.value.category = 'actionable'
      sendForm.value.title = t('notification.send.template.inventoryTitle')
      sendForm.value.content = t('notification.send.template.inventoryContent')
      sendForm.value.link = '/inventory'
      sendForm.value.linkText = t('notification.send.template.inventoryLink')
      break
    case 'approval':
      sendForm.value.type = 'task'
      sendForm.value.priority = 'high'
      sendForm.value.category = 'actionable'
      sendForm.value.title = t('notification.send.template.approvalTitle')
      sendForm.value.content = t('notification.send.template.approvalContent')
      sendForm.value.link = '/approvals'
      sendForm.value.linkText = t('notification.send.template.approvalLink')
      break
    case 'maintenance':
      sendForm.value.type = 'info'
      sendForm.value.priority = 'normal'
      sendForm.value.category = 'informational'
      sendForm.value.title = t('notification.send.template.maintenanceTitle')
      sendForm.value.content = t('notification.send.template.maintenanceContent')
      sendForm.value.link = '/announcements'
      sendForm.value.linkText = t('notification.send.template.maintenanceLink')
      break
    case 'success':
      sendForm.value.type = 'success'
      sendForm.value.priority = 'low'
      sendForm.value.category = 'informational'
      sendForm.value.title = t('notification.send.template.successTitle')
      sendForm.value.content = t('notification.send.template.successContent')
      break
  }
}

// 重置表单
const handleReset = () => {
  formRef.value?.resetFields()
  sendForm.value = {
    targetType: 'USER',
    targetId: undefined,
    type: 'info',
    priority: 'normal',
    category: 'informational',
    title: '',
    content: '',
    link: '',
    linkType: 'menu',
    linkTarget: 'current',
    menuId: undefined,
    linkText: ''
  }
}

// 标记为已读
const markAsRead = (id: string) => {
  notificationStore.markAsRead(id)
}

// 删除通知
const deleteNotification = (id: string) => {
  notificationStore.deleteNotification(id)
}

// WebSocket 操作
const connectWebSocket = () => {
  notificationStore.connectWebSocket()
}

const disconnectWebSocket = () => {
  notificationStore.disconnectWebSocket()
}

const toggleSound = () => {
  notificationStore.toggleSound()
}

// 初始化
onMounted(() => {
  // 获取用户ID
  const userInfoStr = localStorage.getItem('userInfo')
  if (userInfoStr) {
    try {
      const userInfo = JSON.parse(userInfoStr)
      userId.value = userInfo.id || '1'
    } catch (e) {
      console.warn('Failed to parse userInfo')
    }
  }

  // 设置 WebSocket URL
  wsUrl.value = `${import.meta.env.VITE_API_URL || 'http://localhost:8080'}/ws/notifications`

  // 连接 WebSocket
  connectWebSocket()

  // 加载通知列表
  notificationStore.fetchNotifications()

  // 预加载菜单列表（因为默认是菜单类型）
  loadMenus()
})

onUnmounted(() => {
  // 组件卸载时不断开 WebSocket，因为其他组件可能也在使用
})
</script>

<style scoped lang="scss">
.notification-management {
  padding: 20px;

  .card-header {
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 500;
  }

  .send-card, .template-card, .preview-card, .ws-status-card {
    .card-header {
      display: flex;
      align-items: center;
      gap: 8px;
    }
  }

  .notification-list {
    .notification-item {
      display: flex;
      gap: 12px;
      padding: 16px;
      border: 1px solid #ebeef5;
      border-radius: 8px;
      margin-bottom: 12px;
      transition: all 0.3s;

      &:hover {
        background: #f5f7fa;
      }

      &.is-urgent {
        border-left: 4px solid #f56c6c;
        background: #fef0f0;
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

        .notification-header {
          display: flex;
          align-items: center;
          gap: 8px;
          margin-bottom: 4px;
        }

        .notification-title {
          font-weight: 500;
          color: #303133;
        }

        .notification-text {
          font-size: 14px;
          color: #606266;
          margin-bottom: 8px;
        }

        .notification-meta {
          display: flex;
          align-items: center;
          gap: 8px;
          font-size: 12px;
          color: #909399;
        }
      }

      .notification-actions {
        flex-shrink: 0;
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
    }
  }

  code {
    background: #f5f7fa;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 12px;
    color: #606266;
  }

  :deep(.el-tree-select) {
    .tree-node-label {
      display: flex;
      align-items: center;
      flex: 1;
      padding-right: 8px;

      .tree-node-url {
        margin-left: 12px;
        color: #8492a6;
        font-size: 12px;
      }
    }
  }
}
</style>
