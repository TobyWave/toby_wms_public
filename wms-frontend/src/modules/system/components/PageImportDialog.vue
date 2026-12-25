<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
    width="860px"
    :close-on-click-modal="false"
    append-to-body
    destroy-on-close
    @close="resetState"
  >
    <div class="import-dialog">
      <div class="import-step-bar">
        <div class="import-step-bar__actions">
          <el-button icon="Download" :loading="downloadingTemplate" @click="downloadTemplate">
            {{ sysText('下载导入模板') }}
          </el-button>
          <el-upload
            :show-file-list="false"
            accept=".xlsx"
            :auto-upload="false"
            :on-change="handleFileChange"
          >
            <el-button type="primary" plain icon="Upload" :loading="previewing">
              {{ selectedFile ? sysText('重新选择文件') : sysText('选择 Excel 文件') }}
            </el-button>
          </el-upload>
          <span v-if="selectedFile" class="import-file-name">{{ selectedFile.name }}</span>
        </div>
        <span class="import-hint">{{ sysText('支持 .xlsx 文件，单次最多导入 2000 行') }}</span>
      </div>

      <el-alert
        v-if="previewResult?.truncated"
        type="warning"
        :closable="false"
        :title="sysText('文件超出单次最大行数限制，仅预校验前 2000 行')"
      />

      <div v-if="previewResult" class="import-summary">
        <div class="import-summary__stats">
          <el-tag type="info">{{ sysText('总行数') }}：{{ previewResult.totalRows }}</el-tag>
          <el-tag type="success">{{ sysText('通过') }}：{{ previewResult.validRows }}</el-tag>
          <el-tag :type="previewResult.errorRows ? 'danger' : 'info'">
            {{ sysText('错误') }}：{{ previewResult.errorRows }}
          </el-tag>
        </div>
        <div class="import-summary__tools">
          <el-checkbox v-if="previewResult.errorRows > 0" v-model="onlyErrors">
            {{ sysText('仅看错误行') }}
          </el-checkbox>
          <el-button
            v-if="previewResult.errorRows > 0"
            type="danger"
            link
            icon="Download"
            @click="exportErrors"
          >
            {{ sysText('下载错误明细') }}
          </el-button>
        </div>
      </div>

      <el-table
        v-if="previewResult"
        :data="visibleRows"
        border
        max-height="360"
        size="small"
        :row-class-name="rowClassName"
      >
        <el-table-column prop="rowNumber" :label="sysText('行号')" width="70" align="center" fixed="left" />
        <el-table-column :label="sysText('校验结果')" min-width="200" fixed="left" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="row.valid" type="success" size="small">{{ sysText('通过') }}</el-tag>
            <span v-else class="import-error-text">{{ row.errors.join('；') }}</span>
          </template>
        </el-table-column>
        <el-table-column
          v-for="col in previewResult.columns"
          :key="col.field"
          :label="col.required ? `* ${col.label}` : col.label"
          min-width="130"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            {{ row.values?.[col.field] ?? '' }}
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-else-if="!previewing" :description="sysText('请先下载模板填写数据，再选择 Excel 文件进行预校验')" />

      <div v-if="previewResult && previewResult.errorRows > 0 && previewResult.validRows > 0" class="import-skip-option">
        <el-checkbox v-model="skipInvalid">
          {{ sysText('跳过错误行，仅导入校验通过的 {0} 条数据', previewResult.validRows) }}
        </el-checkbox>
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">{{ sysText('取消') }}</el-button>
      <el-button
        type="primary"
        :loading="importing"
        :disabled="!canSubmit"
        @click="handleConfirmImport"
      >
        {{ sysText('确认导入') }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage, type UploadFile } from 'element-plus'
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { menuApi } from '../api/menu'
import { downloadErrorWorkbook, type DataImportResponse, type ImportRowResult } from '../composables/importWorkbook'

export interface ImportDialogContext {
  menuId: string
  buttonCode: string
  buttonName?: string
  pageName?: string
  parentButtonCode?: string
  detailTableIndex?: number
  parentData?: Record<string, any>
}

const emit = defineEmits<{ imported: [detailTableIndex?: number] }>()

const visible = ref(false)
const context = ref<ImportDialogContext | null>(null)
const selectedFile = ref<File | null>(null)
const downloadingTemplate = ref(false)
const previewing = ref(false)
const importing = ref(false)
const previewResult = ref<DataImportResponse | null>(null)
const onlyErrors = ref(false)
const skipInvalid = ref(false)

