<template>
  <template v-for="col in columns" :key="col.field">
    <el-form-item
      :label="label(col)"
      :class="col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime' ? 'date-range-item' : ''"
    >
      <!-- 日期范围选择器 -->
      <el-date-picker
        v-if="col.controlTypeCode === 'ControlType_Date'"
        v-model="searchForm[col.field]"
        type="daterange"
        :start-placeholder="t('common.startDate')"
        :end-placeholder="t('common.endDate')"
        clearable
        value-format="YYYY-MM-DD"
        :style="{ width: advanced ? '320px' : '220px' }"
      />
      <!-- 日期时间范围选择器 -->
      <el-date-picker
        v-else-if="col.controlTypeCode === 'ControlType_DateTime'"
        v-model="searchForm[col.field]"
        type="datetimerange"
        :default-time="rangeDefaultTime"
        :start-placeholder="t('common.startDate')"
        :end-placeholder="t('common.endDate')"
        clearable
        value-format="YYYY-MM-DD HH:mm:ss"
        :style="{ width: advanced ? '420px' : '360px' }"
      />
      <!-- 下拉框（仅当配置了数据源时才显示选项） -->
      <el-select
        v-else-if="(col.controlTypeCode === 'ControlType_Select') && col.dataSource"
        v-model="searchForm[col.field]"
        filterable
        :fit-input-width="advanced"
        :popper-class="advanced ? 'advanced-search-dropdown' : undefined"
        :allow-create="col.allowSearchInput === true"
        :default-first-option="col.allowSearchInput === true"
        :placeholder="t('message.selectPlaceholder', { field: label(col) })"
        clearable
        :style="{ width: advanced ? '100%' : '190px' }"
      >
        <el-option
          v-for="item in options(col.field)"
          :key="item.id ?? item.value"
          :label="item.text || item.label"
          :value="item.id ?? item.value"
        />
      </el-select>
      <!-- 多选下拉框 -->
      <el-select
        v-else-if="col.controlTypeCode === 'ControlType_MultiSelect' && col.dataSource"
        v-model="searchForm[col.field]"
        :placeholder="t('message.selectPlaceholder', { field: label(col) })"
        clearable
        multiple
        collapse-tags
        collapse-tags-tooltip
        :fit-input-width="advanced"
        :popper-class="advanced ? 'advanced-search-dropdown' : undefined"
        :style="{ width: advanced ? '100%' : '190px' }"
      >
        <el-option
          v-for="item in options(col.field)"
          :key="item.id ?? item.value"
          :label="item.text || item.label"
          :value="item.id ?? item.value"
        />
      </el-select>
      <!-- 树形下拉 / 树形多选 -->
      <TreeSelectInput
        v-else-if="(col.controlTypeCode === 'ControlType_TreeSelect' || col.controlTypeCode === 'ControlType_MultiTreeSelect') && col.dataSource"
        v-model="searchForm[col.field]"
        :options="options(col.field)"
        :multiple="col.controlTypeCode === 'ControlType_MultiTreeSelect'"
        :check-strictly="col.treeCheckStrictly"
        :default-expand-all="col.treeDefaultExpandAll"
        :placeholder="t('message.selectPlaceholder', { field: label(col) })"
        :fit-input-width="advanced"
        :popper-class="advanced ? 'advanced-search-dropdown' : undefined"
        :style="{ width: advanced ? '100%' : '190px' }"
      />
      <!-- 数字输入框 -->
      <el-input-number
        :style="advanced ? { width: '100%' } : undefined"
        v-else-if="col.controlTypeCode === 'ControlType_Number'"
        v-model="searchForm[col.field]"
        :placeholder="t('message.inputPlaceholder', { field: label(col) })"
        clearable
      />
      <!-- 文本框（兜底） -->
      <el-input
        v-else
        v-model="searchForm[col.field]"
        :placeholder="t('message.inputPlaceholder', { field: label(col) })"
        clearable
      />
    </el-form-item>
  </template>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { rangeDefaultTime } from '@/utils/dateRange'
import type { ColumnConfig } from '../types/menuConfig'
import TreeSelectInput from './TreeSelectInput.vue'

defineProps<{
  columns: ColumnConfig[]
  searchForm: Record<string, any>
  label: (column: ColumnConfig) => string
  options: (field: string) => any[]
  advanced?: boolean
}>()
const { t } = useI18n()
</script>

<style>
/* 下拉面板挂载在 body，长选项在高级查询输入框宽度内换行。 */
.advanced-search-dropdown .el-select-dropdown__item {
  height: auto;
  padding-block: 7px;
  line-height: 20px;
  white-space: normal;
  overflow-wrap: anywhere;
}
</style>
