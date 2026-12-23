import { computed, inject, provide, shallowReactive, shallowRef, watch, type InjectionKey, type Ref } from 'vue'
import request from '@/utils/request'

interface Option { code: string; name: string }
interface Preview { ticket: string; expiresAt: string | number; lines: string[] }
export interface ActionTarget {
  options: Option[]
  selection: string
  preview(code: string): Promise<{ lines: string[]; expiresAt: number; confirm(): Promise<void> }>
}
interface ActionPage {
  selection(): string
  refresh(): Promise<void>
}

const pagesKey: InjectionKey<Map<string, ActionPage>> = Symbol('actionPages')

export function registerActionPage(menuId: () => string | undefined, page: ActionPage) {
  const pages = inject(pagesKey, null)
  provide(pagesKey, new Map())
  if (!pages) return
  watch(menuId, (id, _, cleanup) => {
    if (!id) return
    pages.set(id, page)
    cleanup(() => { if (pages.get(id) === page) pages.delete(id) })
  }, { immediate: true })
}

export function useActions(active: Ref<string>, panel: Ref<unknown>) {
  const pages = shallowReactive(new Map<string, ActionPage>())
  provide(pagesKey, pages)
  const options = shallowRef<Option[]>([])
  const current = computed(() => panel.value ? pages.get(active.value) : undefined)
  watch(current, async (page, _, cleanup) => {
    options.value = []
    if (!page) return
    let stale = false
    cleanup(() => { stale = true })
    try {
      const result = await request.get<Option[], Option[]>('/agent/actions/options', { params: { menuId: active.value } })
      if (!stale) options.value = result
    } catch {
      // 请求失败时保留问答和筛选，不开放写操作。
    }
  })
  return computed(() => {
    const page = current.value
    if (!page || !options.value.length) return
    return actionTarget(active.value, page, options.value, () => current.value === page)
  })
}

export function actionTarget(menuId: string, page: ActionPage, options: Option[], active: () => boolean): ActionTarget {
  const selection = page.selection()
  function check() {
    if (!active() || !selection || selection !== page.selection()) throw new Error('选中记录或页面已变化，请重新预览')
  }
  return {
    options, selection,
    async preview(code) {
      check()
      if (!options.some(item => item.code === code)) throw new Error('未授权的操作')
      const result = await request.post<Preview, Preview>('/agent/actions/preview', { menuId, code, id: selection })
      check()
      let used = false
      const expiresAt = Number(result.expiresAt)
      return {
        lines: result.lines, expiresAt,
        async confirm() {
          check()
          if (used || !result.ticket || !(Date.now() < expiresAt)) throw new Error('预览失效，请重新核对')
          used = true
          await request.post('/agent/actions/confirm', { ticket: result.ticket })
          if (active() && page.selection() === selection) await page.refresh()
        }
      }
    }
  }
}
