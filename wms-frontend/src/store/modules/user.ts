import { visibleMenus } from '@/modules/agent/enabled'
import { createMenuConfigCache } from './menuConfigCache'
import { menuEditorCache } from '@/modules/system/views/menu/editor/menuEditorCache'
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { User, LoginRequest } from '@/types'
import { authApi } from '@/api'
import { menuApi, type Menu } from '@/modules/system/api/menu'
import { useLocaleStore } from './locale'
import { LAST_ACTIVITY } from '@/modules/auth/idleLogout'

export function isAdmin(username?: string): boolean {
  return username === 'admin'
}

export const useUserStore = defineStore('user', () => {
  const authGeneration = ref(0)
  const tokenState = ref<string>(localStorage.getItem('token') || '')
  const token = computed({
    get: () => tokenState.value,
    set: (value: string) => assignToken(value)
  })
  const userInfo = ref<User | null>(null)
  const menus = ref<any[]>([])
  const menusList = ref<Menu[]>([]) // SQL配置菜单列表
  const permissions = ref<string[]>([])
  const { menuConfigs, invalidateMenuConfig, getMenuConfig } = createMenuConfigCache(menuApi.getMenuConfig)
  const buttonIds = ref<string[]>([]) // 用户有权限的按钮ID列表

  let treeVersion = 0

  const isLogin = computed(() => !!tokenState.value)

  function assignToken(next: string) {
    if (next === tokenState.value) return
    invalidateMenuConfig()
    menuEditorCache.invalidate()
    authGeneration.value += 1
    tokenState.value = next
    if (next) localStorage.setItem('token', next)
    else localStorage.removeItem('token')
  }

  function stillCurrent(generation: number, token: string) {
    return authGeneration.value === generation && tokenState.value === token
  }

  function discardSessionIfCurrent(generation: number, token: string) {
    if (!stillCurrent(generation, token)) return false
    clearLocalSession()
    return true
  }

  function clearLocalSession() {
    invalidateMenuConfig()
    menuEditorCache.invalidate()
    authGeneration.value += 1
    tokenState.value = ''
    userInfo.value = null
    menus.value = []
    menusList.value = []
    permissions.value = []
    buttonIds.value = []
    localStorage.removeItem('token')
    localStorage.removeItem(LAST_ACTIVITY)
    localStorage.removeItem('userInfo')
    localStorage.removeItem('buttonIds')
  }
  const avatar = computed(() => userInfo.value?.avatar || '')
  const roleCodes = computed(() => userInfo.value?.roleCodes || [])
  const username = computed(() => userInfo.value?.username || '')
  const nickname = computed(() => userInfo.value?.nickname || '')

  const login = async (loginForm: LoginRequest) => {
    const reqGeneration = authGeneration.value
    const reqToken = tokenState.value
    const response = await authApi.login(loginForm)
    if (!stillCurrent(reqGeneration, reqToken)) {
      console.warn('登录响应返回时会话已切换，丢弃本次登录结果')
      return response
    }
    invalidateMenuConfig()
    menuEditorCache.invalidate()
    authGeneration.value += 1
    tokenState.value = response.token
    userInfo.value = response.userInfo

    // 保存按钮权限
    const nextButtonIds = response.buttonIds ?? response.userInfo?.buttonIds ?? []
    buttonIds.value = nextButtonIds.map(String)
    localStorage.setItem('buttonIds', JSON.stringify(buttonIds.value))

    localStorage.setItem(LAST_ACTIVITY, String(Date.now()))
    localStorage.setItem('token', response.token)
    localStorage.setItem('userInfo', JSON.stringify(response.userInfo))

    // 获取菜单树（必须等待，否则无法显示菜单）
    await getMenus()

    return response
  }

  const logout = async () => {
    const reqGeneration = authGeneration.value
    const reqToken = tokenState.value
    try {
      await authApi.logout()
    } catch (error) {
      console.warn('远程登出失败:', error)
    } finally {
      if (stillCurrent(reqGeneration, reqToken)) {
        clearLocalSession()
      } else {
        console.warn('登出返回时会话已切换，保留当前登录态')
      }
    }
  }

  const getUserInfo = async () => {
    const reqGeneration = authGeneration.value
    const reqToken = tokenState.value
    const info = await authApi.getUserInfo()
    if (authGeneration.value !== reqGeneration || tokenState.value !== reqToken) {
      return userInfo.value
    }
    userInfo.value = info
    localStorage.setItem('userInfo', JSON.stringify(info))
    if (Array.isArray(info.buttonIds)) {
      buttonIds.value = info.buttonIds.map(String)
      localStorage.setItem('buttonIds', JSON.stringify(buttonIds.value))
    }
    return info
  }

  const getMenus = async () => {
    const version = ++treeVersion
    const reqGeneration = authGeneration.value
    const reqToken = tokenState.value
    try {
      const localeStore = useLocaleStore()
      const menuList = await menuApi.getUserMenuTree(localeStore.locale)
      if (version !== treeVersion || !stillCurrent(reqGeneration, reqToken)) return
      const next = visibleMenus(menuList as unknown as Menu[])
      const revisions = new Map<string, string | undefined>()
      const visit = (nodes: Menu[], action: (menu: Menu) => void) => {
        for (const menu of nodes) {
          action(menu)
          if (menu.children) visit(menu.children, action)
        }
      }
      visit(next, menu => revisions.set(String(menu.id), menu.revision))
      visit(menusList.value, menu => {
        const id = String(menu.id)
        if (!revisions.has(id) || menu.revision !== revisions.get(id)) invalidateMenuConfig(id)
      })
      menusList.value = next
    } catch (error) {
      if (version === treeVersion && stillCurrent(reqGeneration, reqToken)) menusList.value = []
    }

    if (version !== treeVersion || !stillCurrent(reqGeneration, reqToken)) return
    menus.value = []
    permissions.value = []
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
  const hasButtonPermission = (buttonId: string): boolean => {
    // 仅内置 admin 账号免配置放行所有按钮，其余角色按配置权限生效
    if (isAdmin(username.value)) {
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
    authGeneration,
    userInfo,
    menus,
    menusList, // 导出扩展菜单
    menuConfigs, // 导出菜单配置缓存
    invalidateMenuConfig,
    permissions,
    buttonIds, // 导出按钮权限ID列表
    isLogin,
    avatar,
    roleCodes,
    username,
    nickname,
    login,
    logout,
    discardSessionIfCurrent,
    getUserInfo,
    getMenus,
    getMenuConfig, // 导出获取菜单配置方法（现在是异步方法）
    initUserInfo,
    setUserInfo,
    hasPermission,
    hasAnyPermission,
    hasAllPermissions,
    hasButtonPermission // 导出按钮权限检查方法
  }
})
