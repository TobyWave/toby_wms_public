<template>
  <div class="workbench" :inert="preview">
    <header class="hero">
      <div class="intro">
        <small>{{ date }}</small>
        <h1>{{ greeting }}</h1>
        <div class="lead">{{ t('workbench.welcome', { system: systemName }) }}</div>
      </div>
    </header>
    <div class="deck">
      <section class="tile">
        <h2>{{ t('workbench.frequent') }}
          <span class="actions">
            <button v-if="!preview" type="button" @click="configOpen = true">{{ t('workbench.configure') }}</button>
            <button type="button" @click="openMap">{{ t('workbench.allMenus') }}</button>
          </span>
        </h2>
        <div class="shortcuts">
          <button v-for="item in workspace?.frequent.value" :key="item.id" @click="workspace?.open(item)">
            <el-icon><component :is="icon(item.icon)" /></el-icon>
            <span>{{ shortcutName(item) }}</span>
          </button>
        </div>
        <p v-if="!workspace?.frequent.value.length" class="empty">{{ t('workbench.frequentEmpty') }}</p>
        <div class="recent">
          <span>{{ t('workbench.recent') }}</span>
          <button v-for="item in workspace?.recent.value" :key="item.id" @click="workspace?.open(item)">
            {{ item.pageName }}
          </button>
        </div>
        <p v-if="!workspace?.recent.value.length" class="empty">{{ t('workbench.empty') }}</p>
      </section>
      <section class="tile events">
        <h2>{{ t('workbench.activity') }}
          <button type="button" @click="workspace?.notices()">{{ t('notification.viewAll') }}</button>
        </h2>
        <NoticeSummary v-for="notice in recent" :key="notice.id" :item="notice" class="notice"
          interactive @open="workspace?.notices()">
          <small>{{ displayDateTime(notice.createdAt) }}</small>
        </NoticeSummary>
        <div v-if="!notices.notifications.length" class="empty">
          <el-icon :size="32"><Message /></el-icon>
          <p>{{ notices.loading ? t('workbench.loading') : notices.loadFailed ? t('workbench.loadFailed') : t('notification.empty') }}</p>
          <button v-if="notices.loadFailed" @click="notices.fetchNotifications()"><el-icon><Refresh /></el-icon> {{ t('workbench.retry') }}</button>
        </div>
      </section>
    </div>
    <FrequentConfig v-model="configOpen" :menus="workspace?.entries.value || []"
      :selected="workspace?.frequent.value || []" @save="codes => workspace?.saveShortcuts(codes)"
      @reset="workspace?.resetShortcuts()" />
  </div>
</template>

