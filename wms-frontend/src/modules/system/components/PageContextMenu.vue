<template>
  <teleport to="body">
    <div
      class="context-menu"
      :style="{ left: position.x + 'px', top: position.y + 'px' }"
      @click.stop
    >
      <div
        v-for="btn in buttons"
        :key="btn.buttonCode"
        class="context-menu-item"
        :style="{ color: menuButtonColor(btn) }"
        @click="emit('select', btn)"
      >
        <el-icon><component :is="menuButtonIcon(btn)" /></el-icon>
        <span>{{ label(btn) }}</span>
      </div>
      <div v-if="buttons.length && quickActions?.length" class="context-menu-divider" />
      <div
        v-for="action in quickActions"
        :key="action.key"
        class="context-menu-item"
        @click="emit('quick-action', action.key)"
      >
        <el-icon v-if="action.icon"><component :is="action.icon" /></el-icon>
        <span>{{ action.label }}</span>
      </div>
    </div>
  </teleport>
</template>

<script setup lang="ts">
import type { ButtonConfig } from '../types/menuConfig'
import { menuButtonIcon, menuButtonColor } from '../menuButtonStyle'

defineProps<{
  buttons: ButtonConfig[]
  position: { x: number; y: number }
  label: (button: ButtonConfig) => string
  quickActions?: Array<{ key: string; label: string; icon?: string }>
}>()
const emit = defineEmits<{ select: [button: ButtonConfig]; 'quick-action': [key: string] }>()
</script>

<style scoped lang="scss">
.context-menu {
  position: fixed;
  z-index: 9999;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  padding: 4px 0;
  min-width: 120px;

  .context-menu-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 16px;
    cursor: pointer;
    font-size: 14px;
    color: #606266;
    transition: all 0.2s;

    &:hover {
      background: #f5f7fa;
      color: #409eff;
    }

    .el-icon {
      font-size: 16px;
    }
  }

  .context-menu-divider {
    height: 1px;
    margin: 4px 0;
    background: #ebeef5;
  }
}
</style>
