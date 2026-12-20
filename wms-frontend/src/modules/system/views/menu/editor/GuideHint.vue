<template>
  <el-tooltip placement="top" :show-after="300" :hide-after="80" :trigger="['hover', 'focus']">
    <template #content>
      <div class="guide-tip">{{ sysText(step[1]) }}<code v-if="step[2]">{{ step[2] }}</code></div>
    </template>
    <span tabindex="0" class="guide-label"><slot /></span>
  </el-tooltip>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { sysText } from '@/locales/systemText'
import { hints, type HintKey } from './menuGuide'

const props = defineProps<{ hint: HintKey }>()
const step = computed(() => hints[props.hint])
</script>

<style scoped>
.guide-label { text-decoration: underline dotted var(--el-text-color-placeholder); text-underline-offset: 4px; cursor: help; }
.guide-tip { max-width: min(340px, 75vw); line-height: 1.7; overflow-wrap: anywhere; }
code { display: block; margin-top: 6px; }
</style>
