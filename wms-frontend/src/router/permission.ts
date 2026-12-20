import { showFailure } from '@/utils/requestError'
import { menuRoutes, normalizePath } from './menuRoutes'
import router from './index'
import { isAdmin, useUserStore } from '@/store/modules/user'
import { ElMessage } from 'element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'

NProgress.configure({ showSpinner: false })

const whiteList = ['/login', '/404', '/401']

type RoleRefreshFlight = {
  token: string
  generation: number
  promise: Promise<'ok' | 'login'>
}

let roleRefreshFlight: RoleRefreshFlight | null = null
let refreshedToken = ''
let refreshedGeneration = -1

export function resetSessionRoleRefreshForTests() {
  roleRefreshFlight = null
  refreshedToken = ''
  refreshedGeneration = -1
}

type RoleStore = {
  token?: string
  authGeneration?: number
  userInfo: { username?: string; roleCodes?: unknown } | null
  getUserInfo: () => Promise<unknown>
  logout: () => Promise<unknown> | unknown
}

function sessionGeneration(userStore: RoleStore) {
  return Number(userStore.authGeneration ?? 0)
}

function sameSession(userStore: RoleStore, token: string, generation: number) {
  return (userStore.token || '') === token && sessionGeneration(userStore) === generation
}

async function logoutAndRecheck(userStore: RoleStore, token: string, generation: number): Promise<'ok' | 'login'> {
  try {
    await userStore.logout()
  } catch {
    // logout 自身会结束；这里只防止意外抛出阻断守卫
  }
  if (!sameSession(userStore, token, generation)) return 'ok'
  refreshedToken = ''
  refreshedGeneration = -1
  return 'login'
}

async function refreshRoleCodes(userStore: RoleStore, token: string, generation: number): Promise<'ok' | 'login'> {
  try {
    await userStore.getUserInfo()
    if (!sameSession(userStore, token, generation)) return 'ok'
    if (!userStore.userInfo || !Array.isArray(userStore.userInfo.roleCodes)) {
      return logoutAndRecheck(userStore, token, generation)
    }
    if (sameSession(userStore, token, generation)) {
      refreshedToken = token
      refreshedGeneration = generation
    }
    return 'ok'
  } catch {
    if (!sameSession(userStore, token, generation)) return 'ok'
    return logoutAndRecheck(userStore, token, generation)
  } finally {
    if (roleRefreshFlight?.token === token && roleRefreshFlight.generation === generation) {
      roleRefreshFlight = null
    }
  }
}

export async function ensureRoleCodes(userStore: RoleStore): Promise<'ok' | 'login'> {
  for (;;) {
    const token = userStore.token || ''
    const generation = sessionGeneration(userStore)
    if (!token) {
      roleRefreshFlight = null
      refreshedToken = ''
      refreshedGeneration = -1
      return 'login'
    }
    const info = userStore.userInfo
    if (refreshedToken === token && refreshedGeneration === generation && !!info && Array.isArray(info.roleCodes)) {
      return 'ok'
    }
    let flight = roleRefreshFlight
    if (!(flight && flight.token === token && flight.generation === generation)) {
      const promise = refreshRoleCodes(userStore, token, generation)
      flight = { token, generation, promise }
      roleRefreshFlight = flight
    }
    const result = await flight.promise
    if (sameSession(userStore, flight.token, flight.generation)) return result
  }
}

export function accessDecision(input: {
  username?: string
  roleCodes?: string[]
  menus: any[]
  path: string
}): 'allow' | '403' {
  if (isAdmin(input.username, input.roleCodes)) return 'allow'
  return hasMenuPermission(input.menus || [], input.path) ? 'allow' : '403'
}

export function registerPermissionGuard(target: { beforeEach: Function; afterEach: Function }) {
  target.beforeEach(async (to: any, _from: any, next: any) => {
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
      let roleGate: 'ok' | 'login' = 'login'
      try {
        roleGate = await ensureRoleCodes(userStore)
      } catch {
        roleGate = 'login'
      }
      if (roleGate === 'login') {
        next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
        NProgress.done()
        return
      }

      if (!userStore.menusList || userStore.menusList.length === 0) {
        try {
          await userStore.getMenus()
        } catch (error) {
          showFailure(error, '获取菜单信息失败')
          const menuToken = userStore.token || ''
          const menuGeneration = Number(userStore.authGeneration ?? 0)
          try {
            await userStore.logout()
          } catch {
            // 本地登录态由 logout 清理；远程失败不阻断跳转
          }
          if (userStore.isLogin && ((userStore.token || '') !== menuToken || Number(userStore.authGeneration ?? 0) !== menuGeneration)) {
            next({ path: to.fullPath, replace: true })
            NProgress.done()
            return
          }
          next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
          NProgress.done()
          return
        }
      }

      if (to.path === '/403') {
        next()
        NProgress.done()
        return
      }

      if (to.name === 'MenuPage' || to.name === 'DynamicRoute') {
        const routes = menuRoutes(userStore.menusList)
        const menu = routes.resolve(to.path)
        if (!menu) {
          next('/403')
        } else {
          const path = routes.paths.get(String(menu.id))
          if (path !== to.path) next({ path, query: to.query, hash: to.hash, replace: true })
          else next()
        }
        NProgress.done()
        return
      }

      const decision = accessDecision({
        username: userStore.username,
        roleCodes: Array.isArray(userStore.userInfo?.roleCodes) ? userStore.userInfo.roleCodes : [],
        menus: userStore.menusList || [],
        path: to.path
      })
      if (to.meta.requiresAuth && decision === '403') {
        ElMessage.error('没有权限')
        next({ path: '/403' })
        NProgress.done()
        return
      }

      next()
    }
  } else {
    resetSessionRoleRefreshForTests()
    if (whiteList.includes(to.path)) {
      next()
    } else {
      next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
      NProgress.done()
    }
  }
  })

  target.afterEach(() => {
    NProgress.done()
  })
}

registerPermissionGuard(router)

function hasMenuPermission(menus: any[], path: string): boolean {
  const current = normalizePath(path)
  return ['/dashboard', '/profile', '/notifications', '/403'].includes(current)
    || !!menuRoutes(menus).resolve(current)
}
