<template>
  <section class="graph">
    <el-alert v-if="error" type="error" :title="error" :closable="false" />
    <el-empty v-else-if="!graph.nodes.length" description="请选择树节点或调整查询条件" />
    <template v-else>
      <div class="tools">
        <el-button icon="Grid" size="small" @click="layout">自动排列</el-button>
        <el-button icon="Check"
          v-if="canSave"
          size="small"
          type="primary"
          :loading="saving"
          @click="emit('save', graph.nodes)"
          >保存位置</el-button
        >
        <span>{{ graph.nodes.length }} 个节点 · 点击选中，拖动调整位置</span>
      </div>
      <el-alert
        v-if="graph.missing.length"
        type="warning"
        :title="'未在当前结果中找到后继节点 ' + graph.missing.join('、')"
        :closable="false"
      />
      <div class="viewport">
        <div class="board" :style="{ width: width + 'px', height: height + 'px' }">
          <svg :width="width" :height="height">
            <defs>
              <marker :id="marker" markerWidth="7" markerHeight="7" refX="6" refY="3" orient="auto">
                <path d="M0,0 L6,3 L0,6 Z" fill="#6686aa" />
              </marker>
            </defs>
            <path
              v-for="({ from, to }, i) in graph.edges"
              :key="i"
              :d="line(from, to)"
              fill="none"
              stroke="#6686aa"
              stroke-width="2"
              :marker-end="'url(#' + marker + ')'"
            />
          </svg>
          <button
            v-for="n in graph.nodes"
            :key="n.id"
            :title="nodeLabel(n)"
            :style="{ left: n.x + 'px', top: n.y + 'px' }"
            :class="{ selected: n.id === selected, bypass: n.bypass }"
            @click="select(n)"
            @pointerdown="start($event, n)"
            @pointermove="move"
            @pointerup="drag = undefined"
            @pointercancel="drag = undefined"
          >
            <small v-if="config.orderField" :style="fieldStyle(n, config.orderField)">{{ n.row[config.orderField] }}</small>
            <span :style="fieldStyle(n, config.labelField)">{{ nodeLabel(n) }}</span>
          </button>
        </div>
      </div>
      <el-descriptions v-if="current" :title="nodeLabel(current)" size="small" border :column="3">
        <el-descriptions-item
          v-for="col in columns.filter((c) => !c.isHidden)"
          :key="col.field"
          :label="columnLabel(col)"
          :style="fieldStyle(current, col.field)"
        >
          <ColorValue
            v-if="col.controlTypeCode === 'ControlType_Color'"
            :value="current.row[col.field]"
            empty-text="—"
          />
          <template v-else>{{ formatValue(current.row, col) }}</template>
        </el-descriptions-item>
      </el-descriptions>
    </template>
  </section>
</template>
<script setup lang="ts">
import { computed, getCurrentInstance, ref, shallowRef, watch } from 'vue'
import type { ColumnConfig, FlowConfig } from '@/modules/system/api/menu'
import { flowGraph, type FlowNode, type FlowRow } from '@/modules/system/composables/flowGraph'
import ColorValue from '@/modules/system/components/ColorValue.vue'
import { cellColorStyle } from '@/modules/system/cellColor'
const props = defineProps<{
  rows: FlowRow[]
  config: FlowConfig
  columns: ColumnConfig[]
  columnLabel: (col: ColumnConfig) => string
  formatValue: (row: FlowRow, col: ColumnConfig) => unknown
  canSave: boolean
  saving: boolean
}>()
const emit = defineEmits<{ select: [row: FlowRow]; save: [nodes: FlowNode[]] }>()
const marker = 'flow-arrow-' + getCurrentInstance()!.uid
const graph = ref<ReturnType<typeof flowGraph>>({ nodes: [], edges: [], missing: [] })
const error = ref(''),
  selected = ref('')
const current = computed(() => graph.value.nodes.find((n) => n.id === selected.value))
const labelColumn = computed(() => props.columns.find(col => col.field === props.config.labelField))
const nodeStyle = computed(() => cellColorStyle(props.columns))
function fieldStyle(node: FlowNode, field: string) {
  return nodeStyle.value?.({ row: node.row, column: { property: field } })
}
function nodeLabel(node: FlowNode) {
  const col = labelColumn.value
  return col && node.row[col.field] != null ? String(props.formatValue(node.row, col)) : node.label
}
const width = computed(() => Math.max(600, ...graph.value.nodes.map((s) => s.x + 142)))
const height = computed(() => Math.max(240, ...graph.value.nodes.map((s) => s.y + 106)))
watch(
  () => [props.rows, props.config],
  () => {
    error.value = ''
    selected.value = ''
    try {
      graph.value = flowGraph(props.rows, props.config)
    } catch (e) {
      error.value = (e as Error).message
    }
  },
  { immediate: true },
)
function select(node: FlowNode) {
  selected.value = node.id
  emit('select', node.row)
}
function layout() {
  graph.value.nodes.forEach((n, i) => {
    n.x = 24 + (i % 6) * 172
    n.y = 32 + Math.floor(i / 6) * 116
  })
}
function line(a: FlowNode, b: FlowNode) {
  if (a === b) return `M${a.x + 110},${a.y + 20} c38,-38 38,58 0,24`
  if (Math.abs(a.y - b.y) > 76) {
    const down = b.y > a.y
    const y1 = a.y + (down ? 64 : 0),
      y2 = b.y + (down ? 0 : 64),
      mid = (y1 + y2) / 2
    return `M${a.x + 55},${y1} V${mid} H${b.x + 55} V${y2}`
  }
  const right = b.x > a.x
  const x1 = a.x + (right ? 110 : 0),
    x2 = b.x + (right ? 0 : 110)
  return `M${x1},${a.y + 32} C${(x1 + x2) / 2},${a.y + 32} ${(x1 + x2) / 2},${b.y + 32} ${x2},${b.y + 32}`
}
const drag = shallowRef<{ node: FlowNode; x: number; y: number }>()
function start(e: PointerEvent, node: FlowNode) {
  if (props.saving) return
  const el = e.currentTarget as HTMLElement
  el.setPointerCapture(e.pointerId)
  drag.value = { node, x: e.clientX - node.x, y: e.clientY - node.y }
}
function move(e: PointerEvent) {
  const d = drag.value
  if (!d || !e.buttons) return
  d.node.x = Math.max(0, Math.round(e.clientX - d.x))
  d.node.y = Math.max(0, Math.round(e.clientY - d.y))
}
</script>
<style scoped>
.graph {
  flex: 1;
  min-height: 0;
  overflow: auto;
  scrollbar-gutter: stable;
}
.tools {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
.viewport {
  overflow: auto;
  margin: 10px 0;
  max-height: 55vh;
  border: 1px solid var(--el-border-color-light);
  background: radial-gradient(var(--el-border-color) 1px, transparent 1px) 0 0/16px 16px;
}
.board {
  position: relative;
}
.board button {
  position: absolute;
  width: 110px;
  height: 64px;
  touch-action: none;
  border: 2px solid var(--el-color-primary);
  border-radius: 8px;
  background: var(--el-bg-color);
  color: inherit;
  cursor: grab;
}
.board .bypass {
  border-style: dashed;
  border-color: var(--el-color-warning);
}
.board .selected {
  background: var(--el-color-primary-light-8);
  box-shadow: 0 0 0 3px var(--el-color-primary-light-6);
}
.board span {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
small {
  color: var(--el-color-primary);
}
</style>
