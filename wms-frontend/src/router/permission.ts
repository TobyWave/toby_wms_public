import router from './index'
import { useUserStore } from '@/store/modules/user'
import { ElMessage } from 'element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/404', '/401']

// 超级管理员用户名
const SUPER_ADMIN_USERNAME = 'admin'

router.beforeEach(async (to, _from, next) => {
  NProgress.start()

  const userStore = useUserStore()

  if (userStore.isLogin) {
    if (to.path === '/login') {
      next({ path: '/' })
      NProgress.done()
    } else {
      if (!userStore.userInfo) {
        userStore.initUserInfo()
      }

      if (!userStore.menusList || userStore.menusList.length === 0) {
        try {
          await userStore.getMenus()
          // 异步预加载菜单配置，不阻塞路由
          userStore.preloadMenuConfigsAsync?.().catch((err: unknown) => {
            console.warn('菜单配置预加载失败:', err)
          })
        } catch (error) {
          ElMessage.error('获取菜单信息失败，请重新登录')
          await userStore.logout()
          next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
          NProgress.done()
          return
        }
      }

      // 检查路由权限（超级管理员跳过权限检查）
      const isSuperAdmin = userStore.username === SUPER_ADMIN_USERNAME
      if (to.meta.requiresAuth && !isSuperAdmin) {
        // 检查菜单权限
        const hasPermission = hasMenuPermission(userStore.menusList || [], to.path)

        if (!hasPermission) {
          ElMessage.error('未授权，请重新登录')
          next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
          NProgress.done()
          return
        }
      }

      next()
    }
  } else {
    if (whiteList.includes(to.path)) {
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
      NProgress.done()
    }
  }
})

// 检查是否有菜单权限（统一处理所有菜单）
function hasMenuPermission(menus: any[], path: string): boolean {
  // Dashboard 和 profile 是特殊路由，总是有权限
  if (path === '/dashboard' || path === '/profile' || path === '/system/user' || path === '/system/role' || path === '/system/menu' || path === '/system/dict' || path === '/system/export-tasks' || path === '/notifications'|| path === '/notifications/manage') {
    return true
  }

  // 动态页面路由：/dynamic/:menuId
  if (path.startsWith('/dynamic/')) {
    const menuId = path.split('/')[2]
    return hasMenuById(menus, menuId)
  }

  // 检查菜单的url路径
  const targetPath = path.startsWith('/') ? path.substring(1) : path

  for (const menu of menus) {
    if (menu.url) {
      const menuPath = menu.url.startsWith('/') ? menu.url.substring(1) : menu.url
      if (menuPath === targetPath || menu.url === path) {
        return true
      }
    }
    // 递归检查子菜单
    if (menu.children && menu.children.length > 0) {
      if (hasMenuPermission(menu.children, path)) {
        return true
      }
    }
  }

  return false
}

// 检查菜单中是否包含指定ID的菜单
function hasMenuById(menus: any[], menuId: string): boolean {
  for (const menu of menus) {
    if (String(menu.id) === menuId) {
      return true
    }
    if (menu.children && menu.children.length > 0) {
      if (hasMenuById(menu.children, menuId)) {
        return true
      }
    }
  }
  return false
}

router.afterEach(() => {
  NProgress.done()
})