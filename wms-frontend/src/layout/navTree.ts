import type { Menu, MenuPageType } from '@/modules/system/api/menu'
import { compactQuery, pinyinInitials } from './pinyinInitials'

export interface NavMenu {
  id: string
  menuCode?: string
  pageName: string
  localizedName: string
  path: string
  url?: string
  remark?: string
  icon: string
  parentId: string
  orderNum: number
  linkType: 'internal' | 'external' | 'iframe'
  menuPositionCode?: string
  pageType?: MenuPageType
  children: NavMenu[]
}

export interface SearchMenu {
  id: string
  name: string
  path: string
  url: string
  menuCode: string
  aliases: string
  initials: string
  moduleId: string
  moduleName: string
  groupName: string
  icon: string
  linkType: NavMenu['linkType']
  pageType?: MenuPageType
}

function menuPath(menu: Menu) {
  const url = menu.url
  if (!url) return `/dynamic/${menu.id}`
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('/')) return url
  return `/${url}`
}

export function convertNavMenus(menus: Menu[], localize: (name: string) => string = name => name): NavMenu[] {
  const convert = (menu: Menu): NavMenu => {
    const name = menu.pageName || '未知'
    const localizedName = localize(name)
    const converted: NavMenu = {
      id: String(menu.id),
      menuCode: menu.menuCode,
      pageName: localizedName,
      localizedName,
      path: menuPath(menu),
      url: menu.url,
      remark: menu.remark,
      icon: menu.icon || 'Document',
      parentId: String(menu.parentId || 0),
      orderNum: menu.sortNumber || 999,
      linkType: menu.linkType || 'internal',
      menuPositionCode: menu.menuPositionCode,
      pageType: menu.pageType,
      children: []
    }
    if (menu.children?.length) {
      converted.children = menu.children
        .filter(child => child.typeCode === 'MenuType_Menu')
        .map(convert)
        .sort((a, b) => a.orderNum - b.orderNum)
    }
    return converted
  }

  return menus
    .filter(menu => menu.typeCode === 'MenuType_Menu' && (!menu.parentId || String(menu.parentId) === '0'))
    .map(convert)
    .sort((a, b) => a.orderNum - b.orderNum)
}

export function isTopPosition(code?: string) {
  return code === 'MenuPosition_Top'
}

export function splitNavRoots(menus: NavMenu[]) {
  const topMenus: NavMenu[] = []
  const sidebarMenus: NavMenu[] = []
  for (const menu of menus) {
    if (isTopPosition(menu.menuPositionCode)) topMenus.push(menu)
    else sidebarMenus.push(menu)
  }
  return { topMenus, sidebarMenus }
}

export function moduleSideItems(module?: NavMenu): NavMenu[] {
  if (!module?.children.length) return []
  return hasPage(module) ? [{ ...module, children: [] }, ...module.children] : module.children
}

export function composeSideItems(menus: NavMenu[], activeTopId: string): NavMenu[] {
  const { topMenus, sidebarMenus } = splitNavRoots(menus)
  const activeTop = topMenus.find(item => item.id === activeTopId)
  return [...moduleSideItems(activeTop), ...sidebarMenus]
}

function isHomeLike(id: string) {
  return !id || id === 'Home' || id === 'profile' || id === 'notifications' || id.startsWith('system/')
}

export function resolveBrowseTopId(menus: NavMenu[], currentMenuId: string, fallbackTopId = '') {
  const { topMenus } = splitNavRoots(menus)
  if (isHomeLike(currentMenuId)) {
    if (fallbackTopId && topMenus.some(item => item.id === fallbackTopId)) return fallbackTopId
    return topMenus[0]?.id || ''
  }
  const root = findRoot(menus, currentMenuId)
  if (root && isTopPosition(root.menuPositionCode)) return root.id
  return ''
}

export function isDirectory(menu: NavMenu) {
  return menu.pageType === 'directory' || (!menu.pageType && menu.children.length > 0)
}

export function hasPage(menu: NavMenu) {
  return !!menu.pageType && menu.pageType !== 'directory'
}

