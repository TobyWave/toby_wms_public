<template>
  <div class="notice-summary" :class="{ earlier: item.earlier }">
    <component :is="interactive ? 'button' : 'div'" class="notice-main" @click="emit('open')">
      <span class="heading" :class="{ unread: !item.isRead }">
        <span class="level" :class="priority">{{ t('notification.priority.' + priority) }}</span>
        <span>{{ t(item.title, item.titleParams || {}) }}</span>
      </span>
      <span v-if="item.content" class="description">
        <span v-for="(part, i) in parts" :key="i" :class="part.tone">{{ part.text }}</span>
      </span>
      <slot />
    </component>
    <button v-if="item.history" type="button" class="history" :aria-expanded="item.history.expanded"
      @click.stop="item.history.toggle()">
      {{ item.history.expanded ? t('notification.foldHistory') : t('notification.showHistory', { n: item.history.count }) }}
      <span v-if="item.history.unread"> · {{ item.history.unread }} {{ t('notification.unread') }}</span>
      <el-icon><ArrowUp v-if="item.history.expanded" /><ArrowDown v-else /></el-icon>
    </button>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { noticeParts, noticePriority, type NoticeRow } from '../notificationGroups'

const props = defineProps<{ item: NoticeRow; interactive?: boolean }>()
const emit = defineEmits<{ open: [] }>()
const { t } = useI18n()
const priority = computed(() => noticePriority(props.item))
const parts = computed(() => noticeParts(t(props.item.content, props.item.contentParams || {})))
</script>

<style scoped lang="scss">
.notice-summary { min-width: 0; text-align: left; }
.earlier { padding-left: 12px; border-left: 2px solid #dfe7ef; }
button { background: transparent; color: inherit; border: 0; font: inherit; padding: 0; cursor: pointer; text-align: left; }
.notice-main { display: grid; gap: 5px; width: 100%; line-height: 1.5; overflow-wrap: anywhere; }
.heading { display: flex; gap: 7px; align-items: center; font-weight: 400; color: #213957; }
.unread { font-weight: 650; }
.unread::before { content: ''; flex: 0 0 7px; height: 7px; border-radius: 50%; background: #009b9e; }
.level { flex: none; border-radius: 4px; padding: 1px 6px; font-size: 12px; font-weight: 500; }
.urgent { color: #b4232a; }
.high { color: #a34800; }
.level.urgent { background: #ffebec; }
.level.high { background: #fff1db; }
.normal { color: #1c5dad; background: #e9f2ff; }
.low { color: #526170; background: #eff2f5; }
.description { color: #52677d; font-size: 13px; }
.description .urgent, .description .high { font-weight: 600; }
.history { display: inline-flex; align-items: center; gap: 4px; color: #00767c; font-size: 12px; margin-top: 6px; }
.history:hover { text-decoration: underline; }
</style>
