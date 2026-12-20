import { expect, it } from 'vitest'
import { spacerHeights, visibleRange } from './menuEditorWindow'

it('虚拟窗口按滚动位置返回全局起止下标', () => {
  expect(visibleRange(0, 224, 56, 40, 2)).toEqual({ start: 0, end: 8 })
  expect(visibleRange(560, 224, 56, 40, 2)).toEqual({ start: 8, end: 16 })
  expect(visibleRange(9999, 224, 56, 10, 2)).toEqual({ start: 9, end: 10 })
})

it('空白占位高度保证移动删除仍使用全局索引', () => {
  const range = visibleRange(560, 224, 56, 40, 2)
  expect(spacerHeights(range, 40, 56)).toEqual({ top: 448, bottom: 1344 })
  expect(range.start + 1).toBe(9)
})
