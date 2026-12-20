<template>
  <el-dialog
    v-model="showExportDialog"
    :title="currentExportButton?.buttonName || t('common.export')"
    append-to-body width="min(530px, 94vw)"
    :close-on-click-modal="false"
  >
    <el-form :model="exportForm" label-width="100px">
      <el-form-item :label="t('common.dataRange') || '数据范围'">
        <el-radio-group v-model="exportForm.exportMode">
          <el-radio value="current" :disabled="!canCurrent">
            {{ t('message.currentPage') || '当前页' }} ({{ context?.rows.length || 0 }}{{ sysText('条)') }}
          </el-radio>
          <el-radio value="selected" :disabled="!canSelect">
            {{ t('message.selectedRows') || '选中行' }} ({{ selectedCount }}{{ sysText('条)') }}
          </el-radio>
          <el-radio value="all">
            {{ t('message.allData') || '全部数据' }}
          </el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item v-if="detailCount || exportForm.exportMode !== 'all'" :label="t('common.exportConfig') || '导出配置'">
        <div class="export-options">
          <el-checkbox v-model="exportForm.includeDetailTables" v-if="detailCount">
            {{ t('message.includeDetailTables') || '包含从表数据' }}
            <span v-if="detailCount > 0" class="detail-tables-hint">
              ({{ detailCount }}{{ sysText('个从表)') }}
            </span>
          </el-checkbox>
          <el-checkbox v-if="exportForm.exportMode !== 'all'" v-model="exportForm.formatEnumValues">
            {{ t('message.formatEnumValues') || '格式化枚举值显示' }}
          </el-checkbox>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button class="wms-btn wms-btn--outline" icon="Close" @click="showExportDialog = false">{{ t('common.cancel') || '取消' }}</el-button>
      <el-button class="wms-btn wms-btn--outline" icon="Download" v-if="exportForm.exportMode === 'all'" :loading="submittingExport" @click="handleExecuteExport(true)">{{ sysText('后台导出') }}</el-button>
      <el-button class="wms-btn wms-btn--solid" icon="Check" type="primary" :loading="submittingExport" @click="handleExecuteExport(false)">{{ t('common.confirm') || '确认' }}</el-button>
    </template>
  </el-dialog>
  <ExportTasks v-model="showExports" />
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { computed, reactive, ref, shallowRef } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElLoading, ElMessage } from 'element-plus'
import { menuApi, type ButtonConfig } from '../api/menu'
import { exportTaskApi } from '../api/exportTask'
import { exportWorkbook } from '../composables/pageData'
import { createPageExporter } from '../composables/pageWorkbook'
import ExportTasks from './ExportTasks.vue'

import { exportRequest, rowKeys, type ExportScope } from '../composables/exportScope'

const props = defineProps<{
  openExportTasks?: () => void
  getDictionaryData: (field: string, index?: number) => any[]
}>()
const context = shallowRef<ExportScope>()
const detailCount = computed(() => context.value?.detailCount || 0)
const selectedCount = computed(() => context.value?.selected.length || 0)
const canCurrent = computed(() => {
  const scope = context.value
  return !!scope?.rows.length && (!scope.byKey || !!rowKeys(scope.rows, scope.primaryKey))
})
const canSelect = computed(() => !!rowKeys(context.value?.selected || [], context.value?.primaryKey))

const { t } = useI18n()
const showExportDialog = ref(false)
const exportForm = reactive({
  exportMode: 'current' as 'current' | 'selected' | 'all',
  includeDetailTables: true,
  formatEnumValues: true
})
const currentExportButton = ref<ButtonConfig | null>(null)
const showExports = ref(false)
const submittingExport = ref(false)
function open(button: ButtonConfig, scope?: ExportScope) {
  if (!scope) return ElMessage.warning(sysText('从表关联字段不完整'))
  if (scope.selected.length && !rowKeys(scope.selected, scope.primaryKey)) {
    return ElMessage.warning(sysText('当前导出范围未配置可用主键列'))
  }
  context.value = scope
  currentExportButton.value = button
  exportForm.exportMode = canSelect.value ? 'selected' : canCurrent.value ? 'current' : 'all'
  exportForm.includeDetailTables = !!scope.detailCount && !scope.parentButtonCode
  exportForm.formatEnumValues = true
  showExportDialog.value = true
}

defineExpose({ open })

async function handleExecuteExport(background: boolean) {
  const button = currentExportButton.value
  if (!button || submittingExport.value) return
  submittingExport.value = true
  try {
    const scope = context.value
    if (!scope?.menuId) return ElMessage.error(t('message.loadDataFailed'))
    const request = exportRequest(scope, button, exportForm.includeDetailTables)
    if (background) {
      await exportTaskApi.submit({ ...request, exportMode: 'all' })
      showExportDialog.value = false
      if (props.openExportTasks) props.openExportTasks()
      else showExports.value = true
      return
    }

    if (exportForm.exportMode === 'all') {
      const loading = ElLoading.service({
        lock: true, text: sysText('正在导出数据，请稍候...'), background: 'rgba(0, 0, 0, 0.7)'
      })
      try {
        await exportWorkbook({ ...request, exportMode: 'all' }, scope.pageName)
      } finally {
        loading.close()
      }
    } else {
      // 自定义导出可能将一条主记录展开为多行，当前页按主键取完整结果。
      const selected = exportForm.exportMode === 'selected'
      const ids = selected || scope.byKey || button.pageConfig?.columnList?.length
        ? rowKeys(selected ? scope.selected : scope.rows, scope.primaryKey) : undefined
      if ((!selected && !scope.rows.length) || ((selected || scope.byKey) && !ids)) {
        return ElMessage.warning(sysText('当前导出范围未配置可用主键列'))
      }
      const result = await menuApi.exportPageData({
        ...request, exportMode: ids ? 'selected' : 'current', selectedIds: ids,
        pageNum: scope.current, pageSize: scope.size
      })
      const exportToExcel = createPageExporter((field, index) =>
        props.getDictionaryData(field, scope.detailTableIndex ?? index))
      await exportToExcel(result, exportForm.formatEnumValues, scope.pageName)
    }
    showExportDialog.value = false
    ElMessage.success(sysText('导出成功'))
  } catch (error: any) {
    showFailure(error, sysText('导出失败'))
  } finally {
    submittingExport.value = false
  }
}
</script>

<style scoped lang="scss">
.export-options {
  display: flex;
  flex-direction: column;
  gap: 8px;

  .detail-tables-hint {
    color: #909399;
    font-size: 12px;
  }
}
</style>
