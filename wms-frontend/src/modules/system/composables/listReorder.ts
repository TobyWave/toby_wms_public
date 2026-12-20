export interface RectLike {
  top: number
  left: number
  right: number
  bottom: number
  height: number
}

/** insertBefore 为 0..length，length 表示插到末尾。 */
export function destinationIndex(from: number, insertBefore: number, length: number): number {
  if (length <= 0) return -1
  const safeFrom = Math.max(0, Math.min(length - 1, from))
  const safeInsert = Math.max(0, Math.min(length, insertBefore))
  return safeFrom < safeInsert ? safeInsert - 1 : safeInsert
}

export function isNoopMove(from: number, insertBefore: number): boolean {
  return insertBefore === from || insertBefore === from + 1
}

/** 按插入线重排当前列表；位置未变时返回 false。 */
export function moveListItem<T>(list: T[], from: number, insertBefore: number): boolean {
  if (from < 0 || from >= list.length || isNoopMove(from, insertBefore)) return false
  const to = destinationIndex(from, insertBefore, list.length)
  if (to < 0 || to === from) return false
  const [item] = list.splice(from, 1)
  list.splice(to, 0, item)
  return true
}

/** offsetY 相对列表内容顶部，不含表头。 */
export function insertIndexFromFixedRows(offsetY: number, rowHeight: number, total: number): number {
  if (total <= 0 || rowHeight <= 0) return 0
  if (offsetY <= 0) return 0
  if (offsetY >= total * rowHeight) return total
  const raw = offsetY / rowHeight
  const index = Math.min(total - 1, Math.floor(raw))
  return raw - index < 0.5 ? index : index + 1
}

/** 虚拟滚动使用全局行号，不依赖当前已挂载行。 */
export function insertIndexFromVirtualScroller(options: {
  clientY: number
  scrollerTop: number
  scrollTop: number
  headerHeight: number
  rowHeight: number
  total: number
}): number {
  const offsetY = options.clientY - options.scrollerTop + options.scrollTop - options.headerHeight
  return insertIndexFromFixedRows(offsetY, options.rowHeight, options.total)
}

export function insertIndexFromRowRects(
  clientY: number,
  rects: Array<Pick<RectLike, 'top' | 'height'>>
): number {
  for (let i = 0; i < rects.length; i++) {
    if (clientY < rects[i].top + rects[i].height / 2) return i
  }
  return rects.length
}

export function autoScrollDelta(
  pointer: number,
  start: number,
  end: number,
  edge = 36,
  maxStep = 18
): number {
  if (end <= start || edge <= 0) return 0
  if (pointer < start + edge) {
    const intensity = Math.min(1, Math.max(0, (start + edge - pointer) / edge))
    return -Math.max(1, Math.round(maxStep * intensity))
  }
  if (pointer > end - edge) {
    const intensity = Math.min(1, Math.max(0, (pointer - (end - edge)) / edge))
    return Math.max(1, Math.round(maxStep * intensity))
  }
  return 0
}

export function pointInRect(x: number, y: number, rect: RectLike, pad = 0): boolean {
  return x >= rect.left - pad && x <= rect.right + pad && y >= rect.top - pad && y <= rect.bottom + pad
}
