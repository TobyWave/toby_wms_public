import { expect, it, vi } from 'vitest'
import type { SearchMenu } from '@/layout/navTree'
import { useHelpReader } from './useHelpReader'
import { loadHelp } from './helpApi'
import type { HelpDoc } from './helpTypes'

vi.mock('./helpApi', () => ({ loadHelp: vi.fn() }))

it('切换菜单后忽略旧文档，关闭自动说明时不请求菜单配置', async () => {
  let resolveOld!: (doc: HelpDoc) => void
  const current = { intro: '当前菜单', steps: '', cautions: '', auto: false }
  vi.mocked(loadHelp).mockImplementationOnce(() => new Promise(resolve => { resolveOld = resolve }))
    .mockResolvedValueOnce(current)
  const user = { getMenuConfig: vi.fn(), hasButtonPermission: () => false }
  const reader = useHelpReader(user)
  const old = reader.read({ id: '1', pageType: 'simple' } as SearchMenu)
  await reader.read({ id: '2', pageType: 'simple' } as SearchMenu)
  resolveOld({ ...current, intro: '旧菜单', auto: true })
  await old
  expect(reader.doc.value).toEqual(current)
  expect(user.getMenuConfig).not.toHaveBeenCalled()
  reader.reset()
  expect(reader.doc.value).toBeUndefined()
})
