<template>
  <el-breadcrumb separator="/">
    <transition-group name="breadcrumb">
      <el-breadcrumb-item v-for="(item, index) in levelList" :key="item.path">
        <span
          v-if="index === levelList.length - 1"
          class="no-redirect"
        >{{ item.title }}</span>
        <a v-else @click.prevent="handleLink(item)">{{ item.title }}</a>
      </el-breadcrumb-item>
    </transition-group>
  </el-breadcrumb>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import { useLocaleStore } from '@/store/modules/locale'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const localeStore = useLocaleStore()

interface BreadcrumbItem {
  path: string
  title: string
}

const levelList = ref<BreadcrumbItem[]>([])

// 根据路径查找菜单
const findMenuByPath = (path: string): any => {
  if (!userStore.menusList) return null

  const findInMenus = (menus: any[]): any => {
    for (const menu of menus) {
      const menuPath = menu.url ? (menu.url.startsWith('/') ? menu.url : `/${menu.url}`) : ''
      if (menuPath === path || menuPath === path.substring(1)) {
        return menu
      }
      if (menu.children && menu.children.length > 0) {
        const found = findInMenus(menu.children)
        if (found) return found
      }
    }
    return null
  }

  return findInMenus(userStore.menusList)
}

const getTitle = (meta: any, path: string): string => {
  let title = meta?.title || ''

  // 如果是动态路由或标题为"动态页面"，从菜单配置中获取标题
  if (route.name === 'DynamicRoute' || title === '动态页面') {
    const menu = findMenuByPath(path)
    if (menu) {
      title = menu.pageName || menu.name
    }
  }

  return title
}

const getBreadcrumb = () => {
  let matched: BreadcrumbItem[] = []

  // 添加首页
  matched.push({ path: '/dashboard', title: '首页' })

  // 如果不是首页，添加当前页面
  if (route.path !== '/dashboard') {
    matched.push({
      path: route.path,
      title: getTitle(route.meta, route.path)
    })
  }

  levelList.value = matched
}

const handleLink = (item: BreadcrumbItem) => {
  router.push(item.path)
}

// 监听路由和语言变化
watch(
  [() => route.path, () => localeStore.locale],
  () => getBreadcrumb(),
  {
    immediate: true
  }
)
</script>

<style scoped lang="scss">
.el-breadcrumb {
  display: inline-block;
  font-size: 14px;
  line-height: 50px;
  margin-left: 8px;

  .no-redirect {
    color: #97a8be;
    cursor: text;
  }
}

.breadcrumb-enter-active,
.breadcrumb-leave-active {
  transition: all .5s;
}

.breadcrumb-enter-from,
.breadcrumb-leave-active {
  opacity: 0;
  transform: translateX(20px);
}

.breadcrumb-leave-active {
  position: absolute;
}
</style>