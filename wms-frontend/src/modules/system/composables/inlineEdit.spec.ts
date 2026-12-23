import { expect, it } from 'vitest'
import { reactive } from 'vue'
import {
  appendInlineAddRow, canLeaveInlineEdit, createInlineBusyNotice, createInlineEdit, filledInlineEntries,
  findInlineEntry, inlineCellProp, inlineCellRules, inlineEditRows, inlineFormModelFor, inlineFormRulesFor,
  inlineParams, isDataCellColumn, isInlineDraftChanged, isInlineEntryFilled, removeInlineAddEntry,
  resolveInlineDblClick, resolveInlineRowClick, rowActionButtons, saveInlineAddEntries
} from './inlineEdit'

const columns = [
  { field: 'code', controlTypeCode: 'ControlType_String', isPrimaryKey: true },
  { field: 'name', controlTypeCode: 'ControlType_String' },
  { field: 'owner', controlTypeCode: 'ControlType_String', isReadonly: true },
  { field: 'hidden', controlTypeCode: 'ControlType_String', isHidden: true },
  { field: 'password', controlTypeCode: 'ControlType_Password' },
  { field: 'tags', controlTypeCode: 'ControlType_MultiSelect', dataSource: 'dict' }
]
const button = {
  buttonCode: 'edit', icon: '', sortNumber: 1, typeCode: 'ButtonType_EditButton',
  formFields: JSON.stringify(columns.map(({ field }) => ({ field, validationRules: { required: true } })))
}
const row = { code: '990000000000000001', name: 'A', owner: 'sys', hidden: 5, password: 'masked', tags: null }

it('行内新增提交未改动的默认值，编辑保留原有顺序和停用状态', () => {
  const cols = [
    { field: 'type', controlTypeCode: 'ControlType_Select', dataSource: 'dict', inlineDefault: 'Normal' },
    { field: 'usenum', controlTypeCode: 'ControlType_Number', inlineDefault: '1' },
    { field: 'act_status', controlTypeCode: 'ControlType_Boolean', inlineDefault: '1' }
  ]
  const edit = { ...button, formFields: JSON.stringify(cols) }
  const add = createInlineEdit({ ...edit, typeCode: 'ButtonType_AddButton' }, cols, {}, '1')
  expect(inlineParams(add)).toMatchObject({ type: 'Normal', usenum: 1, act_status: 1 })
  const existing = createInlineEdit(edit, cols, { id: '2', usenum: '3', act_status: '0' }, '1')
  expect(existing.draft).toMatchObject({ usenum: 3, act_status: 0 })
})

it('草稿隔离原行，保留主键、只读值和未修改的空值，密码留空', () => {
  const edit = reactive(createInlineEdit(button, columns, row, '1'))
  expect([...edit.editable]).toEqual(['name', 'tags'])
  expect(Object.keys(edit.rules)).toEqual(['name', 'tags'])
  Object.assign(edit.draft, { code: 2, name: 'B', owner: 'x', hidden: 0 })
  expect(row.name).toBe('A')
  expect(inlineParams(edit)).toEqual({ ...row, name: 'B', password: '' })
  edit.draft.tags.push('a', 'b')
  expect(inlineParams(edit).tags).toBe('a,b')
})

it('缺少主键或可编辑字段时拒绝进入编辑', () => {
  expect(() => createInlineEdit(button, columns, {}, '1')).toThrow('主键')
  expect(() => createInlineEdit({ ...button, formFields: '[]' }, columns, row, '1')).toThrow('表单字段')
})

it.each([0, 2])('从表 %i 保留保存作用域并锁定关联列', detailTableIndex => {
  const detail = { detailTableIndex, dataMapping: [{ sourceField: 'parentId', targetField: 'NAME' }] }
  const edit = createInlineEdit(button, columns, row, '1', detail)
  expect(edit.detail).toEqual(detail)
  expect([...edit.editable]).toEqual(['tags'])
  edit.draft.name = 'B'
  edit.draft.tags = ['a']
  expect(inlineParams(edit)).toMatchObject({ code: row.code, name: 'A', tags: 'a' })
})

