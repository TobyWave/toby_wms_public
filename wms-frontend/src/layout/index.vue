<template>
  <el-container class="layout-container" :class="{ 'is-collapsed': isCollapse }">
    <Watermark />
    <header class="topbar">
      <button type="button" class="brand" :class="{ light: logoSrc && logoLight, collapsed: isCollapse }" @click="goHome">
        <img v-if="logoSrc"
             :src="logoSrc" @error="logoSrc = logoSrc === DEFAULT_LOGO ? '' : DEFAULT_LOGO"
             class="logo-image"
             alt="系统Logo" />
        <span v-else>{{ systemName }}</span>
      </button>
      <ModuleNav ref="moduleNav" :menus="topMenus" :active-id="activeModuleId" @select="browseModule" />
      <div class="tools" role="group" :aria-label="t('workbench.tools')">
        <button type="button" class="tool-btn" :title="t('workbench.searchMenu') + ' (Ctrl + K)'" :aria-label="t('workbench.searchMenu')" @click="menuSearch?.show()">
          <el-icon :size="18"><Search /></el-icon>
        </button>
        <button v-if="agentEnabled && features.copilot" type="button" class="tool-btn" title="业务副驾驶" aria-label="业务副驾驶"
          @click="panel ? panel = null : openAssistant('')"><el-icon :size="18"><ChatDotRound /></el-icon></button>
        <i class="rule" />
        <button type="button" class="tool-btn" :title="t('workbench.exports')" :aria-label="t('workbench.exports')" @click="showExports = true">
          <el-badge :value="exportCount" :hidden="!exportCount" :max="99" color="#007c91">
            <el-icon :size="20" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none">
                <rect x="7" y="2" width="16" height="20" rx="2" fill="#107c41" />
                <path d="M15 3v18M8 7h14M8 12h14M8 17h14" stroke="white" stroke-opacity=".65" />
                <rect x="1" y="5" width="13" height="14" rx="1.5" fill="#185c37" />
                <path d="M5 8.5l5 7m0-7-5 7" stroke="white" stroke-width="2" />
              </svg>
            </el-icon>
          </el-badge>
        </button>
        <ExportTasks v-model="showExports" track @count="exportCount = $event" />
        <button type="button" class="tool-btn" data-help-center :title="helpLabels.center" :aria-label="helpLabels.center" @click="helpCenter?.open()">
          <el-badge :value="unread.size" :hidden="!unread.size" :max="99">
            <el-icon :size="19"><QuestionFilled /></el-icon>
          </el-badge>
        </button>
        <NotificationCenter ref="noticeCenter" />
        <i class="rule" />
        <LanguageSwitcher compact />
        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <el-avatar :size="28" :src="avatarSrc"><el-icon><User /></el-icon></el-avatar>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile"><el-icon><User /></el-icon>{{ t('workbench.profile') }}</el-dropdown-item>
              <el-dropdown-item command="password"><el-icon><Lock /></el-icon>{{ t('password.changePassword') }}</el-dropdown-item>
              <el-dropdown-item divided disabled>{{ t('workbench.theme') }}</el-dropdown-item>
              <el-dropdown-item
                v-for="item in THEME_OPTIONS"
                :key="item.id"
                :command="'theme:' + item.id"
                :class="{ 'is-active-theme': themeStore.theme === item.id }"
              >
                {{ t('workbench.theme' + item.id) }}
              </el-dropdown-item>
              <el-dropdown-item divided command="logout"><el-icon><SwitchButton /></el-icon>{{ t('workbench.logout') }}</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <el-container class="body">
      <SideNav
        :module="activeModule"
        :items="sideItems"
        :active-id="activeMenu"
        :collapsed="isCollapse"
        :exploring="exploring"
        @home="goHome"
        @leaf="handleMenuClick"
        @map="menuMap?.show()"
        @locate="locateCurrent"
        @toggle="toggleCollapse"
      />
      <el-main class="main-content">
        <MainView ref="mainViewRef" :open-help="() => helpCenter?.open(activeMenu)" :open-export-tasks="() => showExports = true" @active="activate" />
      </el-main>
      <CopilotPanel v-if="agentEnabled && panel" :actions="actions" :target="queryTargets.get(activeMenu)" :key="panel.id" :page="searchItems.find(item => item.id === activeMenu)?.name || '工作台'"
        :initial="panel.question" :summary="panel.summary" @close="panel = null" />
    </el-container>
    <MenuSearch ref="menuSearch" :copilot="features.copilot" @ask="openAssistant" :items="searchItems" :module-id="activeModuleId" @open="openSearchHit" />
    <MenuMap ref="menuMap" :menus="localizedMenuList" @open="openMapped" />
    <HelpCenter ref="helpCenter" :items="searchItems" :unread="unread" @read="markRead" @refresh="refreshHelp" @tour="helpTour?.start()" />
    <HelpTour ref="helpTour" />
    <ShortcutHelpDialog v-model="showShortcuts" />
    <PasswordDialog v-if="showPasswordDialog" @close="showPasswordDialog = false" />
  </el-container>
