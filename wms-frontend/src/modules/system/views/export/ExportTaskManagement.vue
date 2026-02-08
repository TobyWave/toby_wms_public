<template>
  <div class="export-task-management">
    <!-- 查询和按钮区域 -->
    <el-card shadow="never" class="search-card">
      <div class="search-form-wrapper">
        <el-form :inline="true" :model="queryForm" class="search-form">
          <el-form-item label="任务名称">
            <el-input
              v-model="queryForm.taskName"
              placeholder="请输入任务名称"
              clearable
              @keyup.enter="handleSearch"
            />
          </el-form-item>
          <el-form-item label="任务状态">
            <el-select
              v-model="queryForm.status"
              placeholder="请选择状态"
              clearable
              style="width: 120px"
            >
              <el-option label="等待中" value="pending" />
              <el-option label="处理中" value="processing" />
              <el-option label="已完成" value="completed" />
              <el-option label="失败" value="failed" />
            </el-select>
          </el-form-item>
        </el-form>

        <!-- 右侧按钮组 -->
        <div class="search-actions">
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="handleReset">
            <el-icon><RefreshLeft /></el-icon>
            重置
          </el-button>
        </div>
      </div>

      <!-- 提示信息 -->
      <el-alert
        title="提示"
        type="info"
        :closable="false"
        style="margin-top: 12px"
      >
        <template #default>
          <span>导出任务在后台异步执行，处理中的任务会自动刷新进度。已完成的任务可以点击"下载"按钮获取文件。</span>
        </template>
      </el-alert>
    </el-card>

    <!-- 数据表格 -->
    <el-card shadow="never" class="table-card">
      <el-table
        :data="tasks"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
      >
        <el-table-column prop="taskName" label="任务名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="exportMode" label="导出模式" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small">{{ getExportModeDesc(row.exportMode) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ row.statusDesc }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="200" align="center">
          <template #default="{ row }">
            <div v-if="row.status === 'processing' || row.status === 'pending'">
              <el-progress
                :percentage="row.progress"
                :status="row.progress === 100 ? 'success' : undefined"
                :stroke-width="16"
              />
            </div>
            <div v-else-if="row.status === 'completed'">
              <el-tag type="success" size="small">{{ row.exportedCount }} / {{ row.totalCount }} 条</el-tag>
            </div>
            <div v-else-if="row.status === 'failed'">
              <el-tooltip :content="row.errorMessage || '未知错误'" placement="top">
                <el-icon color="red" style="cursor: help"><WarningFilled /></el-icon>
              </el-tooltip>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="createdBy" label="创建人" width="100" align="center" />
        <el-table-column prop="createdTime" label="创建时间" width="160" align="center" />
        <el-table-column label="操作" width="180" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'completed'"
              type="primary"
              link
              size="small"
              @click="handleDownload(row)"
              class="operation-button"
            >
              <el-icon><Download /></el-icon>
              下载
            </el-button>
            <el-button
              v-if="row.status === 'failed'"
              type="danger"
              link
              size="small"
              @click="handleRetry(row)"
              class="operation-button"
            >
              <el-icon><RefreshRight /></el-icon>
              重试
            </el-button>
            <el-button
              type="danger"
              link
              size="small"
              @click="handleDelete(row)"
              class="operation-button"
            >
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="queryForm.pageNum"
        v-model:page-size="queryForm.pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 16px; justify-content: flex-end"
        @size-change="loadTasks"
        @current-change="loadTasks"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  RefreshLeft,
  Download,
  Delete,
  WarningFilled,
  RefreshRight
} from '@element-plus/icons-vue'
import { menuApi, type ExportTaskResponse, type ExportTaskQueryRequest } from '@/modules/system/api/menu'

// 查询表单
const queryForm = ref<ExportTaskQueryRequest>({
  taskName: '',
  status: '',
  pageNum: 1,
  pageSize: 20
})

