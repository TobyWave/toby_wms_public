<template>
  <el-form-item
    class="inline-edit-cell"
    :prop="prop ?? col.field"
    :rules="rules"
    :title="remark || col.remark || undefined"
    @click.stop
    @dblclick.stop
  >
    <el-input-number v-if="col.controlTypeCode === 'ControlType_Number'" v-model="value" :controls="false" size="small" style="width: 100%" />
    <el-switch v-else-if="col.controlTypeCode === 'ControlType_Boolean'" v-model="value" size="small" :active-value="1" :inactive-value="0" />
    <el-date-picker
      v-else-if="['ControlType_Date', 'ControlType_DateTime'].includes(col.controlTypeCode)"
      v-model="value" size="small" style="width: 100%"
      :type="col.controlTypeCode === 'ControlType_Date' ? 'date' : 'datetime'"
      :value-format="col.controlTypeCode === 'ControlType_Date' ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss'"
    />
    <el-select
      v-else-if="['ControlType_Select', 'ControlType_MultiSelect'].includes(col.controlTypeCode)"
      v-model="value" size="small" clearable collapse-tags
      :multiple="col.controlTypeCode === 'ControlType_MultiSelect'"
    >
      <el-option v-for="item in options" :key="item.id" :label="item.text" :value="item.id" />
    </el-select>
    <TreeSelectInput
      v-else-if="col.controlTypeCode === 'ControlType_TreeSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect'"
      v-model="value"
      :options="options"
      :multiple="col.controlTypeCode === 'ControlType_MultiTreeSelect'"
      :check-strictly="col.treeCheckStrictly"
      :default-expand-all="col.treeDefaultExpandAll"
    />
    <ColorFieldInput v-else-if="col.controlTypeCode === 'ControlType_Color'" v-model="value" />
    <el-input v-else v-model="value" size="small" />
  </el-form-item>
</template>

<script setup lang="ts">
import type { ColumnConfig } from '../api/menu'
import ColorFieldInput from './ColorFieldInput.vue'
import TreeSelectInput from './TreeSelectInput.vue'

defineProps<{ col: ColumnConfig; remark?: string; options: { id: any; text: string; parentValue?: any; disabled?: boolean }[]; prop?: string; rules?: any }>()
const value = defineModel<any>()
</script>

<style scoped>
.inline-edit-cell {
  position: relative;
  margin: 0;
  width: 100%;
}

.inline-edit-cell :deep(.el-form-item__content) {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-left: 0 !important;
  line-height: 1;
  width: 100%;
}

.inline-edit-cell :deep(.el-form-item__error) {
  position: absolute;
  top: calc(100% - 1px);
  left: 0;
  right: 0;
  z-index: 4;
  padding-top: 0;
  line-height: 1.2;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  text-align: center;
  pointer-events: none;
}

.inline-edit-cell :deep(.el-switch) {
  margin: 0 auto;
}

.inline-edit-cell :deep(.el-input),
.inline-edit-cell :deep(.el-select),
.inline-edit-cell :deep(.el-input-number),
.inline-edit-cell :deep(.el-date-editor),
.inline-edit-cell :deep(.el-tree-select) {
  width: 100%;
}

.inline-edit-cell :deep(.el-input__wrapper),
.inline-edit-cell :deep(.el-select__wrapper),
.inline-edit-cell :deep(.el-tree-select .el-select__wrapper) {
  min-height: 24px;
}

.inline-edit-cell :deep(.color-field-input .el-input__wrapper) {
  min-height: 24px;
}

.inline-edit-cell :deep(.el-color-picker),
.inline-edit-cell :deep(.el-color-picker__trigger) {
  width: 24px;
  height: 24px;
}
</style>
