import { describe, expect, it } from 'vitest'
import { isEditableTarget, matchGlobalShortcut } from './shortcuts'

describe('global shortcuts', () => {
  it('Ctrl/Meta+K 在输入框内外均可打开命令面板', () => {
    expect(matchGlobalShortcut({ key: 'k', ctrlKey: true }, false)).toBe('command-palette')
    expect(matchGlobalShortcut({ key: 'K', metaKey: true }, true)).toBe('command-palette')
  })

  it('Alt 组合键控制页签关闭、切换与刷新', () => {
    expect(matchGlobalShortcut({ key: 'w', altKey: true }, false)).toBe('close-tab')
    expect(matchGlobalShortcut({ key: 'r', altKey: true }, false)).toBe('refresh-tab')
    expect(matchGlobalShortcut({ key: '[', altKey: true }, false)).toBe('prev-tab')
    expect(matchGlobalShortcut({ key: ']', altKey: true }, false)).toBe('next-tab')
  })

  it('Shift+? 仅在非输入焦点时打开快捷键速查', () => {
    expect(matchGlobalShortcut({ key: '?', shiftKey: true }, false)).toBe('shortcut-help')
    expect(matchGlobalShortcut({ key: '?', shiftKey: true }, true)).toBeNull()
  })

  it('输入法组合态与编辑元素识别准确', () => {
    expect(matchGlobalShortcut({ key: 'k', ctrlKey: true, isComposing: true }, false)).toBeNull()
    expect(isEditableTarget({ tagName: 'INPUT' } as unknown as EventTarget)).toBe(true)
    expect(isEditableTarget({ tagName: 'DIV' } as unknown as EventTarget)).toBe(false)
  })
})
