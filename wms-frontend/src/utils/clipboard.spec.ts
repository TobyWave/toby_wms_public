import { afterEach, expect, it, vi } from 'vitest'
import { copyText } from './clipboard'

afterEach(() => {
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

it('空字符串直接返回 false', async () => {
  expect(await copyText('')).toBe(false)
})

it('安全上下文优先使用 clipboard API', async () => {
  const writeText = vi.fn().mockResolvedValue(undefined)
  vi.stubGlobal('window', { isSecureContext: true })
  vi.stubGlobal('navigator', { clipboard: { writeText } })
  expect(await copyText('ABC')).toBe(true)
  expect(writeText).toHaveBeenCalledWith('ABC')
})

it('非安全上下文走 textarea fallback 并移除节点', async () => {
  const textarea = {
    value: '',
    style: {} as Record<string, string>,
    setAttribute: vi.fn(),
    select: vi.fn()
  }
  const appendChild = vi.fn()
  const removeChild = vi.fn()
  const execCommand = vi.fn().mockReturnValue(true)
  vi.stubGlobal('window', { isSecureContext: false })
  vi.stubGlobal('navigator', {})
  vi.stubGlobal('document', {
    createElement: vi.fn().mockReturnValue(textarea),
    body: { appendChild, removeChild },
    execCommand
  })
  expect(await copyText('SN-001')).toBe(true)
  expect(textarea.value).toBe('SN-001')
  expect(textarea.style.position).toBe('fixed')
  expect(textarea.style.opacity).toBe('0')
  expect(textarea.select).toHaveBeenCalled()
  expect(execCommand).toHaveBeenCalledWith('copy')
  expect(appendChild).toHaveBeenCalledWith(textarea)
  expect(removeChild).toHaveBeenCalledWith(textarea)
})

it('clipboard API 失败时降级，fallback 失败或异常返回 false', async () => {
  const writeText = vi.fn().mockRejectedValue(new Error('denied'))
  const textarea = {
    value: '',
    style: {} as Record<string, string>,
    setAttribute: vi.fn(),
    select: vi.fn()
  }
  vi.stubGlobal('window', { isSecureContext: true })
  vi.stubGlobal('navigator', { clipboard: { writeText } })
  vi.stubGlobal('document', {
    createElement: vi.fn().mockReturnValue(textarea),
    body: { appendChild: vi.fn(), removeChild: vi.fn() },
    execCommand: vi.fn().mockReturnValue(false)
  })
  expect(await copyText('X')).toBe(false)

  vi.stubGlobal('document', {
    createElement: vi.fn(() => { throw new Error('no dom') }),
    body: { appendChild: vi.fn(), removeChild: vi.fn() },
    execCommand: vi.fn()
  })
  expect(await copyText('Y')).toBe(false)
})