const addButton = { ...button, typeCode: 'ButtonType_AddButton', buttonCode: 'add' }

it('行内新增不复制选中行，保留空主键和新增字段默认值', () => {
  const edit = createInlineEdit(addButton, [...columns,
    { field: 'qty', controlTypeCode: 'ControlType_Number' },
    { field: 'enabled', controlTypeCode: 'ControlType_Boolean' }
  ], row, '1')
  expect(edit.adding).toBe(true)
  expect(edit.row).toMatchObject({ code: '', name: '', enabled: 0, qty: null })
  expect(edit.draft.tags).toEqual([])
  Object.assign(edit.draft, { code: 'x', name: 'new', tags: ['a', 'b'] })
  expect(inlineParams(edit)).toMatchObject({ code: '', name: 'new', tags: 'a,b' })
  expect(row.name).toBe('A')
})

it.each([0, 2])('从表 %i 新增带入父记录并拒绝缺少关联值的节点', detailTableIndex => {
  const detail = { detailTableIndex, dataMapping: [{ sourceField: 'project', targetField: 'name' }] }
  const parent = detailTableIndex ? { project: 'P1' } : { data: { project: 'P1' } }
  const edit = createInlineEdit(addButton, columns, {}, '1', detail, parent)
  expect(edit.editable.has('name')).toBe(false)
  edit.draft.name = 'wrong'
  expect(inlineParams(edit).name).toBe('P1')
  expect(() => createInlineEdit(addButton, columns, {}, '1', detail)).toThrow('主表')
  expect(() => createInlineEdit(addButton, columns, {}, '1', detail, {})).toThrow('关联字段')
})

it('颜色控件支持行内新增和行内编辑', () => {
  const colorColumns = [
    ...columns,
    { field: 'THEME_COLOR', controlTypeCode: 'ControlType_Color' }
  ]
  const colorEditButton = {
    ...button,
    formFields: JSON.stringify([
      ...columns.map(({ field }) => ({ field })),
      { field: 'THEME_COLOR', controlTypeCode: 'ControlType_Color' }
    ])
  }
  const edit = createInlineEdit(colorEditButton, colorColumns, { ...row, THEME_COLOR: '#BDF9A1' }, '1')
  expect(edit.editable.has('THEME_COLOR')).toBe(true)
  edit.draft.THEME_COLOR = '#4498ED'
  expect(inlineParams(edit).THEME_COLOR).toBe('#4498ED')

  const add = createInlineEdit(
    { ...colorEditButton, typeCode: 'ButtonType_AddButton', buttonCode: 'add' },
    colorColumns,
    {},
    '1'
  )
  expect(add.editable.has('THEME_COLOR')).toBe(true)
  expect(add.draft.THEME_COLOR).toBe('')
  add.draft.THEME_COLOR = '#DD6C6C'
  expect(inlineParams(add).THEME_COLOR).toBe('#DD6C6C')
})

it('行内备注随按钮字段显示，不写入提交参数', () => {
  const edit = createInlineEdit({
    ...button, formFields: JSON.stringify([{ field: 'name', remark: '只填名称' }])
  }, columns, row, '1')
  expect(edit.remarks.name).toBe('只填名称')
  expect(inlineParams(edit)).not.toHaveProperty('remark')
})

const inlineEdit = { ...button, inlineEdit: true, id: 'edit-1' }
const dialogEdit = { ...button, inlineEdit: false, buttonCode: 'dialog-edit' }
const deleteButton = { ...button, typeCode: 'ButtonType_DeleteButton', buttonCode: 'delete', inlineEdit: true }

it('只隐藏已配置行内编辑的编辑按钮，删除和普通编辑保留', () => {
  expect(rowActionButtons([inlineEdit, dialogEdit, deleteButton]).map(item => item.buttonCode))
    .toEqual(['dialog-edit', 'delete'])
})

