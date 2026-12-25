<template>
  <div class="table-view-toolbar">
    <div class="table-view-toolbar__left">
      <template v-if="selectedRows.length">
        <span>{{ sysText('已选 {0} 条', selectedRows.length) }}</span>
        <span v-for="metric in stats.metrics" :key="metric.field" class="table-view-toolbar__metric">
          {{ metric.label }} {{ metric.sum }}
        </span>
        <el-button link type="primary" size="small" @click="emit('clear-selection')">{{ sysText('清空选择') }}</el-button>
      </template>
    </div>
    <div class="table-view-toolbar__right">
      <el-radio-group :model-value="density" size="small" @update:model-value="onDensityChange">
        <el-radio-button value="compact">{{ sysText('紧凑') }}</el-radio-button>
        <el-radio-button value="default">{{ sysText('默认') }}</el-radio-button>
        <el-radio-button value="loose">{{ sysText('宽松') }}</el-radio-button>
      </el-radio-group>
      <el-popover placement="bottom-end" :width="260" trigger="click">
        <template #reference>
          <el-button size="small">{{ sysText('列设置') }}</el-button>
        </template>
        <div class="column-settings">
          <div v-for="col in columns" :key="col.field" class="column-settings__row">
            <el-checkbox
              :model-value="!hiddenFields.includes(col.field)"
              @change="(checked: string | number | boolean) => toggleVisible(col.field, checked === true)"
            >
              {{ label(col) }}
            </el-checkbox>
            <el-button
              link
              size="small"
              :type="fixedLeftFields.includes(col.field) ? 'primary' : 'default'"
              :title="fixedLeftFields.includes(col.field) ? sysText('取消固定') : sysText('固定到左侧')"
              @click="toggleFixed(col.field)"
            >
              <el-icon><component :is="fixedLeftFields.includes(col.field) ? 'Lock' : 'Unlock'" /></el-icon>
            </el-button>
          </div>
          <el-button class="column-settings__reset" size="small" @click="emit('reset')">{{ sysText('恢复默认') }}</el-button>
        </div>
      </el-popover>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { sysText } from '@/locales/systemText'
import type { ColumnConfig } from '../types/menuConfig'
import type { TableDensity } from '../composables/tablePreference'
import { computeSelectionStats } from '../composables/tableSelectionStats'

const props = defineProps<{
  columns: ColumnConfig[]
  selectedRows: Record<string, any>[]
  density: TableDensity
  hiddenFields: string[]
  fixedLeftFields: string[]
  label: (col: ColumnConfig) => string
}>()

const emit = defineEmits<{
  'clear-selection': []
  'update:density': [density: TableDensity]
  'update:hiddenFields': [fields: string[]]
  'update:fixedLeftFields': [fields: string[]]
  reset: []
}>()

const stats = computed(() => computeSelectionStats(props.selectedRows, props.columns, props.label))

function onDensityChange(value: string | number | boolean | undefined) {
  if (value === 'compact' || value === 'default' || value === 'loose') emit('update:density', value)
}

function toggleVisible(field: string, visible: boolean) {
  const hidden = new Set(props.hiddenFields)
  if (visible) hidden.delete(field)
  else {
    const visibleCount = props.columns.filter(col => !hidden.has(col.field) && col.field !== field).length
    if (!visibleCount) return
    hidden.add(field)
  }
  emit('update:hiddenFields', [...hidden])
}

function toggleFixed(field: string) {
  const fixed = new Set(props.fixedLeftFields)
  if (fixed.has(field)) fixed.delete(field)
  else fixed.add(field)
  emit('update:fixedLeftFields', [...fixed])
}
</script>

<style scoped>
.table-view-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 28px;
  margin-bottom: 4px;
  flex: none;
}

.table-view-toolbar__left,
.table-view-toolbar__right {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.table-view-toolbar__left {
  color: var(--el-text-color-regular);
  font-size: 12px;
  flex-wrap: wrap;
}

.table-view-toolbar__metric {
  color: var(--el-text-color-secondary);
}

.column-settings {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-height: 320px;
  overflow: auto;
}

.column-settings__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.column-settings__reset {
  margin-top: 8px;
  align-self: flex-end;
}
</style>
