import type { FlowConfig } from '../api/menu'

export type FlowRow = Record<string, any>
export type FlowNode = { id: string; label: string; row: FlowRow; x: number; y: number; bypass: boolean }

export function flowGraph(rows: FlowRow[], config: FlowConfig) {
  const { idField, labelField, orderField, nextField, xField, yField, bypassField } = config
  const sorted = [...rows]
  if (orderField)
    sorted.sort((a, b) => String(a[orderField]).localeCompare(String(b[orderField]), 'zh', { numeric: true }))
  const ids = new Set<string>()
  const positions = new Set<string>()
  const nodes: FlowNode[] = sorted.map((row, i) => {
    const id = String(row[idField] ?? '')
    if (!id.trim() || ids.has(id)) throw new Error('节点标识为空或重复，请检查流程图配置')
    ids.add(id)
    let x = xField ? Number(row[xField]) : NaN
    let y = yField ? Number(row[yField]) : NaN
    if (!Number.isFinite(x + y) || x < 0 || y < 0 || positions.has(x + ',' + y)) {
      x = 24 + (i % 6) * 172
      y = 32 + Math.floor(i / 6) * 116
      while (positions.has(x + ',' + y)) y += 116
    }
    positions.add(x + ',' + y)
    return {
      id,
      label: String(row[labelField] ?? id),
      row,
      x,
      y,
      bypass: !!bypassField && ['Y', '1', 'true'].includes(String(row[bypassField])),
    }
  })
  const byId = new Map(nodes.map((n) => [n.id, n]))
  const edges: { from: FlowNode; to: FlowNode }[] = []
  const missing = new Set<string>()
  nodes.forEach((from, i) => {
    const targets = nextField ? String(from.row[nextField] ?? '').split(',') : [nodes[i + 1]?.id || '']
    for (const id of new Set(targets.map((k) => k.trim()).filter(Boolean))) {
      const to = byId.get(id)
      if (to) edges.push({ from, to })
      else missing.add(id)
    }
  })
  return { nodes, edges, missing: [...missing] }
}
