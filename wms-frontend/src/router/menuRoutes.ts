import type { Menu } from '@/modules/system/api/menu'

export function normalizePath(value = '') {
  const path = value.split(/[?#]/)[0].trim().replace(/^\/+|\/+$/g, '')
  return path ? '/' + path : ''
}

const fixedPages = new Set([
  '/system/ai-model', '/system/menu', '/system/dict', '/system/config', '/system/homepage-config',
  '/notifications', '/notifications/manage'
])

function preferredPath(menu: Menu) {
  const url = normalizePath(menu.url || '')
  if (menu.linkType !== 'iframe' && fixedPages.has(url)) return url
  if (menu.menuCode) return '/page/' + menu.menuCode
  // 兼容尚未升级的后端或旧脚本写入的空编码记录。
  if (menu.linkType === 'iframe') return ''
  if (/^\/(system|page)\/[\w-]+$/.test(url) || /^\/notifications(\/manage)?$/.test(url)) return url
  if (/^\/[\w-]+$/.test(url) && !/^\/(SystemDataPage|dynamic|dashboard|profile|login)$/i.test(url)) {
    return '/page' + url
  }
  const table = menu.tableName?.trim().toLowerCase()
  if (!table || !/^[a-z0-9_]+$/.test(table)) return ''
  // 固定管理页只能由显式配置的 URL 打开。
  const code = table.replace(/^fts_sys_/, '').replace(/_/g, '-')
  if (!code) return ''
  const system = table.startsWith('fts_sys_') && !['menu', 'dict', 'config', 'homepage-config'].includes(code)
  return (system ? '/system/' : '/page/') + code
}

// 路由只从当前用户的菜单树解析。地址重复时所有冲突项都使用 ID，避免按顺序误选。
export function menuRoutes(menus: Menu[]) {
  const byId = new Map<string, Menu>()
  const byPath = new Map<string, Menu>()
  const paths = new Map<string, string>()
  const counts = new Map<string, number>()
  function visit(nodes: Menu[]) {
    for (const menu of nodes) {
      if (menu.children) visit(menu.children)
      if (menu.pageType === 'directory' || menu.linkType === 'external' ||
          (menu.typeCode && menu.typeCode !== 'MenuType_Menu')) continue
      const path = preferredPath(menu)
      const id = String(menu.id)
      byId.set(id, menu)
      paths.set(id, path)
      counts.set(path, (counts.get(path) || 0) + 1)
    }
  }
  visit(menus)
  for (const [id, menu] of byId) {
    const path = paths.get(id)
    const canonical = path && counts.get(path) === 1 ? path
      : menu.menuCode ? '/page/' + menu.menuCode : '/page/id/' + id
    paths.set(id, canonical)
    byPath.set(canonical, menu)
  }
  function resolve(path: string) {
    const current = normalizePath(path)
    const legacy = current.match(/^\/(?:dynamic|SystemDataPage|page\/id)\/([^/]+)$/)
    return legacy ? byId.get(legacy[1]) : byPath.get(current)
  }
  return { paths, resolve }
}
