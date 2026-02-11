import { createRouter, createWebHashHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/modules/auth/views/login/LoginView.vue'),
    meta: {
      title: '登录',
      requiresAuth: false
    }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    meta: {
      requiresAuth: true
    },
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: {
          title: '首页',
          icon: 'House',
          requiresAuth: true,
          affix: true
        }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/modules/auth/views/profile/ProfileView.vue'),
        meta: {
          title: '个人信息',
          requiresAuth: true,
          hidden: true
        }
      },
      // 菜单管理页面
      {
        path: 'system/menu',
        name: 'MenuManagement',
        component: () => import('@/modules/system/views/menu/MenuManagement.vue'),
        meta: {
          title: '菜单管理',
          icon: 'Menu',
          requiresAuth: true
        }
      },
      // 数据字典管理页面
      {
        path: 'system/dict',
        name: 'DictManagement',
        component: () => import('@/modules/system/views/dict/DictManagement.vue'),
        meta: {
          title: '数据字典',
          icon: 'Notebook',
          requiresAuth: true
        }
      },
      // 大数据导出管理页面
      {
        path: 'system/export-tasks',
        name: 'ExportTaskManagement',
        component: () => import('@/modules/system/views/export/ExportTaskManagement.vue'),
        meta: {
          title: '大数据导出',
          icon: 'Download',
          requiresAuth: true
        }
      },
      // 系统配置管理页面
      {
        path: 'system/config',
        name: 'SystemConfigManagement',
        component: () => import('@/modules/system/views/config/SystemConfigManagement.vue'),
        meta: {
          title: '系统配置',
          icon: 'Setting',
          requiresAuth: true
        }
      },
      // 通知管理页面（固定路由，不使用数据库配置）
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/modules/notification/views/NotificationsView.vue'),
        meta: {
          title: '通知列表',
          icon: 'Bell',
          requiresAuth: true,
          // 标记为静态路由，不使用数据库配置
          isStatic: true
        }
      },
      // 通知发送测试页面（固定路由，不使用数据库配置）
      {
        path: 'notifications/manage',
        name: 'NotificationManagement',
        component: () => import('@/modules/notification/views/NotificationManagement.vue'),
        meta: {
          title: '通知管理',
          icon: 'Promotion',
          requiresAuth: true,
          // 标记为静态路由，不使用数据库配置
          isStatic: true
        }
      },
      // 动态数据页面
      {
        path: 'SystemDataPage',
        name: 'SystemDataPage',
        component: () => import('@/views/system/SystemDataPage.vue'),
        meta: {
          title: '数据管理',
          requiresAuth: true,
          hidden: true
        }
      },
      // 重定向路由用于刷新页面
      {
        path: '/redirect/:pathMatch(.*)*',
        name: 'Redirect',
        component: () => import('@/views/redirect/index.vue'),
        meta: {
          title: '重定向',
          hidden: true
        }
      }
    ]
  },
  // 动态数据页面路由（放在 Layout 外面，通过路由守卫控制）
  {
    path: '/SystemDataPage/:menuId?',
    name: 'DynamicRoute',
    component: () => import('@/views/system/SystemDataPage.vue'),
    meta: {
      title: '动态页面',
      requiresAuth: true
    }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: {
      title: '页面不存在'
    }
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

export default router
