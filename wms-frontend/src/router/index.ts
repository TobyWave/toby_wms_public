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
      },
      // 通用动态路由 - 使用 catchAll 捕获所有未匹配的路径
      // 这个路由会匹配所有没有在上面定义的路径，用于动态加载数据库配置的页面
      // 注意：Vue Router 会按顺序匹配，所以这个通配符必须放在最后
      {
        path: '/:pathMatch(.*)*',
        name: 'DynamicRoute',
        component: () => import('@/views/system/SystemDataPage.vue'),
        meta: {
          title: '动态页面',
          requiresAuth: true
        }
      }
    ]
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
