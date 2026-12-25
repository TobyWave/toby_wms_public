<template>
  <div class="main-view" :class="{ focused }" @keydown.esc="focused = false">
    <div class="tab-tools">
      <button v-if="props.openHelp" data-page-help :title="helpLabel" :aria-label="helpLabel" @click="props.openHelp()"><el-icon><Reading /></el-icon></button>
      <button title="刷新当前页" aria-label="刷新当前页" @click="reloadTab"><el-icon><Refresh /></el-icon></button>
      <TabActions :items="actionsFor(activeTab)" @select="runAction(activeTab, $event)">
        <button title="页签管理" aria-label="页签管理"><el-icon><ArrowDown /></el-icon></button>
      </TabActions>
      <button :title="focused ? '退出专注模式' : '工作区全屏'" aria-label="切换工作区全屏" @click="focused = !focused"><el-icon><FullScreen /></el-icon></button>
    </div>
    <el-tabs :model-value="activeTab" @update:model-value="selectTab" type="card" class="tabs" @tab-remove="handleTabRemove">
      <el-tab-pane
        v-for="tab in localizedTabs"
        :key="tab.name"
        :label="tab.localizedTitle"
        :name="tab.name"
        :closable="tab.closable"
      >
        <template #label>
          <TabActions context :items="actionsFor(tab.name)" @select="runAction(tab.name, $event)">
            <span class="tab-label" :class="{ 'is-pinned': tab.pinned }">
              <el-icon v-if="tab.name === 'Home'"><HomeFilled /></el-icon>
              <el-icon v-else-if="tab.pinned" class="tab-pin-icon"><Paperclip /></el-icon>
              {{ tab.localizedTitle }}
            </span>
          </TabActions>
        </template>
        <component
          :key="tab.revision"
          :is="tab.component"
          v-show="activeTab === tab.name"
          :menu-id="tab.menuId"
          :url="tab.url"
          :open-export-tasks="props.openExportTasks"
          class="tab-content"
        />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import TabActions, { type TabActionItem } from './TabActions.vue'
import { helpText } from '@/modules/system/help/helpText'
import { Paperclip, Reading } from '@element-plus/icons-vue'
import { watch, ref, computed, defineAsyncComponent, markRaw, onMounted, onUnmounted } from 'vue'
import { menuRoutes, normalizePath } from '@/router/menuRoutes'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { useLocaleStore } from '@/store/modules/locale'
import { sysText } from '@/locales/systemText'
import {
  adjacentTabName,
  closeTabsByAction,
  isTabProtected,
  loadTabSnapshots,
  saveTabSnapshots,
  sortPinnedTabs,
  toggleTabPinned,
  type TabActionId
} from './tabState'

// 定义 props
const props = defineProps<{
  openHelp?: () => void
  openExportTasks?: () => void
}>()

interface Tab {
  name: string
  title: string
  titleCn?: string
  titleEn?: string
  component: any
  revision?: number
  closable: boolean
  pinned?: boolean
  menuId?: string
  linkType?: string
  url?: string
}

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const localeStore = useLocaleStore()
const helpLabel = computed(() => helpText(localeStore.locale).page)
const activeTab = ref('Home')

const DashboardView = markRaw(defineAsyncComponent(() => import('@/views/dashboard/DashboardView.vue')))
const ProfileView = markRaw(defineAsyncComponent(() => import('@/modules/auth/views/profile/ProfileView.vue')))
const SystemDataPage = markRaw(defineAsyncComponent(() => import('@/views/system/SystemDataPage.vue')))
const IframeViewer = markRaw(defineAsyncComponent(() => import('@/views/system/IframeViewer.vue')))

// ==================== 组件自动导入配置 ====================
// 新增业务类型时，只需在此添加一行 glob 配置即可
const moduleGlobs: Record<string, () => Record<string, () => Promise<any>>> = {
  // system 模块 - 系统管理相关页面
  system: () => import.meta.glob('@/modules/system/**/*.vue', { eager: false }),
  // notification 模块 - 通知管理相关页面
  notification: () => import.meta.glob('@/modules/notification/**/*.vue', { eager: false }),
}