it('双击数据列进入已授权的行内编辑，选择框和操作列不触发', () => {
  expect(isDataCellColumn({ type: 'selection' })).toBe(false)
  expect(isDataCellColumn({})).toBe(false)
  expect(isDataCellColumn({ property: 'endnode' })).toBe(true)
  expect(resolveInlineDblClick({
    buttons: [inlineEdit, deleteButton], column: { property: 'endnode' },
    editing: false, row, canUse: id => id === 'edit-1'
  })).toEqual({ action: 'edit', button: inlineEdit })
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { type: 'selection' }, editing: false, row
  })).toEqual({ action: 'ignore' })
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { property: 'endnode' }, editing: false, row, canUse: () => false
  })).toEqual({ action: 'ignore' })
  expect(resolveInlineDblClick({
    buttons: [dialogEdit], column: { property: 'endnode' }, editing: false, row
  })).toEqual({ action: 'ignore' })
})

it('编辑期间未改动可双击其他行切换，有改动或新增草稿则阻止，加载中也不进入编辑', () => {
  const other = { ...row, code: '2' }
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { property: 'endnode' },
    editing: true, row: other, editingRow: row, dirty: false
  })).toEqual({ action: 'edit', button: inlineEdit })
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { property: 'endnode' },
    editing: true, row: other, editingRow: row, dirty: true
  })).toEqual({ action: 'busy' })
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { property: 'endnode' },
    editing: true, row: other, editingRow: row, adding: true
  })).toEqual({ action: 'busy' })
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { property: 'endnode' },
    editing: true, row: other, editingRow: row, saving: true
  })).toEqual({ action: 'busy' })
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { property: 'endnode' },
    editing: true, row, editingRow: row
  })).toEqual({ action: 'ignore' })
  expect(resolveInlineDblClick({
    buttons: [inlineEdit], column: { property: 'endnode' },
    editing: false, row, loading: true
  })).toEqual({ action: 'ignore' })
})

it('草稿按 initial 判断是否改动，改回原值视为未修改，新增草稿始终保护', () => {
  const edit = createInlineEdit({ ...button, inlineEdit: true }, columns, row, '1')
  expect(isInlineDraftChanged(edit)).toBe(false)
  expect(canLeaveInlineEdit(edit)).toBe(true)
  edit.draft.name = 'B'
  expect(isInlineDraftChanged(edit)).toBe(true)
  expect(canLeaveInlineEdit(edit)).toBe(false)
  edit.draft.name = 'A'
  expect(isInlineDraftChanged(edit)).toBe(false)
  expect(canLeaveInlineEdit(edit, true)).toBe(false)
  const adding = createInlineEdit(addButton, columns, {}, '1')
  expect(canLeaveInlineEdit(adding)).toBe(false)
})

it('单击其他数据行时未修改则取消，有改动则阻止；同行、选择框和操作列保持编辑', () => {
  const other = { ...row, code: '2' }
  const edit = { row, adding: false }
  expect(resolveInlineRowClick({
    editing: true, editingRow: row, row: other, column: { property: 'name' }, dirty: false, edit
  })).toEqual({ action: 'cancel' })
  expect(resolveInlineRowClick({
    editing: true, editingRow: row, row: other, column: { property: 'name' }, dirty: true, edit
  })).toEqual({ action: 'busy' })
  expect(resolveInlineRowClick({
    editing: true, editingRow: row, row, column: { property: 'name' }, dirty: true, edit
  })).toEqual({ action: 'keep' })
  expect(resolveInlineRowClick({
    editing: true, editingRow: row, row: other, column: { type: 'selection' }, dirty: true, edit
  })).toEqual({ action: 'keep' })
  expect(resolveInlineRowClick({
    editing: true, editingRow: row, row: other, column: { type: 'default' }, dirty: false, edit
  })).toEqual({ action: 'keep' })
  expect(resolveInlineRowClick({
    editing: true, editingRow: row, row: other, column: { property: 'name' }, adding: true,
    edit: { row, adding: true }
  })).toEqual({ action: 'busy' })
  expect(resolveInlineRowClick({
    editing: false, row: other, column: { property: 'name' }
  })).toEqual({ action: 'continue' })
})

