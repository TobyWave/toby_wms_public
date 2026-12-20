<template>
  <div
    ref="scroller"
    class="menu-virtual-editor"
    :class="{ 'is-reordering': draggingFrom != null }"
    :style="{ maxHeight: maxHeight + 'px' }"
    @scroll="onScroll"
  >
    <div class="menu-virtual-header">
      <slot name="header" />
    </div>
    <div class="menu-virtual-body" :style="{ height: totalHeight + 'px' }">
      <div class="menu-virtual-spacer" :style="{ height: spacers.top + 'px' }" />
      <div
        v-for="item in visibleItems"
        :key="rowKey(item.row, item.index)"
        class="menu-virtual-row"
        :class="{ 'is-dragging': draggingFrom === item.index }"
        :style="{ height: rowHeight + 'px' }"
      >
        <slot
          :row="item.row"
          :index="item.index"
          :dragging="draggingFrom === item.index"
          :start-drag="startDrag"
        />
      </div>
      <div class="menu-virtual-spacer" :style="{ height: spacers.bottom + 'px' }" />
      <div
        v-if="reorderable && insertBefore != null"
        class="menu-virtual-insert"
        :style="{ top: insertBefore * rowHeight + 'px' }"
      />
    </div>
    <div v-if="!rows.length" class="menu-virtual-empty">{{ emptyText }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { insertIndexFromVirtualScroller, moveListItem } from '@/modules/system/composables/listReorder'
import { useListReorderDrag } from '@/modules/system/composables/useListReorderDrag'
import { spacerHeights, visibleRange } from './menuEditorWindow'

const props = withDefaults(defineProps<{
  rows: any[]
  rowHeight?: number
  maxHeight?: number
  emptyText?: string
  rowKeyField?: string
  reorderable?: boolean
}>(), {
  rowHeight: 56,
  maxHeight: 450,
  emptyText: '',
  rowKeyField: '',
  reorderable: false
})

const emit = defineEmits<{
  reorder: [from: number, insertBefore: number]
}>()

const scroller = ref<HTMLElement>()
const scrollTop = ref(0)
const viewport = ref(props.maxHeight)

const range = computed(() => visibleRange(scrollTop.value, viewport.value, props.rowHeight, props.rows.length))
const visibleItems = computed(() =>
  props.rows.slice(range.value.start, range.value.end).map((row, offset) => ({
    row,
    index: range.value.start + offset
  }))
)
const spacers = computed(() => spacerHeights(range.value, props.rows.length, props.rowHeight))
const totalHeight = computed(() => props.rows.length * props.rowHeight)

const { draggingFrom, insertBefore, start } = useListReorderDrag({
  getScroller: () => scroller.value,
  getInsertIndex: clientY => {
    const el = scroller.value
    if (!el) return 0
    const header = el.querySelector('.menu-virtual-header') as HTMLElement | null
    return insertIndexFromVirtualScroller({
      clientY,
      scrollerTop: el.getBoundingClientRect().top,
      scrollTop: el.scrollTop,
      headerHeight: header?.offsetHeight || 0,
      rowHeight: props.rowHeight,
      total: props.rows.length
    })
  },
  commit: (from, insertAt) => {
    if (!props.reorderable) return
    if (moveListItem(props.rows, from, insertAt)) emit('reorder', from, insertAt)
  }
})

function startDrag(index: number, event: PointerEvent) {
  if (!props.reorderable) return
  start(index, event)
}

const rowIds = new WeakMap<object, number>()
let sequence = 0
function rowKey(row: any, index: number) {
  if (props.rowKeyField && row?.[props.rowKeyField]) return `${row[props.rowKeyField]}-${index}`
  if (!rowIds.has(row)) rowIds.set(row, ++sequence)
  return rowIds.get(row)
}

function onScroll() {
  const el = scroller.value
  if (!el) return
  scrollTop.value = el.scrollTop
  viewport.value = el.clientHeight
}

onMounted(() => {
  if (scroller.value) viewport.value = scroller.value.clientHeight || props.maxHeight
})

watch(() => props.rows.length, () => {
  if (scroller.value && scroller.value.scrollTop > totalHeight.value) {
    scroller.value.scrollTop = 0
    scrollTop.value = 0
  }
})
</script>

<style scoped>
.menu-virtual-editor {
  overflow: auto;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
}
.menu-virtual-header,
.menu-virtual-row {
  box-sizing: border-box;
  display: grid;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.menu-virtual-header {
  position: sticky;
  top: 0;
  z-index: 1;
  background: var(--el-fill-color-light);
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.menu-virtual-body {
  position: relative;
}
.menu-virtual-row.is-dragging {
  opacity: 0.45;
}
.menu-virtual-insert {
  position: absolute;
  left: 8px;
  right: 8px;
  z-index: 2;
  height: 2px;
  margin-top: -1px;
  background: var(--el-color-primary);
  pointer-events: none;
}
.menu-virtual-empty {
  padding: 24px;
  text-align: center;
  color: var(--el-text-color-secondary);
}
</style>
