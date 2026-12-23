<template>
  <el-table height="100%" :data="rows" :cell-style="cellColorStyle(colorColumns ?? columns)"
    v-loading="loading" border stripe highlight-current-row :row-class-name="inlineRowClass">
    <el-table-column v-if="checkbox" type="selection" :selectable="selectable" width="55" />
    <el-table-column v-for="col in columns" :key="col.field" :prop="col.field"
      :sortable="!edit && col.isSortable !== false ? 'custom' : false"
      :label="columnLabel(col)" align="center"
      :width="columnSize(col).width" :min-width="columnSize(col).minWidth"
      :show-overflow-tooltip="!detail || !!truncate">
      <template #default="{ row }">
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
          <span v-else-if="!col.useEnabledLabels">{{ isEnabled(row[col.field]) ? t('common.yes') : t('common.no') }}</span>
        </template>
        <span v-else-if="dictionaryLabel && (col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect') && col.dataSource">
          {{ dictionaryLabel(col.field, row[col.field]) }}
        </span>
        <span v-else-if="dictionaryLabel && (col.controlTypeCode === 'ControlType_MultiSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource">
          {{ multiLabel(col.field, row[col.field]) }}
        </span>
        <ColorValue v-else-if="col.controlTypeCode === 'ControlType_Color'" :value="row[col.field]" />
        <slot v-else name="value" :row="row" :col="col">
          <span :class="{ 'table-cell-text': !detail }">{{ displayDateTime(row[col.field]) }}</span>
        </slot>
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
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { sysText } from '@/locales/systemText'
import { displayDateTime } from '@/utils/displayDateTime'
import type { ButtonConfig, ColumnConfig } from '../types/menuConfig'
import type { createInlineEdit } from '../composables/inlineEdit'
import { findInlineEntry, inlineCellProp, inlineCellRules, rowActionButtons } from '../composables/inlineEdit'
import { cellColorStyle } from '../cellColor'
import { columnSize as resolveColumnSize } from '../columnHeaderWidth'
import { menuButtonIcon, menuButtonProps } from '../menuButtonStyle'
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
}>()
const emit = defineEmits<{ action: [button: ButtonConfig, row: any]; save: []; cancel: []; remove: [row: any] }>()
const { t } = useI18n()
const isEnabled = (value: unknown) => value === true || value === 1 || value === '1' || value === 'true'
const editable = (col: ColumnConfig) => props.edit?.editable.has(col.field)
const actionButtons = computed(() => rowActionButtons(props.buttons))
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
function multiLabel(field: string, value: any) {
  return value ? String(value).split(',').map(item => props.dictionaryLabel?.(field, item.trim())).join(', ') : value
}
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
</style>
