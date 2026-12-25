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
        @keyup.enter="emit('submit')"
      />
      <!-- 文本框（兜底） -->
      <el-input
        v-else
        :model-value="textDisplay(col.field)"
        :placeholder="t('message.inputPlaceholder', { field: label(col) })"
        :readonly="isBatchTextValue(searchForm[col.field])"
        :clearable="!isBatchTextValue(searchForm[col.field])"
        @update:model-value="(value: string) => updateText(col.field, value)"
        @clear="searchForm[col.field] = ''"
        @keyup.enter="emit('submit')"
        @paste="(event: ClipboardEvent) => handlePaste(event, col.field)"
      >
        <template #suffix>
          <span class="batch-input-actions">
            <el-icon
              v-if="isBatchTextValue(searchForm[col.field])"
              class="batch-input-trigger"
              :title="sysText('清空')"
              @click.stop="searchForm[col.field] = ''"
            >
              <CircleClose />
            </el-icon>
            <el-icon class="batch-input-trigger" :title="sysText('批量输入')" @click.stop="openBatch(col.field)">
              <Tickets />
            </el-icon>
          </span>
        </template>
      </el-input>
    </el-form-item>
  </template>

  <el-dialog
    v-model="batchVisible"
    :title="sysText('批量输入')"
    width="480px"
    append-to-body
    destroy-on-close
  >
    <el-input v-model="batchDraft" type="textarea" :rows="8" :placeholder="sysText('支持换行、逗号或分号分隔')" />
    <div class="batch-input-meta">
      {{ sysText('去重后 {0} 项', batchPreview.count) }}
      <span v-if="batchPreview.truncated">{{ sysText('已截取前 {0} 条', MAX_BATCH_ITEMS) }}</span>
    </div>
    <template #footer>
      <el-button @click="batchDraft = ''">{{ sysText('清空') }}</el-button>
      <el-button @click="batchVisible = false">{{ sysText('取消') }}</el-button>
      <el-button type="primary" @click="confirmBatch">{{ sysText('确定') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { CircleClose, Tickets } from '@element-plus/icons-vue'
import { sysText } from '@/locales/systemText'
import { rangeDefaultTime } from '@/utils/dateRange'
import type { ColumnConfig } from '../types/menuConfig'
import {
  MAX_BATCH_ITEMS,
  formatBatchPreview,
  isBatchTextValue,
  parseBatchTokens,
  storeBatchValue
} from '../composables/batchInput'
import TreeSelectInput from './TreeSelectInput.vue'

const props = defineProps<{
  columns: ColumnConfig[]
  searchForm: Record<string, any>
  label: (column: ColumnConfig) => string
  options: (field: string) => any[]
  advanced?: boolean
}>()
const emit = defineEmits<{ submit: [] }>()
const { t } = useI18n()
const batchVisible = ref(false)
const batchField = ref('')
const batchDraft = ref('')
const batchPreview = computed(() => {
  const parsed = parseBatchTokens(batchDraft.value)
  return { count: parsed.items.length, truncated: parsed.truncated }
})

function textDisplay(field: string) {
  const value = props.searchForm[field]
  if (!isBatchTextValue(value)) return value ?? ''
  return sysText('共 {0} 项', formatBatchPreview(String(value)).count)
}

function updateText(field: string, value: string) {
  if (isBatchTextValue(props.searchForm[field])) return
  props.searchForm[field] = value
}

function handlePaste(event: ClipboardEvent, field: string) {
  const text = event.clipboardData?.getData('text') ?? ''
  if (!/[\r\n]/.test(text)) return
  const parsed = parseBatchTokens(text)
  if (parsed.items.length < 2) return
  event.preventDefault()
  props.searchForm[field] = storeBatchValue(parsed.items)
  if (parsed.truncated) ElMessage.warning(sysText('已截取前 {0} 条', MAX_BATCH_ITEMS))
}

function openBatch(field: string) {
  batchField.value = field
  const current = props.searchForm[field]
  batchDraft.value = current == null ? '' : String(current)
  batchVisible.value = true
}

function confirmBatch() {
  const parsed = parseBatchTokens(batchDraft.value)
  props.searchForm[batchField.value] = storeBatchValue(parsed.items)
  if (parsed.truncated) ElMessage.warning(sysText('已截取前 {0} 条', MAX_BATCH_ITEMS))
  batchVisible.value = false
}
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

.batch-input-actions {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.batch-input-trigger {
  cursor: pointer;
  color: var(--el-text-color-secondary);
}

.batch-input-trigger:hover {
  color: var(--el-color-primary);
}

.batch-input-meta {
  margin-top: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  display: flex;
  gap: 12px;
}
</style>
