<template>
  <div class="color-field-input">
    <el-color-picker
      :model-value="pickerValue"
      :disabled="disabled"
      :predefine="palette"
      color-format="hex"
      @update:model-value="onPick"
    />
    <el-input
      :model-value="modelValue ?? ''"
      :disabled="disabled"
      :placeholder="placeholder || '#RRGGBB'"
      clearable
      @update:model-value="onInput"
    />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  modelValue?: string | null
  disabled?: boolean
  placeholder?: string
}>()

const emit = defineEmits<{ 'update:modelValue': [value: string] }>()

const palette = [
  '#4498ED',
  '#30CAE9',
  '#5BFFD1',
  '#83DCAE',
  '#BDF9A1',
  '#4FE039',
  '#CDE640',
  '#F5A623',
  '#DD6C6C',
  '#AA3131',
  '#AB13D9',
  '#778FE6'
]

const pickerValue = computed(() => {
  const raw = String(props.modelValue ?? '').trim()
  return /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.test(raw) ? raw : null
})

function onPick(color: string | null) {
  emit('update:modelValue', color ? color.trim().toUpperCase() : '')
}

function onInput(value: string) {
  emit('update:modelValue', value.trim())
}
</script>

<style scoped>
.color-field-input {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
}

.color-field-input :deep(.el-color-picker) {
  flex-shrink: 0;
}

.color-field-input :deep(.el-input) {
  flex: 1;
  min-width: 0;
}
</style>
