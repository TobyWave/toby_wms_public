import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { User, LoginRequest } from '@/types'
import { authApi } from '@/api'
import { menuApi, type Menu } from '@/modules/system/api/menu'
import { useLocaleStore } from './locale'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('token') || '')
  const userInfo = ref<User | null>(null)
  const menus = ref<any[]>([])
  const menusList = ref<Menu[]>([]) // SQL配置菜单列表
  const permissions = ref<string[]>([])
  const menuConfigs = ref<Record<string, any>>({}) // 菜单配置缓存
  const buttonIds = ref<string[]>([]) // 用户有权限的按钮ID列表

  // 预加载Promise缓存，防止重复预加载
  let preloadPromise: Promise<void> | null = null
  // 单个菜单配置加载Promise缓存，防止并发重复请求
  const menuConfigPromises: Record<string, Promise<any>> = {}

  const isLogin = computed(() => !!token.value)
  const avatar = computed(() => userInfo.value?.avatar || '')
  const username = computed(() => userInfo.value?.username || '')
  const nickname = computed(() => userInfo.value?.nickname || '')

  const login = async (loginForm: LoginRequest) => {
    const response = await authApi.login(loginForm)
    token.value = response.token
    userInfo.value = response.userInfo

    // 保存按钮权限
    buttonIds.value = response.buttonIds || []
    localStorage.setItem('buttonIds', JSON.stringify(buttonIds.value))

    localStorage.setItem('token', response.token)
    localStorage.setItem('userInfo', JSON.stringify(response.userInfo))

    // 获取菜单树（必须等待，否则无法显示菜单）
    await getMenus()

    // 异步预加载菜单配置（不阻塞登录流程）
    preloadMenuConfigsAsync().catch(err => {
      console.warn('菜单配置预加载失败，将在使用时按需加载:', err)
    })

    return response
  }

  const logout = async () => {
    try {
      await authApi.logout()
    } finally {
      token.value = ''
      userInfo.value = null
      menus.value = []
      menusList.value = []
      permissions.value = []
      menuConfigs.value = {} // 清除菜单配置缓存
      buttonIds.value = []
      // 清理Promise缓存
      preloadPromise = null
      Object.keys(menuConfigPromises).forEach(key => {
        delete menuConfigPromises[key]
      })
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      localStorage.removeItem('buttonIds')
    }
  }

  const getUserInfo = async () => {
    const info = await authApi.getUserInfo()
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
    return info
  }

  const getMenus = async () => {
    // 获取SQL配置的菜单（统一菜单系统）
    try {
      const localeStore = useLocaleStore()
      const menuList = await menuApi.getUserMenuTree(localeStore.locale)
      menusList.value = menuList as unknown as any[]

      // 移除阻塞式预加载，改为异步预加载
      // await preloadMenuConfigs(menusList.value)
    } catch (error) {
      menusList.value = []
    }

    // 清空静态菜单，不再使用
    menus.value = []
    permissions.value = []
  }

  // 异步预加载所有菜单配置（不阻塞主流程）
  const preloadMenuConfigsAsync = async () => {
    if (!menusList.value || menusList.value.length === 0) return

    // 防止重复预加载
    if (preloadPromise) {
      return preloadPromise
    }

    preloadPromise = (async () => {
      const loadConfig = async (menu: any) => {
        // 只预加载页面类型的菜单
        if (menu.typeCode === 'MenuType_Menu' || menu.typeCode === 'MenuType_MasterDetail') {
          // 如果还没有缓存，则加载
          if (!menuConfigs.value[menu.id]) {
            try {
              await getMenuConfig(menu.id)
            } catch (error) {
              console.warn(`加载菜单 ${menu.id} 配置失败:`, error)
            }
          }
        }

        // 递归处理子菜单
        if (menu.children && menu.children.length > 0) {
          for (const child of menu.children) {
            await loadConfig(child)
          }
        }
      }

      // 串行加载，避免大量并发请求
      for (const menu of menusList.value) {
        await loadConfig(menu)
      }

      preloadPromise = null
    })()

    return preloadPromise
  }

  // 获取菜单配置（优先从缓存读取，缓存未命中则按需加载）
  const getMenuConfig = async (menuId: string): Promise<any> => {
    // 优先从缓存读取
    if (menuConfigs.value[menuId]) {
      return menuConfigs.value[menuId]
    }

    // 防止并发重复请求同一菜单配置
    if (menuConfigPromises[menuId] !== undefined) {
      return menuConfigPromises[menuId]
    }

    // 缓存中没有，从API获取
    const promise = (async () => {
      try {
        const config = await menuApi.getMenuConfig(menuId)
        menuConfigs.value[menuId] = config
        return config
      } finally {
        // 清除Promise缓存
        delete menuConfigPromises[menuId]
      }
    })()

    menuConfigPromises[menuId] = promise
    return promise
  }

  const initUserInfo = () => {
    const storedUserInfo = localStorage.getItem('userInfo')
    if (storedUserInfo) {
      try {
        userInfo.value = JSON.parse(storedUserInfo)
      } catch (e) {
        // Ignore user info parse errors
      }
    }

    // 恢复按钮权限
    const storedButtonIds = localStorage.getItem('buttonIds')
    if (storedButtonIds) {
      try {
        buttonIds.value = JSON.parse(storedButtonIds)
      } catch (e) {
        buttonIds.value = []
      }
    }
  }

  const hasPermission = (permission: string): boolean => {
    return permissions.value.includes(permission)
  }

  const hasAnyPermission = (permissionList: string[]): boolean => {
    return permissionList.some(permission => hasPermission(permission))
  }

  const hasAllPermissions = (permissionList: string[]): boolean => {
    return permissionList.every(permission => hasPermission(permission))
  }

  // 检查用户是否有某个按钮的权限
  // 超级管理员用户名
  const SUPER_ADMIN_USERNAME = 'admin'

  // 检查用户是否有某个按钮的权限
  const hasButtonPermission = (buttonId: string): boolean => {
    // 超级管理员拥有所有按钮权限
    if (username.value === SUPER_ADMIN_USERNAME) {
      return true
    }
    return buttonIds.value.includes(buttonId)
  }

  const setUserInfo = (info: User) => {
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
  }

  return {
    token,
    userInfo,
    menus,
    menusList, // 导出扩展菜单
    menuConfigs, // 导出菜单配置缓存
    permissions,
    buttonIds, // 导出按钮权限ID列表
    isLogin,
    avatar,
    username,
    nickname,
    login,
    logout,
    getUserInfo,
    getMenus,
    getMenuConfig, // 导出获取菜单配置方法（现在是异步方法）
    preloadMenuConfigsAsync, // 导出异步预加载方法
    initUserInfo,
    setUserInfo,
    hasPermission,
    hasAnyPermission,
    hasAllPermissions,
    hasButtonPermission // 导出按钮权限检查方法
  }
})