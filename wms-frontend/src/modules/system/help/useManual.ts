import { onScopeDispose, ref, type Ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { SearchMenu } from '@/layout/navTree'
import type { useUserStore } from '@/store/modules/user'
import { helpText } from './helpText'
import { loadHelp } from './helpApi'
import { helpSections } from './sections'
import type { HelpDoc, HelpSection } from './helpTypes'
import { printManual } from './printManual'

type Chapter = { title: string; doc: HelpDoc; sections: HelpSection[] }

export function useManual(menus: Ref<SearchMenu[]>, lang: Ref<string>, user: ReturnType<typeof useUserStore>) {
  const printing = ref(false)
  const progress = ref('')
  let version = 0
  function cancelPrint() {
    version++
    printing.value = false
    progress.value = ''
  }
  onScopeDispose(cancelPrint)

  async function generate(one?: Chapter) {
    if (printing.value) return
    const current = ++version
    const token = user.token
    const locale = lang.value
    const labels = helpText(locale)
    const valid = () => version === current && token === user.token && locale === lang.value
    printing.value = true
    try {
      const chapters: Chapter[] = one ? [one] : []
      const list = one ? [] : menus.value
      let size = 0
      for (const [index, item] of list.entries()) {
        if (!valid()) return
        progress.value = (index + 1) + ' / ' + list.length
        const doc = await loadHelp(item.id, locale)
        if (!valid()) return
        size += doc.images?.reduce((sum, image) => sum + image.dataUrl.length, 0) ?? 0
        if (size > 48 * 1024 * 1024) {
          ElMessage.warning(labels.large)
          return
        }
        const sections = doc.auto && item.pageType
          ? helpSections(await user.getMenuConfig(item.id), user.hasButtonPermission, locale) : []
        if (sections.length || doc.intro || doc.steps || doc.cautions || doc.faq?.length || doc.images?.length) {
          chapters.push({ title: item.moduleName + ' / ' + item.name, doc, sections })
        }
      }
      if (!valid()) return
      if (!chapters.length) {
        ElMessage.info(labels.empty)
        return
      }
      await printManual(chapters, locale, valid)
    } catch {
      if (valid()) ElMessage.error(labels.failed)
    } finally {
      if (version === current) cancelPrint()
    }
  }
  return { printing, progress, cancelPrint, printAll: () => generate(),
    printOne: (title: string, doc: HelpDoc, sections: HelpSection[]) => generate({ title, doc, sections }) }
}
