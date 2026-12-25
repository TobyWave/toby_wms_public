import { compactQuery, pinyinInitials } from '@/layout/pinyinInitials'
import type { Menu } from '../../api/menu'

export type TreeDropType = 'before' | 'after' | 'inner'

export function matchesMenuTreeNode(query: string, data: Pick<Menu, 'pageName' | 'menuCode'>): boolean {
  const q = compactQuery(query)
  if (!q) return true
  const name = data.pageName || ''
  const code = data.menuCode || ''
  const haystack = compactQuery([name, code, pinyinInitials(name)].join(' '))
  return haystack.includes(q)
}

export function canDropMenuNode(
  dragging: Pick<Menu, 'id' | 'children'>,
  target: Pick<Menu, 'id' | 'pageType' | 'children'>,
  dropType: TreeDropType
): boolean {
  if (!dragging.id || !target.id || String(dragging.id) === String(target.id)) return false
  if (containsDescendant(dragging.children, String(target.id))) return false
  if (dropType === 'inner') {
    return target.pageType === 'directory' || Boolean(target.children?.length)
  }
  return true
}

function containsDescendant(children: Menu[] | undefined, targetId: string): boolean {
  if (!children?.length) return false
  for (const child of children) {
    if (String(child.id) === targetId || containsDescendant(child.children, targetId)) return true
  }
  return false
}

export function buildReorderPayload(
  tree: Menu[],
  movedId: string
): { menuId: string; targetParentId: string; orderedSiblingIds: string[] } | null {
  const found = findParentAndSiblings(tree, movedId, '0')
  if (!found) return null
  return {
    menuId: movedId,
    targetParentId: found.parentId,
    orderedSiblingIds: found.siblings.map(item => String(item.id)).filter(Boolean)
  }
}

function findParentAndSiblings(
  nodes: Menu[],
  targetId: string,
  parentId: string
): { parentId: string; siblings: Menu[] } | null {
  for (const node of nodes) {
    if (String(node.id) === targetId) {
      return { parentId, siblings: nodes }
    }
    if (node.children?.length) {
      const nested = findParentAndSiblings(node.children, targetId, String(node.id))
      if (nested) return nested
    }
  }
  return null
}
