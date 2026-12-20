import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export const THEME_KEY = 'wms.theme'
export const THEME_IDS = ['A', 'B', 'C'] as const
export type ThemeId = typeof THEME_IDS[number]

export const THEME_OPTIONS: { id: ThemeId; name: string; hint: string }[] = [
  { id: 'A', name: '沧澜素岸', hint: '深蓝青顶栏，白色侧栏' },
  { id: 'B', name: '极光轻羽', hint: '全浅蓝色分区' },
  { id: 'C', name: '翠微天际', hint: '翠绿顶栏，浅色侧栏' }
]

const LEGACY_THEME_IDS: Record<string, ThemeId> = { F: 'A', D: 'C' }

export function isThemeId(value: unknown): value is ThemeId {
  return value === 'A' || value === 'B' || value === 'C'
}

function resolveThemeId(value: unknown): ThemeId | null {
  if (isThemeId(value)) return value
  return typeof value === 'string' ? LEGACY_THEME_IDS[value] || null : null
}

export function readStoredTheme(username = ''): ThemeId {
  try {
    const saved = localStorage.getItem(username ? THEME_KEY + ':' + username : THEME_KEY)
    const id = resolveThemeId(saved)
    if (id) return id
  } catch { /* 本地存储不可用时使用默认主题 */ }
  return 'A'
}

export function applyTheme(id: ThemeId) {
  if (typeof document === 'undefined') return
  document.documentElement.dataset.theme = id
}

export const useThemeStore = defineStore('theme', () => {
  const theme = ref<ThemeId>(readStoredTheme())
  applyTheme(theme.value)
  const current = computed(() => THEME_OPTIONS.find(item => item.id === theme.value) || THEME_OPTIONS[0])

  let account = ''
  function loadFor(username: string) {
    account = username
    theme.value = readStoredTheme(username)
    applyTheme(theme.value)
  }

  function setTheme(id: ThemeId) {
    if (!isThemeId(id)) return
    theme.value = id
    applyTheme(id)
    try { localStorage.setItem(account ? THEME_KEY + ':' + account : THEME_KEY, id) } catch { /* 仅本次会话生效 */ }
  }

  return { theme, current, loadFor, setTheme }
})
