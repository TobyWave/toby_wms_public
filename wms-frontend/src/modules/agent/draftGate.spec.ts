import { describe, expect, it } from 'vitest'
import { createDraftGate } from './draftGate'

describe('配置助手过期响应', () => {
  it('新请求或输入变化后丢弃旧结果', async () => {
    const gate = createDraftGate()
    const first = gate.next()
    const second = gate.next()
    expect(gate.stale(first)).toBe(true)
    expect(gate.stale(second)).toBe(false)
    gate.invalidate()
    expect(gate.stale(second)).toBe(true)
  })

  it('只接受当前世代的异步结果', async () => {
    const gate = createDraftGate()
    const id = gate.next()
    const late = Promise.resolve('old')
    gate.invalidate()
    await expect(gate.take(id, late)).resolves.toBeUndefined()
    const current = gate.next()
    await expect(gate.take(current, Promise.resolve('new'))).resolves.toBe('new')
  })
})
