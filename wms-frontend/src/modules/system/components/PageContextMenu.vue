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
}>()
const emit = defineEmits<{ select: [button: ButtonConfig] }>()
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
}
</style>
