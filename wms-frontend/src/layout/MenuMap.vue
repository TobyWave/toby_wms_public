<template>
  <teleport to="body">
    <div v-if="open" class="map-layer" @click.self="close">
      <div class="directory" role="dialog" aria-modal="true" :aria-label="t('workbench.allMenus')">
        <div class="maphead">
          <h2>{{ t('workbench.allMenus') }}</h2>
          <button type="button" class="close" @click="close">{{ t('workbench.close') }} ×</button>
        </div>
        <div class="mapgrid">
          <section v-for="module in menus" :key="module.id">
            <b>
              <el-icon><component :is="iconOf(module.icon)" /></el-icon>
              {{ module.localizedName }}
            </b>
            <button
              v-for="item in leavesOf(module)"
              :key="item.id"
              type="button"
              @click="choose(item)"
            >{{ item.localizedName }}</button>
          </section>
        </div>
      </div>
    </div>
  </teleport>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import * as icons from '@element-plus/icons-vue'
import { hasPage, type NavMenu } from './navTree'

defineProps<{ menus: NavMenu[] }>()
const emit = defineEmits<{ open: [menu: NavMenu] }>()
const { t } = useI18n()
const open = ref(false)

function iconOf(name: string) {
  return Object.prototype.hasOwnProperty.call(icons, name) ? icons[name as keyof typeof icons] : icons.Document
}

function leavesOf(menu: NavMenu): NavMenu[] {
  if (!menu.children.length) return hasPage(menu) || menu.linkType === 'external' ? [menu] : []
  return menu.children.flatMap(child => child.children.length ? leavesOf(child) : (hasPage(child) || child.linkType === 'external' || child.pageType !== 'directory' ? [child] : []))
}

function show() { open.value = true }
function close() { open.value = false }
function choose(menu: NavMenu) {
  close()
  emit('open', menu)
}

defineExpose({ show, close })
</script>

<style scoped lang="scss">
.map-layer {
  position: fixed;
  inset: 0;
  background: #091c3399;
  padding: 14px;
  z-index: 3900;
}
.directory {
  border-radius: 12px;
  background: var(--card, #fff);
  color: var(--ink, #19354b);
  padding: 16px;
  max-height: 100%;
  overflow: auto;
}
.maphead {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 12px;
  h2 { margin: 0; font-size: 16px; }
}
.close {
  border: 1px solid var(--line, #dfe7ee);
  background: transparent;
  border-radius: 5px;
  padding: 4px 9px;
  cursor: pointer;
  color: var(--soft, #587084);
}
.mapgrid { columns: 3; column-gap: 14px; }
section { break-inside: avoid; padding-bottom: 12px; }
b {
  display: flex;
  align-items: center;
  color: var(--sea, #007d76);
  gap: 6px;
  background: var(--wash, #def7f1);
  padding: 7px;
  border-radius: 7px;
  margin-bottom: 4px;
}
section button {
  display: block;
  text-align: left;
  padding: 4px 8px;
  width: 100%;
  font-size: 12px;
  border: 0;
  background: transparent;
  cursor: pointer;
  color: inherit;
  &:hover { background: var(--wash, #eef5f9); }
}
@media (max-width: 900px) { .mapgrid { columns: 2; } }
@media (max-width: 535px) { .mapgrid { columns: 1; } }
</style>
