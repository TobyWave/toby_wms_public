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

    await getMenus()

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

      // 预加载所有菜单配置到缓存
      await preloadMenuConfigs(menusList.value)
    } catch (error) {
      menusList.value = []
    }

    // 清空静态菜单，不再使用
    menus.value = []
    permissions.value = []
  }

  // 预加载所有菜单配置
  const preloadMenuConfigs = async (menus: any[] | undefined) => {
    if (!menus || menus.length === 0) return

    const loadConfig = async (menu: any) => {
      // 只预加载页面类型的菜单（不是按钮）
      if (menu.typeCode === 'MenuType_Menu' || menu.typeCode === 'MenuType_MasterDetail') {
        try {
          const config = await menuApi.getMenuConfig(menu.id)
          menuConfigs.value[menu.id] = config
        } catch (error) {
          // Ignore menu config preload errors
        }
      }

      // 递归处理子菜单
      if (menu.children && menu.children.length > 0) {
        for (const child of menu.children) {
          await loadConfig(child)
        }
      }
    }

    // 并行加载所有菜单配置
    const loadPromises = menus.map(menu => loadConfig(menu))
    await Promise.all(loadPromises)
  }

  // 获取菜单配置（优先从缓存读取）
  const getMenuConfig = (menuId: string): any | null => {
    return menuConfigs.value[menuId] || null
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
    getMenuConfig, // 导出获取菜单配置方法
    initUserInfo,
    setUserInfo,
    hasPermission,
    hasAnyPermission,
    hasAllPermissions,
    hasButtonPermission // 导出按钮权限检查方法
  }
})