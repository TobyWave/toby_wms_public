<template>
  <template v-for="col in formColumns" :key="col.field">
    <el-form-item
      v-if="col.isHidden !== true"
      :label="getColumnLabelForForm(col)"
      :prop="col.field"
    >
      <!-- 日期选择器 -->
      <el-date-picker
        v-if="col.controlTypeCode === 'ControlType_Date'"
        v-model="editForm[col.field]"
        type="date"
        :placeholder="`请选择${getColumnLabelForForm(col)}`"
        clearable
        value-format="YYYY-MM-DD"
        style="width: 100%"
        :disabled="col.isReadonly || dialogMode === 'view'"
      />
      <!-- 日期时间选择器 -->
      <el-date-picker
        v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
        v-model="editForm[col.field]"
        type="datetime"
        :placeholder="`请选择${getColumnLabelForForm(col)}`"
        clearable
        value-format="YYYY-MM-DD HH:mm:ss"
        style="width: 100%"
        :disabled="col.isReadonly || dialogMode === 'view'"
      />
      <!-- 下拉框 -->
      <el-select
        v-else-if="col.controlTypeCode === 'ControlType_Select' && col.dataSource"
        v-model="editForm[col.field]"
        :placeholder="`请选择${getColumnLabelForForm(col)}`"
        clearable
        style="width: 100%"
        :disabled="col.isReadonly || dialogMode === 'view'"
      >
        <el-option
          v-for="item in getDictionaryData(col.field)"
          :key="item.id ?? item.value"
          :label="item.text || item.label"
          :value="item.id ?? item.value"
        />
      </el-select>
      <!-- 多选下拉框 -->
      <el-select
        v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
        v-model="editForm[col.field]"
        :placeholder="`请选择${getColumnLabelForForm(col)}`"
        clearable
        multiple
        style="width: 100%"
        :disabled="col.isReadonly || dialogMode === 'view'"
      >
        <el-option
          v-for="item in getDictionaryData(col.field)"
          :key="item.id ?? item.value"
          :label="item.text || item.label"
          :value="item.id ?? item.value"
        />
      </el-select>
      <!-- 树形下拉 / 树形多选 -->
      <TreeSelectInput
        v-else-if="(col.controlTypeCode === 'ControlType_TreeSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource"
        v-model="editForm[col.field]"
        :options="getDictionaryData(col.field)"
        :multiple="col.controlTypeCode === 'ControlType_MultiTreeSelect'"
        :check-strictly="col.treeCheckStrictly"
        :default-expand-all="col.treeDefaultExpandAll"
        :placeholder="`请选择${getColumnLabelForForm(col)}`"
        :disabled="col.isReadonly || dialogMode === 'view'"
      />
      <!-- 数字输入框 -->
      <el-input-number
        v-else-if="col.controlTypeCode === 'ControlType_Number'"
        v-model="editForm[col.field]"
        :placeholder="`请输入${getColumnLabelForForm(col)}`"
        :disabled="col.isReadonly || dialogMode === 'view'"
        style="width: 100%"
      />
      <!-- 颜色选择 -->
      <ColorFieldInput
        v-else-if="col.controlTypeCode === 'ControlType_Color'"
        v-model="editForm[col.field]"
        :disabled="col.isReadonly || dialogMode === 'view'"
      />
      <!-- 布尔值 -->
      <el-switch
        v-else-if="col.controlTypeCode === 'ControlType_Boolean' "
        v-model="editForm[col.field]"
        :active-value="1"
        :inactive-value="0"
        :disabled="col.isReadonly || dialogMode === 'view'"
      />
      <!-- 密码框 -->
      <el-input
        v-else-if="col.controlTypeCode === 'ControlType_Password'"
        v-model="editForm[col.field]"
        type="password"
        show-password
        :placeholder="`请输入${getColumnLabelForForm(col)}`"
        :disabled="col.isReadonly || dialogMode === 'view'"
      />
      <!-- 文本域 -->
      <el-input
        v-else-if="col.controlTypeCode === 'ControlType_MultiLineText'"
        v-model="editForm[col.field]"
        type="textarea"
        :rows="3"
        :placeholder="`请输入${getColumnLabelForForm(col)}`"
        :disabled="col.isReadonly || dialogMode === 'view'"
      />
      <!-- 默认文本框 -->
      <el-input
        v-else
        v-model="editForm[col.field]"
        :placeholder="`请输入${getColumnLabelForForm(col)}`"
        :disabled="col.isPrimaryKey || col.isReadonly || dialogMode === 'view'"
      />
      <FieldRemark :text="col.remark" />
    </el-form-item>
  </template>
</template>

<script setup lang="ts">
import FieldRemark from '@/modules/system/components/FieldRemark.vue'
import ColorFieldInput from './ColorFieldInput.vue'
import TreeSelectInput from './TreeSelectInput.vue'

defineProps<{
  formColumns: any[]
  editForm: Record<string, any>
  dialogMode: 'add' | 'edit' | 'view'
  getColumnLabelForForm: (column: any) => string
  getDictionaryData: (field: string) => any[]
}>()
</script>
