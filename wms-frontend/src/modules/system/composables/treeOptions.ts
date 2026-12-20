export interface TreeOptionSource {
  value?: string | number
  id?: string | number
  label?: string
  text?: string
  parentValue?: string | number | null
  parent_value?: string | number | null
  parentId?: string | number | null
  parent_id?: string | number | null
  pid?: string | number | null
  disabled?: boolean | number | string
}

export interface TreeSelectNode {
  value: string
  label: string
  disabled?: boolean
  children?: TreeSelectNode[]
}

const ROOT_MARKERS = new Set(['', '0', '-1'])

export function isTreeSelectControl(type?: string | null): boolean {
  return type === 'ControlType_TreeSelect' || type === 'ControlType_MultiTreeSelect'
}

export function isMultiSelectControl(type?: string | null): boolean {
  return type === 'ControlType_MultiSelect' || type === 'ControlType_MultiTreeSelect'
}

function toBool(value: unknown): boolean {
  if (typeof value === 'boolean') return value
  if (typeof value === 'number') return value !== 0
  if (typeof value === 'string') {
    const text = value.trim().toLowerCase()
    return text === '1' || text === 'true'
  }
  return false
}

function readParentValue(item: TreeOptionSource): string {
  const raw = item.parentValue ?? item.parent_value ?? item.parentId ?? item.parent_id ?? item.pid
  return raw == null ? '' : String(raw).trim()
}

export function buildTreeOptions(
  items: TreeOptionSource[] = [],
  options?: { checkStrictly?: boolean; multiple?: boolean }
): TreeSelectNode[] {
  if (!Array.isArray(items) || items.length === 0) return []

  const checkStrictly = Boolean(options?.checkStrictly)
  const multiple = Boolean(options?.multiple)
  const nodes: { node: TreeSelectNode; parentValue: string; explicitDisabled: boolean }[] = []
  const byValue = new Map<string, { node: TreeSelectNode; parentValue: string; explicitDisabled: boolean }>()

  for (const item of items) {
    if (!item || typeof item !== 'object') continue
    const rawValue = item.value ?? item.id
    if (rawValue == null || String(rawValue) === '') continue
    const value = String(rawValue)
    if (byValue.has(value)) continue
    const label = String(item.label ?? item.text ?? value)
    const entry = {
      node: { value, label },
      parentValue: readParentValue(item),
      explicitDisabled: toBool(item.disabled)
    }
    nodes.push(entry)
    byValue.set(value, entry)
  }

  const parentOf = new Map<string, string>()
  const createsCycle = (childKey: string, parentKey: string): boolean => {
    let cur: string | undefined = parentKey
    while (cur !== undefined) {
      if (cur === childKey) return true
      cur = parentOf.get(cur)
    }
    return false
  }

  const roots: TreeSelectNode[] = []
  for (const entry of nodes) {
    const { node, parentValue } = entry
    const parent = !ROOT_MARKERS.has(parentValue) ? byValue.get(parentValue) : undefined
    if (parent && parent.node !== node && !createsCycle(node.value, parent.node.value)) {
      if (!parent.node.children) parent.node.children = []
      parent.node.children.push(node)
      parentOf.set(node.value, parent.node.value)
    } else {
      roots.push(node)
    }
  }

  for (const entry of nodes) {
    const hasChildren = Boolean(entry.node.children && entry.node.children.length > 0)
    // 单选模式且不允许选父节点时，将非叶子分组节点标记禁用（仍可点击展开/折叠）；
    // 多选模式下不强行禁用非叶子节点，以便勾选父级批量选中其下叶子（Element Plus 仍仅回传叶子值），
    // 若 SQL 显式返回 disabled=1 则始终禁用。
    if (entry.explicitDisabled || (!multiple && !checkStrictly && hasChildren)) {
      entry.node.disabled = true
    }
  }

  return roots
}

export function filterTreeSelectNode(
  query: string,
  data: { label?: string },
  node?: { parent?: any; data?: { label?: string } }
): boolean {
  const keyword = (query || '').trim().toLowerCase()
  if (!keyword) return true
  if (String(data?.label ?? '').toLowerCase().includes(keyword)) return true
  let current = node?.parent
  while (current && current.data) {
    const parentLabel = current.data.label
    if (typeof parentLabel === 'string' && parentLabel.toLowerCase().includes(keyword)) {
      return true
    }
    current = current.parent
  }
  return false
}