const dialogTitle = computed(() => {
  const title = context.value?.buttonName || sysText('批量导入')
  return context.value?.pageName ? `${title} - ${context.value.pageName}` : title
})

const visibleRows = computed(() => {
  const rows = previewResult.value?.rows || []
  return onlyErrors.value ? rows.filter(item => !item.valid) : rows
})

const canSubmit = computed(() => {
  if (!selectedFile.value || !previewResult.value || previewing.value || importing.value) return false
  if (previewResult.value.validRows <= 0) return false
  if (previewResult.value.errorRows > 0 && !skipInvalid.value) return false
  return true
})

function open(ctx: ImportDialogContext) {
  resetState()
  context.value = ctx
  visible.value = true
}

function resetState() {
  selectedFile.value = null
  previewResult.value = null
  onlyErrors.value = false
  skipInvalid.value = false
  previewing.value = false
  importing.value = false
}

function rowClassName({ row }: { row: ImportRowResult }) {
  return row.valid ? '' : 'import-row--error'
}

async function downloadTemplate() {
  if (!context.value) return
  downloadingTemplate.value = true
  try {
    const blob = await menuApi.downloadImportTemplate({
      menuId: context.value.menuId,
      buttonCode: context.value.buttonCode,
      parentButtonCode: context.value.parentButtonCode,
      detailTableIndex: context.value.detailTableIndex,
      parentData: context.value.parentData
    })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${context.value.pageName || '数据导入'}_导入模板.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
  } catch (error) {
    showFailure(error, sysText('下载导入模板失败'))
  } finally {
    downloadingTemplate.value = false
  }
}

async function handleFileChange(uploadFile: UploadFile) {
  const raw = uploadFile.raw
  if (!raw || !context.value) return
  selectedFile.value = raw
  previewResult.value = null
  onlyErrors.value = false
  skipInvalid.value = false
  previewing.value = true
  try {
    previewResult.value = await menuApi.previewDataImport({
      menuId: context.value.menuId,
      buttonCode: context.value.buttonCode,
      parentButtonCode: context.value.parentButtonCode,
      detailTableIndex: context.value.detailTableIndex,
      parentData: context.value.parentData,
      file: raw
    })
    if (previewResult.value && previewResult.value.errorRows > 0) {
      onlyErrors.value = true
    }
  } catch (error) {
    showFailure(error, sysText('预校验失败'))
  } finally {
    previewing.value = false
  }
}

function exportErrors() {
  if (!previewResult.value) return
  downloadErrorWorkbook(previewResult.value.columns, previewResult.value.rows, context.value?.pageName || '导入数据')
}

async function handleConfirmImport() {
  if (!selectedFile.value || !context.value) return
  importing.value = true
  try {
    const res = await menuApi.executeDataImport({
      menuId: context.value.menuId,
      buttonCode: context.value.buttonCode,
      parentButtonCode: context.value.parentButtonCode,
      detailTableIndex: context.value.detailTableIndex,
      parentData: context.value.parentData,
      skipInvalid: skipInvalid.value,
      file: selectedFile.value
    })
    if (res.importedCount > 0) {
      ElMessage.success(sysText('成功导入 {0} 条数据', res.importedCount))
      const detailIndex = context.value.detailTableIndex
      visible.value = false
      emit('imported', detailIndex)
    } else {
      previewResult.value = res
      onlyErrors.value = true
      ElMessage.warning(sysText('存在校验错误，请修正后重新导入'))
    }
  } catch (error) {
    showFailure(error, sysText('批量导入失败'))
  } finally {
    importing.value = false
  }
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.import-dialog {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.import-step-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  padding: 10px 12px;
  background: var(--el-fill-color-lighter);
  border-radius: 8px;
}

.import-step-bar__actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.import-file-name {
  font-size: 13px;
  color: var(--el-text-color-primary);
  font-weight: 500;
}

.import-hint {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.import-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}

.import-summary__stats,
.import-summary__tools {
  display: flex;
  align-items: center;
  gap: 8px;
}

.import-error-text {
  color: var(--el-color-danger);
  font-size: 12px;
}

.import-skip-option {
  padding-top: 4px;
}

:deep(.import-row--error) {
  background: var(--el-color-danger-light-9);
}
</style>
