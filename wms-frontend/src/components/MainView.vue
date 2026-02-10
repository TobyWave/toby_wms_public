<template>
  <div class="main-view">
    <el-tabs v-model="activeTab" type="card" closable class="tabs" @tab-remove="handleTabRemove" @tab-click="handleTabClick">
      <el-tab-pane
        v-for="tab in localizedTabs"
        :key="tab.name"
        :label="tab.localizedTitle"
        :name="tab.name"
        :closable="tab.closable"
      >
        <component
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
import { ref, computed, defineAsyncComponent, markRaw, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { useLocaleStore } from '@/store/modules/locale'

// 定义 props
const props = defineProps<{
  openExportTasks?: () => void
}>()

interface Tab {
  name: string
  title: string
  titleCn?: string
  titleEn?: string
  component: any
  closable: boolean
  menuId?: string
  linkType?: string
  url?: string
}

const router = useRouter()
const userStore = useUserStore()
const localeStore = useLocaleStore()
const activeTab = ref('Home')

const DashboardView = markRaw(defineAsyncComponent(() => import('@/views/dashboard/DashboardView.vue')))
const ProfileView = markRaw(defineAsyncComponent(() => import('@/modules/auth/views/profile/ProfileView.vue')))
const SystemDataPage = markRaw(defineAsyncComponent(() => import('@/views/system/SystemDataPage.vue')))
const IframeViewer = markRaw(defineAsyncComponent(() => import('@/views/system/IframeViewer.vue')))

// ==================== 组件自动导入配置 ====================
// 新增业务类型时，只需在此添加一行 glob 配置即可
// 示例：warehouse: () => import.meta.glob('@/modules/warehouse/**/*.vue', { eager: false })
const moduleGlobs: Record<string, () => Record<string, () => Promise<any>>> = {
  // system 模块 - 系统管理相关页面
  system: () => import.meta.glob('@/modules/system/**/*.vue', { eager: false }),
  // notification 模块 - 通知管理相关页面
  notification: () => import.meta.glob('@/modules/notification/**/*.vue', { eager: false }),
  // warehouse 模块 - 仓储管理相关页面（示例）
  // warehouse: () => import.meta.glob('@/modules/warehouse/**/*.vue', { eager: false }),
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

  // 通知管理页面 - 静态路由组件
  if (path === '/notifications' || path === 'notifications') {
    return markRaw(defineAsyncComponent(() => import('@/modules/notification/views/NotificationsView.vue')))
  }
  if (path === '/notifications/manage' || path === 'notifications/manage') {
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
      const moduleName = segments[0]  // system, warehouse, etc.
      const pageName = segments[1]    // dict, menu, inventory, etc.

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

// 添加标签页
const addTab = (id: string, name: string, url: string) => {
  const index = tabs.value.findIndex(tab => tab.name === id)

  // 从用户菜单中查找菜单信息
  const menu = findMenuById(userStore.menusList || [], id)
  const linkType = menu?.linkType || 'internal'

  // 后端已经根据locale返回了本地化的pageName，直接使用
  let localizedName = menu?.pageName || name

  // 如果没有找到菜单信息，尝试从路由 meta 中获取标题
  if (!menu || !menu.pageName) {
    // 查找当前路由匹配的配置
    const routes = router.getRoutes()
    const matchedRoute = routes.find(r => r.path === url || '/' + url)
    if (matchedRoute?.meta?.title) {
      localizedName = matchedRoute.meta.title
    }
  }

  if (index < 0) {
    const component = getComponentByPath(url, menu)

    tabs.value.push({
      title: localizedName,
      titleCn: localizedName,
      titleEn: localizedName,
      name: id,
      component: component,
      closable: true,
      menuId: id,
      linkType: linkType,
      url: url
    })
    activeTab.value = id
  } else {
    activeTab.value = id
  }
}

// 获取当前选中的标签
const getSelectedTab = () => {
  return activeTab.value
}

// 刷新当前标签页（重新创建组件）
const reloadTab = () => {
  const currentIndex = tabs.value.findIndex(tab => tab.name === activeTab.value)
  if (currentIndex >= 0) {
    const tab = tabs.value[currentIndex]
    // 重新加载组件
    const component = getComponentByPath(tab.title)
    tab.component = markRaw(defineAsyncComponent(() => {
      return new Promise(resolve => {
        // 强制重新加载
        setTimeout(() => {
          resolve(component)
        }, 0)
      })
    }))
  }
}

// 选择标签页
const selectTab = (id: string) => {
  activeTab.value = id
}

// 处理标签页关闭
const handleTabRemove = (targetName: string) => {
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

  activeTab.value = activeName
  tabs.value = tabsList.filter(tab => tab.name !== targetName)
}

// 处理标签页点击
const handleTabClick = (tab: any) => {
  activeTab.value = tab.paneName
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
  const customEvent = event as CustomEvent<{ menuId: number; link: string }>
  const { menuId, link } = customEvent.detail

  // 根据 menuId 从菜单列表中查找菜单
  const menu = findMenuById(userStore.menusList || [], String(menuId))
  if (menu) {
    addTab(String(menuId), menu.pageName, menu.url || link)
    activeTab.value = String(menuId)
  }
}

defineExpose({
  addTab,
  getSelectedTab,
  reloadTab,
  selectTab
})
</script>

<style scoped lang="scss">
.main-view {
  height: 100%;
  width: 100%;
  display: flex;
  flex-direction: column;
  // padding: 0 1px;
  overflow: hidden;
  // 全局字体大小调整
  font-size: 13px;

  .tabs {
    height: 100%;
    display: flex;
    flex-direction: column;

    :deep(.el-tabs__header) {
      margin: 0;
      padding: 4px 4px 0 4px;
    }

    :deep(.el-tabs__content) {
      flex: 1;
      overflow: hidden;
      // padding: 4px;
    }

    :deep(.el-tab-pane) {
      height: 100%;
    }
  }

  .tab-content {
    width: 100%;
    height: 100%;
    overflow: auto;
  }

  // 统一缩小 Element Plus 组件尺寸
  :deep(.el-button) {
    height: 28px;
    padding: 0 12px;
    font-size: 13px;
  }

  :deep(.el-button--small) {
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
      height: 30px;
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
