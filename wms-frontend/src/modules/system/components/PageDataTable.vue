<template>
  <el-table ref="tableRef" height="100%" :data="rows" :size="tableSize" :cell-style="cellColorStyle(colorColumns ?? columns)"
    v-loading="loading" border stripe highlight-current-row :row-class-name="inlineRowClass"
    :class="densityClass">
    <el-table-column v-if="checkbox" type="selection" :selectable="selectable" width="55" />
    <el-table-column v-for="col in columns" :key="col.field" :prop="col.field"
      :sortable="!edit && col.isSortable !== false ? 'custom' : false"
      :label="columnLabel(col)" align="center"
      :fixed="fixedLeftFields?.includes(col.field) ? 'left' : undefined"
      :width="resolvedSize(col).width" :min-width="resolvedSize(col).minWidth"
      :show-overflow-tooltip="!detail || !!truncate">
      <template #default="{ row }">
        <div class="cell-with-copy" :class="{ 'is-copyable': canCopy(col, row) }">
          <InlineEditCell v-if="editingEntry(row) && editable(col)"
            v-model="editingEntry(row)!.draft[col.field]" :col="col" :remark="edit?.remarks[col.field]"
            :prop="inlineCellProp(edit, editingEntry(row), col.field)"
            :rules="inlineCellRules(edit, editingEntry(row), col.field)"
            :options="options(col.field, detail ? index : undefined)" />
          <template v-else-if="col.controlTypeCode === 'ControlType_Boolean'">
            <el-tag v-if="col.useEnabledLabels && row[col.field] != null && row[col.field] !== ''"
              :type="isEnabled(row[col.field]) ? 'success' : 'info'" size="small">
              {{ isEnabled(row[col.field]) ? t('common.enabled') : t('common.disabled') }}
            </el-tag>
            <span v-else-if="!col.useEnabledLabels" class="cell-copy-content">{{ isEnabled(row[col.field]) ? t('common.yes') : t('common.no') }}</span>
          </template>
          <span v-else-if="dictionaryLabel && (col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && col.dataSource" class="cell-copy-content">
            {{ dictionaryLabel(col.field, row[col.field]) }}
          </span>
          <span v-else-if="dictionaryLabel && (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource" class="cell-copy-content">
            {{ multiLabel(col.field, row[col.field]) }}
          </span>
          <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="row[col.field]" />
          <slot v-else name="value" :row="row" :col="col">
            <span :class="['cell-copy-content', { 'table-cell-text': !detail }]">{{ displayDateTime(row[col.field]) }}</span>
          </slot>
          <el-button v-if="canCopy(col, row)" class="cell-copy-btn" icon="DocumentCopy" link size="small"
            :title="sysText('复制')" @click.stop="copyCell(col, row)" />
        </div>
      </template>
    </el-table-column>
    <el-table-column v-if="actionButtons.length || (edit && (index == null || edit.detail?.detailTableIndex === index))"
      :label="t('common.operation')" :width="Math.min(400, Math.max(240, actionButtons.length * 80))" fixed="right" align="center">
      <template #default="{ row }">
        <template v-if="editingEntry(row)">
          <template v-if="!edit?.adding || (edit.entries?.length ?? 1) <= 1">
            <el-button icon="Check" type="primary" size="small" :loading="saving" @click.stop="emit('save')">{{ t('common.save') }}</el-button>
            <el-button icon="Close" size="small" :disabled="saving" @click.stop="emit('cancel')">{{ t('common.cancel') }}</el-button>
          </template>
          <el-button v-else icon="Delete" type="danger" link size="small" :disabled="saving"
            @click.stop="emit('remove', row)">{{ sysText('移除') }}</el-button>
        </template>
        <template v-else>
          <el-button v-for="btn in actionButtons" :key="btn.id || btn.buttonCode"
            v-bind="menuButtonProps(btn)" :link="!btn.colorType" size="small" :disabled="!!edit"
            :class="{ 'operation-button': !detail }" @click="emit('action', btn, row)">
            <el-icon><component :is="menuButtonIcon(btn)" /></el-icon>
            {{ buttonLabel(btn) }}
          </el-button>
        </template>
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { sysText } from '@/locales/systemText'
import { displayDateTime } from '@/utils/displayDateTime'
import { copyText } from '@/utils/clipboard'
import type { ButtonConfig, ColumnConfig } from '../types/menuConfig'
import type { createInlineEdit } from '../composables/inlineEdit'
import { findInlineEntry, inlineCellProp, inlineCellRules, rowActionButtons } from '../composables/inlineEdit'
import { cellColorStyle } from '../cellColor'
import { columnSize as resolveColumnSize } from '../columnHeaderWidth'
import { menuButtonIcon, menuButtonProps } from '../menuButtonStyle'
import type { TableDensity } from '../composables/tablePreference'
import ColorValue from './ColorValue.vue'
import InlineEditCell from './InlineEditCell.vue'

