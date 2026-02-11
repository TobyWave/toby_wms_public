<template>
  <el-container class="layout-container">
    <el-aside :width="isCollapse ? '64px' : '200px'" class="sidebar">
      <div class="logo">
        <img v-if="!isCollapse && systemConfigStore.logoUrl"
             :src="systemConfigStore.logoUrl"
             class="logo-image"
             alt="系统Logo" />
        <span v-else-if="!isCollapse">{{ systemConfigStore.systemName }}</span>
        <img v-else-if="isCollapse && systemConfigStore.logoUrl"
             :src="systemConfigStore.logoUrl"
             class="logo-image-collapsed"
             alt="系统Logo" />
        <span v-else>{{ systemConfigStore.systemShortName }}</span>
      </div>
      <el-menu :default-active="activeMenu" :collapse="isCollapse" :unique-opened="true" class="sidebar-menu">
        <sidebar-menu-item
          v-for="menu in localizedMenuList"
          :key="menu.id"
          :menu="menu"
          @menu-click="handleMenuClick"
        />
      </el-menu>
    </el-aside>
    <el-container class="main-container">
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="toggleCollapse"><Fold v-if="!isCollapse" /><Expand v-else /></el-icon>
          <!-- 顶部菜单 -->
          <el-menu
            v-if="localizedTopMenuList.length > 0"
            :default-active="activeMenu"
            mode="horizontal"
            :ellipsis="false"
            class="top-menu"
          >
            <template v-for="menu in localizedTopMenuList" :key="menu.id">
              <!-- 有子菜单 -->
              <el-sub-menu v-if="menu.children && menu.children.length > 0" :index="String(menu.id)">
                <template #title>
                  <el-icon v-if="menu.icon && isValidIcon(menu.icon)"><component :is="menu.icon" /></el-icon>
                  <span>{{ menu.localizedName }}</span>
                </template>
                <el-menu-item
                  v-for="subMenu in menu.children"
                  :key="subMenu.id"
                  :index="String(subMenu.id)"
                  @click="handleTopMenuClick(subMenu)"
                >
                  <el-icon v-if="subMenu.icon && isValidIcon(subMenu.icon)"><component :is="subMenu.icon" /></el-icon>
                  <span>{{ subMenu.localizedName }}</span>
                </el-menu-item>
              </el-sub-menu>
              <!-- 没有子菜单 -->
              <el-menu-item v-else :index="String(menu.id)" @click="handleTopMenuClick(menu)">
                <el-icon v-if="menu.icon && isValidIcon(menu.icon)"><component :is="menu.icon" /></el-icon>
                <span>{{ menu.localizedName }}</span>
              </el-menu-item>
            </template>
          </el-menu>
        </div>
        <div class="header-right">
          <!-- 大数据导出管理 -->
          <el-tooltip content="大数据导出" placement="bottom">
            <el-badge :value="pendingExportCount" :hidden="pendingExportCount === 0" class="export-badge">
              <div class="header-action-icon" @click="showExportTasksDialog = true">
                <el-icon :size="20"><Download /></el-icon>
              </div>
            </el-badge>
          </el-tooltip>

          <!-- 通知中心 -->
          <NotificationCenter />

          <!-- 语言切换 -->
          <LanguageSwitcher />

          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :src="userStore.avatar"><el-icon><User /></el-icon></el-avatar>
              <span class="username">{{ userStore.nickname || userStore.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile"><el-icon><User /></el-icon>个人信息</el-dropdown-item>
                <el-dropdown-item command="password"><el-icon><Lock /></el-icon>修改密码</el-dropdown-item>
                <el-dropdown-item divided command="logout"><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <!-- 标签页和内容区域 -->
      <el-main class="main-content">
        <MainView ref="mainViewRef" :openExportTasks="() => showExportTasksDialog = true" />
      </el-main>
    </el-container>

    <!-- 修改密码对话框 -->
    <PasswordDialog v-if="showPasswordDialog" @close="showPasswordDialog = false" />

    <!-- 大数据导出管理对话框 -->
    <ExportTasksDialog
      :visible="showExportTasksDialog"
      @close="showExportTasksDialog = false"
      @refresh="fetchPendingExportCount"
    />
  </el-container>
</template>
<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { useLocaleStore } from '@/store/modules/locale'
import { useSystemConfigStore } from '@/store/modules/systemConfig'
import MainView from '@/components/MainView.vue'
import SidebarMenuItem from './SidebarMenuItem.vue'
import LanguageSwitcher from '@/components/LanguageSwitcher.vue'
import NotificationCenter from '@/components/NotificationCenter.vue'
import PasswordDialog from '@/components/PasswordDialog.vue'
import ExportTasksDialog from '@/components/ExportTasksDialog.vue'
import { ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { menuApi } from '@/modules/system/api/menu'

const router = useRouter()
const userStore = useUserStore()
const localeStore = useLocaleStore()
const systemConfigStore = useSystemConfigStore()
const mainViewRef = ref()

// 初始化时加载语言列表
onMounted(async () => {
  await localeStore.loadAvailableLanguages()
  await systemConfigStore.loadPublicConfigs()
  // 启动大数据导出轮询
  startPolling()
})

// 组件卸载时清理定时器
onUnmounted(() => {
  stopPolling()
})

const isCollapse = ref(false)

const activeMenu = ref('')

const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value
}

// 检查图标是否有效
const isValidIcon = (iconName: string): boolean => {
  return Object.keys(ElementPlusIconsVue).includes(iconName)
}

// 获取菜单的本地化名称
const getLocaleMenuName = (menu: any) => {
  // 后端已经根据locale返回了本地化的pageName，直接使用即可
  return menu.pageName || menu.nameCn || menu.name || '未知'
}

// 菜单点击（侧边栏）
const handleMenuClick = (path: string, id: string, name: string) => {
  if (mainViewRef.value) {
    // 使用从菜单中获取的本地化名称
    mainViewRef.value.addTab(id, name, path)
  }
  activeMenu.value = id
}

// 顶部菜单点击
const handleTopMenuClick = (menu: any) => {
  // 如果是菜单目录，不打开页面
  if (menu.pageType === 'directory') {
    return
  }

  // 处理外部链接 - 在新窗口打开
  if (menu.linkType === 'external' && menu.path) {
    window.open(menu.path, '_blank')
    return
  }

  // internal 和 iframe 都通过 tab 系统处理
  if (mainViewRef.value) {
    mainViewRef.value.addTab(String(menu.id), getLocaleMenuName(menu), menu.path)
  }
  activeMenu.value = String(menu.id)
}



const menuList = ref<any[]>([])
const topMenuList = ref<any[]>([])

// 转换菜单为显示格式
const convertMenusToDisplayFormat = (menus: any[], positionCode?: string) => {
  const convertMenu = (menu: any): any => {
    // 后端已经根据locale返回了本地化的pageName
    const localizedName = menu.pageName || menu.nameCn || menu.name || '未知'

    // 处理 URL：http:// 或 https:// 开头的保持原样，其他情况添加 /
    let path = menu.url
    if (menu.url) {
      if (menu.url.startsWith('http://') || menu.url.startsWith('https://')) {
        path = menu.url
      } else if (menu.url.startsWith('/')) {
        path = menu.url
      } else {
        path = `/${menu.url}`
      }
    } else {
      path = `/dynamic/${menu.id}`
    }

    const converted: any = {
      id: menu.id,
      pageName: localizedName, // 使用后端返回的本地化名称
      path: path,
      icon: menu.icon || 'Document',
      type: 1,
      parentId: menu.parentId || 0,
      orderNum: menu.sortNumber || 999,
      linkType: menu.linkType || 'internal',
      menuPositionCode: menu.menuPositionCode,
      pageType: menu.pageType, // 保留页面类型
      children: []
    }

    // 递归处理子菜单并排序
    if (menu.children && menu.children.length > 0) {
      converted.children = menu.children
        .filter((child: any) => child.typeCode === 'MenuType_Menu')
        .map((child: any) => convertMenu(child))
        .sort((a: any, b: any) => (a.orderNum || 999) - (b.orderNum || 999))
    }

    return converted
  }

  // 过滤并处理根菜单
  let filteredMenus = menus.filter((menu: any) => menu.typeCode === 'MenuType_Menu' && (!menu.parentId || menu.parentId === 0 || menu.parentId === '0'))

  // 如果指定了位置编码，只返回该位置的菜单
  if (positionCode) {
    filteredMenus = filteredMenus.filter((menu: any) => menu.menuPositionCode === positionCode)
  }

  return filteredMenus
    .map((menu: any) => convertMenu(menu))
    .sort((a: any, b: any) => (a.orderNum || 999) - (b.orderNum || 999))
}

// 加载菜单列表
const loadMenuList = () => {
  if (userStore.menusList && userStore.menusList.length > 0) {
    // 侧边栏菜单
    menuList.value = convertMenusToDisplayFormat(userStore.menusList, 'MenuPosition_Sidebar')
    // 顶部菜单
    topMenuList.value = convertMenusToDisplayFormat(userStore.menusList, 'MenuPosition_Top')
  }
}

// 监听用户菜单变化
watch(() => userStore.menusList, () => {
  loadMenuList()
}, { immediate: true })

// 监听语言变化，重新加载菜单
watch(() => localeStore.locale, async () => {
  await userStore.getMenus()
})

// 为菜单添加本地化名称（递归处理）
const addLocalizedNames = (menus: any[]): any[] => {
  return menus.map(menu => ({
    ...menu,
    localizedName: menu.pageName || menu.nameCn || menu.name || '未知',
    children: menu.children ? addLocalizedNames(menu.children) : []
  }))
}

// 计算属性：带本地化名称的侧边栏菜单
const localizedMenuList = computed(() => {
  return addLocalizedNames(menuList.value)
})

// 计算属性：带本地化名称的顶部菜单
const localizedTopMenuList = computed(() => {
  return addLocalizedNames(topMenuList.value)
})

// 修改密码对话框
const showPasswordDialog = ref(false)
// 大数据导出对话框
const showExportTasksDialog = ref(false)

// 未下载大数据导出数量
const pendingExportCount = ref(0)
// 轮询定时器
let pollTimer: number | null = null

// 获取未下载任务数量
const fetchPendingExportCount = async () => {
  try {
    const count = await menuApi.getPendingExportCount() as any
    pendingExportCount.value = count || 0
  } catch (error) {
    console.error('获取未下载任务数量失败:', error)
  }
}

// 启动轮询
const startPolling = () => {
  // 立即获取一次
  fetchPendingExportCount()

  // 每30秒轮询一次
  pollTimer = window.setInterval(() => {
    fetchPendingExportCount()
  }, 30000)
}

// 停止轮询
const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

const handleCommand = async (command: string) => {
  switch (command) {
    case 'profile':
      if (mainViewRef.value) {
        mainViewRef.value.addTab('profile', '个人信息', '/profile')
      }
      break
    case 'password':
      showPasswordDialog.value = true
      break
    case 'logout':
      try {
        await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
        await userStore.logout()
        router.push('/login')
      } catch {}
      break
  }
}
</script>
<style scoped lang="scss">
.layout-container {
  height: 100vh;
  width: 100vw;
  .sidebar {
    background-color: #304156;
    transition: width 0.3s;
    display: flex;
    flex-direction: column;
    .logo {
      height: 60px;
      line-height: 60px;
      flex-shrink: 0;
      text-align: center;
      font-size: 20px;
      font-weight: bold;
      color: #fff;
      background-color: #2b3a4a;
      overflow: hidden;
      white-space: nowrap;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 0 10px;

      .logo-image {
        max-width: 160px;
        max-height: 50px;
        object-fit: contain;
      }

      .logo-image-collapsed {
        max-width: 40px;
        max-height: 40px;
        object-fit: contain;
      }

      span {
        flex: 1;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }
    .sidebar-menu {
      border-right: none;
      background-color: #304156;
      flex: 1;
      overflow-y: auto;
      overflow-x: hidden;

      // 自定义滚动条样式（Webkit 浏览器）
      &::-webkit-scrollbar {
        width: 6px;
      }

      &::-webkit-scrollbar-track {
        background: #1f2d3d;
      }

      &::-webkit-scrollbar-thumb {
        background: #4a5d75;
        border-radius: 3px;

        &:hover {
          background: #5a6d85;
        }
      }

      // Firefox 滚动条
      scrollbar-width: thin;
      scrollbar-color: #4a5d75 #1f2d3d;

      // 根级菜单
      :deep(.el-menu-item), :deep(.el-sub-menu__title) {
        color: #bfcbd9;
        &:hover {
          background-color: #263445;
          color: #fff;
        }
      }
      :deep(.el-menu-item.is-active) {
        color: #409eff !important;
        background-color: #1f2d3d !important;
      }
      :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
        color: #409eff !important;
      }

      // 二级及以下子菜单背景色
      :deep(.el-sub-menu .el-menu) {
        background-color: #1f2d3d !important;
      }

      // 三级子菜单
      :deep(.el-sub-menu .el-sub-menu .el-menu) {
        background-color: #1a2736 !important;
      }

      // 四级子菜单
      :deep(.el-sub-menu .el-sub-menu .el-sub-menu .el-menu) {
        background-color: #151d28 !important;
      }

      // 二级菜单项
      :deep(.el-sub-menu .el-menu-item) {
        background-color: #1f2d3d;
        &:hover {
          background-color: #263445 !important;
        }
        &.is-active {
          background-color: #1a2736 !important;
        }
      }

      // 三级菜单项
      :deep(.el-sub-menu .el-sub-menu .el-menu-item) {
        background-color: #1a2736;
        &:hover {
          background-color: #263445 !important;
        }
        &.is-active {
          background-color: #151d28 !important;
        }
      }

      // 四级菜单项
      :deep(.el-sub-menu .el-sub-menu .el-sub-menu .el-menu-item) {
        background-color: #151d28;
        &:hover {
          background-color: #263445 !important;
        }
        &.is-active {
          background-color: #10151c !important;
        }
      }
    }
  }
  .main-container {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    .header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 0 20px;
      background-color: #fff;
      border-bottom: 1px solid #e6e6e6;
      box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
      .header-left {
        display: flex;
        align-items: center;
        flex: 1;
        .collapse-btn {
          font-size: 20px;
          cursor: pointer;
          margin-right: 20px;
          &:hover { color: #409eff; }
        }
        .top-menu {
          display: flex;
          align-items: center;
          gap: 10px;
          :deep(.el-menu) {
            background: transparent;
            border: none;
            .el-menu-item,
            .el-sub-menu__title {
              height: 50px;
              line-height: 50px;
              border-bottom: none;
              &:hover {
                background-color: #f5f5f5 !important;
              }
            }
            .el-menu-item.is-active {
              border-bottom: 2px solid #409eff;
              color: #409eff;
            }
          }
        }
      }
      .header-right {
        display: flex;
        align-items: center;
        gap: 16px;
        .export-badge {
          position: relative;
          :deep(.el-badge__content) {
            background-color: #f56c6c !important;
            border-color: #f56c6c !important;
            height: 16px !important;
            line-height: 16px !important;
            padding: 0 4px !important;
            font-size: 11px !important;
            min-width: 16px !important;
            position: absolute !important;
            top: 0 !important;
            right: 2px !important;
            transform: none !important;
          }
        }
        .header-action-icon {
          font-size: 20px;
          cursor: pointer;
          padding: 8px;
          border-radius: 4px;
          transition: all 0.3s;
          &:hover {
            color: #409eff;
            background-color: #f5f5f5;
          }
        }
        .language-dropdown {
          .language-selector {
            display: flex;
            align-items: center;
            gap: 4px;
            cursor: pointer;
            padding: 0 10px;
            font-size: 14px;
            &:hover { color: #409eff; }
          }
        }
        .user-info {
          display: flex;
          align-items: center;
          cursor: pointer;
          padding: 0 10px;
          .username { margin: 0 8px 0 10px; font-size: 14px; }
        }
      }
    }
    .main-content {
      flex: 1;
      background-color: #f0f2f5;
      overflow: hidden;
      padding: 0;
    }
  }
}
</style>
