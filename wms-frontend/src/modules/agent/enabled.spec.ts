import { expect, it } from 'vitest'
import { agentEnabled, visibleMenus } from './enabled'

it('默认隐藏模型管理入口，保留源菜单及已有授权', () => {
  expect(agentEnabled).toBe(false)
  interface TestMenu { menuCode?: string; url?: string; children?: TestMenu[] }
  const tree: TestMenu[] = [{ menuCode: 'system', children: [
    { menuCode: 'menu' }, { menuCode: 'ai-model' }, { url: '/system/ai-model' }
  ] }]
  const hidden: unknown[] = []
  expect(visibleMenus(tree, node => hidden.push(node))).toEqual([
    { menuCode: 'system', children: [{ menuCode: 'menu' }] }
  ])
  expect(hidden).toHaveLength(2)
  expect(tree[0].children).toHaveLength(3)
})
