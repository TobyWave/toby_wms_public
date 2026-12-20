<template>
  <!-- 有子菜单，使用 el-sub-menu -->
  <el-sub-menu v-if="menu.children && menu.children.length > 0" :index="hasPage ? 'group-' + menu.id : String(menu.id)">
    <template #title>
      <el-icon v-if="menu.icon && isValidIcon(menu.icon)">
        <component :is="menu.icon" />
      </el-icon>
      <span class="menu-text" :title="menu.pageName || menu.localizedName">{{ menu.pageName || menu.localizedName }}</span>
    </template>
    <!-- 带子菜单的业务页仍保留自身的路由和选中状态 -->
    <el-menu-item v-if="hasPage" :index="String(menu.id)" @click="handleMenuClick(menu)">
      <el-icon><Document /></el-icon>
      <span class="menu-text">{{ menu.pageName || menu.localizedName }}</span>
    </el-menu-item>
    <!-- 递归渲染子菜单 -->
    <sidebar-menu-item
      v-for="subMenu in menu.children"
      :key="subMenu.id"
      :menu="subMenu"
      @menu-click="handleSubMenuClick"
    />
  </el-sub-menu>

  <!-- 没有子菜单，使用 el-menu-item -->
  <el-menu-item v-else :index="String(menu.id)" @click="handleMenuClick(menu)">
    <el-icon v-if="menu.icon && isValidIcon(menu.icon)">
      <component :is="menu.icon" />
    </el-icon>
    <span class="menu-text" :title="menu.pageName || menu.localizedName">{{ menu.pageName || menu.localizedName }}</span>
  </el-menu-item>
</template>

<script setup lang="ts">
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { computed } from 'vue'
import type { MenuPageType } from '@/modules/system/api/menu'

interface Menu {
  id: number | string
  pageName?: string
  localizedName?: string
  path: string
  icon?: string
  children?: Menu[]
  linkType?: 'internal' | 'external' | 'iframe'
  pageType?: MenuPageType
}

const props = defineProps<{
  menu: Menu
}>()
const hasPage = computed(() => !!props.menu.pageType && props.menu.pageType !== 'directory')

const emit = defineEmits<{
  menuClick: [path: string, id: string, name: string]
}>()

// 检查图标是否有效
const isValidIcon = (iconName: string): boolean => {
  return Object.keys(ElementPlusIconsVue).includes(iconName)
}

// 当前菜单项点击
const handleMenuClick = (menu: Menu) => {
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
  emit('menuClick', menu.path, String(menu.id), menu.pageName || menu.localizedName || '未知')
}

// 子菜单项点击（递归传递）
const handleSubMenuClick = (path: string, id: string, name: string) => {
  emit('menuClick', path, id, name)
}
</script>

<style scoped lang="scss">
.menu-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.4;
}

</style>