</template>
<script setup lang="ts">
import { provide, shallowReactive, ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkbenchNames } from '@/modules/dashboard/useWorkbenchNames'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { useLocaleStore } from '@/store/modules/locale'
import { THEME_OPTIONS, useThemeStore, type ThemeId } from '@/store/modules/theme'
import { systemImageUrl, useSystemConfigStore } from '@/store/modules/systemConfig'
import { useNotificationStore } from '@/store/modules/notification'
import { createWorkspace, workspaceKey } from '@/modules/dashboard/workspace'
import { agentEnabled } from '@/modules/agent/enabled'
import { useActions } from '@/modules/agent/actionTarget'
import { queryTargetsKey, type QueryTarget } from '@/modules/agent/queryAssistant'
import CopilotPanel from '@/modules/agent/CopilotPanel.vue'
import { agentKey, capabilities } from '@/modules/agent/agent'
import MainView from '@/components/MainView.vue'
import LanguageSwitcher from '@/components/LanguageSwitcher.vue'
import ExportTasks from '@/modules/system/components/ExportTasks.vue'
import NotificationCenter from '@/components/NotificationCenter.vue'
import PasswordDialog from '@/components/PasswordDialog.vue'
import Watermark from '@/components/Watermark.vue'
import ModuleNav from './ModuleNav.vue'
import SideNav from './SideNav.vue'
import MenuSearch from './MenuSearch.vue'
import MenuMap from './MenuMap.vue'
import ShortcutHelpDialog from './ShortcutHelpDialog.vue'
import { isEditableTarget, matchGlobalShortcut } from './shortcuts'
import { runPaletteCommand } from './commandPalette'
import HelpTour from '@/modules/system/help/HelpTour.vue'
import { helpText } from '@/modules/system/help/helpText'
import { useHelpUpdates } from '@/modules/system/help/useHelpUpdates'
import HelpCenter from '@/modules/system/help/HelpCenter.vue'
import { collectSearchMenus, composeSideItems, convertNavMenus, findRoot, isTopPosition, resolveBrowseTopId, splitNavRoots, type NavMenu, type SearchMenu } from './navTree'
import type { Entry } from '@/modules/dashboard/workspace'
import { DEFAULT_LOGO } from '@/utils/browserConfig'
import { useAuthedSrc } from '@/utils/authedMedia'
import { ElMessageBox } from 'element-plus'
import { Lock, Search, SwitchButton, User } from '@element-plus/icons-vue'

const { t, locale: helpLocale } = useI18n()
const helpLabels = computed(() => helpText(helpLocale.value))
const helpTour = ref<InstanceType<typeof HelpTour>>()
const { systemName } = useWorkbenchNames()
const router = useRouter()
const userStore = useUserStore()
const { unread, markRead, refresh: refreshHelp } = useHelpUpdates()
const localeStore = useLocaleStore()
const themeStore = useThemeStore()
watch(() => userStore.username, name => themeStore.loadFor(name), { immediate: true })
const systemConfigStore = useSystemConfigStore()
const logoSrc = useAuthedSrc(computed(() => systemImageUrl(systemConfigStore.logoUrl) || DEFAULT_LOGO))
const logoLight = computed(() => logoSrc.value === DEFAULT_LOGO || systemConfigStore.logoWhiteBackground)
const avatarSrc = useAuthedSrc(computed(() => userStore.avatar))
const notificationStore = useNotificationStore()
const mainViewRef = ref()
const moduleNav = ref<InstanceType<typeof ModuleNav>>()
const menuSearch = ref<InstanceType<typeof MenuSearch>>()
const menuMap = ref<InstanceType<typeof MenuMap>>()
const helpCenter = ref<InstanceType<typeof HelpCenter>>()

