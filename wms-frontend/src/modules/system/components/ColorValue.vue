<template>
  <span v-if="text" class="color-value">
    <span v-if="valid" class="color-swatch" :style="{ backgroundColor: text }" />
    <span class="color-code">{{ text }}</span>
  </span>
  <span v-else-if="emptyText">{{ emptyText }}</span>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ value?: unknown; emptyText?: string }>()
const text = computed(() => String(props.value ?? '').trim())
const valid = computed(() => /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.test(text.value))
</script>

<style scoped>
.color-value {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 100%;
  vertical-align: middle;
}

.color-swatch {
  width: 14px;
  height: 14px;
  border-radius: 3px;
  border: 1px solid var(--el-border-color);
  flex-shrink: 0;
}

.color-code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
