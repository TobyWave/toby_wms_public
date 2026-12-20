<template>
  <div ref="bar" class="module-bar" :class="{ scroll: overflow }">
    <nav ref="nav" class="module-nav" aria-label="业务模块" @scroll="paint" @wheel="onWheel">
      <button
        v-for="menu in menus"
        :key="menu.id"
        type="button"
        class="module-item"
        :class="{ on: menu.id === activeId }"
        :data-module="menu.id"
        :aria-current="menu.id === activeId ? 'page' : undefined"
        @click="emit('select', menu)"
      >
        <el-icon v-if="validIcon(menu.icon)"><component :is="menu.icon" /></el-icon>
        <el-icon v-else><Grid /></el-icon>
        <span>{{ menu.localizedName }}</span>
      </button>
    </nav>
    <div
      v-show="overflow"
      ref="rail"
      class="rail"
      role="scrollbar"
      aria-orientation="horizontal"
      :aria-valuenow="scrollRatio"
      tabindex="0"
      @pointerdown="onRailDown"
      @keydown="onRailKey"
    >
      <i :style="{ width: thumbWidth, left: thumbLeft }" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { Grid } from '@element-plus/icons-vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import type { NavMenu } from './navTree'

const props = defineProps<{ menus: NavMenu[]; activeId: string }>()
const emit = defineEmits<{ select: [menu: NavMenu] }>()

const bar = ref<HTMLElement>()
const nav = ref<HTMLElement>()
const rail = ref<HTMLElement>()
const overflow = ref(false)
const thumbWidth = ref('30%')
const thumbLeft = ref('0%')
const scrollRatio = ref(0)
let dragX: number | null = null
let observer: ResizeObserver | undefined

const validIcon = (name: string) => Object.keys(ElementPlusIconsVue).includes(name)

function paint() {
  const el = nav.value
  if (!el) return
  const max = el.scrollWidth - el.clientWidth
  overflow.value = max > 1
  if (max <= 0) return
  thumbWidth.value = (100 * el.clientWidth / el.scrollWidth) + '%'
  thumbLeft.value = (100 * el.scrollLeft / el.scrollWidth) + '%'
  scrollRatio.value = Math.round(100 * el.scrollLeft / max)
}

function reveal() {
  const el = nav.value
  const selected = el?.querySelector<HTMLElement>('.module-item.on')
  if (!el || !selected) return
  const left = selected.offsetLeft
  const right = left + selected.offsetWidth
  if (left < el.scrollLeft) el.scrollLeft = left
  else if (right > el.scrollLeft + el.clientWidth) el.scrollLeft = right - el.clientWidth
  paint()
}

function onWheel(event: WheelEvent) {
  const el = nav.value
  if (!el || event.ctrlKey || Math.abs(event.deltaX) >= Math.abs(event.deltaY) || el.scrollWidth <= el.clientWidth) return
  const next = el.scrollLeft + event.deltaY * (event.deltaMode === 1 ? 20 : 1)
  if ((next < 0 && el.scrollLeft <= 0) || (next > el.scrollWidth - el.clientWidth && el.scrollLeft >= el.scrollWidth - el.clientWidth - 1)) return
  event.preventDefault()
  el.scrollLeft = next
}

function slide(event: PointerEvent) {
  const el = nav.value
  const track = rail.value
  if (!el || !track || dragX === null) return
  const rect = track.getBoundingClientRect()
  el.scrollLeft = (event.clientX - rect.left - dragX) * el.scrollWidth / rect.width
}

function onRailDown(event: PointerEvent) {
  if (event.button !== 0 || !rail.value) return
  rail.value.setPointerCapture(event.pointerId)
  const thumb = rail.value.querySelector('i')
  dragX = event.target === thumb && thumb ? event.clientX - thumb.getBoundingClientRect().left : (thumb?.offsetWidth || 0) / 2
  slide(event)
  const stop = () => { dragX = null }
  rail.value.addEventListener('lostpointercapture', stop, { once: true })
  rail.value.onpointermove = move
}

function move(event: PointerEvent) {
  if (dragX !== null) slide(event)
}

function onRailKey(event: KeyboardEvent) {
  const el = nav.value
  if (!el) return
  const step = el.clientWidth / Math.max(1, props.menus.length)
  const to: Record<string, number> = {
    ArrowRight: el.scrollLeft + step,
    ArrowLeft: el.scrollLeft - step,
    Home: 0,
    End: el.scrollWidth,
    PageDown: el.scrollLeft + el.clientWidth,
    PageUp: el.scrollLeft - el.clientWidth
  }
  if (event.key in to) {
    event.preventDefault()
    el.scrollLeft = to[event.key]
  }
}

watch(() => [props.activeId, props.menus.length], async () => {
  await nextTick()
  reveal()
})

onMounted(() => {
  observer = new ResizeObserver(() => { paint(); reveal() })
  if (bar.value) observer.observe(bar.value)
  paint()
  reveal()
})

onUnmounted(() => observer?.disconnect())

defineExpose({ reveal })
</script>

<style scoped lang="scss">
.module-bar {
  flex: 1;
  min-width: 0;
  position: relative;
}
.module-nav {
  display: flex;
  align-items: stretch;
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: none;
  overscroll-behavior-x: contain;
  &::-webkit-scrollbar { display: none; }
}
.module-item {
  flex: 0 0 auto;
  min-width: 72px;
  max-width: 112px;
  height: 62px;
  padding: 6px 10px 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border: 0;
  background: transparent;
  color: var(--nav-text);
  cursor: pointer;
  position: relative;
  white-space: nowrap;
  .el-icon { font-size: 20px; }
  span {
    max-width: 100%;
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: 12px;
  }
  &:hover { background: var(--nav-hover-bg, #7da7b638); }
  &:focus-visible {
    outline: 2px solid var(--nav-underline);
    outline-offset: -3px;
  }
  &.on {
    color: var(--nav-active);
    background: var(--nav-active-bg);
    font-weight: 700;
    &::after {
      content: '';
      position: absolute;
      left: 10%;
      right: 10%;
      bottom: 0;
      height: 4px;
      border-radius: 5px;
      background: var(--nav-underline);
    }
  }
}
.rail {
  height: 9px;
  position: relative;
  cursor: pointer;
  touch-action: none;
  &::before, i {
    position: absolute;
    top: 2px;
    height: 4px;
    border-radius: 6px;
    background: #ffffff36;
  }
  &::before { content: ''; inset-inline: 0; }
  i { background: #88d5d0; cursor: grab; }
}
[data-theme='B'] .rail::before { background: #dce6f8; }
[data-theme='B'] .rail i { background: #698bc8; }
@media (max-width: 854px) {
  .module-item { min-width: 64px; height: 54px; .el-icon { font-size: 17px; } }
}
</style>
