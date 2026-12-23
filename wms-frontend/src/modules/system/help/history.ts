import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { HelpDoc } from './helpTypes'
import { loadHelpHistory, loadHelpSnapshot, restoreHelpVersion, type HelpHistoryEntry } from './historyApi'
import { historyText } from './historyText'

export interface HelpHistoryScope {
  menuId: string
  locale: string
  version: number
  current: HelpDoc
  disabled: boolean
  onRestored?: () => void
}

export function createHelpHistory(initial: HelpHistoryScope) {
  const scope: HelpHistoryScope = { ...initial }
  const visible = ref(false)
  const entries = ref<HelpHistoryEntry[]>([])
  const selected = ref<HelpHistoryEntry>()
  const snapshot = ref<HelpDoc>()
  const loading = ref(false)
  const snapLoading = ref(false)
  const restoring = ref(false)
  const failed = ref(false)
  const snapFailed = ref(false)
  const locked = ref(initial.disabled || !initial.menuId)
  const currentVersion = ref(initial.version)
  let token = 0

  function allowed() {
    return !locked.value && Boolean(scope.menuId)
  }

  function resetView() {
    entries.value = []
    selected.value = undefined
    snapshot.value = undefined
    failed.value = false
    snapFailed.value = false
    loading.value = false
    snapLoading.value = false
    restoring.value = false
  }

  function bind(next: HelpHistoryScope) {
    const pageChanged = next.menuId !== scope.menuId || next.locale !== scope.locale
    const nextLocked = next.disabled || !next.menuId
    Object.assign(scope, next)
    locked.value = nextLocked
    currentVersion.value = next.version
    if (nextLocked) {
      token++
      visible.value = false
      resetView()
      return
    }
    if (pageChanged) {
      token++
      resetView()
    }
  }

  async function open() {
    if (!allowed()) return
    visible.value = true
    const current = ++token
    resetView()
    loading.value = true
    try {
      const list = await loadHelpHistory(scope.menuId, scope.locale)
      if (current !== token) return
      entries.value = Array.isArray(list) ? list : []
    } catch {
      if (current === token) failed.value = true
    } finally {
      if (current === token) loading.value = false
    }
  }

  function close() {
    token++
    visible.value = false
    resetView()
  }

  async function select(version: number) {
    if (!allowed() || !visible.value) return
    const item = entries.value.find(row => row.version === version)
    if (!item) return
    selected.value = item
    snapshot.value = undefined
    snapFailed.value = false
    const current = token
    const menuId = scope.menuId
    const locale = scope.locale
    snapLoading.value = true
    try {
      const doc = await loadHelpSnapshot(menuId, locale, version)
      if (current !== token || selected.value?.version !== version) return
      if (scope.menuId !== menuId || scope.locale !== locale) return
      snapshot.value = doc
    } catch {
      if (current === token && selected.value?.version === version) snapFailed.value = true
    } finally {
      if (current === token && selected.value?.version === version) snapLoading.value = false
    }
  }

  async function restore() {
    if (!allowed() || !visible.value || restoring.value) return
    const target = selected.value
    if (!target || !snapshot.value || target.version === currentVersion.value) return
    const copy = historyText(scope.locale)
    try {
      await ElMessageBox.confirm(copy.confirm, copy.restore, {
        type: 'warning',
        confirmButtonText: copy.restore,
        cancelButtonText: copy.cancel
      })
    } catch {
      return
    }
    if (!allowed() || selected.value?.version !== target.version) return
    const current = token
    const menuId = scope.menuId
    const locale = scope.locale
    const version = currentVersion.value
    restoring.value = true
    try {
      await restoreHelpVersion(menuId, locale, version, target.version)
      if (current !== token || scope.menuId !== menuId || scope.locale !== locale) return
      ElMessage.success(copy.restored)
      visible.value = false
      resetView()
      scope.onRestored?.()
    } catch {
      // 请求拦截器展示错误，保留当前对照便于重试。
    } finally {
      if (current === token) restoring.value = false
    }
  }

  const canRestore = computed(() =>
    allowed() &&
    Boolean(selected.value) &&
    Boolean(snapshot.value) &&
    selected.value?.version !== currentVersion.value &&
    !restoring.value
  )

  return {
    visible,
    entries,
    selected,
    snapshot,
    loading,
    snapLoading,
    restoring,
    failed,
    snapFailed,
    canRestore,
    open,
    close,
    select,
    restore,
    bind
  }
}
