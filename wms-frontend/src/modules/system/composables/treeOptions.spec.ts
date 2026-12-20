import { describe, expect, it } from 'vitest'
import { buildTreeOptions, filterTreeSelectNode, isMultiSelectControl, isTreeSelectControl } from './treeOptions'

describe('treeOptions', () => {
  it('builds nested tree preserving order and disables non-leaf nodes in single-select by default', () => {
    const tree = buildTreeOptions([
      { value: 'p1', label: '申请流程', parentValue: '0', disabled: true },
      { value: 'z1', label: '提交申请', parentValue: 'p1', disabled: false },
      { value: 'p2', label: 'Demo审批流程', parentValue: '0', disabled: true },
      { value: 'z2', label: '部门审批2', parentValue: 'p2', disabled: false },
      { value: 'z3', label: '归档', parentValue: 'p2', disabled: false },
      { value: 'p3', label: '空流程', parentValue: '0', disabled: true }
    ])

    expect(tree).toEqual([
      {
        value: 'p1',
        label: '申请流程',
        disabled: true,
        children: [{ value: 'z1', label: '提交申请' }]
      },
      {
        value: 'p2',
        label: 'Demo审批流程',
        disabled: true,
        children: [
          { value: 'z2', label: '部门审批2' },
          { value: 'z3', label: '归档' }
        ]
      },
      {
        value: 'p3',
        label: '空流程',
        disabled: true
      }
    ])
  })

  it('keeps parent nodes checkable in multi-select unless explicitly disabled in SQL', () => {
    const tree = buildTreeOptions(
      [
        { value: 'p1', label: '流程1', parentValue: '0' },
        { value: 'z1', label: '步骤1', parentValue: 'p1' },
        { value: 'p2', label: '禁用流程', parentValue: '0', disabled: 1 },
        { value: 'z2', label: '步骤2', parentValue: 'p2' }
      ],
      { multiple: true }
    )

    expect(tree).toEqual([
      {
        value: 'p1',
        label: '流程1',
        children: [{ value: 'z1', label: '步骤1' }]
      },
      {
        value: 'p2',
        label: '禁用流程',
        disabled: true,
        children: [{ value: 'z2', label: '步骤2' }]
      }
    ])
  })

  it('allows selecting parent nodes when checkStrictly is enabled unless explicitly disabled', () => {
    const tree = buildTreeOptions(
      [
        { id: 'dept1', text: '行政部', pid: '0' },
        { id: 'dept1_1', text: '行政组', pid: 'dept1' }
      ],
      { checkStrictly: true }
    )

    expect(tree).toEqual([
      {
        value: 'dept1',
        label: '行政部',
        children: [{ value: 'dept1_1', label: '行政组' }]
      }
    ])
  })

  it('guards against self-parenting and cycles', () => {
    const tree = buildTreeOptions([
      { value: 'a', label: 'A', parentValue: 'b' },
      { value: 'b', label: 'B', parentValue: 'a' },
      { value: 'c', label: 'C', parentValue: 'c' }
    ])

    expect(tree).toHaveLength(2)
    expect(tree[0].value).toBe('b')
    expect(tree[0].children?.[0].value).toBe('a')
    expect(tree[1].value).toBe('c')
  })

  it('filters by node label or ancestor label and identifies control types', () => {
    const parentNode = { data: { label: 'Demo审批流程' }, parent: { data: null } }
    const childNode = { data: { label: '部门审批2' }, parent: parentNode }

    expect(filterTreeSelectNode('', childNode.data, childNode)).toBe(true)
    expect(filterTreeSelectNode('部门', childNode.data, childNode)).toBe(true)
    expect(filterTreeSelectNode('demo', childNode.data, childNode)).toBe(true)
    expect(filterTreeSelectNode('报销', childNode.data, childNode)).toBe(false)

    expect(isTreeSelectControl('ControlType_TreeSelect')).toBe(true)
    expect(isTreeSelectControl('ControlType_MultiTreeSelect')).toBe(true)
    expect(isTreeSelectControl('ControlType_Select')).toBe(false)
    expect(isMultiSelectControl('ControlType_MultiSelect')).toBe(true)
    expect(isMultiSelectControl('ControlType_MultiTreeSelect')).toBe(true)
    expect(isMultiSelectControl('ControlType_TreeSelect')).toBe(false)
  })
})
