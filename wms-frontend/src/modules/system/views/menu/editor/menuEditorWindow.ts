export interface VisibleRange {
  start: number
  end: number
}

/** 按滚动位置计算可见行区间，返回全局起止下标。 */
export function visibleRange(
  scrollTop: number,
  viewportHeight: number,
  rowHeight: number,
  total: number,
  overscan = 4
): VisibleRange {
  if (total <= 0 || rowHeight <= 0) return { start: 0, end: 0 }
  const safeTop = Math.max(0, scrollTop)
  const visible = Math.ceil(Math.max(viewportHeight, rowHeight) / rowHeight) + overscan * 2
  const start = Math.min(
    Math.max(0, total - 1),
    Math.max(0, Math.floor(safeTop / rowHeight) - overscan)
  )
  const end = Math.min(total, start + visible)
  return { start, end: Math.max(start, end) }
}

export function spacerHeights(range: VisibleRange, total: number, rowHeight: number) {
  return {
    top: range.start * rowHeight,
    bottom: Math.max(0, total - range.end) * rowHeight
  }
}
