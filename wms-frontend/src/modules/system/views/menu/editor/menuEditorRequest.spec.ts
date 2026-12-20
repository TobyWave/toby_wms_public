import { expect, it } from 'vitest'
import { createEditorRequestGuard, hasEmbeddedMenuConfig } from './menuEditorRequest'

it('快速切换、取消和新增后过期响应不能覆盖当前编辑', async () => {
  const guard = createEditorRequestGuard()
  const first = guard.next()
  const second = guard.next()
  expect(guard.isCurrent(first)).toBe(false)
  expect(guard.isCurrent(second)).toBe(true)
  guard.invalidate()
  expect(guard.isCurrent(second)).toBe(false)
})

it('旧管理树从子菜单识别内嵌配置，轻量树继续按需请求', () => {
  const node = { pageName: '目录', typeCode: 'MenuType_Menu' }
  expect(hasEmbeddedMenuConfig([{ ...node, children: [{ ...node, configJson: '{}' }] }])).toBe(true)
  expect(hasEmbeddedMenuConfig([{ ...node, children: [{ ...node, revision: 'abc' }] }])).toBe(false)
})
