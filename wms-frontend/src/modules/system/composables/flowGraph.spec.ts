import { expect, it } from 'vitest'
import { flowGraph } from './flowGraph'

const config = { idField: 'id', labelField: 'name', orderField: 'seq', xField: 'x', yField: 'y' }

it('按自然顺序连线，保留坐标，不重排表格数据', () => {
  const rows = [
    { id: 1, seq: '10', x: 0, y: 0 },
    { id: 2, seq: '2', x: 0, y: 0 },
  ]
  const graph = flowGraph(rows, config)
  expect(rows[0].id).toBe(1)
  expect(graph.nodes[0]).toMatchObject({ id: '2', x: 0, y: 0 })
  expect(graph.nodes[1].x).not.toBe(0)
  expect(graph.edges[0].to.id).toBe('1')
})

it('显式后继支持分支、环和缺失引用', () => {
  const graph = flowGraph(
    [
      { id: 'A', next: 'B,C,B' },
      { id: 'B', next: 'A' },
    ],
    { ...config, nextField: 'next' },
  )
  expect(graph.edges.map((e) => [e.from.id, e.to.id])).toEqual([
    ['A', 'B'],
    ['B', 'A'],
  ])
  expect(graph.missing).toEqual(['C'])
  expect(() => flowGraph([{ id: 1 }, { id: '1' }], config)).toThrow('节点标识')
})