// 任务列表
const tasks = ref<ExportTaskResponse[]>([])
const total = ref(0)
const loading = ref(false)

// 轮询定时器
let pollTimer: number | null = null

// 获取导出模式描述
const getExportModeDesc = (mode: string) => {
  const map: Record<string, string> = {
    'current': '当前页',
    'selected': '选中行',
    'all': '全部数据'
  }
  return map[mode] || mode
}

// 获取状态标签类型
const getStatusType = (status: string) => {
  const map: Record<string, any> = {
    'pending': 'info',
    'processing': 'warning',
    'completed': 'success',
    'failed': 'danger'
  }
  return map[status] || 'info'
}

// 加载任务列表
const loadTasks = async () => {
  loading.value = true
  try {
    const response = await menuApi.getExportTasks(queryForm.value) as any
    tasks.value = response.records || []
    total.value = response.total || 0

    // 检查是否有处理中的任务，决定是否启动轮询
    checkPollingNeeded()
  } catch (error) {
    console.error('加载导出任务失败:', error)
    ElMessage.error('加载导出任务失败')
  } finally {
    loading.value = false
  }
}

// 检查是否需要轮询
const checkPollingNeeded = () => {
  const hasProcessing = tasks.value.some(
    task => task.status === 'processing' || task.status === 'pending'
  )

  if (hasProcessing && !pollTimer) {
    // 启动轮询，每3秒刷新一次
    pollTimer = window.setInterval(() => {
      loadTasks()
    }, 3000)
  } else if (!hasProcessing && pollTimer) {
    // 停止轮询
    clearInterval(pollTimer)
    pollTimer = null
  }
}

// 查询
const handleSearch = () => {
  queryForm.value.pageNum = 1
  loadTasks()
}

// 重置
const handleReset = () => {
  queryForm.value.taskName = ''
  queryForm.value.status = ''
  queryForm.value.pageNum = 1
  loadTasks()
}

// 下载文件
const handleDownload = (task: ExportTaskResponse) => {
  if (!task.downloadUrl) {
    ElMessage.warning('下载链接不存在')
    return
  }

  const downloadUrl = menuApi.downloadExportFile(task.id)
  const link = document.createElement('a')
  link.href = downloadUrl
  link.download = task.taskName + '.xlsx'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)

  ElMessage.success('开始下载文件')
}

// 删除任务
const handleDelete = async (task: ExportTaskResponse) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除任务"${task.taskName}"吗？`,
      '删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    await menuApi.deleteExportTask(task.id)
    ElMessage.success('删除成功')
    loadTasks()
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('删除任务失败:', error)
      ElMessage.error('删除任务失败')
    }
  }
}

// 重试任务
const handleRetry = async (_task: ExportTaskResponse) => {
  ElMessage.info('重试功能暂未实现，请重新创建导出任务')
}

// 组件挂载时加载数据
onMounted(() => {
  loadTasks()
})

// 组件卸载时清理定时器
onUnmounted(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
})
</script>

<style scoped lang="scss">
.export-task-management {
  padding: 16px;
  height: 100%;
  display: flex;
  flex-direction: column;

  .search-card {
    margin-bottom: 16px;

    .search-form-wrapper {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      flex-wrap: wrap;
      gap: 12px;

      .search-form {
        flex: 1;
        display: flex;
        flex-wrap: wrap;
        gap: 12px;

        :deep(.el-form-item) {
          margin-bottom: 0;
        }
      }

      .search-actions {
        display: flex;
        gap: 8px;
        flex-shrink: 0;
      }
    }
  }

  .table-card {
    flex: 1;
    display: flex;
    flex-direction: column;

    :deep(.el-card__body) {
      flex: 1;
      display: flex;
      flex-direction: column;
      overflow: hidden;
    }

    .el-table {
      flex: 1;
    }
  }

  .operation-button {
    margin-right: 8px;

    &:last-child {
      margin-right: 0;
    }
  }
}
</style>