<script setup lang="ts">
import { displayDateTime } from '@/utils/displayDateTime'
import { computed, inject, onUnmounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import * as icons from '@element-plus/icons-vue'
import { useWorkbenchNames } from '../useWorkbenchNames'
import NoticeSummary from '@/modules/notification/components/NoticeSummary.vue'
import { useNotificationGroups } from '@/modules/notification/notificationGroups'
import { useNotificationStore } from '@/store/modules/notification'
import { workspaceKey } from '../workspace'
import FrequentConfig from './FrequentConfig.vue'

defineProps<{ preview?: boolean }>()
const workspace = inject(workspaceKey, null)
const { displayName, systemName } = useWorkbenchNames()
const notices = useNotificationStore()
const recent = useNotificationGroups(() => notices.notifications, 6)
const { locale, t } = useI18n()
const configOpen = ref(false)
function shortcutName(item: { menuCode?: string, pageName: string }) {
  return item.pageName
}
const icon = (name: string) => Object.prototype.hasOwnProperty.call(icons, name) ? icons[name as keyof typeof icons] : icons.Document
const now = ref(new Date())
const timer = setInterval(() => { now.value = new Date() }, 60000)
onUnmounted(() => clearInterval(timer))
const date = computed(() => now.value.toLocaleDateString(locale.value, { dateStyle: 'full' }))
const greeting = computed(() => {
  const hour = now.value.getHours()
  const period = hour < 6 || hour >= 18 ? 'evening' : hour < 12 ? 'morning' : 'afternoon'
  return t(`workbench.${period}`, { name: displayName.value })
})
function openMap() {
  window.dispatchEvent(new CustomEvent('open-menu-map'))
}
</script>

<style scoped lang="scss">
.workbench {
  height: 100%; overflow: auto; background: var(--sheet, #eff4f9); color: var(--ink, #19334c);
  padding: clamp(12px, 1.4vw, 26px); font-size: 14px;
  display: flex; flex-direction: column; gap: 14px;
  > * { flex-shrink: 0; }
}
.hero {
  position: relative; overflow: hidden; border-radius: var(--radius, 14px); color: var(--hero-text, #bed7ee);
  background: var(--hero); padding: 26px 32px; min-height: 220px;
  display: flex; align-items: center;
  border: 1px solid var(--line, transparent);
}
.intro { position: relative; z-index: 1; overflow-wrap: anywhere; max-width: min(560px, 62%); }
.intro small { color: var(--hero-muted); }
h1 { color: inherit; font-size: clamp(22px, 2vw, 30px); margin: 8px 0; }
.lead { opacity: .9; }
.factory-art {
  position: absolute; right: 2.5%; top: 50%; transform: translateY(-50%);
  width: min(34%, 340px); height: auto; opacity: 1; pointer-events: none;
}
.hero :deep(.factory) { mask-image: none; }
.stats { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.kpi {
  min-width: 0; display: flex; flex-direction: column; align-items: flex-start; gap: 8px;
  border-radius: 12px; padding: 16px 18px 14px; background: var(--card, #fff);
  border: 1px solid #e7eef4; color: var(--ink);
  box-shadow: 0 4px 14px rgb(21 49 77 / 6%);
  span { color: #5d7388; font-size: 13px; }
  strong { font-size: 32px; font-weight: 700; color: var(--signal); line-height: 1; letter-spacing: .02em; }
  small { color: #8aa0b3; font-size: 12px; }
  &:hover { color: var(--ink); box-shadow: 0 6px 16px rgb(21 49 77 / 10%); }
}
.deck { display: grid; grid-template-columns: minmax(0, 1.6fr) minmax(280px, 1fr); gap: 14px; }
.tile { min-width: 0; background: var(--card); border: 1px solid var(--line); border-radius: var(--radius, 12px); padding: 16px; }
button {
  color: inherit; background: transparent; border: 0; cursor: pointer; padding: 0;
  font: inherit; display: flex; align-items: center; gap: 10px; text-align: left;
  &:hover { color: var(--sea); }
}
h2 {
  display: flex; align-items: center; gap: 9px; margin: 0 0 14px; font-size: 16px;
  &::before { content: ''; width: 3px; height: 13px; background: var(--sea); border-radius: 2px; }
  .actions { margin-left: auto; display: flex; gap: 14px; }
  button { margin-left: auto; font-size: 13px; color: var(--sea); }
  .actions button { margin-left: 0; }
}
.shortcuts {
  display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px;
  button { padding: 12px 10px; border-radius: 9px; background: var(--wash); overflow-wrap: anywhere;
    border: 1px solid var(--line);
    &:hover { box-shadow: 0 3px 8px #11395311; }
  }
  .el-icon { font-size: 20px; color: var(--sea); width: 34px; height: 34px; background: var(--card); border-radius: 9px; }
}
.recent {
  display: flex; flex-wrap: wrap; gap: 7px; margin-top: 16px; color: var(--soft); font-size: 13px;
  button { border-radius: 12px; border: 1px solid var(--line); padding: 3px 8px; }
}
.urgent {
  width: 100%; background: #fff2f2; color: #a02d37; border: 1px solid #ffd8d9; border-radius: 8px; padding: 10px;
  small { display: block; }
}
.notice {
  width: 100%; border-radius: 6px; padding: 12px 6px; border-top: 1px solid var(--line);
  &:hover { background: var(--wash); }
  small { color: var(--soft); }
}
.empty { text-align: center; padding: 18px 0; color: var(--soft); button { margin: auto; } }
@media (max-width: 980px) {
  .hero { min-height: 132px; padding: 22px 24px; }
  .deck { grid-template-columns: 100%; }
  .stats { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .shortcuts { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .factory-art { display: none; }
  .intro { max-width: 100%; }
}
</style>
