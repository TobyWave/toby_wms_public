<template>
  <div v-if="chips.length" class="active-search-chips">
    <el-tag
      v-for="chip in chips"
      :key="chip.field"
      closable
      size="small"
      :title="chip.title"
      @close="emit('remove', chip.field)"
    >
      {{ chip.label }}：{{ chip.text }}
    </el-tag>
    <el-button link type="primary" size="small" @click="emit('clear-all')">{{ sysText('清空筛选') }}</el-button>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { sysText } from '@/locales/systemText'
import type { ColumnConfig } from '../types/menuConfig'
import { formatBatchPreview, isBatchTextValue } from '../composables/batchInput'

const props = withDefaults(defineProps<{
  columns: ColumnConfig[]
  searchForm: Record<string, any>
  label: (col: ColumnConfig) => string
  options: (field: string) => any[]
  onlyAdvanced?: boolean
}>(), { onlyAdvanced: true })

const emit = defineEmits<{ remove: [field: string]; 'clear-all': [] }>()

const chips = computed(() => props.columns.flatMap(col => {
  if (props.onlyAdvanced && col.isAdvancedSearch !== true) return []
  const value = props.searchForm[col.field]
  if (value == null || value === '' || (Array.isArray(value) && !value.length)) return []
  const formatted = formatValue(col, value)
  return [{ field: col.field, label: props.label(col), text: formatted.text, title: formatted.title }]
}))

function optionLabel(field: string, value: unknown) {
  const item = props.options(field).find(opt => (opt.id ?? opt.value) == value)
  return item?.text || item?.label || String(value ?? '')
}

function formatValue(col: ColumnConfig, value: any): { text: string; title?: string } {
  if (isBatchTextValue(value)) {
    const preview = formatBatchPreview(String(value))
    return { text: sysText('共 {0} 项', preview.count), title: preview.items.slice(0, 8).join('\n') }
  }
  if (Array.isArray(value)) {
    if (col.controlTypeCode === 'ControlType_Date' || col.controlTypeCode === 'ControlType_DateTime') {
      return { text: value.filter(Boolean).join(' ~ ') }
    }
    return { text: value.map(item => optionLabel(col.field, item)).join('、') }
  }
  if (col.dataSource && (
    col.controlTypeCode === 'ControlType_Select' || col.controlTypeCode === 'ControlType_TreeSelect'
  )) {
    return { text: optionLabel(col.field, value) }
  }
  return { text: String(value) }
}
</script>

<style scoped>
.active-search-chips {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin: 0 0 8px;
}
</style>
