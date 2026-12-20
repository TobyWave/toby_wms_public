<template>
  <el-drawer v-model="visible" append-to-body destroy-on-close size="min(510px, 96vw)" :title="sysText('配置指南')">
    <div class="guide-controls">
      <el-input v-model="query" clearable prefix-icon="Search" :placeholder="sysText('搜索配置项或关键词')" />
      <el-select v-if="!query.trim()" v-model="topic" :aria-label="sysText('配置指南')">
        <el-option v-for="(group, key) in topics" :key="key" :value="key" :label="sysText(group.title)" />
      </el-select>
    </div>
    <el-empty v-if="!groups.length" :description="sysText('未找到相关说明，请换一个关键词。')" />
    <section v-for="group in groups" :key="group.title">
      <h3 v-if="query.trim()">{{ group.title }}</h3>
      <article v-for="[heading, text, example] in group.steps" :key="heading">
        <h4>{{ heading }}</h4>
        <p>{{ text }}</p>
        <pre v-if="example">{{ example }}</pre>
      </article>
    </section>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { sysText } from '@/locales/systemText'
import { topics, type GuideTopic } from './menuGuide'

const visible = ref(false)
const query = ref('')
const topic = ref<GuideTopic>('start')
const groups = computed(() => {
  const term = query.value.trim().toLowerCase()
  return (term ? Object.values(topics) : [topics[topic.value]]).map(group => {
    const title = sysText(group.title)
    const steps = group.steps.map(([name, body, example]) => [sysText(name), sysText(body), example])
      .filter(step => [title, ...step].join(' ').toLowerCase().includes(term))
    return { title, steps }
  }).filter(group => group.steps.length)
})

function open(key: GuideTopic) {
  query.value = ''
  topic.value = key
  visible.value = true
}
defineExpose({ open })
</script>

<style scoped>
.guide-controls {
  position: sticky;
  top: 0;
  z-index: 1;
  display: grid;
  gap: 10px;
  background: var(--el-bg-color);
  padding-bottom: 12px;
}
h3 { font-size: 16px; color: var(--el-color-primary); }
article { border-top: 1px solid var(--el-border-color-lighter); padding: 16px 0; }
h4 { margin: 0 0 6px; font-size: 15px; }
p, pre { margin: 0; line-height: 1.75; overflow-wrap: anywhere; }
p { color: var(--el-text-color-regular); }
pre { margin-top: 10px; white-space: pre-wrap; background: var(--el-fill-color-light); padding: 10px; }
</style>
