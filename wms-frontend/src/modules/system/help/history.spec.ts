import { beforeEach, expect, it, vi } from 'vitest'
import type { HelpDoc } from './helpTypes'
import { createHelpHistory } from './history'
import { loadHelpHistory, loadHelpSnapshot, restoreHelpVersion } from './historyApi'

vi.mock('./historyApi', () => ({
  loadHelpHistory: vi.fn(),
  loadHelpSnapshot: vi.fn(),
  restoreHelpVersion: vi.fn()
}))
vi.mock('element-plus', () => ({
  ElMessage: { success: vi.fn(), error: vi.fn() },
  ElMessageBox: { confirm: vi.fn() }
}))

import { ElMessageBox } from 'element-plus'

const current: HelpDoc = { intro: '当前', steps: '', cautions: '', auto: true }
const oldDoc: HelpDoc = { intro: '历史', steps: '旧步骤', cautions: '', auto: false }
const rows = [
  { version: 3, author: 'li', createdAt: '2026-12-21 10:00:00', action: 'SAVE' },
  { version: 2, author: 'wang', createdAt: '2026-12-20 09:00:00', action: 'BASELINE' }
]

beforeEach(() => {
  vi.mocked(loadHelpHistory).mockReset()
  vi.mocked(loadHelpSnapshot).mockReset()
  vi.mocked(restoreHelpVersion).mockReset()
  vi.mocked(ElMessageBox.confirm).mockReset()
})

function session(overrides: Partial<Parameters<typeof createHelpHistory>[0]> = {}) {
  return createHelpHistory({
    menuId: '11',
    locale: 'zh-CN',
    version: 3,
    current,
    disabled: false,
    ...overrides
  })
}

it('打开后才请求列表，点选版本才加载快照', async () => {
  vi.mocked(loadHelpHistory).mockResolvedValue(rows)
  vi.mocked(loadHelpSnapshot).mockResolvedValue(oldDoc)
  const history = session()
  expect(loadHelpHistory).not.toHaveBeenCalled()
  await history.open()
  expect(loadHelpHistory).toHaveBeenCalledWith('11', 'zh-CN')
  expect(loadHelpSnapshot).not.toHaveBeenCalled()
  await history.select(2)
  expect(loadHelpSnapshot).toHaveBeenCalledWith('11', 'zh-CN', 2)
  expect(history.snapshot.value).toEqual(oldDoc)
  expect(history.selected.value?.author).toBe('wang')
})

it('禁用、空菜单或未打开时不加载，也不允许恢复', async () => {
  const disabled = session({ disabled: true })
  await disabled.open()
  await disabled.select(2)
  await disabled.restore()
  const blank = session({ menuId: '' })
  await blank.open()
  expect(loadHelpHistory).not.toHaveBeenCalled()
  expect(loadHelpSnapshot).not.toHaveBeenCalled()
  expect(restoreHelpVersion).not.toHaveBeenCalled()
})

it('切换菜单或语言后丢弃迟到的列表和快照', async () => {
  let resolveList!: (value: typeof rows) => void
  let resolveSnap!: (value: HelpDoc) => void
  vi.mocked(loadHelpHistory)
    .mockImplementationOnce(() => new Promise(resolve => { resolveList = resolve }))
    .mockResolvedValueOnce([{ version: 1, author: 'chen', createdAt: 't', action: 'IMPORT' }])
  vi.mocked(loadHelpSnapshot).mockImplementationOnce(() => new Promise(resolve => { resolveSnap = resolve }))
  const history = session()
  const first = history.open()
  history.bind({ menuId: '22', locale: 'en-US', version: 1, current, disabled: false })
  await history.open()
  resolveList(rows)
  await first
  expect(history.entries.value).toEqual([{ version: 1, author: 'chen', createdAt: 't', action: 'IMPORT' }])

  const pending = history.select(1)
  history.bind({ menuId: '33', locale: 'th-TH', version: 1, current, disabled: false })
  resolveSnap(oldDoc)
  await pending
  expect(history.snapshot.value).toBeUndefined()
  expect(history.selected.value).toBeUndefined()
})

it('确认后按当前版本恢复目标版本，成功后通知调用方', async () => {
  vi.mocked(loadHelpHistory).mockResolvedValue(rows)
  vi.mocked(loadHelpSnapshot).mockResolvedValue(oldDoc)
  vi.mocked(ElMessageBox.confirm).mockResolvedValue('confirm' as never)
  vi.mocked(restoreHelpVersion).mockResolvedValue(undefined as never)
  const restored = vi.fn()
  const history = session({ onRestored: restored })
  await history.open()
  await history.select(2)
  await history.restore()
  expect(ElMessageBox.confirm).toHaveBeenCalled()
  expect(restoreHelpVersion).toHaveBeenCalledWith('11', 'zh-CN', 3, 2)
  expect(restored).toHaveBeenCalledTimes(1)
})

it('当前版本不可恢复，版本号更新后按钮状态跟着变', async () => {
  vi.mocked(loadHelpHistory).mockResolvedValue(rows)
  vi.mocked(loadHelpSnapshot).mockResolvedValue(oldDoc)
  const history = session()
  await history.open()
  await history.select(2)
  expect(history.canRestore.value).toBe(true)
  history.bind({ menuId: '11', locale: 'zh-CN', version: 2, current, disabled: false })
  expect(history.canRestore.value).toBe(false)
})

it('取消确认或恢复当前版本时不提交', async () => {
  vi.mocked(loadHelpHistory).mockResolvedValue(rows)
  vi.mocked(loadHelpSnapshot).mockResolvedValue(current)
  vi.mocked(ElMessageBox.confirm).mockRejectedValue('cancel')
  const history = session()
  await history.open()
  await history.select(3)
  await history.restore()
  await history.select(2)
  await history.restore()
  expect(restoreHelpVersion).not.toHaveBeenCalled()
})

it('恢复过程中切换页面则不发出 restored', async () => {
  vi.mocked(loadHelpHistory).mockResolvedValue(rows)
  vi.mocked(loadHelpSnapshot).mockResolvedValue(oldDoc)
  vi.mocked(ElMessageBox.confirm).mockResolvedValue('confirm' as never)
  let finish!: () => void
  vi.mocked(restoreHelpVersion).mockImplementation(() => new Promise(resolve => { finish = () => resolve(undefined as never) }))
  const restored = vi.fn()
  const history = session({ onRestored: restored })
  await history.open()
  await history.select(2)
  const pending = history.restore()
  await Promise.resolve()
  history.bind({ menuId: '99', locale: 'zh-CN', version: 1, current, disabled: false })
  finish()
  await pending
  expect(restored).not.toHaveBeenCalled()
})
