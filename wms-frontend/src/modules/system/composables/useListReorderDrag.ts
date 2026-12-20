import { onBeforeUnmount, ref } from 'vue'
import { autoScrollDelta, pointInRect } from './listReorder'

const DRAG_CLASS = 'list-reorder-dragging'

function ensureDragStyle() {
  if (typeof document === 'undefined' || document.getElementById('list-reorder-drag-style')) return
  const style = document.createElement('style')
  style.id = 'list-reorder-drag-style'
  style.textContent = `body.${DRAG_CLASS}{cursor:grabbing;user-select:none;}`
  document.head.appendChild(style)
}

export function useListReorderDrag(options: {
  getScroller: () => HTMLElement | null | undefined
  getDropRoot?: () => HTMLElement | null | undefined
  getInsertIndex: (clientY: number) => number
  commit: (from: number, insertBefore: number) => void
  onChange?: () => void
}) {
  const draggingFrom = ref<number | null>(null)
  const insertBefore = ref<number | null>(null)
  let pointerId: number | null = null
  let lastX = 0
  let lastY = 0
  let frame = 0
  let handleEl: HTMLElement | null = null

  function stopLoop() {
    if (frame && typeof cancelAnimationFrame === 'function') cancelAnimationFrame(frame)
    frame = 0
  }

  function notify() {
    options.onChange?.()
  }

  function tickScroll() {
    frame = 0
    if (draggingFrom.value == null) return
    const scroller = options.getScroller()
    if (!scroller) return
    const rect = scroller.getBoundingClientRect()
    const dy = autoScrollDelta(lastY, rect.top, rect.bottom)
    const dx = autoScrollDelta(lastX, rect.left, rect.right)
    if (!dy && !dx) return
    if (dy) scroller.scrollTop += dy
    if (dx) scroller.scrollLeft += dx
    insertBefore.value = options.getInsertIndex(lastY)
    notify()
    if (typeof requestAnimationFrame === 'function') frame = requestAnimationFrame(tickScroll)
  }

  function updateFromPointer(clientX: number, clientY: number) {
    lastX = clientX
    lastY = clientY
    insertBefore.value = options.getInsertIndex(clientY)
    notify()
    const scroller = options.getScroller()
    if (!scroller || typeof requestAnimationFrame !== 'function') return
    const rect = scroller.getBoundingClientRect()
    const needsScroll = autoScrollDelta(clientY, rect.top, rect.bottom) !== 0
      || autoScrollDelta(clientX, rect.left, rect.right) !== 0
    if (needsScroll && !frame) frame = requestAnimationFrame(tickScroll)
  }

  function detach() {
    stopLoop()
    if (typeof window !== 'undefined') {
      window.removeEventListener('pointermove', onPointerMove)
      window.removeEventListener('pointerup', onPointerUp)
      window.removeEventListener('pointercancel', onPointerCancel)
      window.removeEventListener('keydown', onKeyDown, true)
      window.removeEventListener('scroll', onScroll, true)
      window.removeEventListener('blur', detach)
    }
    if (handleEl && pointerId != null) {
      try { handleEl.releasePointerCapture(pointerId) } catch { /* 手柄可能已卸载 */ }
    }
    handleEl = null
    pointerId = null
    draggingFrom.value = null
    insertBefore.value = null
    if (typeof document !== 'undefined') document.body.classList.remove(DRAG_CLASS)
    notify()
  }

  function onPointerMove(event: PointerEvent) {
    if (pointerId != null && event.pointerId !== pointerId) return
    event.preventDefault()
    updateFromPointer(event.clientX, event.clientY)
  }

  function onScroll() {
    if (draggingFrom.value == null) return
    insertBefore.value = options.getInsertIndex(lastY)
    notify()
  }

  function onPointerUp(event: PointerEvent) {
    if (pointerId != null && event.pointerId !== pointerId) return
    const from = draggingFrom.value
    const root = options.getDropRoot?.() || options.getScroller()
    const inside = !!root && pointInRect(event.clientX, event.clientY, root.getBoundingClientRect())
    const insert = inside ? options.getInsertIndex(event.clientY) : null
    detach()
    if (from == null || insert == null) return
    options.commit(from, insert)
  }

  function onPointerCancel(event: PointerEvent) {
    if (pointerId != null && event.pointerId !== pointerId) return
    detach()
  }

  function onKeyDown(event: KeyboardEvent) {
    if (event.key !== 'Escape') return
    event.preventDefault()
    event.stopPropagation()
    detach()
  }

  function start(from: number, event: PointerEvent) {
    if (event.button !== 0 || from < 0) return
    if (typeof window === 'undefined') return
    if (draggingFrom.value != null) detach()
    event.preventDefault()
    event.stopPropagation()
    ensureDragStyle()
    draggingFrom.value = from
    pointerId = event.pointerId
    handleEl = event.currentTarget as HTMLElement
    try { handleEl.setPointerCapture(event.pointerId) } catch { /* 部分环境不支持捕获 */ }
    document.body.classList.add(DRAG_CLASS)
    window.addEventListener('pointermove', onPointerMove, { passive: false })
    window.addEventListener('pointerup', onPointerUp)
    window.addEventListener('pointercancel', onPointerCancel)
    window.addEventListener('keydown', onKeyDown, true)
    window.addEventListener('scroll', onScroll, true)
    window.addEventListener('blur', detach)
    updateFromPointer(event.clientX, event.clientY)
  }

  onBeforeUnmount(detach)

  return { draggingFrom, insertBefore, start }
}
