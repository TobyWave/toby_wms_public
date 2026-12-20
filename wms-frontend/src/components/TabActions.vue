<template>
  <el-dropdown :trigger="context ? 'contextmenu' : 'click'" @command="emit('select', $event)">
    <slot />
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item v-for="(item, index) in items" :key="item" :command="index">
          {{ item }}
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup lang="ts">
defineProps<{ items: string[]; context?: boolean }>()
const emit = defineEmits<{ select: [command: number] }>()
</script>