// el-table 是唯一根节点，行点击、选择、右键事件和树形表格属性直接透传。
const props = defineProps<{
  rows: any[]
  columns: ColumnConfig[]
  colorColumns?: ColumnConfig[]
  buttons: ButtonConfig[]
  index?: number
  detail?: boolean
  truncate?: boolean
  loading?: boolean
  checkbox: boolean
  selectable: (row: any) => boolean
  edit: ReturnType<typeof createInlineEdit> | null
  saving: boolean
  columnLabel: (column: ColumnConfig) => string
  buttonLabel: (button: ButtonConfig) => string
  options: (field: string, index?: number) => any[]
  dictionaryLabel?: (field: string, value: any) => string
  density?: TableDensity
  columnWidths?: Record<string, number>
  fixedLeftFields?: string[]
  copyable?: boolean
}>()
const emit = defineEmits<{
  action: [button: ButtonConfig, row: any]
  save: []
  cancel: []
  remove: [row: any]
}>()
const { t } = useI18n()
const tableRef = ref<{ clearSelection?: () => void; doLayout?: () => void }>()
const isEnabled = (value: unknown) => value === true || value === 1 || value === '1' || value === 'true'
const editable = (col: ColumnConfig) => props.edit?.editable.has(col.field)
const actionButtons = computed(() => rowActionButtons(props.buttons))
const tableSize = computed(() => props.density === 'compact' ? 'small' : props.density === 'loose' ? 'large' : 'default')
const densityClass = computed(() => props.density && props.density !== 'default' ? `table-density--${props.density}` : undefined)
watch(() => props.density, () => nextTick(() => tableRef.value?.doLayout?.()))
const copyEnabled = computed(() => props.copyable !== false)
function editingEntry(row: any) {
  return props.edit ? findInlineEntry(props.edit, row) : null
}
function inlineRowClass({ row }: { row: any }) {
  return editingEntry(row) ? 'inline-editing-row' : ''
}
function columnSize(col: ColumnConfig) {
  return resolveColumnSize({
    label: props.columnLabel(col),
    width: col.width,
    sortable: !props.edit && col.isSortable !== false,
    editingMin: props.index == null && editable(col),
    fixedEdit: props.index != null && editable(col)
  })
}
function resolvedSize(col: ColumnConfig) {
  const preferred = props.columnWidths?.[col.field]
  if (preferred) return { width: preferred, minWidth: undefined }
  return columnSize(col)
}
function multiLabel(field: string, value: any) {
  return value ? String(value).split(',').map(item => props.dictionaryLabel?.(field, item.trim())).join(', ') : value
}
function cellCopyText(col: ColumnConfig, row: any) {
  const value = row[col.field]
  if (col.controlTypeCode === 'ControlType_Boolean') {
    if (col.useEnabledLabels) {
      if (value == null || value === '') return ''
      return isEnabled(value) ? t('common.enabled') : t('common.disabled')
    }
    return isEnabled(value) ? t('common.yes') : t('common.no')
  }
  if (props.dictionaryLabel && (col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && col.dataSource) {
    return String(props.dictionaryLabel(col.field, value) ?? '')
  }
  if (props.dictionaryLabel && (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource) {
    return String(multiLabel(col.field, value) ?? '')
  }
  const displayed = displayDateTime(value)
  return displayed == null ? '' : String(displayed)
}
function canCopy(col: ColumnConfig, row: any) {
  if (!copyEnabled.value || props.edit || editingEntry(row)) return false
  if (['ControlType_FileUpload', 'ControlType_ImageUpload', 'ControlType_Color'].includes(col.controlTypeCode)) return false
  return cellCopyText(col, row).trim() !== ''
}
async function copyCell(col: ColumnConfig, row: any) {
  const text = cellCopyText(col, row)
  if (await copyText(text)) ElMessage.success(sysText('已复制'))
  else ElMessage.warning(sysText('复制失败'))
}
defineExpose({
  clearSelection: () => tableRef.value?.clearSelection?.()
})
</script>

<style scoped>
:deep(.inline-editing-row) {
  position: relative;
  z-index: 2;
}

:deep(.inline-editing-row > td.el-table__cell) {
  overflow: visible;
}

:deep(.inline-editing-row .cell) {
  display: flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

:deep(.inline-editing-row .cell:has(.inline-edit-cell)) {
  overflow: visible;
}

.cell-with-copy {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  max-width: 100%;
}

.cell-copy-content {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cell-copy-btn {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  opacity: 0;
  pointer-events: none;
  padding: 2px;
  min-height: auto;
  background: var(--el-bg-color, #fff);
  border-radius: 3px;
}

.cell-with-copy:hover .cell-copy-btn,
.cell-copy-btn:focus-visible {
  opacity: 1;
  pointer-events: auto;
}

.el-table.table-density--compact :deep(.el-table__header th.el-table__cell) {
  height: 28px;
  padding: 2px 0;
  font-size: 12px;
}

.el-table.table-density--compact :deep(.el-table__body td.el-table__cell) {
  height: 24px;
  padding: 2px 0;
  font-size: 12px;
}

.el-table.table-density--compact :deep(.el-table__cell .cell) {
  line-height: 18px;
  padding: 0 8px;
}

.el-table.table-density--compact :deep(.el-table__cell .table-cell-text),
.el-table.table-density--compact :deep(.el-table__cell span),
.el-table.table-density--compact :deep(.el-table__cell .el-tag) {
  font-size: 12px;
}

.el-table.table-density--compact :deep(.el-table__body td.el-table__cell .el-button) {
  height: 22px;
  line-height: 20px;
  font-size: 12px;
}

.el-table.table-density--loose :deep(.el-table__header th.el-table__cell) {
  height: 44px;
  padding: 10px 0;
  font-size: 14px;
}

.el-table.table-density--loose :deep(.el-table__body td.el-table__cell) {
  height: 44px;
  padding: 11px 0;
  font-size: 14px;
}

.el-table.table-density--loose :deep(.el-table__cell .cell) {
  line-height: 24px;
  padding: 0 14px;
}

.el-table.table-density--loose :deep(.el-table__cell .table-cell-text),
.el-table.table-density--loose :deep(.el-table__cell span),
.el-table.table-density--loose :deep(.el-table__cell .el-tag) {
  font-size: 14px;
}
</style>
