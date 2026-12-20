import { computed, ref, type Ref } from 'vue'
import type { Menu, MenuConfig } from '../types/menuConfig'
import { tabMenus } from './pageLayout'

export function usePageLayout(
  menuConfig: Ref<(MenuConfig & Pick<Menu, 'pageType'>) | null>,
  getMenus: () => Menu[],
  getMenuId: () => string | undefined,
  hasDetails: () => boolean
) {
  const isTreePage = computed(() => ['tree_table','tree_flow'].includes(menuConfig.value?.pageType || ''))
  const isGrid = computed(() => menuConfig.value?.pageType === 'tree_grid')
  const isEditor = computed(() => ['form', 'document'].includes(menuConfig.value?.pageType || ''))
  const horizontal = computed(() => menuConfig.value?.pageType === 'master_detail'
    && menuConfig.value.layout?.direction === 'horizontal' && hasDetails())
  const splitRatio = ref(45)
  function startSplit(event: PointerEvent) {
    (event.currentTarget as HTMLElement).setPointerCapture(event.pointerId)
  }
  function moveSplit(event: PointerEvent) {
    const bar = event.currentTarget as HTMLElement
    if (!bar.hasPointerCapture(event.pointerId)) return
    const rect = bar.parentElement!.getBoundingClientRect()
    splitRatio.value = Math.max(20, Math.min(80, 100 * (event.clientX - rect.left) / rect.width))
  }
  const childMenus = computed<Menu[]>(() => {
    const available = tabMenus(getMenus() || [])
    return (menuConfig.value?.layout?.tabCodes || []).map((code: string) =>
      available.find(menu => menu.menuCode === code && String(menu.id) !== getMenuId())).filter((menu): menu is Menu => !!menu)
  })

  return { isTreePage, isGrid, isEditor, horizontal, splitRatio, startSplit, moveSplit, childMenus }
}
