import { describe, expect, it } from 'vitest'
import { helpSections } from './sections'

describe('页面操作说明', () => {
  it('仅显示可见字段、授权按钮和从表标题，排除内部配置', () => {
    const button = { icon: '', sortNumber: 1, typeCode: 'ButtonType_EditButton', buttonCode: 'edit',
      menuPositionCode: 'MenuPosition_Row', sqlText: 'private', buttonName: '编辑', id: '10' }
    const column = { field: 'private', columnName: '部门', controlTypeCode: 'ControlType_TextBox', isSearchable: true }
    const sections = helpSections({
      columnList: [column, { ...column, isHidden: true, columnName: '内部字段' }],
      buttonList: [button, { ...button, id: '11', buttonName: '受限' }],
      detailTables: [{ tableName: 'private', tableLabel: '项目', columnList: [
        { ...column, columnName: '名称', isAdvancedSearch: true }
      ] }]
    }, id => id === '10')
    expect(sections).toEqual([
      { title: '查询条件', items: ['部门'] },
      { title: '表格字段', items: ['部门'] },
      { title: '行内操作', items: ['编辑'] },
      { title: '项目 · 高级查询', items: ['名称'] },
      { title: '项目 · 表格字段', items: ['名称'] }
    ])
  })

  it('使用目标语言的菜单字段和章节名', () => {
    const sections = helpSections({
      i18nJson: JSON.stringify({ columns: { code: { label: { 'en-US': 'Location' } } } }),
      columnList: [{ field: 'code', columnName: '部门', controlTypeCode: 'ControlType_TextBox' }]
    }, () => false, 'en-US')
    expect(sections).toEqual([{ title: 'Columns', items: ['Location'] }])
  })

  it('空配置不生成说明', () => {
    expect(helpSections({}, () => true)).toEqual([])
  })
})
