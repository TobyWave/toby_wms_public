import type { Menu, PageLayout } from '../api/menu'

export function tabMenus(menus: Menu[]): Menu[] {
  return menus.flatMap(menu => [
    ...(menu.menuCode && menu.id && menu.typeCode === 'MenuType_Menu'
      && (!menu.linkType || (menu.linkType === 'internal' && !menu.url)) && ['simple', 'master_detail', 'tree_table', 'tree_flow', 'tree_grid', 'form', 'document']
      .includes(menu.pageType || '') ? [menu] : []),
    ...tabMenus(menu.children || [])
  ])
}

type Row = Record<string, any>
export function gridTree(rows: Row[], layout: PageLayout) {
  const { idField = 'id', parentField = 'parent_id' } = layout
  const nodes = new Map<string, Row>()
  for (const row of rows) {
    const id = row[idField]
    if (id == null || id === '' || nodes.has(String(id)) || !(parentField in row)) {
      throw new Error('树形表格需要唯一节点标识和父节点字段')
    }
    nodes.set(String(id), { ...row })
  }
  const roots: Row[] = []
  for (const node of nodes.values()) {
    const parent = node[parentField] == null ? undefined : nodes.get(String(node[parentField]))
    if (!parent) roots.push(node)
    else (parent.__gridChildren ??= []).push(node)
  }
  const count = (items: Row[]): number => items.reduce((n, item) => n + 1 + count(item.__gridChildren || []), 0)
  if (count(roots) !== rows.length) throw new Error('树形表格存在循环关联')
  return roots
}

export async function collectGridRows(first: { records: Row[]; total: number },
  fetchPage: (page: number) => Promise<{ records: Row[]; total: number }>) {
  const total = Number(first.total)
  if (total > 2000) throw new Error('树形表格超过 2000 条，请缩小查询范围')
  const rows = [...first.records]
  for (let page = 2; rows.length < total; page++) {
    const next = await fetchPage(page)
    if (Number(next.total) !== total || !next.records.length) throw new Error('树形数据已变化，请重新查询')
    rows.push(...next.records)
  }
  return rows
}
