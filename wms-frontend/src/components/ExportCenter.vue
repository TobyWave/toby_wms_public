<template>
  <div class="export-center">
    <el-popover
      :width="400"
      trigger="click"
      placement="bottom"
      :visible="popoverVisible"
      @show="handlePopoverShow"
      @hide="handlePopoverHide"
    >
      <template #reference>
        <div class="export-trigger" @click="togglePopover">
          <el-badge
            :value="displayBadgeValue"
            :hidden="pendingCount === 0"
            :max="99"
            class="export-badge"
          >
            <el-icon :size="20" :class="exportIconClass">
              <Download />
            </el-icon>
          </el-badge>
        </div>
      </template>

      <div class="export-panel">
        <!-- 面板头部 -->
        <div class="panel-header">
          <div class="header-left">
            <span class="title">大数据导出</span>
            <el-tag v-if="pendingCount > 0" size="small" type="danger">
              {{ pendingCount }} 待下载
            </el-tag>
          </div>
          <div class="header-right">
            <el-tooltip content="刷新" placement="top">
              <el-button link @click="fetchTasks">
                <el-icon><Refresh /></el-icon>
              </el-button>
            </el-tooltip>
          </div>
        </div>

        <!-- 导出任务列表 -->
        <el-scrollbar max-height="400px" class="export-list">
          <div v-if="loading" class="loading-container">
            <el-icon class="is-loading"><Loading /></el-icon>
          </div>

          <div v-else-if="displayTasks.length === 0" class="empty-container">
            <el-empty description="暂无导出任务" :image-size="60">
              <el-button type="primary" link @click="openAllExportsDialog">
                查看全部
              </el-button>
            </el-empty>
          </div>

          <template v-else>
            <!-- 进行中的任务 -->
            <div v-if="processingTasks.length > 0" class="export-section">
              <div class="section-title">
                <el-icon><Loading /></el-icon>
                进行中
              </div>
              <div
                v-for="task in processingTasks"
                :key="task.id"
                class="export-item"
              >
                <div class="export-icon">
                  <el-icon :size="20" class="type-processing">
                    <Loading />
                  </el-icon>
                </div>
                <div class="export-content">
                  <div class="export-title">{{ task.taskName }}</div>
                  <div class="export-progress">
                    <el-progress
                      :percentage="task.progress"
                      :status="task.progress === 100 ? 'success' : undefined"
                      :stroke-width="6"
                    />
                  </div>
                  <div class="export-meta">
                    <span class="time">{{ formatTime(task.createdTime) }}</span>
                  </div>
                </div>
              </div>
            </div>

            <!-- 已完成的任务 -->
            <div v-if="completedTasks.length > 0" class="export-section">
              <div class="section-title">
                <el-icon><CircleCheck /></el-icon>
                已完成
              </div>
              <div
                v-for="task in completedTasks"
                :key="task.id"
                class="export-item"
                @click="handleDownload(task)"
              >
                <div class="export-icon">
                  <el-icon :size="20" class="type-completed">
                    <Document />
                  </el-icon>
                </div>
                <div class="export-content">
                  <div class="export-title">{{ task.taskName }}</div>
                  <div class="export-meta">
                    <span class="count">{{ task.totalCount }} 条数据</span>
                    <span class="time">{{ formatTime(task.endTime) }}</span>
                  </div>
                </div>
                <div class="export-actions">
                  <el-button type="primary" link size="small">
                    <el-icon><Download /></el-icon>
                    下载
                  </el-button>
                </div>
              </div>
            </div>

            <!-- 失败的任务 -->
            <div v-if="failedTasks.length > 0" class="export-section">
              <div class="section-title">
                <el-icon><CircleClose /></el-icon>
                失败
              </div>
              <div
                v-for="task in failedTasks"
                :key="task.id"
                class="export-item is-failed"
              >
                <div class="export-icon">
                  <el-icon :size="20" class="type-failed">
                    <CircleClose />
                  </el-icon>
                </div>
                <div class="export-content">
                  <div class="export-title">{{ task.taskName }}</div>
                  <div class="export-error">{{ task.errorMessage }}</div>
                  <div class="export-meta">
                    <span class="time">{{ formatTime(task.endTime) }}</span>
                  </div>
                </div>
                <div class="export-actions">
                  <el-button type="danger" link size="small" @click.stop="handleDelete(task)">
                    <el-icon><Delete /></el-icon>
                    删除
                  </el-button>
                </div>
              </div>
            </div>
          </template>
        </el-scrollbar>

        <!-- 面板底部 -->
        <div class="panel-footer">
          <el-button text @click="openAllExportsDialog">
            查看全部
          </el-button>
        </div>
      </div>
    </el-popover>

    <!-- 全部导出任务对话框 -->
    <ExportTasksDialog
      :visible="allExportsVisible"
      @close="allExportsVisible = false"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Download,
  Refresh,
  Loading,
  CircleCheck,
  CircleClose,
  Document,
  Delete
} from '@element-plus/icons-vue'
import { useExportStore } from '@/store/modules/export'
import { menuApi, type ExportTaskResponse } from '@/modules/system/api/menu'
import request from '@/utils/request'
import ExportTasksDialog from './ExportTasksDialog.vue'

const exportStore = useExportStore()
const popoverVisible = ref(false)
const allExportsVisible = ref(false)
const tasks = ref<ExportTaskResponse[]>([])
const loading = ref(false)

