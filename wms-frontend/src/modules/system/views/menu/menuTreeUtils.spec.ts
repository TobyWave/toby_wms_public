import { describe, expect, it } from 'vitest'
import { buildReorderPayload, canDropMenuNode, matchesMenuTreeNode } from './menuTreeUtils'
import type { Menu } from '../../api/menu'

const makeMenu = (id: string, pageName: string, extra: Partial<Menu> = {}): Menu => ({
  id,
  pageName,
  ...extra
} as Menu)

describe('menuTreeUtils', () => {
  it('按页面名称、编码和拼音首字母模糊过滤菜单树节点', () => {
    const node = { pageName: '库存监控', menuCode: 'inventory-monitor' }
    expect(matchesMenuTreeNode('', node)).toBe(true)
    expect(matchesMenuTreeNode('监控', node)).toBe(true)
    expect(matchesMenuTreeNode('INVENTORY', node)).toBe(true)
    expect(matchesMenuTreeNode('kcjk', node)).toBe(true)
    expect(matchesMenuTreeNode('用户', node)).toBe(false)
  })

  it('校验拖拽目标：禁止成环，拖入内部仅允许目录或已有子节点', () => {
    const child = makeMenu('2', '子菜单', { pageType: 'simple' })
    const dir = makeMenu('1', '仓储目录', { pageType: 'directory', children: [child] })
    const leaf = makeMenu('3', '普通页', { pageType: 'simple' })

    expect(canDropMenuNode(dir, child, 'inner')).toBe(false)
    expect(canDropMenuNode(dir, child, 'after')).toBe(false)
    expect(canDropMenuNode(leaf, leaf, 'before')).toBe(false)
    expect(canDropMenuNode(leaf, dir, 'inner')).toBe(true)
    expect(canDropMenuNode(child, leaf, 'inner')).toBe(false)
    expect(canDropMenuNode(child, leaf, 'after')).toBe(true)
  })

  it('拖拽完成后根据最新树结构提取目标父级和同级顺序', () => {
    const tree = [
      makeMenu('1', '目录A', { children: [makeMenu('11', '子1'), makeMenu('12', '子2')] }),
      makeMenu('2', '页B')
    ]
    expect(buildReorderPayload(tree, '12')).toEqual({
      menuId: '12',
      targetParentId: '1',
      orderedSiblingIds: ['11', '12']
    })
    expect(buildReorderPayload(tree, '2')).toEqual({
      menuId: '2',
      targetParentId: '0',
      orderedSiblingIds: ['1', '2']
    })
  })
})
