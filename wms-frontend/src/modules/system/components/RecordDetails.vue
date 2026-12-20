<script setup lang="ts">
import { computed } from 'vue'
import type { ColumnConfig } from '../api/menu'

const props = defineProps<{
  columns: ColumnConfig[]
  row: Record<string, unknown>
  label: (col: ColumnConfig) => string
}>()

const fields = computed(() => props.columns.map(col => {
  const value = props.row[col.field]
  const label = props.label(col)
  const text = String(value ?? '').trim()
  return {
    col, label,
    empty: !text,
    wide: text.length > 36 || text.includes('\n') || /备注|说明|remark|description|textarea|upload/i.test(
      [col.field, col.columnName, label, col.controlTypeCode].join(' ')
    )
  }
}))

const status = computed(() => fields.value.find(({ col, label }, index) =>
  index > 0 && /状态$|status$/i.test(col.columnName || label || col.field)
))
const remaining = computed(() => fields.value.slice(1).filter(item => item !== status.value))
</script>

<template>
  <div v-if="fields.length" class="record">
    <dl class="summary">
      <div class="identity">
        <dt>{{ fields[0].label }}</dt>
        <dd>
          <span v-if="fields[0].empty" class="empty">—</span>
          <slot v-else :col="fields[0].col" />
        </dd>
      </div>
      <div v-if="status" class="status">
        <dt>{{ status.label }}</dt>
        <dd>
          <span v-if="status.empty" class="empty">—</span>
          <slot v-else :col="status.col" />
        </dd>
      </div>
    </dl>
    <dl v-if="remaining.length" class="fields">
      <div v-for="item in remaining" :key="item.col.field" :class="{ wide: item.wide }">
        <dt>{{ item.label }}</dt>
        <dd>
          <span v-if="item.empty" class="empty">—</span>
          <slot v-else :col="item.col" />
        </dd>
      </div>
    </dl>
  </div>
</template>

<style scoped lang="scss">
.record {
  max-height: 62vh;
  overflow: auto;
  overflow-wrap: anywhere;
  line-height: 1.5;
  container-type: inline-size;
}

dl, dd { margin: 0; }
dt { color: var(--el-text-color-regular); font-size: 13px; }
dd { color: var(--el-text-color-primary); font-size: 15px; white-space: pre-wrap; }
.empty { color: var(--el-text-color-placeholder); }

.summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px 20px;
  background: var(--el-color-primary-light-9);
  border-radius: 10px;

  dd { margin-top: 4px; }
  .identity dd { font-size: 20px; font-weight: 600; }
  .status {
    text-align: center;
    flex: 0 0 auto;
    max-width: 40%;

    dd {
      padding: 2px 12px;
      border-radius: 14px;
      background: var(--el-bg-color);
      color: var(--el-color-primary);
      font-weight: 600;
    }
  }
}

.fields {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  padding: 2px 4px 0;

  > div {
    padding: 14px 16px;
    border-bottom: 1px solid var(--el-border-color-lighter);
  }
  .wide { grid-column: 1 / -1; }
  dd { margin-top: 4px; }
}

.record :deep(.el-button.is-link) {
  max-width: 100%;
  white-space: normal;
  height: auto;
  span { min-width: 0; }
}

@container (max-width: 500px) {
  .fields { grid-template-columns: minmax(0, 1fr); }
  .fields > div, .summary { padding: 12px; }
}
</style>
