<template>
  <el-dialog
    v-model="dialogVisible"
    title="大数据导出管理"
    width="1000px"
    destroy-on-close
    @close="handleClose"
  >
    <!-- 查询表单 -->
    <el-form :inline="true" :model="queryForm" class="search-form">
      <el-form-item label="任务名称">
        <el-input
          v-model="queryForm.taskName"
          placeholder="请输入任务名称"
          clearable
          style="width: 200px"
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
      <el-form-item>
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
        <el-button @click="handleReset">
          <el-icon><RefreshLeft /></el-icon>
          重置
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 任务列表 -->
    <el-table
      :data="tasks"
      v-loading="loading"
      border
      stripe
      height="400"
      style="width: 100%"
    >
      <el-table-column prop="taskName" label="任务名称" min-width="180" show-overflow-tooltip />
      <el-table-column prop="exportMode" label="导出模式" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small">{{ getExportModeDesc(row.exportMode) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)" size="small">
            {{ row.statusDesc }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="进度" width="150" align="center">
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
      <el-table-column prop="createdTime" label="创建时间" width="160" align="center" />
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'completed'"
            type="primary"
            link
            size="small"
            @click="handleDownload(row)"
          >
            <el-icon><Download /></el-icon>
            下载
          </el-button>
          <el-button
            type="danger"
            link
            size="small"
            @click="handleDelete(row)"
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
      :page-sizes="[10, 20, 50]"
      :total="total"
      layout="total, sizes, prev, pager, next"
      style="margin-top: 16px; justify-content: flex-end"
      @size-change="loadTasks"
      @current-change="loadTasks"
    />
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  RefreshLeft,
  Download,
  Delete,
  WarningFilled
} from '@element-plus/icons-vue'
import { menuApi, type ExportTaskResponse, type ExportTaskQueryRequest } from '@/modules/system/api/menu'
import request from '@/utils/request'

const props = defineProps<{
  visible: boolean
}>()

const emit = defineEmits<{
  close: []
  refresh: [] // 添加 refresh 事件，用于通知父组件更新计数
}>()

const dialogVisible = ref(props.visible)

// 监听visible变化
watch(() => props.visible, (val) => {
  dialogVisible.value = val
  if (val) {
    loadTasks()
  }
})

// 监听dialogVisible变化，通知父组件
watch(dialogVisible, (val) => {
  if (!val) {
    emit('close')
  }
})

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
    console.error('加载大数据导出失败:', error)
    ElMessage.error('加载大数据导出失败')
  } finally {
    loading.value = false
  }
}

// 检查是否需要轮询
const checkPollingNeeded = () => {
  const hasProcessing = tasks.value.some(
    task => task.status === 'processing' || task.status === 'pending'
  )

  if (hasProcessing && !pollTimer && dialogVisible.value) {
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

    // 通知父组件刷新计数（下载成功后应该从待处理计数中移除）
    emit('refresh')
  } catch (error) {
    console.error('下载文件失败:', error)
    ElMessage.error('文件下载失败')
  }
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
    // 通知父组件刷新计数（删除任务后应该刷新计数）
    emit('refresh')
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('删除任务失败:', error)
      ElMessage.error('删除任务失败')
    }
  }
}

// 关闭对话框
const handleClose = () => {
  dialogVisible.value = false
  // 清理定时器
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  // 通知父组件刷新计数
  emit('refresh')
}

// 组件卸载时清理定时器
onUnmounted(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
})
</script>

<style scoped lang="scss">
.search-form {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;

  :deep(.el-form-item) {
    margin-bottom: 0;
  }
}
</style>