const showPasswordDialog = ref(false)
const showExports = ref(false)
const showShortcuts = ref(false)
const exportCount = ref(0)

let lastSync = 0
const syncMenus = (event: Event) => {
  if (!userStore.isLogin) return
  if (event instanceof StorageEvent && event.key !== 'menuPublished') return
  if (event.type === 'focus' && Date.now() - lastSync < 15000) return
  lastSync = Date.now()
  void userStore.getMenus()
}

const onHotkey = (event: KeyboardEvent) => {
  const hit = matchGlobalShortcut(event, isEditableTarget(event.target))
  if (!hit) return
  event.preventDefault()
  if (hit === 'command-palette') menuSearch.value?.show()
  else if (hit === 'prev-tab') mainViewRef.value?.switchTab(-1)
  else if (hit === 'next-tab') mainViewRef.value?.switchTab(1)
  else if (hit === 'close-tab') mainViewRef.value?.closeCurrentTab()
  else if (hit === 'refresh-tab') void runPaletteCommand('refresh', undefined, localeStore.locale)
  else if (hit === 'shortcut-help') showShortcuts.value = true
}
const onOpenMap = () => menuMap.value?.show()
const onOpenExports = () => { showExports.value = true }
const onOpenShortcuts = () => { showShortcuts.value = true }
const onCycleTheme = () => {
  const ids = THEME_OPTIONS.map(item => item.id)
  const next = ids[(ids.indexOf(themeStore.theme) + 1) % ids.length]
  if (next) themeStore.setTheme(next)
}
const onCycleLanguage = () => {
  const langs = localeStore.availableLanguages?.length
    ? localeStore.availableLanguages.map((item: any) => item.code || item.languageCode || item)
    : ['zh-CN', 'en-US', 'th-TH']
  const list = langs.filter((code: unknown): code is string => typeof code === 'string' && code.length > 0)
  if (!list.length) return
  const next = list[(list.indexOf(localeStore.locale) + 1) % list.length]
  if (next) void localeStore.setLocale(next as any)
}

onMounted(() => {
  window.addEventListener('storage', syncMenus)
  window.addEventListener('focus', syncMenus)
  window.addEventListener('keydown', onHotkey)
  window.addEventListener('open-menu-map', onOpenMap)
  window.addEventListener('open-export-tasks', onOpenExports)
  window.addEventListener('open-shortcut-help', onOpenShortcuts)
  window.addEventListener('cycle-theme', onCycleTheme)
  window.addEventListener('cycle-language', onCycleLanguage)
})

onMounted(async () => {
  await localeStore.loadAvailableLanguages()
  await systemConfigStore.loadPublicConfigs()
  if (userStore.isLogin) notificationStore.connectWebSocket()
})

onUnmounted(() => {
  window.removeEventListener('storage', syncMenus)
  window.removeEventListener('focus', syncMenus)
  window.removeEventListener('keydown', onHotkey)
  window.removeEventListener('open-menu-map', onOpenMap)
  window.removeEventListener('open-export-tasks', onOpenExports)
  window.removeEventListener('open-shortcut-help', onOpenShortcuts)
  window.removeEventListener('cycle-theme', onCycleTheme)
  window.removeEventListener('cycle-language', onCycleLanguage)
  notificationStore.disconnectWebSocket()
})