it('切行阻止提示在短时间内只出现一次，避免双击的两次 click 重复提示', () => {
  const notice = createInlineBusyNotice(400)
  expect(notice()).toBe(true)
  expect(notice()).toBe(false)
  expect(notice()).toBe(false)
})

it('行内新增多行可追加、删除中间行，删空后退出新增', () => {
  const edit = createInlineEdit(addButton, columns, {}, '1')
  expect(edit.entries).toHaveLength(1)
  expect(edit.row).toBe(edit.entries![0].row)
  expect(edit.draft).toBe(edit.entries![0].draft)
  expect(Object.keys(edit.row)).not.toContain('__inlineKey')
  expect(edit.row.__inlineKey).toMatch(/^__inline_/)
  const second = appendInlineAddRow(edit)
  const third = appendInlineAddRow(edit)
  expect(inlineEditRows(edit)).toEqual([edit.entries![0].row, second.row, third.row])
  expect(removeInlineAddEntry(edit, second.row)).toBe(false)
  expect(edit.entries!.map(entry => entry.row)).toEqual([edit.row, third.row])
  expect(removeInlineAddEntry(edit, edit.entries![0].row)).toBe(false)
  expect(edit.row).toBe(third.row)
  expect(removeInlineAddEntry(edit, third.row)).toBe(true)
  expect(edit.entries).toHaveLength(0)
})

it('新增行仅在可编辑字段偏离初始值时视为已填', () => {
  const cols = [
    { field: 'id', controlTypeCode: 'ControlType_String', isPrimaryKey: true },
    { field: 'name', controlTypeCode: 'ControlType_String' },
    { field: 'type', controlTypeCode: 'ControlType_Select', dataSource: 'dict', inlineDefault: 'Normal' },
    { field: 'act_status', controlTypeCode: 'ControlType_Boolean', inlineDefault: '1' }
  ]
  const add = {
    ...addButton,
    formFields: JSON.stringify(cols.map(({ field }) => ({ field })))
  }
  const empty = createInlineEdit(add, cols, {}, '1')
  expect(isInlineEntryFilled(empty.entries![0], empty.editable)).toBe(false)
  empty.entries![0].draft.name = '   '
  expect(isInlineEntryFilled(empty.entries![0], empty.editable)).toBe(false)
  empty.entries![0].draft.name = 'A'
  empty.entries![0].draft.name = ''
  expect(isInlineEntryFilled(empty.entries![0], empty.editable)).toBe(false)
  empty.entries![0].draft.name = 'A'
  expect(isInlineEntryFilled(empty.entries![0], empty.editable)).toBe(true)
  empty.entries![0].draft.name = ''
  empty.entries![0].draft.act_status = 0
  expect(isInlineEntryFilled(empty.entries![0], empty.editable)).toBe(true)

  const detail = { detailTableIndex: 0, dataMapping: [{ sourceField: 'project', targetField: 'name' }] }
  const linked = createInlineEdit(add, cols, {}, '1', detail, { project: 'P1' })
  expect(linked.editable.has('name')).toBe(false)
  expect(isInlineEntryFilled(linked.entries![0], linked.editable)).toBe(false)
})

