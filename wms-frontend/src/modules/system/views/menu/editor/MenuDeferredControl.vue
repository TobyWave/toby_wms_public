<template>
  <div class="deferred-control" @click="activate" @focusin="activate">
    <slot v-if="active" />
    <button v-else type="button" class="deferred-preview" :title="preview">
      {{ preview || placeholder }}
    </button>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

const props = defineProps<{
  modelValue?: string | number | boolean | null
  options?: { value: string; label: string }[]
  placeholder?: string
  force?: boolean
}>()

const emit = defineEmits<{ activate: [] }>()
const opened = ref(false)
const active = computed(() => props.force || opened.value)
const preview = computed(() => {
  if (props.modelValue === undefined || props.modelValue === null || props.modelValue === '') return ''
  return props.options?.find(item => item.value === props.modelValue)?.label ?? String(props.modelValue)
})

watch(() => props.force, value => {
  if (value) opened.value = true
})

function activate() {
  opened.value = true
  emit('activate')
}
</script>

<style scoped>
.deferred-control { width: 100%; }
.deferred-preview {
  width: 100%;
  min-height: 24px;
  padding: 0 8px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  background: var(--el-fill-color-blank);
  color: var(--el-text-color-regular);
  text-align: left;
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
