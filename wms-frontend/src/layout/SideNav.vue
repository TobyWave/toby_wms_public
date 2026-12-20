<template>
  <aside class="side-nav" :class="{ collapsed, 'menu-collapsed': menuCollapsed }">
    <div class="title">
      <el-icon v-if="module && validIcon(module.icon)"><component :is="module.icon" /></el-icon>
      <span>{{ menuCollapsed ? '' : (module?.localizedName || t('menu.home')) }}</span>
      <button v-if="exploring && !menuCollapsed" type="button" class="pin" :title="t('workbench.locate')" @click="emit('locate')">
        <el-icon><Aim /></el-icon>
      </button>
    </div>
    <el-menu
      :key="module?.id || 'home'"
      ref="menuRef"
      :default-active="activeId"
      :default-openeds="openKeys"
      :collapse="menuCollapsed"
      :collapse-transition="false"
      :unique-opened="false"
      class="sidebar-menu"
    >
      <el-menu-item index="Home" @click="emit('home')">
        <el-icon><HomeFilled /></el-icon>
        <template #title>{{ t('menu.home') }}</template>
      </el-menu-item>
      <sidebar-menu-item
        v-for="menu in items"
        :key="menu.id"
        :menu="menu"
        @menu-click="onLeaf"
      />
    </el-menu>
    <div class="foot">
      <button
        type="button"
        class="collapse-btn"
        :title="collapsed ? t('workbench.expand') : t('workbench.collapse')"
        :aria-label="collapsed ? t('workbench.expand') : t('workbench.collapse')"
        @click="emit('toggle')"
      >
        <el-icon :size="18"><Expand v-if="collapsed" /><Fold v-else /></el-icon>
      </button>
      <button type="button" class="mapopen" :title="t('workbench.allMenus')" @click="emit('map')">
        <el-icon :size="18"><Grid /></el-icon>
        <span v-if="!menuCollapsed">{{ t('workbench.allMenus') }}</span>
      </button>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { Aim, Expand, Fold, Grid, HomeFilled } from '@element-plus/icons-vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import SidebarMenuItem from './SidebarMenuItem.vue'
import { collectActiveOpenKeys, type NavMenu } from './navTree'

const props = defineProps<{
  module?: NavMenu
  items: NavMenu[]
  activeId: string
  collapsed: boolean
  exploring: boolean
}>()
const emit = defineEmits<{
  home: []
  leaf: [path: string, id: string]
  map: []
  locate: []
  toggle: []
}>()
const { t } = useI18n()
const validIcon = (name: string) => Object.keys(ElementPlusIconsVue).includes(name)
const menuRef = ref<{ open: (index: string) => void }>()
const openKeys = computed(() => collectActiveOpenKeys(props.items, props.activeId))
const menuCollapsed = ref(props.collapsed)
const RAIL_SHIFT_MS = 220
let collapseTimer = 0
const reduceMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches

watch(() => props.collapsed, collapsed => {
  window.clearTimeout(collapseTimer)
  if (reduceMotion() || !collapsed) {
    menuCollapsed.value = collapsed
    return
  }
  collapseTimer = window.setTimeout(() => { menuCollapsed.value = true }, RAIL_SHIFT_MS)
})
watch(openKeys, async keys => {
  await nextTick()
  keys.forEach(key => menuRef.value?.open(key))
})
watch(menuCollapsed, async collapsed => {
  if (collapsed) return
  await nextTick()
  openKeys.value.forEach(key => menuRef.value?.open(key))
})
onUnmounted(() => window.clearTimeout(collapseTimer))

function onLeaf(path: string, id: string) {
  emit('leaf', path, id)
}
</script>

<style scoped lang="scss">
.side-nav {
  width: var(--rail, 216px);
  background: var(--side);
  color: var(--side-text);
  border-right: 1px solid var(--side-border);
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  transition: width 0.22s ease;
  &.collapsed { width: 64px; }
}
.title {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 12px 14px 6px;
  font-weight: 700;
  min-height: 40px;
  span { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
}
.pin, .mapopen, .collapse-btn {
  border: 0;
  background: transparent;
  color: inherit;
  cursor: pointer;
}
.pin { color: var(--side-active); }
.sidebar-menu {
  border-right: none;
  flex: 1;
  overflow: auto;
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: var(--side-text);
  --el-menu-active-color: var(--side-active);
  --el-menu-hover-bg-color: var(--wash);
  --el-menu-item-height: 42px;
  :deep(.el-menu) { width: 100%; }
  :deep(.el-menu-item), :deep(.el-sub-menu__title) {
    height: auto;
    min-height: 42px;
    line-height: 1.45;
    padding-block: 8px;
    white-space: nowrap;
  }
  &:not(.el-menu--collapse) {
    --el-menu-base-level-padding: 10px;
    --el-menu-level-padding: 12px;
    :deep(.el-menu-item), :deep(.el-sub-menu__title) {
      margin: 2px 4px;
      border-radius: 6px;
    }
  }
  :deep(.el-menu-item.is-active) {
    background: var(--side-active-bg);
    color: var(--side-active);
    font-weight: 650;
  }
  :deep(.el-sub-menu__title) {
    background: var(--side-group);
    font-weight: 600;
  }
}
.foot {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: none;
  padding: 10px 8px 12px;
}
.collapse-btn {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  flex: none;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--card);
  color: var(--soft);
  &:hover { background: var(--wash); color: var(--sea); }
}
.mapopen {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
  min-height: 42px;
  padding: 0 12px;
  border-radius: 8px;
  background: var(--side-group);
  font-size: 14px;
  font-weight: 600;
  &:hover { background: var(--wash); color: var(--side-active); }
}
.side-nav.menu-collapsed .foot {
  flex-direction: column;
  padding: 8px 6px 10px;
}
.side-nav.menu-collapsed .collapse-btn,
.side-nav.menu-collapsed .mapopen {
  width: 42px;
  padding: 0;
}
@media (max-width: 854px) {
  .side-nav:not(.collapsed) { width: 180px; }
}
@media (prefers-reduced-motion: reduce) {
  .side-nav { transition: none; }
}
</style>