it('多行新增使用嵌套表单模型和按行校验规则，空行不报红', () => {
  const edit = createInlineEdit(addButton, columns, {}, '1')
  const first = edit.entries![0]
  expect(inlineFormModelFor(undefined)).toBeUndefined()
  expect(inlineFormRulesFor(undefined)).toBeUndefined()
  expect(inlineFormModelFor(edit)).toEqual({ rows: { [String(first.id)]: first.draft } })
  expect(inlineFormRulesFor(edit)).toBeUndefined()
  expect(inlineCellProp(edit, first, 'name')).toBe(`rows.${first.id}.name`)
  expect(inlineCellRules(edit, first, 'name')).toEqual([])
  first.draft.name = 'A'
  expect(inlineCellRules(edit, first, 'name')).toEqual(edit.rules.name)
  const single = createInlineEdit({ ...button, inlineEdit: true }, columns, row, '1')
  expect(inlineFormModelFor(single)).toBe(single.draft)
  expect(inlineFormRulesFor(single)).toBe(single.rules)
  expect(inlineCellProp(single, findInlineEntry(single, single.row), 'name')).toBe('name')
  expect(inlineCellRules(single, findInlineEntry(single, single.row), 'name')).toBeUndefined()
})

it('多行新增按展示顺序保存已填行，空行跳过，失败时保留未成功行', async () => {
  const edit = createInlineEdit(addButton, columns, {}, '1')
  const first = edit.entries![0]
  appendInlineAddRow(edit)
  const third = appendInlineAddRow(edit)
  const execute = async () => ({ total: 1 })
  expect(await saveInlineAddEntries({
    edit, execute, isStillActive: () => true, errorText: err => String(err?.message || err)
  })).toEqual({ status: 'empty', saved: 0, skipped: 3 })

  first.draft.name = 'A'
  third.draft.name = 'C'
  const saved: string[] = []
  expect(await saveInlineAddEntries({
    edit,
    execute: async params => { saved.push(params.name); return { total: 1 } },
    isStillActive: () => true,
    errorText: err => String(err?.message || err)
  })).toEqual({ status: 'success', saved: 2, skipped: 1 })
  expect(saved).toEqual(['A', 'C'])
  expect(edit.partialSaved).toBe(true)
  expect(edit.entries!.map(entry => entry.draft.name)).toEqual([''])

  const retry = createInlineEdit(addButton, columns, {}, '1')
  retry.entries![0].draft.name = 'A'
  const failRow = appendInlineAddRow(retry)
  failRow.draft.name = 'B'
  appendInlineAddRow(retry)
  const partial = await saveInlineAddEntries({
    edit: retry,
    execute: async params => {
      if (params.name === 'B') throw new Error('重复编码')
      return { total: 1 }
    },
    isStillActive: () => true,
    errorText: err => err.message
  })
  expect(partial).toMatchObject({ status: 'partial', saved: 1, failedRow: 1, message: '重复编码' })
  expect(retry.partialSaved).toBe(true)
  expect(retry.entries!.map(entry => entry.draft.name)).toEqual(['B', ''])
  expect(filledInlineEntries(retry)).toHaveLength(1)

  const zero = createInlineEdit(addButton, columns, {}, '1')
  zero.entries![0].draft.name = 'Z'
  const zeroResult = await saveInlineAddEntries({
    edit: zero,
    execute: async () => ({ total: 0 }),
    checkZeroTotal: true,
    isStillActive: () => true,
    errorText: err => err.message
  })
  expect(zeroResult).toMatchObject({ status: 'error', saved: 0, failedRow: 1, message: '未新增数据，请检查新增配置' })
  expect(zero.entries).toHaveLength(1)
  expect(zero.partialSaved).toBe(false)
})

it('多行新增点击任一新增行都保持当前编辑', () => {
  const edit = createInlineEdit(addButton, columns, {}, '1')
  const second = appendInlineAddRow(edit)
  expect(findInlineEntry(edit, second.row)?.row).toBe(second.row)
  expect(resolveInlineRowClick({
    editing: true,
    editingRow: findInlineEntry(edit, second.row)?.row ?? edit.row,
    row: second.row,
    column: { property: 'name' },
    adding: true,
    edit
  })).toEqual({ action: 'keep' })
  expect(resolveInlineRowClick({
    editing: true,
    editingRow: findInlineEntry(edit, row)?.row ?? edit.row,
    row,
    column: { property: 'name' },
    adding: true,
    edit
  })).toEqual({ action: 'busy' })
})
