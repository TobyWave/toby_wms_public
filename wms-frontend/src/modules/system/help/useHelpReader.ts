import { ref } from 'vue'
import type { SearchMenu } from '@/layout/navTree'
import type { MenuConfig } from '../types/menuConfig'
import type { HelpDoc, HelpSection } from './helpTypes'
import { helpSections } from './sections'
import { loadHelp } from './helpApi'

export function useHelpReader(user: {
  getMenuConfig: (id: string) => Promise<MenuConfig>
  hasButtonPermission: (id: string) => boolean
}) {
  const selected = ref<SearchMenu>()
  const doc = ref<HelpDoc>()
  const sections = ref<HelpSection[]>([])
  const loading = ref(false)
  const failed = ref(false)
  let version = 0

  function reset() {
    version++
    selected.value = undefined
    doc.value = undefined
    sections.value = []
    failed.value = false
    loading.value = false
  }

  async function read(item: SearchMenu, locale = 'zh-CN') {
    reset()
    const current = version
    selected.value = item
    loading.value = true
    try {
      const result = await loadHelp(item.id, locale)
      if (current !== version) return
      doc.value = result
      if (result.auto && item.pageType) {
        const config = await user.getMenuConfig(item.id)
        if (current === version) sections.value = helpSections(config, user.hasButtonPermission, locale)
      }
    } catch {
      if (current === version) failed.value = true
    } finally {
      if (current === version) loading.value = false
    }
  }

  return { selected, doc, sections, loading, failed, read, reset }
}
