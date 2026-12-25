import { createSSRApp, defineComponent, h } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { expect, it, vi } from 'vitest'
import PageDataTable from './PageDataTable.vue'

vi.mock('vue-i18n', () => ({ useI18n: () => ({ t: (key: string) => key }) }))
vi.mock('@/locales/systemText', () => ({ sysText: (text: string) => text }))

it('树形表格保留行标识、选择和双击事件，渲染字典及自定义单元格', async () => {
  const row = { code: 'A', status: 1, file: 'a.pdf', active: true, inactive: '0', checked: 1, color: '#BDF9A1' }
  const selection = vi.fn()
  const doubleClick = vi.fn()
  const app = createSSRApp({
    render: () => h(PageDataTable, {
      rows: [row], columns: [
        { field: 'status', controlTypeCode: 'ControlType_Select', dataSource: 'state' },
        { field: 'active', controlTypeCode: 'ControlType_Boolean', useEnabledLabels: true },
        { field: 'inactive', controlTypeCode: 'ControlType_Boolean', useEnabledLabels: true },
        { field: 'checked', controlTypeCode: 'ControlType_Boolean' },
        { field: 'color', controlTypeCode: 'ControlType_Color' },
        { field: 'file', isSortable: false, controlTypeCode: 'ControlType_FileUpload' }
      ],
      buttons: [], checkbox: true, selectable: () => true, edit: null, saving: false,
      columnLabel: col => col.field, buttonLabel: btn => btn.buttonCode, options: () => [],
      dictionaryLabel: () => '已完成', rowKey: 'code',
      onSelectionChange: selection, onRowDblclick: doubleClick
    }, { value: ({ col, row }: any) => h('a', row[col.field]) })
  })
  app.directive('loading', {})
  app.component('ElTag', defineComponent({
    setup: (_, { slots }) => () => h('strong', slots.default?.())
  }))
  app.component('ElTable', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots, emit }) {
      expect(attrs.rowKey).toBe('code')
      expect(attrs.data).toEqual([row])
      emit('selection-change', [row])
      emit('row-dblclick', row)
      return () => h('div', slots.default?.())
    }
  }))
  app.component('ElTableColumn', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      if (attrs.prop === 'status') expect(attrs.sortable).toBe('custom')
      if (attrs.prop === 'file') expect(attrs.sortable).toBe(false)
      return () => h('span', slots.default?.({ row }))
    }
  }))
  for (const name of ['ElButton', 'ElIcon']) app.component(name, { render: () => null })
  const html = await renderToString(app)
  expect(selection).toHaveBeenCalledWith([row])
  expect(doubleClick).toHaveBeenCalledWith(row)
  expect(html).toContain('已完成')
  expect(html).toContain('common.enabled')
  expect(html).toContain('common.disabled')
  expect(html).toContain('common.yes')
  expect(html).toContain('#BDF9A1')
  expect(html).toContain('background-color:#BDF9A1')
  expect(html).toContain('a.pdf')
})

it('行内编辑时其他行保持溢出省略，操作列隐藏行内编辑并保留删除', async () => {
  const editing = { code: 'A', endnode: '很长的结束设备名称需要省略' }
  const other = { code: 'B', endnode: '另一行结束设备同样很长需要省略' }
  const overflow: Record<string, unknown> = {}
  const rowClass: string[] = []
  const app = createSSRApp({
    render: () => h(PageDataTable, {
      rows: [editing, other],
      columns: [{ field: 'endnode', controlTypeCode: 'ControlType_String' }],
      buttons: [
        { buttonCode: 'edit', buttonName: '编辑', icon: '', sortNumber: 1, typeCode: 'ButtonType_EditButton', inlineEdit: true },
        { buttonCode: 'delete', buttonName: '删除', icon: '', sortNumber: 2, typeCode: 'ButtonType_DeleteButton' }
      ],
      checkbox: true, selectable: () => true, saving: false,
      edit: { row: editing, draft: { endnode: editing.endnode }, editable: new Set(['endnode']), remarks: {} } as any,
      columnLabel: col => col.field, buttonLabel: btn => btn.buttonName || btn.buttonCode, options: () => []
    })
  })
  app.directive('loading', {})
  app.component('ElTable', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      const classify = (attrs.rowClassName || attrs['row-class-name']) as ((scope: { row: typeof editing }) => string) | undefined
      rowClass.push(classify?.({ row: editing }) || '', classify?.({ row: other }) || '')
      return () => h('div', slots.default?.())
    }
  }))
  app.component('ElTableColumn', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      if (attrs.prop === 'endnode') overflow.endnode = attrs.showOverflowTooltip ?? attrs['show-overflow-tooltip']
      return () => h('span', [
        slots.default?.({ row: editing }),
        slots.default?.({ row: other })
      ])
    }
  }))
  const buttonSize: unknown[] = []
  app.component('ElButton', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      buttonSize.push(attrs.size)
      return () => h('button', slots.default?.())
    }
  }))
  app.component('ElIcon', { render: () => null })
  app.component('InlineEditCell', { render: () => h('input') })
  const html = await renderToString(app)
  expect(overflow.endnode).toBe(true)
  expect(rowClass).toEqual(['inline-editing-row', ''])
  expect(html).toContain('删除')
  expect(html).not.toContain('编辑')
  expect(html).toContain('common.save')
  expect(html).toContain('common.cancel')
  expect(buttonSize.filter(Boolean)).toEqual(['small', 'small', 'small'])
})

