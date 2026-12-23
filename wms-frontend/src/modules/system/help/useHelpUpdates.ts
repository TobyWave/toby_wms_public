import { onScopeDispose, ref, watch, type Ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/store/modules/user'
import { inlineFailure } from '@/utils/requestError'
import { helpLanguage } from './helpText'
import {
  HELP_READ_PREFIX,
  HELP_UPDATES_EVENT,
  HELP_UPDATES_INTERVAL_MS,
  collectMenuIds,
  helpReadStorage,
  loadHelpUpdates,
  markHelpRead,
  unreadHelpMenus,
  type HelpUpdate,
} from './updates'

export { HELP_UPDATES_INTERVAL_MS }

export function useHelpUpdates() {
  const user = useUserStore()
  const { locale } = useI18n()
  const unread: Ref<Set<string>> = ref(new Set())

  let seq = 0
  let inflight: Promise<void> | null = null
  let inflightKey = ''
  let updates: HelpUpdate[] = []
  let timer: ReturnType<typeof setInterval> | undefined
  let disposed = false

  function identity() {
    return {
      token: String(user.token || ''),
      username: String(user.username || ''),
      locale: helpLanguage(String(locale.value || 'zh-CN')),
    }
  }

  function sessionKey(id = identity()) {
    return id.token + '\0' + id.username + '\0' + id.locale + '\0' + [...allowedIds()].sort().join(',')
  }

  function allowedIds() {
    return collectMenuIds(user.menusList || [])
  }

  function recompute() {
    const { username } = identity()
    unread.value = username ? unreadHelpMenus(updates, username, helpReadStorage(), allowedIds()) : new Set()
  }

  function clearSession() {
    seq++
    inflight = null
    inflightKey = ''
    updates = []
    unread.value = new Set()
  }

  async function refresh() {
    if (disposed) return
    const id = identity()
    if (!id.token || !id.username) {
      clearSession()
      return
    }
    const key = sessionKey(id)
    if (inflight && inflightKey === key) return inflight
    const current = ++seq
    inflightKey = key
    const run = (async () => {
      try {
        const list = await loadHelpUpdates(id.locale)
        if (disposed || current !== seq) return
        const now = identity()
        if (now.token !== id.token || now.username !== id.username || now.locale !== id.locale) return
        updates = Array.isArray(list) ? list : []
        recompute()
      } catch (error) {
        if (error instanceof Error) inlineFailure(error)
      } finally {
        if (current === seq) {
          inflight = null
          inflightKey = ''
        }
      }
    })()
    inflight = run
    return run
  }

  function markRead(menuId: string, docLocale: string, version: number) {
    const { username } = identity()
    if (!username) return
    markHelpRead(username, docLocale, String(menuId), version, helpReadStorage())
    recompute()
  }

  function onStorage(event: Event) {
    const key = (event as StorageEvent).key
    if (key && !key.startsWith(HELP_READ_PREFIX)) return
    recompute()
  }

  function onVisible() {
    if (typeof document !== 'undefined' && document.hidden) return
    void refresh()
  }

  function onHelpChanged() {
    void refresh()
  }

  function startTimer() {
    if (timer) return
    timer = setInterval(() => {
      if (typeof document !== 'undefined' && document.hidden) return
      void refresh()
    }, HELP_UPDATES_INTERVAL_MS)
  }

  function stopTimer() {
    if (timer) clearInterval(timer)
    timer = undefined
  }

  function bind() {
    if (typeof window === 'undefined') return
    window.addEventListener('storage', onStorage)
    window.addEventListener(HELP_UPDATES_EVENT, onHelpChanged)
    document.addEventListener('visibilitychange', onVisible)
  }

  function unbind() {
    if (typeof window === 'undefined') return
    window.removeEventListener('storage', onStorage)
    window.removeEventListener(HELP_UPDATES_EVENT, onHelpChanged)
    document.removeEventListener('visibilitychange', onVisible)
    stopTimer()
  }

  bind()

  watch(
    () => [user.token, user.username, helpLanguage(String(locale.value || 'zh-CN')), user.menusList] as const,
    (next, prev) => {
      if (disposed) return
      const [token, username, lang] = next
      if (!token || !username) {
        clearSession()
        stopTimer()
        return
      }
      startTimer()
      const sessionChanged = !prev || prev[2] !== lang || prev[0] !== token || prev[1] !== username
      if (sessionChanged) {
        updates = []
        unread.value = new Set()
      } else {
        recompute()
      }
      void refresh()
    },
    { immediate: true },
  )

  onScopeDispose(() => {
    disposed = true
    clearSession()
    unbind()
  })

  return { unread, refresh, markRead }
}
