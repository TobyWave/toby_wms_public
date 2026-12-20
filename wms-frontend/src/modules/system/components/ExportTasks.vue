<template>
  <el-dialog v-model="visible" title="我的导出任务" width="min(840px, 95vw)" append-to-body>
    <el-table :data="rows" max-height="480" empty-text="暂无导出任务">
      <el-table-column prop="taskName" label="菜单" min-width="130" />
      <el-table-column prop="createdTime" label="提交时间" width="175">
        <template #default="{ row }">{{ displayDateTime(row.createdTime) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">{{ labels[row.status] }}</template>
      </el-table-column>
      <el-table-column label="已导出主表行数" min-width="160">
        <template #default="{ row }">
          <span v-if="row.errorMessage">{{ row.errorMessage }}</span>
          <span v-else>{{ row.exportedCount }} / {{ row.totalCount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="135" fixed="right">
        <template #default="{ row }">
          <el-button :icon="row.status === 'completed' ? 'Download' : active(row) ? 'Close' : 'Refresh'" link type="primary" :disabled="busy" @click="act(row)">
            {{ row.status === 'completed' ? '下载' : active(row) ? '取消' : '重试' }}
          </el-button>
          <el-button icon="Delete" v-if="!active(row)" link type="danger" :disabled="busy" @click="removeTask(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <template #footer>
      <span>最近 50 条任务</span>
      <el-button icon="Refresh" link type="primary" @click="refresh">刷新</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { showFailure } from '@/utils/requestError'
import { displayDateTime } from '@/utils/displayDateTime'
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { exportTaskApi, downloadWorkbook, type ExportTask } from '../api/exportTask'
import { useUserStore } from '@/store/modules/user'

const props = defineProps<{ track?: boolean }>()
const emit = defineEmits<{ count: [value: number] }>()
const visible = defineModel<boolean>({ required: true })
const user = useUserStore()
const rows = ref<ExportTask[]>([])
const busy = ref(false)
const labels: Record<string, string> = {
  pending: '排队中', processing: '生成中', completed: '已完成', cancelled: '已取消', failed: '失败'
}
const active = (row: ExportTask) => ['pending', 'processing'].includes(row.status)
let timer: ReturnType<typeof setTimeout> | undefined
let version = 0

function stop() {
  version++
  clearTimeout(timer)
}

async function refresh() {
  stop()
  const current = version
  try {
    const data = await exportTaskApi.list()
    if (current !== version || (!visible.value && !props.track)) return
    rows.value = data
    const count = data.filter(active).length
    emit('count', count)
    if (count) timer = setTimeout(refresh, visible.value ? 2000 : 10000)
  } catch (e) {
    if (current === version && visible.value) showFailure(e, '导出任务操作失败')
  }
}

async function removeTask(row: ExportTask) {
  const session = user.authGeneration
  busy.value = true
  try {
    await ElMessageBox.confirm(
      `确认删除「${row.taskName}」在 ${displayDateTime(row.createdTime)} 提交的导出任务？服务器上的导出文件也会删除，删除后无法恢复。`,
      '删除导出任务',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    if (session !== user.authGeneration) return
    await exportTaskApi.remove(row.id)
    if (session !== user.authGeneration) return
    ElMessage.success('导出任务已删除')
    await refresh()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') showFailure(e, '导出任务操作失败')
  } finally {
    busy.value = false
  }
}

async function act(row: ExportTask) {
  busy.value = true
  const session = user.authGeneration
  try {
    if (row.status === 'completed') {
      const file = await exportTaskApi.download(row.id)
      if (session === user.authGeneration) await downloadWorkbook(file, row.taskName + '_' + row.id)
    } else {
      if (active(row)) await exportTaskApi.cancel(row.id)
      else await exportTaskApi.retry(row.id)
      if (visible.value) await refresh()
    }
  } catch (e) {
    showFailure(e, '导出任务操作失败')
  } finally {
    busy.value = false
  }
}

watch(visible, open => {
  if (open) void refresh()
  else if (!props.track) stop()
})
watch(() => user.authGeneration, () => {
  rows.value = []
  emit('count', 0)
  visible.value = false
  stop()
})
onMounted(() => { if (props.track) void refresh() })
onUnmounted(stop)
</script>