export function findMenu(menus: NavMenu[], id: string): NavMenu | undefined {
  for (const menu of menus) {
    if (menu.id === id) return menu
    const child = findMenu(menu.children, id)
    if (child) return child
  }
}

export function findRoot(menus: NavMenu[], id: string): NavMenu | undefined {
  for (const menu of menus) {
    if (menu.id === id || findMenu(menu.children, id)) return menu
  }
}

export function collectOpenKeys(menus: NavMenu[]): string[] {
  return menus.flatMap(menu => {
    if (!menu.children.length) return []
    const key = hasPage(menu) ? 'group-' + menu.id : menu.id
    return [key, ...collectOpenKeys(menu.children)]
  })
}

export function collectActiveOpenKeys(menus: NavMenu[], activeId: string): string[] {
  if (!activeId || activeId === 'Home') return []
  const walk = (items: NavMenu[], trail: string[]): string[] | undefined => {
    for (const menu of items) {
      const key = hasPage(menu) ? 'group-' + menu.id : menu.id
      if (menu.id === activeId) return menu.children.length && hasPage(menu) ? [...trail, key] : trail
      if (!menu.children.length) continue
      const found = walk(menu.children, [...trail, key])
      if (found) return found
    }
  }
  return walk(menus, []) || []
}

function walkSearch(menus: NavMenu[], module: NavMenu, groupName: string, result: SearchMenu[]) {
  for (const menu of menus) {
    const nextGroup = menu.children.length ? menu.localizedName : groupName
    if (hasPage(menu) || menu.linkType === 'external' || (!menu.children.length && !isDirectory(menu))) {
      const aliases = [menu.menuCode, menu.url, menu.path, menu.remark, menu.pageName, menu.localizedName]
        .filter(Boolean).join(' ')
      result.push({
        id: menu.id,
        name: menu.localizedName,
        path: menu.path,
        url: menu.url || '',
        menuCode: menu.menuCode || '',
        aliases,
        initials: pinyinInitials([menu.localizedName, menu.pageName, menu.menuCode || ''].join('')),
        moduleId: module.id,
        moduleName: module.localizedName,
        groupName: groupName || module.localizedName,
        icon: menu.icon,
        linkType: menu.linkType,
        pageType: menu.pageType
      })
    }
    if (menu.children.length) walkSearch(menu.children, module, nextGroup, result)
  }
}

export function collectSearchMenus(menus: NavMenu[]): SearchMenu[] {
  const result: SearchMenu[] = []
  for (const module of menus) {
    if (!module.children.length) {
      walkSearch([module], module, module.localizedName, result)
    } else {
      walkSearch(module.children, module, module.localizedName, result)
    }
  }
  return result
}

export function scoreMenu(item: SearchMenu, query: string) {
  const q = compactQuery(query)
  if (!q) return 1
  const name = compactQuery(item.name)
  const path = compactQuery([item.path, item.url, item.menuCode].join(' '))
  const aliases = compactQuery(item.aliases)
  if (name === q) return 6
  if (name.includes(q)) return 5
  if (item.initials.startsWith(q) || item.initials.includes(q)) return 4
  if (aliases.includes(q) || path.includes(q)) return 3
  if (compactQuery(item.groupName).includes(q) || compactQuery(item.moduleName).includes(q)) return 2
  return 0
}

export function searchMenus(items: SearchMenu[], query: string, currentModuleId?: string) {
  return items
    .map(item => ({ item, score: scoreMenu(item, query) }))
    .filter(entry => entry.score > 0)
    .sort((a, b) => b.score - a.score
      || Number(b.item.moduleId === currentModuleId) - Number(a.item.moduleId === currentModuleId)
      || a.item.name.localeCompare(b.item.name, 'zh-CN'))
    .map(entry => entry.item)
}

export function firstNavigable(menu: NavMenu): NavMenu | undefined {
  if (hasPage(menu) || menu.linkType === 'external') return menu
  for (const child of menu.children) {
    const found = firstNavigable(child)
    if (found) return found
  }
}
