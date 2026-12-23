import { beforeEach, expect, it, vi } from 'vitest'
import request from '@/utils/request'
import { loadHelpHistory, loadHelpSnapshot, restoreHelpVersion } from './historyApi'

vi.mock('@/utils/request', () => ({ default: { post: vi.fn() } }))

beforeEach(() => vi.mocked(request.post).mockReset())

it('历史列表、快照和恢复分别提交约定字段', async () => {
  vi.mocked(request.post)
    .mockResolvedValueOnce([{ version: 2, author: 'admin', createdAt: '2026-12-21', action: 'SAVE' }])
    .mockResolvedValueOnce({ intro: '旧', steps: '', cautions: '', auto: true })
    .mockResolvedValueOnce(undefined)

  await expect(loadHelpHistory('11', 'en-US')).resolves.toEqual([
    { version: 2, author: 'admin', createdAt: '2026-12-21', action: 'SAVE' }
  ])
  await expect(loadHelpSnapshot('11', 'en-US', 2)).resolves.toMatchObject({ intro: '旧' })
  await restoreHelpVersion('11', 'en-US', 5, 2)

  expect(request.post).toHaveBeenNthCalledWith(1, '/sys/help/history', { menuId: '11', locale: 'en-US' })
  expect(request.post).toHaveBeenNthCalledWith(2, '/sys/help/snapshot', { menuId: '11', locale: 'en-US', version: 2 })
  expect(request.post).toHaveBeenNthCalledWith(3, '/sys/help/restore', {
    menuId: '11', locale: 'en-US', version: 5, targetVersion: 2
  })
})
