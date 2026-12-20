import type { Menu } from '@/modules/system/api/menu'

/** 菜单编辑加载世代：快速切换、取消、新增时丢弃过期响应。 */
export function createEditorRequestGuard() {
  let generation = 0

  function next() {
    generation += 1
    return generation
  }

  function isCurrent(token: number) {
    return token === generation
  }

  function invalidate() {
    generation += 1
    return generation
  }

  return { next, isCurrent, invalidate, current: () => generation }
}

/** 旧版管理树内嵌完整配置，目录本身可能没有配置，需要按整棵树识别。 */
export function hasEmbeddedMenuConfig(nodes: Menu[]): boolean {
  return nodes.some(node => node.configJson != null || node.sqlText != null
    || (node.children && hasEmbeddedMenuConfig(node.children)))
}
