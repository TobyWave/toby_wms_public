import { expect, it } from 'vitest'
import {
  BATCH_PREFIX,
  MAX_BATCH_ITEMS,
  formatBatchPreview,
  isBatchTextValue,
  parseBatchTokens,
  storeBatchValue
} from './batchInput'

it('按换行、逗号、分号和制表符切分并保序去重', () => {
  expect(parseBatchTokens(' A001 \nA002\r\nA001, A003，A004;A005；A006\tA002 ')).toEqual({
    items: ['A001', 'A002', 'A003', 'A004', 'A005', 'A006'],
    truncated: false
  })
})

it('过滤空项，超过上限时截断并标记 truncated', () => {
  expect(parseBatchTokens('\n\n  \n')).toEqual({ items: [], truncated: false })
  const raw = Array.from({ length: MAX_BATCH_ITEMS + 3 }, (_, i) => `C${i}`).join('\n')
  const parsed = parseBatchTokens(raw)
  expect(parsed.truncated).toBe(true)
  expect(parsed.items).toHaveLength(MAX_BATCH_ITEMS)
  expect(parsed.items[0]).toBe('C0')
  expect(parsed.items.at(-1)).toBe(`C${MAX_BATCH_ITEMS - 1}`)
})

it('仅换行或 BATCH 前缀视为批量态，单值含逗号不算批量', () => {
  expect(isBatchTextValue('A001,A002')).toBe(false)
  expect(isBatchTextValue('A001')).toBe(false)
  expect(isBatchTextValue('A001\nA002')).toBe(true)
  expect(isBatchTextValue(`${BATCH_PREFIX}A001\nA002`)).toBe(true)
  expect(isBatchTextValue(['A001', 'A002'])).toBe(false)
  expect(isBatchTextValue(null)).toBe(false)
})

it('预览提取批量项，存储时多项用换行、单项保持原值', () => {
  expect(formatBatchPreview('A001\nA002\nA001')).toEqual({ count: 2, items: ['A001', 'A002'] })
  expect(storeBatchValue(['A001', 'A002'])).toBe('A001\nA002')
  expect(storeBatchValue(['A001'])).toBe('A001')
  expect(storeBatchValue([])).toBe('')
})
