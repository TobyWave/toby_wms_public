import { createSSRApp, defineComponent, h } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { expect, it, vi } from 'vitest'
import HelpHistory from './HelpHistory.vue'
import type { HelpDoc } from './helpTypes'

vi.mock('./historyApi', () => ({
  loadHelpHistory: vi.fn(),
  loadHelpSnapshot: vi.fn(),
  restoreHelpVersion: vi.fn()
}))

const current: HelpDoc = { intro: '当前', steps: '', cautions: '', auto: true }

async function render(disabled: boolean, locale = 'zh-CN') {
  const app = createSSRApp({
    render: () => h(HelpHistory, { menuId: '11', locale, version: 3, current, disabled })
  })
  app.component('ElButton', defineComponent({
    inheritAttrs: false,
    setup(_, { attrs, slots }) {
      return () => h('button', {
        class: attrs.class,
        disabled: attrs.disabled ? '' : undefined
      }, slots.default?.())
    }
  }))
  app.component('ElDialog', defineComponent({
    setup: (_, { slots }) => () => h('div', [slots.default?.(), slots.footer?.()])
  }))
  for (const name of ['ElEmpty', 'ElImage', 'ElCollapse', 'ElCollapseItem']) {
    app.component(name, { render: () => null })
  }
  app.directive('loading', {})
  return renderToString(app)
}

it('入口按钮按语言显示，禁用时不可点', async () => {
  const enabled = await render(false)
  expect(enabled).toContain('历史版本')
  expect(enabled).toMatch(/<button class="wms-btn wms-btn--outline"[^>]*>历史版本<\/button>/)
  const locked = await render(true, 'en-US')
  expect(locked).toContain('History')
  expect(locked).toMatch(/<button class="wms-btn wms-btn--outline" disabled/)
})
