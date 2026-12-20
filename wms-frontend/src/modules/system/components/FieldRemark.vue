<template>
  <small v-if="text" class="field-remark">{{ text }}</small>
</template>

<script setup lang="ts">
defineProps<{ text?: string }>()
</script>

<style scoped>
.field-remark {
  width: 100%;
  color: var(--el-text-color-secondary);
  line-height: 1.5;
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}
</style>
