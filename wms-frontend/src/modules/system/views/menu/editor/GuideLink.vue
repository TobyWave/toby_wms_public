<template>
  <el-button v-if="open" type="primary" link icon="QuestionFilled" @click="open(topic)">
    {{ sysText(label || '配置指南') }}
  </el-button>
</template>

<script setup lang="ts">
import { inject } from 'vue'
import { sysText } from '@/locales/systemText'
import { guideKey, type GuideTopic } from './menuGuide'

defineProps<{ topic: GuideTopic; label?: string }>()
const open = inject(guideKey, null)
</script>