const isCollapse = ref(false)
const activeMenu = ref('Home')
const features = ref({ version: 0, personal: false, designer: false, copilot: false })
const panel = ref<{ id: number; question: string; summary: string } | null>(null)
let panelId = 0
function openAssistant(question: string, summary = '') {
  if (features.value.copilot) panel.value = { id: ++panelId, question, summary }
}
const actions = agentEnabled ? useActions(activeMenu, panel) : undefined
const queryTargets = shallowReactive(new Map<string, QueryTarget>())
if (agentEnabled) {
  provide(queryTargetsKey, queryTargets)
  provide(agentKey, { features, open: openAssistant })
}
watch(activeMenu, () => { panel.value = null })
let featureRequest = 0
function refreshAgent() {
  const id = ++featureRequest
  capabilities().then(value => {
    if (id !== featureRequest) return
    features.value = value
    if (!value.copilot) panel.value = null
  }).catch(() => { /* 未部署助手时继续离线工作 */ })
}
onMounted(() => {
  if (!agentEnabled) return
  refreshAgent()
  window.addEventListener('agent-settings-changed', refreshAgent)
  window.addEventListener('focus', refreshAgent)
})
onUnmounted(() => {
  window.removeEventListener('agent-settings-changed', refreshAgent)
  window.removeEventListener('focus', refreshAgent)
})
const activeModuleId = ref('')

const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value
}

const handleMenuClick = (path: string, id: string) => {
  void path
  mainViewRef.value?.selectTab(id)
}

const openMenu = (menu: NavMenu) => {
  if (menu.pageType === 'directory') return
  if (menu.linkType === 'external' && menu.path) {
    window.open(menu.path, '_blank')
    return
  }
  mainViewRef.value?.selectTab(menu.id)
}

function browseModule(menu: NavMenu) {
  activeModuleId.value = menu.id
  if (!menu.children.length) openMenu(menu)
}

function goHome() {
  mainViewRef.value?.selectTab('Home')
}

function locateCurrent() {
  activeModuleId.value = resolveBrowseTopId(menuList.value, activeMenu.value, '')
  void revealActive()
}

const menuList = ref<NavMenu[]>([])

const loadMenuList = () => {
  menuList.value = convertNavMenus(userStore.menusList || [], name => name)
  activeModuleId.value = resolveBrowseTopId(menuList.value, activeMenu.value, activeModuleId.value)
}

watch(() => userStore.menusList, () => {
  loadMenuList()
}, { immediate: true })

watch(() => localeStore.locale, async () => {
  await userStore.getMenus()
})

const localizedMenuList = computed(() => menuList.value)
const topMenus = computed(() => splitNavRoots(menuList.value).topMenus)
const activeModule = computed(() => {
  const top = topMenus.value.find(item => item.id === activeModuleId.value)
  if (top) return top
  const root = findRoot(menuList.value, activeMenu.value)
  return root && !isTopPosition(root.menuPositionCode) ? root : undefined
})
const sideItems = computed(() => composeSideItems(menuList.value, activeModuleId.value))
const exploring = computed(() => {
  if (activeMenu.value === 'Home' || activeMenu.value === 'profile') return false
  const root = findRoot(menuList.value, activeMenu.value)
  if (!root) return false
  if (isTopPosition(root.menuPositionCode)) return root.id !== activeModuleId.value
  return !!activeModuleId.value
})
const searchItems = computed(() => collectSearchMenus(menuList.value))

async function revealActive() {
  await nextTick()
  moduleNav.value?.reveal()
  const current = document.querySelector('.side-nav .el-menu-item.is-active') as HTMLElement | null
  current?.scrollIntoView({ block: 'nearest' })
}

function syncModule(id: string) {
  if (id === 'Home' || id === 'profile' || id === 'notifications' || id.startsWith('system/')) {
    activeModuleId.value = resolveBrowseTopId(menuList.value, id, activeModuleId.value)
    return
  }
  activeModuleId.value = resolveBrowseTopId(menuList.value, id, '')
}

function openSearchHit(item: SearchMenu) {
  const menu = findMenuById(menuList.value, item.id)
  if (menu) openMenu(menu)
}

function openMapped(menu: NavMenu) {
  openMenu(menu)
}

