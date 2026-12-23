import { expect, it } from 'vitest'
import { historyActionLabel, historyText } from './historyText'

it('中英泰覆盖入口、对比和四种操作', () => {
  for (const locale of ['zh-CN', 'en-US', 'th-TH'] as const) {
    const copy = historyText(locale)
    expect(copy.open).toBeTruthy()
    expect(copy.compare).toBeTruthy()
    expect(copy.restore).toBeTruthy()
    expect(copy.confirm).toBeTruthy()
    expect(historyActionLabel('BASELINE', locale)).toBeTruthy()
    expect(historyActionLabel('SAVE', locale)).toBeTruthy()
    expect(historyActionLabel('IMPORT', locale)).toBeTruthy()
    expect(historyActionLabel('RESTORE', locale)).toBeTruthy()
  }
  expect(historyText('zh-CN').open).not.toBe(historyText('en-US').open)
  expect(historyText('th-TH').open).not.toBe(historyText('en-US').open)
})