it('多行新增时各行进入编辑态，传递行级校验并显示移除', async () => {
  const first = { name: '' }
  const second = { name: '' }
  const other = { name: 'B' }
  const rowClass: string[] = []
  const cellProps: Record<string, unknown>[] = []
  const app = createSSRApp({
    render: () => h(PageDataTable, {
      rows: [first, second, other],
      columns: [{ field: 'name', controlTypeCode: 'ControlType_String' }],
      buttons: [], checkbox: false, selectable: () => true, saving: false,
      edit: {
        adding: true,
        row: first,
        draft: { name: '' },
        editable: new Set(['name']),
        remarks: {},
        rules: { name: [{ required: true }] },
        entries: [
          { id: 1, row: first, draft: { name: '' }, original: { name: '' }, initial: { name: '""' } },
          { id: 2, row: second, draft: { name: 'A' }, original: { name: '' }, initial: { name: '""' } }
        ]
      } as any,
      columnLabel: col => col.field, buttonLabel: btn => btn.buttonName || btn.buttonCode, options: () => []
    })
  })
  app.directive('loading', {})
  app.component('ElTable', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      const classify = (attrs.rowClassName || attrs['row-class-name']) as ((scope: { row: typeof first }) => string) | undefined
      rowClass.push(classify?.({ row: first }) || '', classify?.({ row: second }) || '', classify?.({ row: other }) || '')
      return () => h('div', slots.default?.())
    }
  }))
  app.component('ElTableColumn', defineComponent({
    inheritAttrs: false,
    setup(_, { slots }) {
      return () => h('span', [slots.default?.({ row: first }), slots.default?.({ row: second }), slots.default?.({ row: other })])
    }
  }))
  app.component('ElButton', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      return () => h('button', { 'data-icon': attrs.icon }, slots.default?.())
    }
  }))
  app.component('ElIcon', { render: () => null })
  app.component('ElFormItem', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      cellProps.push({ prop: attrs.prop, rules: attrs.rules })
      return () => h('div', slots.default?.())
    }
  }))
  for (const name of ['ElInput', 'ElInputNumber', 'ElSwitch', 'ElDatePicker', 'ElSelect', 'ElOption']) {
    app.component(name, { render: () => null })
  }
  const html = await renderToString(app)
  expect(rowClass).toEqual(['inline-editing-row', 'inline-editing-row', ''])
  expect(cellProps).toEqual([
    { prop: 'rows.1.name', rules: [] },
    { prop: 'rows.2.name', rules: [{ required: true }] }
  ])
  expect(html).toContain('移除')
  expect(html).not.toContain('common.save')
})

it('密度、列宽和左侧固定列透传到表格，复制入口不影响既有渲染', async () => {
  const row = { code: 'A001', qty: 2 }
  const captured: Record<string, unknown> = {}
  const app = createSSRApp({
    render: () => h(PageDataTable, {
      rows: [row],
      columns: [
        { field: 'code', controlTypeCode: 'ControlType_TextBox' },
        { field: 'qty', controlTypeCode: 'ControlType_Number' }
      ],
      buttons: [], checkbox: false, selectable: () => true, edit: null, saving: false,
      columnLabel: col => col.field, buttonLabel: btn => btn.buttonCode, options: () => [],
      density: 'compact', columnWidths: { code: 160 }, fixedLeftFields: ['code']
    })
  })
  app.directive('loading', {})
  app.component('ElTable', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      captured.class = attrs.class
      captured.size = attrs.size
      captured.data = attrs.data
      return () => h('div', slots.default?.())
    }
  }))
  app.component('ElTableColumn', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      if (attrs.prop === 'code') {
        captured.codeWidth = attrs.width
        captured.codeFixed = attrs.fixed
      }
      return () => h('span', slots.default?.({ row }))
    }
  }))
  for (const name of ['ElButton', 'ElIcon', 'ElTag']) app.component(name, { render: () => null })
  const html = await renderToString(app)
  expect(captured.class).toBe('table-density--compact')
  expect(captured.size).toBe('small')
  expect(captured.codeWidth).toBe(160)
  expect(captured.codeFixed).toBe('left')
  expect(html).toContain('A001')
})