function findMenuById(menus: NavMenu[], id: string): NavMenu | undefined {
  for (const menu of menus) {
    if (menu.id === id) return menu
    const child = findMenuById(menu.children, id)
    if (child) return child
  }
}

const noticeCenter = ref<InstanceType<typeof NotificationCenter>>()
const workspace = createWorkspace(
  () => menuList.value as unknown as Entry[], userStore.username,
  entry => handleMenuClick(entry.path, entry.id),
  () => noticeCenter.value?.openAllNotificationsDialog()
)
provide(workspaceKey, workspace)
function activate(id: string) {
  activeMenu.value = id
  workspace.record(id)
  syncModule(id)
  void revealActive()
}

const handleCommand = async (command: string) => {
  if (command.startsWith('theme:')) {
    themeStore.setTheme(command.slice(6) as ThemeId)
    return
  }
  switch (command) {
    case 'profile':
      mainViewRef.value?.selectTab('profile')
      break
    case 'password':
      showPasswordDialog.value = true
      break
    case 'logout':
      try {
        await ElMessageBox.confirm(t('workbench.confirmLogout'), t('workbench.logout'), {
          confirmButtonText: t('common.confirm'),
          cancelButtonText: t('common.cancel'),
          type: 'warning'
        })
        await userStore.logout()
        router.push('/login')
      } catch {}
      break
  }
}

const syncViewport = () => {
  if (window.innerWidth < 720) isCollapse.value = true
}
onMounted(() => {
  syncViewport()
  window.addEventListener('resize', syncViewport)
})
onUnmounted(() => window.removeEventListener('resize', syncViewport))
</script>
<style scoped lang="scss">
.layout-container {
  height: 100vh;
  width: 100vw;
  display: flex;
  flex-direction: column;
  background: var(--sheet);
}
.topbar {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 68px;
  overflow: visible;
  padding: 0 12px 0 0;
  background: var(--nav);
  color: var(--nav-text);
  flex: none;
}
.brand {
  display: flex;
  align-items: center;
  justify-content: center;
  align-self: stretch;
  width: var(--rail, 216px);
  flex: none;
  border: 0;
  background: transparent;
  color: inherit;
  cursor: pointer;
  padding: 0 12px;
  overflow: hidden;
  transition: width 0.22s ease;
  &.collapsed { width: 64px; padding: 0 6px; }
  .logo-image { max-width: 100%; max-height: 46px; object-fit: contain; }
  &.light { background: #fff; border-right: 1px solid var(--side-border); }
  &:not(.light) .logo-image { filter: var(--nav-logo-filter, none); }
  span { font-weight: 700; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
}
.tools {
  flex: none;
  align-self: center;
  display: flex;
  align-items: center;
  gap: 3px;
  border: 1px solid #e1e9ee;
  border-radius: 12px;
  background: var(--tool-bg);
  color: var(--tool-text);
  padding: 3px 5px;
  box-shadow: 0 1px 5px #071d3312;
}
.tool-btn {
  width: 34px;
  height: 34px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: inherit;
  display: grid;
  place-items: center;
  cursor: pointer;
  &:hover { background: var(--wash); color: var(--sea); }
}
.rule { width: 1px; height: 19px; background: #dce4eb; margin: 0 2px; }
.user-info { display: flex; align-items: center; cursor: pointer; padding: 0 4px; }
.body { flex: 1; min-height: 0; overflow: hidden; }
.main-content {
  flex: 1;
  background-color: var(--sheet);
  overflow: hidden;
  padding: 0;
}
:deep(.is-active-theme) { color: var(--sea); font-weight: 650; }
@media (max-width: 854px) {
  .brand { width: 180px; }
  .brand.collapsed { width: 64px; }
  .brand span { display: none; }
  .topbar { gap: 6px; padding-right: 8px; }
}
@media (prefers-reduced-motion: reduce) {
  .brand { transition: none; }
}
@media (max-width: 535px) {
  .topbar { flex-wrap: wrap; min-height: 0; padding: 6px; }
  .tools { margin-left: auto; }
  .layout-container :deep(.module-bar) { order: 3; flex-basis: 100%; }
}
</style>