// 从 store 获取待下载数量
const pendingCount = computed(() => exportStore.pendingCount)

// 显示徽章值
const displayBadgeValue = computed(() => {
  if (pendingCount.value === 0) return ''
  if (pendingCount.value > 99) return '99+'
  return pendingCount.value
})

// 导出图标样式
const exportIconClass = computed(() => {
  if (pendingCount.value === 0) return 'icon-default'
  return 'icon-pending'
})

// 显示的任务（只显示前5条已完成）
const displayTasks = computed(() => {
  return tasks.value.slice(0, 5)
})

// 进行中的任务
const processingTasks = computed(() => {
  return tasks.value.filter(t => t.status === 'processing' || t.status === 'pending')
})

// 已完成的任务
const completedTasks = computed(() => {
  return tasks.value
    .filter(t => t.status === 'completed')
    .sort((a, b) => new Date(b.endTime || '').getTime() - new Date(a.endTime || '').getTime())
    .slice(0, 3)
})

// 失败的任务
const failedTasks = computed(() => {
  return tasks.value.filter(t => t.status === 'failed')
})

// 格式化时间
const formatTime = (dateStr?: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()

  const seconds = Math.floor(diff / 1000)
  const minutes = Math.floor(seconds / 60)
  const hours = Math.floor(minutes / 60)
  const days = Math.floor(hours / 24)

  if (seconds < 60) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`

  return date.toLocaleDateString()
}

// 事件处理
const togglePopover = () => {
  popoverVisible.value = !popoverVisible.value
}

const handlePopoverShow = () => {
  fetchTasks()
}

const handlePopoverHide = () => {
  // 关闭时清空列表，下次打开重新获取
}

const openAllExportsDialog = () => {
  popoverVisible.value = false
  allExportsVisible.value = true
}

const fetchTasks = async () => {
  loading.value = true
  try {
    const response = await menuApi.getExportTasks({
      taskName: '',
      status: '',
      pageNum: 1,
      pageSize: 50
    }) as any
    tasks.value = response.records || []
  } catch (error) {
    console.error('加载导出任务失败:', error)
  } finally {
    loading.value = false
  }
}

const handleDownload = async (task: ExportTaskResponse) => {
  try {
    ElMessage.info('正在下载文件...')

    // 使用 request 下载文件，会自动携带 token
    const response = await request.get(`/sys/export/download/${task.id}`, {
      responseType: 'blob'
    }) as any

    // 创建 blob 下载链接
    const blob = new Blob([response], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${task.taskName}.xlsx`

    // 触发下载
    document.body.appendChild(link)
    link.click()

    // 清理
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('文件下载成功')

    // 下载后刷新列表和数量
    fetchTasks()
    await exportStore.refreshPendingCount()
  } catch (error) {
    console.error('下载文件失败:', error)
    ElMessage.error('文件下载失败')
  }
}

const handleDelete = async (task: ExportTaskResponse) => {
  try {
    await menuApi.deleteExportTask(task.id)
    ElMessage.success('删除成功')
    fetchTasks()
    await exportStore.refreshPendingCount()
  } catch (error) {
    console.error('删除任务失败:', error)
    ElMessage.error('删除任务失败')
  }
}

// 组件挂载时初始化
onMounted(async () => {
  await fetchTasks()
})

// 监听 store 中的变化
exportStore.$subscribe((mutation: any, _state: any) => {
  // 当 pendingCount 变化时，刷新任务列表
  if (mutation.events?.key === 'pendingCount') {
    fetchTasks()
  }
})
</script>

<style scoped lang="scss">
.export-center {
  display: inline-block;
}

.export-trigger {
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

.export-badge {
  :deep(.el-badge__content) {
    transform: translateY(-50%) translateX(50%);
  }
}

.icon-default {
  color: #909399;
}

.icon-pending {
  color: #409eff;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

.export-panel {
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

  .export-list {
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

  .export-section {
    .section-title {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 8px 16px 4px;
      font-size: 12px;
      color: #909399;
    }
  }

  .export-item {
    display: flex;
    gap: 12px;
    padding: 12px 16px;
    cursor: pointer;
    transition: all 0.2s;
    border-left: 3px solid transparent;

    &:hover {
      background: #f5f7fa;
    }

    &.is-failed {
      border-left-color: #f56c6c;
      background: #fef0f0;
    }

    .export-icon {
      flex-shrink: 0;

      .type-processing { color: #409eff; }
      .type-completed { color: #67c23a; }
      .type-failed { color: #f56c6c; }
    }

    .export-content {
      flex: 1;
      min-width: 0;

      .export-title {
        font-size: 14px;
        font-weight: 500;
        color: #303133;
        margin-bottom: 4px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .export-error {
        font-size: 12px;
        color: #f56c6c;
        margin-bottom: 4px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .export-meta {
        display: flex;
        gap: 8px;
        font-size: 12px;
        color: #909399;

        .count {
          color: #67c23a;
        }
      }

      .export-progress {
        margin-bottom: 4px;
      }
    }

    .export-actions {
      flex-shrink: 0;
      display: flex;
      align-items: center;
    }
  }

  .panel-footer {
    padding: 8px 16px;
    border-top: 1px solid #ebeef5;
    text-align: center;
  }
}
</style>
