import { describe, expect, it, vi } from 'vitest'
import { fieldEdited, matchCommands, runPaletteCommand, type CommandHost } from './commandPalette'

const host = (partial: Partial<CommandHost> = {}): CommandHost => ({
  confirm: vi.fn(() => true),
  hasUnsaved: () => false,
  clickPageRefresh: vi.fn(() => true),
  clickTabReload: vi.fn(() => true),
  toggleFullscreen: vi.fn(async () => 'ok' as const),
  toggleFocus: vi.fn(() => true),
  openHome: vi.fn(() => true),
  openMap: vi.fn(() => true),
  openHelp: vi.fn(() => true),
  openExports: vi.fn(() => true),
  cycleTheme: vi.fn(() => true),
  cycleLanguage: vi.fn(() => true),
  openShortcuts: vi.fn(() => true),
  ...partial
})

describe('离线快捷指令', () => {
  it('空查询列出全部指令，拼音和中文都能命中', () => {
    expect(matchCommands('', 'zh-CN').map(item => item.id)).toEqual([
      'fullscreen', 'focus', 'refresh', 'home', 'map', 'help', 'exports', 'theme', 'language', 'shortcuts'
    ])
    expect(matchCommands('全屏', 'zh-CN').map(item => item.id)).toEqual(['fullscreen', 'focus'])
    expect(matchCommands('sx', 'zh-CN').map(item => item.id)).toEqual(['refresh'])
    expect(matchCommands('refresh', 'en-US').map(item => item.id)).toEqual(['refresh'])
    expect(matchCommands('主题', 'zh-CN').map(item => item.id)).toEqual(['theme'])
    expect(matchCommands('导出', 'zh-CN').map(item => item.id)).toEqual(['exports'])
  })

  it('查询框改动不算表单脏数据，编辑框改动才算', () => {
    expect(fieldEdited({ type: 'text', value: 'A', defaultValue: '' })).toBe(true)
    expect(fieldEdited({ type: 'text', value: '', defaultValue: '' })).toBe(false)
    expect(fieldEdited({ type: 'checkbox', checked: true, defaultChecked: false })).toBe(true)
    expect(fieldEdited({ type: 'hidden', value: '1', defaultValue: '' })).toBe(false)
    expect(fieldEdited({ disabled: true, value: 'A', defaultValue: '' })).toBe(false)
  })

  it('刷新优先点页面内刷新，有未保存内容时先确认', async () => {
    const clean = host()
    await expect(runPaletteCommand('refresh', clean)).resolves.toBe('ok')
    expect(clean.clickPageRefresh).toHaveBeenCalledOnce()
    expect(clean.clickTabReload).not.toHaveBeenCalled()

    const dirty = host({ hasUnsaved: () => true, confirm: vi.fn(() => false) })
    await expect(runPaletteCommand('refresh', dirty)).resolves.toBe('cancelled')
    expect(dirty.clickPageRefresh).not.toHaveBeenCalled()
    expect(dirty.clickTabReload).not.toHaveBeenCalled()
  })

  it('即使未识别出脏表单，重载页签前仍需确认', async () => {
    const page = host({ confirm: vi.fn(() => false), clickPageRefresh: () => false })
    await expect(runPaletteCommand('refresh', page)).resolves.toBe('cancelled')
    expect(page.clickTabReload).not.toHaveBeenCalled()
  })

  it('没有页面刷新按钮时，确认后才重挂载页签', async () => {
    const dirty = host({
      hasUnsaved: () => true,
      confirm: vi.fn(() => true),
      clickPageRefresh: vi.fn(() => false)
    })
    await expect(runPaletteCommand('refresh', dirty)).resolves.toBe('ok')
    expect(dirty.clickTabReload).toHaveBeenCalledOnce()
  })
})
