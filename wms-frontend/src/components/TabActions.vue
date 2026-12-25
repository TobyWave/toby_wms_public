<template>
  <el-dropdown :trigger="context ? 'contextmenu' : 'click'" @command="emit('select', $event)">
    <slot />
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item
          v-for="item in items"
          :key="item.id"
          :command="item.id"
          :divided="item.divided"
          :disabled="item.disabled"
        >
          {{ item.label }}
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup lang="ts">
export interface TabActionItem {
  id: string
  label: string
  divided?: boolean
  disabled?: boolean
}

defineProps<{ items: TabActionItem[]; context?: boolean }>()
const emit = defineEmits<{ select: [command: string] }>()
</script>
