import { effectScope, ref } from 'vue'
import { beforeEach, expect, it, vi } from 'vitest'
import type { SearchMenu } from '@/layout/navTree'
import { loadHelp } from './helpApi'
import { useManual } from './useManual'
import { printManual } from './printManual'

vi.mock('./helpApi', () => ({ loadHelp: vi.fn() }))
vi.mock('./printManual', () => ({ printManual: vi.fn() }))
vi.mock('element-plus', () => ({ ElMessage: { error: vi.fn(), warning: vi.fn(), info: vi.fn() } }))

const doc = { intro: '操作', cautions: '', steps: '', auto: false }
beforeEach(() => vi.clearAllMocks())

function setup() {
  const scope = effectScope()
  const menus = ref([{ id: '101', name: '项目', moduleName: '组织', pageType: 'simple' }] as SearchMenu[])
  const user = { token: 'session', getMenuConfig: vi.fn(), hasButtonPermission: () => false }
  const reader = scope.run(() => useManual(menus, ref('th-TH'), user as unknown as Parameters<typeof useManual>[2]))!
  return { reader, user, scope }
}

it('整册只请求授权目录，关闭自动说明时不拉取菜单配置', async () => {
  const { reader, user, scope } = setup()
  vi.mocked(loadHelp).mockResolvedValueOnce(doc)
  await reader.printAll()
  expect(loadHelp).toHaveBeenCalledWith('101', 'th-TH')
  expect(user.getMenuConfig).not.toHaveBeenCalled()
  expect(printManual).toHaveBeenCalledWith([{ title: '组织 / 项目', doc, sections: [] }], 'th-TH', expect.any(Function))
  scope.stop()
})

it('切换账号或取消后不打印旧内容', async () => {
  const { reader, user, scope } = setup()
  vi.mocked(loadHelp).mockResolvedValue(doc)
  const pending = reader.printAll()
  user.token = 'next'
  await pending
  const again = reader.printAll()
  reader.cancelPrint()
  await again
  expect(printManual).not.toHaveBeenCalled()
  expect(reader.printing.value).toBe(false)
  scope.stop()
})