// 缓存已加载的模块映射
const moduleCache = new Map<string, Record<string, any>>()

// 获取指定模块的所有组件
const getModuleComponents = (moduleName: string): Record<string, any> => {
  if (moduleCache.has(moduleName)) {
    return moduleCache.get(moduleName)!
  }

  const globLoader = moduleGlobs[moduleName]
  if (!globLoader) {
    return {}
  }

  const components = globLoader()
  moduleCache.set(moduleName, components)
  return components
}

// 根据路径查找组件
const findComponentByPath = (moduleName: string, pageName: string): any => {
  const components = getModuleComponents(moduleName)

  // 构建所有可能的路径
  const possiblePaths = [
    // 完整路径：/src/modules/system/views/menu/MenuManagement.vue
    `/src/modules/${moduleName}/views/${pageName}/*.vue`,
    // 带Management后缀：/src/modules/system/views/menu/*Management.vue
    `/src/modules/${moduleName}/views/${pageName}/*Management.vue`,
    // index文件：/src/modules/system/views/menu/index.vue
    `/src/modules/${moduleName}/views/${pageName}/index.vue`,
    // 直接在模块下：/src/modules/system/menu.vue
    `/src/modules/${moduleName}/${pageName}.vue`,
    // views目录下：/src/modules/system/views/menu/*.vue
    `/src/modules/${moduleName}/views/${pageName}/*.vue`,
  ]

  // 在所有可能的路径中查找
  for (const pattern of possiblePaths) {
    // 使用 glob 模式匹配
    for (const [path, loader] of Object.entries(components)) {
      if (path.match(new RegExp(pattern.replace(/\*/g, '.*').replace(/\//g, '\\/')))) {
        return markRaw(defineAsyncComponent(loader))
      }
    }
  }

  return null
}

const tabs = ref<Tab[]>([
  {
    name: 'Home',
    title: '首页',
    component: DashboardView,
    closable: false
  }
])

const findMenuById = (menus: any[], id: string): any => {
  for (const menu of menus) {
    if (String(menu.id) === id) return menu
    if (menu.children && menu.children.length > 0) {
      const found = findMenuById(menu.children, id)
      if (found) return found
    }
  }
  return null
}

const getComponentByPath = (path: string, menu?: any) => {
  // 首页和个人信息页面
  if (path === '/dashboard' || path === 'dashboard') return DashboardView
  if (path === '/profile' || path === 'profile') return ProfileView

  const normalized = (path || '').replace(/^\//, '')
  if (normalized === 'system/homepage-config') return markRaw(defineAsyncComponent(() => import('@/views/system/HomePageConfig.vue')))
  if (!menu) {
    if (normalized === 'notifications') {
      return markRaw(defineAsyncComponent(() => import('@/modules/notification/views/NotificationsView.vue')))
    }
    return SystemDataPage
  }

  // 通知页面需要菜单记录后才加载管理组件
  if (normalized === 'notifications') {
    return markRaw(defineAsyncComponent(() => import('@/modules/notification/views/NotificationsView.vue')))
  }
  if (normalized === 'notifications/manage') {
    return markRaw(defineAsyncComponent(() => import('@/modules/notification/views/NotificationManagement.vue')))
  }

  // 外部链接或iframe使用 IframeViewer
  if (menu?.linkType === 'external' || menu?.linkType === 'iframe') {
    return IframeViewer
  }

  // 如果菜单配置了 url 且是内部路由，动态加载对应的组件
  if (menu?.url && menu?.linkType === 'internal') {
    const componentPath = menu.url.replace(/^\//, '')
    const segments = componentPath.split('/')

    if (segments.length >= 2) {
      const moduleName = segments[0]  // system, etc.
      const pageName = segments[1]    // dict, menu, etc.

      // 使用自动映射查找组件
      const component = findComponentByPath(moduleName, pageName)
      if (component) {
        return component
      }
    }
  }

  // 默认使用 SystemDataPage 处理动态 SQL 配置页面
  return SystemDataPage
}

// 获取 Tab 标题（根据当前语言）- 使用 computed 确保响应式
const getTabTitle = (tab: Tab) => {
  // 首页和个人信息页面特殊处理
  if (tab.name === 'Home') {
    return localeStore.locale === 'en-US' ? 'Home' : '首页'
  }
  if (tab.name === 'profile') {
    return localeStore.locale === 'en-US' ? 'Profile' : '个人信息'
  }

  // 后端已经根据locale返回了本地化的pageName，直接使用title
  return tab.title
}

// 计算属性：生成带本地化标题的 tabs
const localizedTabs = computed(() => {
  return tabs.value.map(tab => ({
    ...tab,
    localizedTitle: getTabTitle(tab)
  }))
})

// 所有入口先导航，通过权限守卫后再更新页签。
const routes = computed(() => menuRoutes(userStore.menusList))
function selectTab(id: string | number, replace = false) {
  const key = String(id)
  const fixed = tabs.value.find(tab => tab.name === key && tab.url === '/' + key)
  const path = key === 'Home' ? '/dashboard' : key === 'profile' ? '/profile'
    : routes.value.paths.get(key) || fixed?.url || '/403'
  if (path !== route.path) void (replace ? router.replace(path) : router.push(path))
}

const openTab = (
  id: string,
  name: string,
  url: string,
  options: { activate?: boolean; pinned?: boolean } = {}
) => {
  const index = tabs.value.findIndex(tab => tab.name === id)

  // 从用户菜单中查找菜单信息
  const menu = findMenuById(userStore.menusList || [], id)
  const linkType = menu?.linkType || 'internal'

  // 后端已经根据locale返回了本地化的pageName，直接使用
  let localizedName = menu?.pageName || name

  // 如果没有找到菜单信息，尝试从路由 meta 中获取标题
  if (!menu || !menu.pageName) {
    // 查找当前路由匹配的配置
    const matchedRoutes = router.getRoutes?.() || []
    const matchedRoute = matchedRoutes.find(r => r.path === url || r.path === '/' + url)
    if (matchedRoute?.meta?.title) {
      localizedName = matchedRoute.meta.title
    }
  }

  if (index < 0) {
    const component = url.startsWith('/system/') && route.name !== 'MenuPage' && route.matched?.[1]?.components?.default
      ? markRaw(route.matched[1].components.default)
      : getComponentByPath(url, menu)
    const pinned = Boolean(options.pinned)

    tabs.value = sortPinnedTabs([
      ...tabs.value,
      {
        title: localizedName,
        titleCn: localizedName,
        titleEn: localizedName,
        name: id,
        component: component,
        closable: !pinned,
        pinned,
        menuId: id,
        linkType: linkType,
        url: url
      }
    ])
  } else if (options.pinned && !tabs.value[index].pinned) {
    tabs.value = toggleTabPinned(tabs.value, id)
  }
  if (options.activate !== false) activeTab.value = id
}

let restoredUser = ''
function restoreSavedTabs() {
  const key = userStore.username || 'guest'
  if (restoredUser === key) return
  const menus = userStore.menusList || []
  if (!menus.length) return
  restoredUser = key
  const snapshots = loadTabSnapshots(userStore.username)
  for (const snap of snapshots) {
    const menu = findMenuById(menus, snap.name)
    if (menu) {
      const path = routes.value.paths.get(String(menu.id)) || (menu.linkType === 'iframe' ? menu.url || '' : '')
      if (path) {
        openTab(String(menu.id), menu.pageName, menu.linkType === 'iframe' ? menu.url || '' : path, {
          activate: false,
          pinned: snap.pinned
        })
      }
    } else if (snap.name === 'profile' || snap.name === 'notifications') {
      openTab(snap.name, snap.name === 'profile' ? '个人信息' : '通知中心', '/' + snap.name, {
        activate: false,
        pinned: snap.pinned
      })
    }
  }
}

watch(() => [userStore.username, userStore.menusList] as const, () => {
  restoreSavedTabs()
}, { immediate: true })

watch(tabs, list => {
  if (restoredUser) saveTabSnapshots(userStore.username, list)
}, { deep: true })

// 获取当前选中的标签
const getSelectedTab = () => {
  return activeTab.value
}

const emit = defineEmits<{ active: [id: string] }>()
watch(activeTab, id => emit('active', id))
watch(() => route.path, path => {
  const current = normalizePath(path)
  if (current === '/dashboard') {
    activeTab.value = 'Home'
    return
  }
  const menu = routes.value.resolve(current)
  if (menu) {
    openTab(String(menu.id), menu.pageName, menu.linkType === 'iframe' ? menu.url || '' : current)
  } else if (current === '/profile' || current === '/notifications' || current.startsWith('/system/')) {
    openTab(current.slice(1), String(route.meta?.title || ''), current)
  }
}, { immediate: true })
const focused = ref(false)
function actionsFor(id: string): TabActionItem[] {
  const tab = tabs.value.find(item => item.name === id)
  const list: TabActionItem[] = [{ id: 'refresh', label: sysText('刷新') }]
  if (id !== 'Home') {
    list.push({ id: 'toggle-pin', label: tab?.pinned ? sysText('取消固定') : sysText('固定页签') })
  }
  list.push(
    { id: 'close-other', label: sysText('关闭其他'), divided: true },
    { id: 'close-left', label: sysText('关闭左侧') },
    { id: 'close-right', label: sysText('关闭右侧') },
    { id: 'close-all', label: sysText('关闭全部') }
  )
  return list
}
const reloadTab = () => runAction(activeTab.value, 'refresh')

function runAction(id: string, action: string) {
  const actionId = action as TabActionId
  const index = tabs.value.findIndex(tab => tab.name === id)
  if (index < 0 && actionId !== 'close-all') return
  const target = tabs.value[index]
  if (actionId === 'refresh') {
    if (target) target.revision = (target.revision || 0) + 1
    return
  }
  if (actionId === 'toggle-pin') {
    tabs.value = toggleTabPinned(tabs.value, id)
    return
  }
  tabs.value = closeTabsByAction(tabs.value, id, actionId)
  if (!tabs.value.some(tab => tab.name === activeTab.value)) {
    const fallback = tabs.value.some(tab => tab.name === id) ? id : (tabs.value[tabs.value.length - 1]?.name || 'Home')
    selectTab(fallback, true)
  }
}

// 处理标签页关闭
const handleTabRemove = (targetName: string) => {
  const target = tabs.value.find(tab => tab.name === targetName)
  if (!target || isTabProtected(target)) return
  const tabsList = tabs.value
  let activeName = activeTab.value

  if (activeName === targetName) {
    tabsList.forEach((tab, index) => {
      if (tab.name === targetName) {
        const nextTab = tabsList[index + 1] || tabsList[index - 1]
        if (nextTab) {
          activeName = nextTab.name
        }
      }
    })
  }

  if (activeName !== activeTab.value) selectTab(activeName, true)
  tabs.value = tabsList.filter(tab => tab.name !== targetName)
}

function switchTab(delta: -1 | 1) {
  const next = adjacentTabName(tabs.value, activeTab.value, delta)
  if (next && next !== activeTab.value) selectTab(next)
}

function closeCurrentTab() {
  handleTabRemove(activeTab.value)
}

// 监听打开菜单标签页事件
onMounted(() => {
  window.addEventListener('open-menu-tab', handleOpenMenuTab as EventListener)
})

// 移除事件监听器
onUnmounted(() => {
  window.removeEventListener('open-menu-tab', handleOpenMenuTab as EventListener)
})

// 处理打开菜单标签页
const handleOpenMenuTab = (event: Event) => {
  const { menuId } = (event as CustomEvent<{ menuId: string | number }>).detail
  selectTab(String(menuId))
}

defineExpose({
  getSelectedTab,
  reloadTab,
  selectTab,
  switchTab,
  closeCurrentTab
})
</script>

<style scoped lang="scss">
.main-view {
  --tab-button-size: 32px;
  --tab-header-padding: 4px;
  position: relative;
  &.focused { position: fixed; inset: 0; z-index: 1000; background: var(--sheet, #eef3f8); }
  .tab-tools {
    position: absolute; right: 8px; top: var(--tab-header-padding); display: flex; z-index: 2;
    button {
      display: grid; place-items: center; width: var(--tab-button-size); height: var(--tab-button-size);
      border: 0; background: transparent; color: #506982; font-size: 16px; cursor: pointer;
      &:hover { background: var(--card, white); color: var(--sea, #007f90); border-radius: 6px; }
    }
  }
  .tab-label { display: inline-flex; gap: 6px; align-items: center; color: inherit; height: 34px; }
  .tab-label.is-pinned { font-weight: 500; }
  .tab-pin-icon { font-size: 13px; color: var(--sea, #007f90); }
  height: 100%;
  width: 100%;
  display: flex;
  flex-direction: column;
  // padding: 0 1px;
  overflow: hidden;
  // 全局字体大小调整
  font-size: 13px;

  > .tabs {
    height: 100%;
    display: flex;
    flex-direction: column;

    & > :deep(.el-tabs__header) {
      margin: 0;
      padding: var(--tab-header-padding) 144px 0 10px;
      height: 34px;
      border-bottom: 0;
      --el-tabs-header-height: 30px;
      .el-tabs__nav-wrap { margin-bottom: 0; }
      .el-tabs__nav-prev,
      .el-tabs__nav-next {
        top: 0;
        display: grid;
        place-items: center;
        height: var(--tab-button-size);
        line-height: 1;
      }
      .el-tabs__nav { border: none; }
      .el-tabs__item {
        margin-top: 0;
        color: var(--soft, #536c83); border: 0; border-radius: 7px 7px 0 0;
        .el-dropdown { color: inherit; font-size: 13px; }
        &:hover { color: var(--sea, #03788b); background: var(--wash, #eef9fa); }
        &.is-active { background: var(--card, white); color: var(--sea, #007d91); box-shadow: inset 0 2px var(--sea, #0aa9b6); }
      }
    }

    & > :deep(.el-tabs__content) {
      flex: 1;
      overflow: hidden;
      // padding: 4px;
    }

    & > :deep(.el-tabs__content > .el-tab-pane) {
      height: 100%;
      // 让 fixed 定位的遮罩、对话框和抽屉随当前页签布局和显隐。
      contain: paint;
    }

    :deep(.el-overlay .el-dialog),
    :deep(.el-overlay .el-drawer) {
      max-width: 100%;
    }

    :deep(.el-overlay .el-dialog:not(.is-fullscreen, .is-align-center)) {
      --el-dialog-margin-top: clamp(16px, 4vh, 40px);
      margin-bottom: var(--el-dialog-margin-top);
    }
  }

  .tab-content {
    width: 100%;
    height: 100%;
    overflow: auto;
  }

  // 常规按钮与弹窗共用 workspace 样式，行内操作保留紧凑尺寸。
  :deep(.el-button--small:is(.is-link, .is-text, .is-circle)) {
    height: 24px;
    padding: 0 8px;
    font-size: 13px;
  }

  :deep(.el-input__inner) {
    height: 28px;
    font-size: 13px;
  }

  :deep(.el-input__icon) {
    line-height: 28px;
  }

  :deep(.el-select .el-input__inner) {
    height: 28px;
  }

  :deep(.el-date-editor) {
    height: 28px;
  }

  :deep(.el-textarea__inner) {
    font-size: 13px;
  }

  :deep(.el-table) {
    font-size: 13px;

    .el-table__header th {
      height: 34px;
      padding: 5px 0;
      font-size: 13px;
    }

    .el-table__body td {
      height: 30px;
      padding: 5px 0;
      font-size: 13px;
    }

    .el-table__cell {
      padding: 5px 0;
    }
  }

  :deep(.el-pagination) {
    font-size: 13px;

    .el-pager li {
      height: 24px;
      line-height: 24px;
      min-width: 24px;
      font-size: 13px;
    }

    .el-pagination__sizes .el-select .el-input__inner {
      height: 24px;
      font-size: 13px;
    }

    button {
      height: 24px;
      line-height: 24px;
      font-size: 13px;
    }
  }

  :deep(.el-form-item__label) {
    font-size: 13px;
    height: 28px;
    line-height: 28px;
  }

  :deep(.el-tag) {
    font-size: 11px;
    height: 20px;
    line-height: 18px;
    padding: 0 6px;
  }

  :deep(.el-card__body) {
    padding: 8px 13px;
  }
}
</style>
