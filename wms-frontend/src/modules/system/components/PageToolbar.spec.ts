import { createSSRApp, defineComponent, h } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { expect, it } from 'vitest'
import PageToolbar from './PageToolbar.vue'
import type { ButtonConfig } from '../types/menuConfig'

const button = (partial: Partial<ButtonConfig> & Pick<ButtonConfig, 'buttonCode' | 'buttonName' | 'typeCode'>): ButtonConfig => ({
  icon: 'Operation', sortNumber: 0, ...partial
})

it('工具栏按添加、修改、业务、危险分组，危险操作单独靠右', async () => {
  const app = createSSRApp({
    render: () => h(PageToolbar, {
      buttons: [
        button({ buttonCode: 'adjustQty', buttonName: '调整数量', typeCode: 'ButtonType_OperationButton' }),
        button({ buttonCode: 'add', buttonName: '添加', typeCode: 'ButtonType_AddButton' }),
        button({ buttonCode: 'delete', buttonName: '删除', typeCode: 'ButtonType_DeleteButton' }),
        button({ buttonCode: 'edit', buttonName: '修改', typeCode: 'ButtonType_EditButton' }),
        button({ buttonCode: 'approve', buttonName: '审核单据', typeCode: 'ButtonType_OperationButton' })
      ],
      label: btn => btn.buttonName || btn.buttonCode
    })
  })
  app.component('ElButton', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      return () => h('button', {
        class: attrs.class,
        disabled: attrs.disabled,
        'data-icon': attrs.icon
      }, slots.default?.())
    }
  }))
  const html = await renderToString(app)
  const text = html.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim()
  expect(text).toBe('添加 修改 调整数量 审核单据 删除')
  expect(html).toContain('page-toolbar__split')
  expect(html).toContain('page-toolbar__danger')
  expect(html).toContain('wms-btn--solid')
  expect(html).toContain('wms-btn--outline')
  expect(html).toContain('wms-btn--business')
  expect(html).toContain('wms-btn--danger')
  expect(html).toContain('data-icon="Histogram"')
  expect(html).toContain('data-icon="Stamp"')
})

it('传入 buttonDisabled 时按按钮分别禁用，未传时沿用 disabled', async () => {
  const disabled: Record<string, unknown> = {}
  const app = createSSRApp({
    render: () => h(PageToolbar, {
      buttons: [
        button({ buttonCode: 'add', buttonName: '添加', typeCode: 'ButtonType_AddButton', inlineEdit: true }),
        button({ buttonCode: 'edit', buttonName: '修改', typeCode: 'ButtonType_EditButton' })
      ],
      label: btn => btn.buttonName || btn.buttonCode,
      disabled: true,
      buttonDisabled: btn => btn.buttonCode !== 'add'
    })
  })
  app.component('ElButton', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      disabled[String(slots.default?.()?.[0]?.children || '')] = attrs.disabled
      return () => h('button', { disabled: attrs.disabled }, slots.default?.())
    }
  }))
  await renderToString(app)
  expect(disabled['添加']).toBe(false)
  expect(disabled['修改']).toBe(true)
})
