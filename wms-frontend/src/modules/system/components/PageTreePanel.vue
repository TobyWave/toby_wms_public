<template>
  <el-card shadow="never" class="tree-card" :class="{ 'wrap-labels': wrapLabels }">
    <template #header>
      <div class="card-header" :style="{ minHeight: headerHeight + 'px' }">
        <span>{{ title || '树形数据' }}</span>
      </div>
    </template>
    <el-tree
      :data="treeData"
      :props="{ children: 'children', label: 'label', class: nodeClass }"
      node-key="id"
      :default-expand-all="config?.defaultExpandAll === true"
      @node-click="(row: any) => emit('select', row)"
      @node-contextmenu="(event: MouseEvent, row: any) => emit('context', event, row)"
      v-loading="treeLoading"
    >
      <template #default="{ node, data }">
        <span class="custom-tree-node"
          :style="{ color: nodeStyle?.({ row: data.data ?? {}, column: { property: config?.labelField } }).color }">
          <span>{{ node.label }}</span>
        </span>
      </template>
    </el-tree>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ColumnConfig, TreeTableConfig } from '../types/menuConfig'
import { cellColorStyle } from '../cellColor'

const props = defineProps<{
  wrapLabels?: boolean
  title?: string
  columns?: ColumnConfig[]
  headerHeight: number
  config?: TreeTableConfig
  treeData: any[]
  selectedId?: string | number
  treeLoading: boolean
}>()
const nodeStyle = computed(() => cellColorStyle(props.columns))
const emit = defineEmits<{ select: [row: any]; context: [event: MouseEvent, row: any] }>()
// 点击分组或编辑中拒绝切换时，仍然标记右侧实际关联的节点。
function nodeClass(data: { id: string | number }) {
  return props.selectedId != null && data.id === props.selectedId ? 'selected-tree-node' : ''
}
</script>

<style scoped lang="scss">
.tree-card {
  height: 100%;
  display: flex;
  flex-direction: column;

  :deep(.el-card__header) {
    padding: 12px 12px 1px;
    border-bottom-color: #e2ebf2;
  }

  :deep(.el-card__body) {
    padding: 12px;
    flex: 1;
    overflow-y: auto;
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-weight: 500;
  }

  :deep(.selected-tree-node > .el-tree-node__content) {
    background-color: var(--el-color-primary-light-9);
    box-shadow: inset 3px 0 var(--el-color-primary);
    border-radius: 4px;
    font-weight: 600;
  }

  &.wrap-labels {
    :deep(.el-tree-node__content) {
      height: auto;
      min-height: var(--el-tree-node-content-height, 26px);
    }

    .custom-tree-node {
      display: block;
      min-width: 0;
      white-space: normal;
      overflow-wrap: anywhere;
      line-height: 20px;
      padding: 3px 0;
    }
  }

  .custom-tree-node {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 14px;
  }
}
</style>
