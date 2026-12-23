<template>
  <teleport to="body">
    <div v-if="open" class="search-layer" @click.self="close">
      <div class="dialog" role="dialog" aria-modal="true" :aria-label="t('workbench.searchMenu')">
        <div class="sbox">
          <el-icon><Search /></el-icon>
          <input
            ref="input"
            v-model="query"
            :placeholder="placeholder"
            :aria-label="t('workbench.searchMenu')"
            autocomplete="off"
            @keydown="onKey"
          >
          <button type="button" @click="close"><kbd>Esc</kbd></button>
        </div>
        <div ref="results" class="results">
          <button
            v-for="(hit, index) in hits"
            :key="hitKey(hit)"
            type="button"
            class="hit"
            :class="{ picked: index === active }"
            @click="choose(hit)"
            @mouseenter="active = index"
          >
            <template v-if="hit.kind === 'menu'">
              <el-icon><component :is="iconOf(hit.item.icon)" /></el-icon>
              <span>
                <b>{{ hit.item.name }}</b>
                <small>{{ hit.item.moduleName }} / {{ hit.item.groupName }}</small>
              </span>
              <em>{{ t('workbench.open') }}</em>
            </template>
            <template v-else-if="hit.kind === 'command'">
              <el-icon><component :is="iconOf(hit.command.icon)" /></el-icon>
              <span>
                <b>{{ hit.command.name }}</b>
                <small>{{ hit.command.hint }}</small>
              </span>
              <em>{{ labels.run }}</em>
            </template>
            <template v-else>
              <el-icon><ChatDotRound /></el-icon>
              <span>
                <b>{{ labels.ask }}</b>
                <small>{{ hit.text }}</small>
              </span>
              <em>{{ labels.ask }}</em>
            </template>
          </button>
          <p v-if="!hits.length" class="empty">{{ t('workbench.searchEmpty') }}</p>
        </div>
        <div class="foot">
          <span>{{ footCount }}</span>
          <span>{{ agentEnabled && query.trim() ? labels.keys : t('workbench.searchKeys') }}</span>
        </div>
      </div>
    </div>
  </teleport>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ChatDotRound, Search } from '@element-plus/icons-vue'
import * as icons from '@element-plus/icons-vue'
import { searchMenus, type SearchMenu } from './navTree'
import { agentEnabled } from '@/modules/agent/enabled'
import { matchCommands, paletteText, runPaletteCommand, type PaletteCommand } from './commandPalette'

type PaletteHit =
  | { kind: 'menu'; item: SearchMenu }
  | { kind: 'command'; command: PaletteCommand }
  | { kind: 'ask'; text: string }

const props = defineProps<{ items: SearchMenu[]; moduleId?: string; copilot?: boolean }>()
const emit = defineEmits<{ open: [item: SearchMenu]; ask: [text: string] }>()
const { t, locale } = useI18n()
const open = ref(false)
const query = ref('')
const active = ref(0)
const input = ref<HTMLInputElement>()
const results = ref<HTMLElement>()
const matches = computed(() => searchMenus(props.items, query.value, props.moduleId))
const labels = computed(() => paletteText(locale.value))
const commands = computed(() => agentEnabled ? matchCommands(query.value, locale.value) : [])
const hits = computed<PaletteHit[]>(() => {
  const menus = matches.value.map(item => ({ kind: 'menu' as const, item }))
  const cmds = commands.value.map(command => ({ kind: 'command' as const, command }))
  const list: PaletteHit[] = query.value.trim() ? [...cmds, ...menus] : [...menus, ...cmds]
  const text = query.value.trim()
  if (agentEnabled && props.copilot && text) list.push({ kind: 'ask', text })
  return list
})
const placeholder = computed(() => {
  const base = t('workbench.searchHint')
  if (!agentEnabled) return base
  return props.copilot ? `${base}；${labels.value.ask}` : `${base}；${labels.value.hint}`
})
const footCount = computed(() => agentEnabled && query.value.trim()
  ? `${matches.value.length} / ${commands.value.length} ${labels.value.command}`
  : t('workbench.searchCount', { n: matches.value.length }))

function iconOf(name: string) {
  return Object.prototype.hasOwnProperty.call(icons, name) ? icons[name as keyof typeof icons] : icons.Document
}

function hitKey(hit: PaletteHit) {
  if (hit.kind === 'menu') return hit.item.id
  if (hit.kind === 'command') return 'cmd:' + hit.command.id
  return 'ask'
}

async function show() {
  open.value = true
  query.value = ''
  active.value = 0
  await nextTick()
  input.value?.focus()
}

function close() {
  open.value = false
}

async function choose(hit: PaletteHit) {
  if (hit.kind === 'menu') {
    close()
    emit('open', hit.item)
    return
  }
  if (hit.kind === 'ask') {
    close()
    emit('ask', hit.text)
    return
  }
  close()
  await runPaletteCommand(hit.command.id, undefined, locale.value)
}

function askCurrent() {
  const text = query.value.trim()
  if (!props.copilot || !text) return false
  close()
  emit('ask', text)
  return true
}

function onKey(event: KeyboardEvent) {
  if (event.isComposing) return
  if (event.key === 'Escape') {
    event.preventDefault()
    close()
    return
  }
  if (!hits.value.length) {
    if (event.key === 'Enter') {
      event.preventDefault()
      askCurrent()
    }
    return
  }
  if (event.key === 'Enter') {
    event.preventDefault()
    void choose(hits.value[active.value] || hits.value[0])
  }
  if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
    event.preventDefault()
    const delta = event.key === 'ArrowUp' ? -1 : 1
    active.value = (active.value + delta + hits.value.length) % hits.value.length
    const el = results.value?.children[active.value] as HTMLElement | undefined
    el?.scrollIntoView({ block: 'nearest' })
  }
}

watch(query, () => { active.value = 0 })
defineExpose({ show, close, open })
</script>

<style scoped lang="scss">
.search-layer {
  position: fixed;
  inset: 0;
  background: #0a263e66;
  z-index: 4000;
  padding: 12vh 12px 30px;
}
.dialog {
  background: var(--card, #fff);
  color: var(--ink, #19354b);
  max-width: 525px;
  margin: auto;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 12px 34px #10283733;
}
.sbox {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--line, #dfe7ee);
  color: var(--sea, #007d76);
  input {
    flex: 1;
    min-width: 0;
    border: none;
    font-size: 15px;
    outline: none;
    color: inherit;
    background: transparent;
  }
  button { border: 0; background: none; cursor: pointer; }
}
.results { max-height: 316px; overflow: auto; padding: 6px 9px; }
.hit {
  display: flex;
  align-items: center;
  gap: 10px;
  text-align: left;
  width: 100%;
  padding: 9px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  cursor: pointer;
  color: inherit;
  small { color: var(--soft, #587084); display: block; margin-top: 3px; font-size: 12px; }
  em { margin-left: auto; font-style: normal; color: var(--sea, #007d76); font-size: 12px; }
  &.picked, &:hover { background: var(--wash, #e9f8f5); }
}
.empty { color: var(--soft, #587084); padding: 18px 8px; }
.foot {
  display: flex;
  justify-content: space-between;
  padding: 10px 12px;
  font-size: 11px;
  color: var(--soft, #687f91);
}
kbd {
  font: 10px 'Segoe UI', sans-serif;
  border-radius: 4px;
  border: 1px solid #8fa5b55e;
  padding: 2px 4px;
}
</style>
