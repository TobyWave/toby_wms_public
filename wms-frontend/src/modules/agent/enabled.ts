// 恢复时同时启用后端 AGENT_ENABLED。未设置时不加载任何助手入口。
export const agentEnabled = import.meta.env.VITE_AGENT_ENABLED === 'true'

interface Node<T> { menuCode?: string; url?: string; children?: T[] }

export function visibleMenus<T extends Node<T>>(nodes: T[], hidden?: (node: T) => void): T[] {
  if (agentEnabled) return nodes
  return nodes.filter(node => {
    if (node.menuCode !== 'ai-model' && !/^\/?system\/ai-model\/?$/.test(node.url || '')) return true
    hidden?.(node)
    return false
  }).map(node => node.children ? { ...node, children: visibleMenus(node.children, hidden) } : node)
}
