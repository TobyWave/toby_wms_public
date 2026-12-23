<template>
  <div v-if="summary" class="rule-summary">
    <span :title="summary">{{ summary }}</span>
    <el-button v-if="agent?.features.value.copilot" link type="primary"
      @click="agent.open('请解释这些规则命中的含义，并列出需要核实的事项。', summary)">询问副驾驶</el-button>
  </div>
</template>
<script setup lang="ts">
import { computed } from 'vue'
import type { ColumnConfig } from '../system/types/menuConfig'
import { useAgent } from './agent'
import { summarizeRules } from './diagnosis'
const props = defineProps<{ columns: ColumnConfig[]; rows: Record<string, unknown>[]; selected: Record<string, unknown>[] }>()
const agent = useAgent()
const summary = computed(() => {
  const rows = props.selected.length ? props.selected : props.rows
  const hits = summarizeRules(props.columns, rows)
  return hits ? (props.selected.length ? '已选 ' : '本页 ') + rows.length + ' 条 · 整行规则命中 ' + hits : ''
})
</script>
<style scoped>
.rule-summary { display: flex; align-items: center; gap: 12px; padding: 6px 12px; font-size: 13px; color: var(--el-color-primary); background: var(--el-color-primary-light-9); }
span { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
</style>
