import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { ExportTaskWSMessage } from '@/types/export'
import { wsClient } from '@/utils/websocket'
import { ElNotification } from 'element-plus'
import { menuApi } from '@/modules/system/api/menu'

export const useExportStore = defineStore('export', () => {
  // 状态
  const pendingCount = ref(0)
  const wsConnected = ref(false)
  const unsubscribeCallbacks = ref<(() => void)[]>([])

  // 订阅导出任务 WebSocket
  const subscribeExportTasks = () => {
    console.log('[Export Store] subscribeExportTasks called')

    if (!wsClient.connected) {
      console.warn('[Export Store] WebSocket not connected, skipping export task subscription. wsClient.connected =', wsClient.connected)
      return
    }

    // 如果已经订阅过，不再重复订阅
    if (wsConnected.value) {
      console.log('[Export Store] Export tasks already subscribed, skipping')
      return
    }

    // 获取 userId（用户ID，后端现在使用userId作为Principal）
    let userId: string | null = null
    const userInfoStr = localStorage.getItem('userInfo')
    if (userInfoStr) {
      try {
        const userInfo = JSON.parse(userInfoStr)
        userId = userInfo.id || null
        console.log('[Export Store] Using userId:', userId)
      } catch (e) {
        console.error('[Export Store] Failed to parse userInfo from localStorage')
        return
      }
    }

    if (!userId) {
      console.error('[Export Store] No userId available')
      return
    }

    try {
      // 订阅导出任务队列 - 使用 /user/{userId}/queue/... 格式
      // Spring现在使用userId来路由用户消息
      const exportTasksDestination = `/user/${userId}/queue/export-tasks`
      console.log('[Export Store] ========== Subscribing to export tasks ==========')
      console.log('[Export Store] Destination:', exportTasksDestination)
      console.log('[Export Store] User ID type:', typeof userId, 'User ID value:', userId)
      const unsubscribeTasks = wsClient.subscribe(exportTasksDestination, (message) => {
        console.log('[Export Store] ========== Received export task message ==========')
        console.log('[Export Store] From destination:', exportTasksDestination)
        console.log('[Export Store] Message:', message)
        console.log('[Export Store] Message type:', typeof message)
        handleExportTaskMessage(message as ExportTaskWSMessage)
      })

      // 订阅待下载数量队列 - 使用 /user/{userId}/queue/... 格式
      const pendingCountDestination = `/user/${userId}/queue/export-pending-count`
      console.log('[Export Store] ========== Subscribing to pending count ==========')
      console.log('[Export Store] Destination:', pendingCountDestination)
      const unsubscribePendingCount = wsClient.subscribe(pendingCountDestination, (message) => {
        console.log('[Export Store] ========== Received export pending count message ==========')
        console.log('[Export Store] From destination:', pendingCountDestination)
        console.log('[Export Store] Message:', message)
        console.log('[Export Store] Message type:', typeof message)
        console.log('[Export Store] Message keys:', message ? Object.keys(message) : 'message is null/undefined')
        if (message && typeof message === 'object' && 'pendingCount' in message) {
          const oldCount = pendingCount.value
          pendingCount.value = (message as any).pendingCount
          console.log(`[Export Store] ========== Pending count updated: ${oldCount} -> ${pendingCount.value} ==========`)
        } else {
          console.warn('[Export Store] Pending count message format invalid:', message)
        }
      })

      unsubscribeCallbacks.value.push(unsubscribeTasks, unsubscribePendingCount)
      wsConnected.value = true
      console.log('[Export Store] ========== Export task WebSocket subscribed successfully ==========')
      // 订阅成功后立即获取一次未下载数量
      refreshPendingCount()
    } catch (e) {
      console.error('[Export Store] Failed to subscribe to export tasks:', e)
    }
  }

  // 处理导出任务消息
  const handleExportTaskMessage = (message: ExportTaskWSMessage) => {
    console.log('Received export task message:', message)
    const { messageType, task, pendingCount: newPendingCount, message: msg } = message

    switch (messageType) {
      case 'task_created':
        ElNotification({
          title: '导出任务已创建',
          message: msg || `任务"${task.taskName}"已加入队列`,
          type: 'info',
          duration: 3000
        })
        break
      case 'task_completed':
        if (newPendingCount !== undefined) {
          pendingCount.value = newPendingCount
        }
        ElNotification({
          title: '导出完成',
          message: msg || `任务"${task.taskName}"已完成，请及时下载`,
          type: 'success',
          duration: 5000,
          onClick: () => {
            // 点击通知打开导出中心
            window.dispatchEvent(new CustomEvent('open-export-center'))
          }
        })
        break
      case 'task_failed':
        ElNotification({
          title: '导出失败',
          message: msg || `任务"${task.taskName}"执行失败`,
          type: 'error',
          duration: 5000
        })
        break
    }
  }

  // 刷新未下载数量
  const refreshPendingCount = async () => {
    console.log('[Export Store] refreshPendingCount called')
    try {
      const count = await menuApi.getPendingExportCount() as any
      pendingCount.value = count || 0
      console.log('[Export Store] Fetched pending count:', count)
    } catch (error) {
      console.error('[Export Store] Failed to fetch pending export count:', error)
    }
  }

  // 取消订阅
  const unsubscribeExportTasks = () => {
    unsubscribeCallbacks.value.forEach(unsubscribe => unsubscribe())
    unsubscribeCallbacks.value = []
    wsConnected.value = false
    console.log('[Export Store] Export task WebSocket unsubscribed')
  }

  return {
    pendingCount,
    wsConnected,
    subscribeExportTasks,
    unsubscribeExportTasks,
    handleExportTaskMessage,
    refreshPendingCount
  }
})
