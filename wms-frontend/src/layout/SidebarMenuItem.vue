<template>
  <!-- 有子菜单，使用 el-sub-menu -->
  <el-sub-menu v-if="menu.children && menu.children.length > 0" :index="menu.path || String(menu.id)">
    <template #title>
      <el-icon v-if="menu.icon && isValidIcon(menu.icon)">
        <component :is="menu.icon" />
      </el-icon>
      <span class="menu-text">{{ menu.pageName || menu.localizedName }}</span>
    </template>
    <!-- 递归渲染子菜单 -->
    <sidebar-menu-item
      v-for="subMenu in menu.children"
      :key="subMenu.id"
      :menu="subMenu"
      @menu-click="handleSubMenuClick"
    />
  </el-sub-menu>

  <!-- 没有子菜单，使用 el-menu-item -->
  <el-menu-item v-else :index="menu.path" @click="handleMenuClick(menu)">
    <el-icon v-if="menu.icon && isValidIcon(menu.icon)">
      <component :is="menu.icon" />
    </el-icon>
    <span class="menu-text">{{ menu.pageName || menu.localizedName }}</span>
  </el-menu-item>
</template>

<script setup lang="ts">
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

interface Menu {
  id: number | string
  pageName?: string
  localizedName?: string
  path: string
  icon?: string
  children?: Menu[]
  linkType?: 'internal' | 'external' | 'iframe'
  pageType?: 'simple' | 'master_detail' | 'directory'
}

defineProps<{
  menu: Menu
}>()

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
// 菜单文字样式 - 支持换行
.menu-text {
  display: inline-block;
  word-break: break-word;
  white-space: normal;
  line-height: 1.4;
  max-width: 160px;
}

// 菜单项和子菜单标题增加高度以适应换行
:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  height: auto !important;
  min-height: 56px;
  padding-top: 12px;
  padding-bottom: 12px;
  line-height: 1.4;
}

// 每一级子菜单的背景色递增变暗
:deep(.el-sub-menu .el-menu) {
  background-color: #1a2736 !important;
}

:deep(.el-sub-menu .el-sub-menu .el-menu) {
  background-color: #151d28 !important;
}

:deep(.el-sub-menu .el-sub-menu .el-sub-menu .el-menu) {
  background-color: #10151c !important;
}

// 菜单项样式
:deep(.el-menu-item) {
  &:hover {
    background-color: #263445 !important;
  }

  &.is-active {
    background-color: #1a2736 !important;
  }
}

// 子菜单标题样式
:deep(.el-sub-menu__title) {
  &:hover {
    background-color: #263445 !important;
  }
}
</style>
